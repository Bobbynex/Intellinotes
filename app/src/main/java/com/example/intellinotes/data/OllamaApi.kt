package com.example.intellinotes.data

import retrofit2.http.Body
import retrofit2.http.POST

interface OllamaApi {
    @POST("api/generate")
    suspend fun generateResponse(@Body request: OllamaRequest): OllamaResponse
}
