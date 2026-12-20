package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.modeldata.UpdateBuktiRequest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface EvidenceApiService {

    // Nama part ("file", "report_id", "deskripsi") mengikuti multer & evidenceController backend
    @Multipart
    @POST("api/evidences")
    suspend fun uploadEvidence(
        @Part file: MultipartBody.Part,
        @Part("report_id") reportId: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody
    ): Response<DataApi<DataBukti>>

    @GET("api/evidences")
    suspend fun getEvidences(
        @Query("report_id") reportId: Int? = null,
        @Query("q") query: String? = null
    ): Response<DataApi<List<DataBukti>>>

    @PUT("api/evidences/{id}")
    suspend fun updateEvidence(
        @Path("id") evidenceId: Int,
        @Body request: UpdateBuktiRequest
    ): Response<DataApi<DataBukti>>

    @DELETE("api/evidences/{id}")
    suspend fun deleteEvidence(
        @Path("id") evidenceId: Int
    ): Response<DataApi<Unit>>
}