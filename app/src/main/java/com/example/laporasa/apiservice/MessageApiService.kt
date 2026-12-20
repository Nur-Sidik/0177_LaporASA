package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.DataPesan
import com.example.laporasa.modeldata.KirimPesanRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface MessageApiService {

    @GET("api/reports/{id}/messages")
    suspend fun getMessages(
        @Path("id") reportId: Int,
        @Query("after") afterId: Int? = null,
        @Query("q") query: String? = null
    ): Response<DataApi<List<DataPesan>>>

    @POST("api/reports/{id}/messages")
    suspend fun sendMessage(
        @Path("id") reportId: Int,
        @Body request: KirimPesanRequest
    ): Response<DataApi<DataPesan>>

    @PUT("api/reports/{id}/messages/read")
    suspend fun markMessagesRead(
        @Path("id") reportId: Int
    ): Response<DataApi<Unit>>

    @DELETE("api/messages/{id}")
    suspend fun deleteMessage(
        @Path("id") messageId: Int
    ): Response<DataApi<Unit>>
}