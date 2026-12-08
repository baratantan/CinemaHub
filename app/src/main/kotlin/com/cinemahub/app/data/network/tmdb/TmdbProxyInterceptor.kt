package com.cinemahub.app.data.network.tmdb

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException

/**
 * Ensures TMDB proxy requests targeting `/3/...` include `Accept: application/json`,
 * retry transient 429/502/503/504 responses briefly, strip UTF-8 BOM, unwrap
 * double/triple-encoded JSON strings or proxy envelopes, and surface clear errors
 * instead of passing non-object bodies to Gson.
 */
class TmdbProxyInterceptor : Interceptor {

    internal sealed class PayloadResult {
        data class ValidJsonObject(val json: String) : PayloadResult()
        data class TmdbErrorObject(val statusCode: Int?, val message: String) : PayloadResult()
        data object NonJson : PayloadResult()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = buildProxiedRequest(chain.request())
        val response = proceedWithTransientRetry(chain, request)
        val rawBody = response.body?.string().orEmpty()

        if (response.isSuccessful) {
            return when (val parsed = inspectJsonPayload(rawBody)) {
                is PayloadResult.ValidJsonObject -> {
                    rebuildResponse(response, parsed.json, JSON_MEDIA_TYPE)
                }
                is PayloadResult.TmdbErrorObject -> {
                    response.close()
                    throw IOException(tmdbErrorMessage(response.code, parsed))
                }
                is PayloadResult.NonJson -> {
                    response.close()
                    throw IOException(nonJsonErrorMessage(request.url.toString(), response.code, rawBody))
                }
            }
        }

        val statusCode = response.code
        response.close()
        throw IOException(httpFailureMessage(request.url.toString(), statusCode, rawBody))
    }

    private fun proceedWithTransientRetry(chain: Interceptor.Chain, request: Request): Response {
        var attempt = 0
        while (true) {
            val response = chain.proceed(request)
            if (response.code !in TRANSIENT_HTTP_CODES || attempt >= MAX_TRANSIENT_RETRIES) {
                return response
            }
            response.close()
            attempt++
            try {
                Thread.sleep(250L * attempt)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw IOException("TMDB request interrupted while retrying")
            }
        }
    }

    private fun buildProxiedRequest(original: Request): Request {
        val builder = original.newBuilder()
        if (original.header("Accept").isNullOrBlank()) {
            builder.header("Accept", "application/json")
        }
        val currentPath = original.url.encodedPath.let { if (it.startsWith("/")) it else "/$it" }
        if (!currentPath.startsWith("/3/")) {
            val v3Url = original.url.newBuilder()
                .encodedPath("/3$currentPath")
                .build()
            builder.url(v3Url)
        }
        return builder.build()
    }

    private fun rebuildResponse(
        response: Response,
        bodyText: String,
        mediaType: okhttp3.MediaType?
    ): Response {
        return response.newBuilder()
            .removeHeader("Content-Encoding")
            .removeHeader("Content-Length")
            .body(bodyText.toResponseBody(mediaType))
            .build()
    }

    private fun previewSnippet(rawBody: String, limit: Int = 140): String = rawBody
        .replace('\n', ' ')
        .replace('\r', ' ')
        .trim()
        .take(limit)

    private fun nonJsonErrorMessage(url: String, code: Int, rawBody: String): String {
        val preview = previewSnippet(rawBody)
        return if (preview.isBlank()) {
            "TMDB proxy returned empty response (HTTP $code) at $url"
        } else {
            "TMDB proxy returned non-JSON (HTTP $code) at $url: $preview"
        }
    }

    private fun httpFailureMessage(url: String, code: Int, rawBody: String): String {
        val preview = previewSnippet(rawBody)
        return if (preview.isBlank()) {
            "TMDB proxy failed (HTTP $code) at $url"
        } else {
            "TMDB proxy failed (HTTP $code) at $url: $preview"
        }
    }

    private fun tmdbErrorMessage(httpCode: Int, error: PayloadResult.TmdbErrorObject): String {
        val codePart = error.statusCode?.let { "TMDB $it" } ?: "HTTP $httpCode"
        return "TMDB error ($codePart): ${error.message}"
    }

    internal companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val TRANSIENT_HTTP_CODES = setOf(429, 502, 503, 504)
        private const val MAX_TRANSIENT_RETRIES = 2

        private val KNOWN_TMDB_KEYS = setOf(
            "page", "results", "total_pages", "total_results",
            "id", "episodes", "movie_results", "tv_results", "success"
        )
        private val ENVELOPE_KEYS = listOf("body", "contents", "data", "payload", "response")

        fun unwrapJsonPayload(raw: String): String? =
            (inspectJsonPayload(raw) as? PayloadResult.ValidJsonObject)?.json

        fun inspectJsonPayload(raw: String): PayloadResult {
            var current = stripBomAndWhitespace(raw)
            if (current.isEmpty()) return PayloadResult.NonJson

            repeat(4) {
                if (current.startsWith("\"")) {
                    val unwrapped = runCatching {
                        val el = JsonParser.parseString(current)
                        if (el.isJsonPrimitive && el.asJsonPrimitive.isString) {
                            stripBomAndWhitespace(el.asString)
                        } else {
                            null
                        }
                    }.getOrNull() ?: return PayloadResult.NonJson
                    current = unwrapped
                    if (current.isEmpty()) return PayloadResult.NonJson
                } else if (current.startsWith("{")) {
                    val element = runCatching { JsonParser.parseString(current) }.getOrNull()
                        ?: return PayloadResult.NonJson
                    if (!element.isJsonObject) return PayloadResult.NonJson
                    val obj = element.asJsonObject

                    val successProp = obj.get("success")
                    if (successProp != null && successProp.isJsonPrimitive &&
                        successProp.asJsonPrimitive.isBoolean && !successProp.asBoolean
                    ) {
                        val statusCode = obj.get("status_code")?.takeIf { it.isJsonPrimitive }?.asInt
                        val msg = obj.get("status_message")?.takeIf { it.isJsonPrimitive }?.asString
                            ?: "TMDB request rejected"
                        return PayloadResult.TmdbErrorObject(statusCode, msg)
                    }

                    val hasTmdbShape = KNOWN_TMDB_KEYS.any { obj.has(it) }
                    if (!hasTmdbShape) {
                        val wrapped = findEnvelopeElement(obj)
                        if (wrapped != null) {
                            current = when {
                                wrapped.isJsonObject -> return inspectJsonPayload(wrapped.toString())
                                wrapped.isJsonPrimitive && wrapped.asJsonPrimitive.isString ->
                                    stripBomAndWhitespace(wrapped.asString)
                                else -> return PayloadResult.NonJson
                            }
                            if (current.isEmpty()) return PayloadResult.NonJson
                            return@repeat
                        }
                        val workerError = obj.get("error")?.takeIf { it.isJsonPrimitive }?.asString
                            ?: obj.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                        if (!workerError.isNullOrBlank()) {
                            return PayloadResult.TmdbErrorObject(null, workerError)
                        }
                    }

                    return PayloadResult.ValidJsonObject(current)
                } else {
                    return PayloadResult.NonJson
                }
            }
            return PayloadResult.NonJson
        }

        private fun findEnvelopeElement(obj: JsonObject): JsonElement? {
            for (key in ENVELOPE_KEYS) {
                val child = obj.get(key)
                if (child != null && !child.isJsonNull) {
                    return child
                }
            }
            return null
        }

        private fun stripBomAndWhitespace(text: String): String {
            var s = text.trim()
            while (s.isNotEmpty() && s[0] == '\uFEFF') {
                s = s.substring(1).trim()
            }
            return s
        }
    }
}
