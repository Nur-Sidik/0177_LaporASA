package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.DataLog
import com.example.laporasa.modeldata.LogRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface LogApiService {

    @GET("api/reports/{id}/logs")
    suspend fun getLogs(
        @Path("id") reportId: Int,
        @Query("q") query: String? = null
    ): Response<DataApi<List<DataLog>>>

    @POST("api/reports/{id}/logs")
    suspend fun createLog(
        @Path("id") reportId: Int,
        @Body request: LogRequest
    ): Response<DataApi<DataLog>>

    @PUT("api/logs/{id}")
    suspend fun updateLog(
        @Path("id") logId: Int,
        @Body request: LogRequest
    ): Response<DataApi<DataLog>>

    @DELETE("api/logs/{id}")
    suspend fun deleteLog(
        @Path("id") logId: Int
    ): Response<DataApi<Unit>>
}