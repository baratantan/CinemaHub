package com.cinemahub.app.data.network.tmdb

import com.google.gson.GsonBuilder
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException

class TmdbProxyInterceptorTest {

    @Test
    fun `targets v3 movie popular path and sends Accept application json`() = runBlocking {
        var requestedUrl = ""
        var acceptHeader: String? = null

        val service = buildService { request ->
            requestedUrl = request.url.toString()
            acceptHeader = request.header("Accept")
            okResponse(request, 200, """{"page":1,"results":[{"id":101,"title":"Inception"}],"total_pages":1,"total_results":1}""")
        }

        val page = service.getPopularMovies()

        assertEquals(1, page.results.size)
        assertEquals("Inception", page.results.first().title)
        assertTrue(requestedUrl.startsWith("https://cinestream-tmdb.tantanporte.workers.dev/3/movie/popular"))
        assertEquals("application/json", acceptHeader)
    }

    @Test
    fun `unwraps double-encoded JSON string so Gson parses TmdbPageResponse`() = runBlocking {
        val innerJson = """{"page":1,"results":[{"id":102,"title":"Interstellar"}],"total_pages":1,"total_results":1}"""
        val doubleEncoded = GsonBuilder().create().toJson(innerJson)

        val service = buildService { request ->
            okResponse(request, 200, doubleEncoded)
        }

        val page = service.getPopularMovies()

        assertEquals(1, page.results.size)
        assertEquals("Interstellar", page.results.first().title)
    }

    @Test
    fun `strips UTF-8 BOM and unwraps triple-encoded JSON string`() = runBlocking {
        val innerJson = """{"page":1,"results":[{"id":105,"title":"Dune"}],"total_pages":1,"total_results":1}"""
        val gson = GsonBuilder().create()
        val tripleEncoded = "\uFEFF" + gson.toJson(gson.toJson(innerJson))

        val service = buildService { request ->
            okResponse(request, 200, tripleEncoded)
        }

        val page = service.getPopularMovies()

        assertEquals(1, page.results.size)
        assertEquals("Dune", page.results.first().title)
    }

    @Test
    fun `unwraps proxy envelope object containing data`() = runBlocking {
        val envelopeJson = """{"data":{"page":1,"results":[{"id":109,"title":"Tenet"}],"total_pages":1,"total_results":1}}"""

        val service = buildService { request ->
            okResponse(request, 200, envelopeJson)
        }

        val page = service.getPopularMovies()

        assertEquals("Tenet", page.results.first().title)
    }

    @Test
    fun `retries once on transient 503 and succeeds`() = runBlocking {
        var attempts = 0
        val service = buildService { request ->
            attempts++
            if (attempts == 1) {
                okResponse(request, 503, "Temporarily unavailable")
            } else {
                okResponse(request, 200, """{"page":1,"results":[{"id":202,"title":"Arrival"}],"total_pages":1,"total_results":1}""")
            }
        }

        val page = service.getPopularMovies()

        assertEquals(2, attempts)
        assertEquals("Arrival", page.results.first().title)
    }

    @Test
    fun `throws descriptive IOException when proxy returns non-JSON text`() = runBlocking {
        val service = buildService { request ->
            okResponse(request, 200, "TMDB upstream unavailable")
        }

        var error: Throwable? = null
        try {
            service.getPopularMovies()
        } catch (t: Throwable) {
            error = t
        }

        assertTrue(error is IOException)
        assertTrue(error?.message?.contains("TMDB proxy returned non-JSON (HTTP 200)") == true)
        assertTrue(error?.message?.contains("/3/movie/popular") == true)
        assertTrue(error?.message?.contains("TMDB upstream unavailable") == true)
    }

    @Test
    fun `throws descriptive IOException when proxy returns HTTP 404`() = runBlocking {
        val service = buildService { request ->
            okResponse(request, 404, "Not found")
        }

        var error: Throwable? = null
        try {
            service.getPopularMovies()
        } catch (t: Throwable) {
            error = t
        }

        assertTrue(error is IOException)
        assertTrue(error?.message?.contains("HTTP 404") == true)
        assertTrue(error?.message?.contains("/3/movie/popular") == true)
    }

    @Test
    fun `throws TMDB status error when proxy returns TMDB failure payload`() = runBlocking {
        val service = buildService { request ->
            okResponse(request, 200, """{"success":false,"status_code":7,"status_message":"Invalid API key"}""")
        }

        var error: Throwable? = null
        try {
            service.getPopularMovies()
        } catch (t: Throwable) {
            error = t
        }

        assertTrue(error is IOException)
        assertTrue(error?.message?.contains("TMDB 7") == true)
        assertTrue(error?.message?.contains("Invalid API key") == true)
    }

    @Test
    fun `family mode enforces include_adult false, PG-13 on discover movie, and strips adult results`() = runBlocking {
        var requestedUrl = ""
        val interceptor = TmdbProxyInterceptor(isFamilyModeEnabled = { true })
        val service = buildService(interceptor) { request ->
            requestedUrl = request.url.toString()
            okResponse(
                request,
                200,
                """{"page":1,"results":[{"id":1,"title":"Family Film","adult":false},{"id":2,"title":"Restricted Film","adult":true}],"total_pages":3,"total_results":50}"""
            )
        }

        val page = service.discoverMovies()

        assertTrue(requestedUrl.contains("include_adult=false"))
        assertTrue(requestedUrl.contains("certification_country=US"))
        assertTrue(requestedUrl.contains("certification.lte=PG-13"))
        assertEquals(1, page.results.size)
        assertEquals("Family Film", page.results.first().title)
        assertEquals(3, page.total_pages)
    }

    private fun buildService(
        interceptor: TmdbProxyInterceptor = TmdbProxyInterceptor(),
        responder: (Request) -> Response
    ): TmdbApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor(Interceptor { chain -> responder(chain.request()) })
            .build()
        return Retrofit.Builder()
            .baseUrl("https://cinestream-tmdb.tantanporte.workers.dev/3/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
            .build()
            .create(TmdbApiService::class.java)
    }

    private fun okResponse(request: Request, code: Int, body: String): Response =
        Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code in 200..299) "OK" else "Error")
            .body(body.toResponseBody("text/plain; charset=utf-8".toMediaType()))
            .build()
}
