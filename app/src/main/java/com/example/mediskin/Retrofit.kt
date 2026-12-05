package com.example.mediskin

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // 🎯 메인 API 서버 (이 서버가 내부적으로 AI 서버를 다시 호출하므로 여기로 요청을 보내야 함)
    private const val BASE_URL_MAIN = "http://54.116.13.173:8080/"

    val service: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_MAIN)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}