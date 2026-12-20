package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.AduanRequest
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.UbahStatusRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ReportApiService {

    @POST("api/reports")
    suspend fun createReport(
        @Body request: AduanRequest
    ): Response<DataApi<DataAduan>>

    @GET("api/reports")
    suspend fun getReports(
        @Query("q") query: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<DataApi<List<DataAduan>>>

    @GET("api/reports/{id}")
    suspend fun getReportById(
        @Path("id") reportId: Int
    ): Response<DataApi<DataAduan>>

    @PUT("api/reports/{id}")
    suspend fun updateReport(
        @Path("id") reportId: Int,
        @Body request: AduanRequest
    ): Response<DataApi<DataAduan>>

    @PATCH("api/reports/{id}/claim")
    suspend fun claimReport(
        @Path("id") reportId: Int
    ): Response<DataApi<DataAduan>>

    @PATCH("api/reports/{id}/status")
    suspend fun updateReportStatus(
        @Path("id") reportId: Int,
        @Body request: UbahStatusRequest
    ): Response<DataApi<DataAduan>>

    @DELETE("api/reports/{id}")
    suspend fun deleteReport(
        @Path("id") reportId: Int
    ): Response<DataApi<Unit>>
}