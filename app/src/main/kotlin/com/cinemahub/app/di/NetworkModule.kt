package com.cinemahub.app.di

import com.cinemahub.app.data.network.stremio.StremioApiService
import com.cinemahub.app.data.network.tmdb.TmdbApiService
import com.cinemahub.app.data.network.tmdb.TmdbProxyInterceptor
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val TMDB_BASE_URL = "https://cinestream-tmdb.tantanporte.workers.dev/3/"

    @Singleton
    @Provides
    fun provideGson(): Gson = GsonBuilder()
        .setLenient()
        .create()

    @Singleton
    @Provides
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor(logging)
            .build()
    }

    @Singleton
    @Provides
    fun provideTmdbApiService(
        okHttpClient: OkHttpClient
    ): TmdbApiService {
        val tmdbDispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 4
        }
        val tmdbClient = okHttpClient.newBuilder()
            .dispatcher(tmdbDispatcher)
            .addInterceptor(TmdbProxyInterceptor())
            .build()
        val strictGson = GsonBuilder().create()
        return Retrofit.Builder()
            .baseUrl(TMDB_BASE_URL)
            .client(tmdbClient)
            .addConverterFactory(GsonConverterFactory.create(strictGson))
            .build()
            .create(TmdbApiService::class.java)
    }

    @Singleton
    @Provides
    fun provideStremioApiService(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): StremioApiService = Retrofit.Builder()
        .baseUrl("https://v3-cinemeta.strem.io/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(StremioApiService::class.java)
}
