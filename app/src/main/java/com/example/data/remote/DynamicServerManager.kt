package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class DynamicServerManager {
  @Volatile var baseUrl: String = ""
  @Volatile var bearerToken: String = ""

  private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val dynamicRoutingAndAuthInterceptor = Interceptor { chain ->
    val original = chain.request()
    val configuredBase = baseUrl.trim().trimEnd('/')
    val parsedBase = configuredBase.toHttpUrlOrNull()
      ?: throw IllegalStateException("URL server VPS belum dikonfigurasi atau tidak valid.")

    val newUrl =
      original.url
        .newBuilder()
        .scheme(parsedBase.scheme)
        .host(parsedBase.host)
        .port(parsedBase.port)
        .build()

    val requestBuilder = original.newBuilder().url(newUrl)
    val token = bearerToken.trim()
    if (token.isNotEmpty() && !original.url.encodedPath.endsWith("/api/health")) {
      requestBuilder.header("Authorization", "Bearer $token")
    }

    chain.proceed(requestBuilder.build())
  }

  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(35, TimeUnit.SECONDS)
      .writeTimeout(15, TimeUnit.SECONDS)
      .addInterceptor(dynamicRoutingAndAuthInterceptor)
      .addInterceptor(
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
      )
      .build()

  val apiService: NocApiService =
    Retrofit.Builder()
      .baseUrl("https://placeholder.local/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(NocApiService::class.java)
}
