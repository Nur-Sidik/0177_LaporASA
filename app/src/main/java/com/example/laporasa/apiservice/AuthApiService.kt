package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.DataApi
import com.example.laporasa.modeldata.LoginData
import com.example.laporasa.modeldata.LoginRequest
import com.example.laporasa.modeldata.LogoutRequest
import com.example.laporasa.modeldata.RefreshTokenData
import com.example.laporasa.modeldata.RefreshTokenRequest
import com.example.laporasa.modeldata.RegisterData
import com.example.laporasa.modeldata.RegisterRequest
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<DataApi<RegisterData>>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<DataApi<LoginData>>

    @POST("api/auth/refresh")
    suspend fun refresh(
        @Body request: RefreshTokenRequest
    ): Response<DataApi<RefreshTokenData>>

    // Dipakai sinkron oleh TokenAuthenticator (OkHttp) agar tidak perlu runBlocking
    @POST("api/auth/refresh")
    fun refreshTokenCall(
        @Body request: RefreshTokenRequest
    ): Call<DataApi<RefreshTokenData>>

    @POST("api/auth/logout")
    suspend fun logout(
        @Body request: LogoutRequest
    ): Response<DataApi<Unit>>
}