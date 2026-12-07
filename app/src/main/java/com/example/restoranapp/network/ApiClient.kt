package com.example.restoranapp.network

import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiConfig {
    // Satu titik konfigurasi Base URL sesuai panduan
    const val BASE_URL = "http://203.194.114.244/api_restoran/"
}

object AuthSession {
    var username: String = ""
    var password: String = ""

    fun isLoggedIn(): Boolean = username.isNotBlank() && password.isNotBlank()

    fun setCredentials(user: String, pass: String) {
        username = user.trim()
        password = pass
    }

    fun clear() {
        username = ""
        password = ""
    }
}

object ApiClient {
    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
        if (AuthSession.isLoggedIn()) {
            val credential = Credentials.basic(AuthSession.username, AuthSession.password)
            builder.header("Authorization", credential)
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    val apiService: RestoranApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RestoranApiService::class.java)
    }
}