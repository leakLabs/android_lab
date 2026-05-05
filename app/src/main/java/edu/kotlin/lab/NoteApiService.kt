package edu.kotlin.lab

import retrofit2.Response
import retrofit2.http.GET

interface NoteApiService {
    @GET("reminder-notes")
    suspend fun getNotes(): Response<NoteApiDto>
}
