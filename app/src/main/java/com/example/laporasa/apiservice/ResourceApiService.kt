package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.ArtikelRequest
import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.DataArtikel
import com.example.laporasa.modeldata.DataHotline
import com.example.laporasa.modeldata.HotlineRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ResourceApiService {

    // --- HOTLINES ---
    @GET("api/hotlines")
    suspend fun getHotlines(
        @Query("q") query: String? = null
    ): Response<DataApi<List<DataHotline>>>

    @POST("api/hotlines")
    suspend fun createHotline(
        @Body request: HotlineRequest
    ): Response<DataApi<DataHotline>>

    @PUT("api/hotlines/{id}")
    suspend fun updateHotline(
        @Path("id") hotlineId: Int,
        @Body request: HotlineRequest
    ): Response<DataApi<DataHotline>>
}