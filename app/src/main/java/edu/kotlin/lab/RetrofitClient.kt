package edu.kotlin.lab

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private val retrofit = Retrofit.Builder()
        .baseUrl("https://api-labs.wiremockapi.cloud/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val noteApiService: NoteApiService = retrofit.create(NoteApiService::class.java)
}
