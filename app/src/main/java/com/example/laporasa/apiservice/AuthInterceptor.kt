package com.example.laporasa.apiservice

import com.example.laporasa.repositori.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath

        val builder = originalRequest.newBuilder()
            .header("Accept", "application/json")

        // Endpoint publik autentikasi tidak membawa Access Token
        if (!isPublicAuthEndpoint(path)) {
            val accessToken = tokenManager.ambilAccessToken()
            if (!accessToken.isNullOrBlank()) {
                builder.header("Authorization", "Bearer $accessToken")
            }
        }

        return chain.proceed(builder.build())
    }

    private fun isPublicAuthEndpoint(path: String): Boolean {
        return path.endsWith("/api/auth/register") ||
                path.endsWith("/api/auth/login") ||
                path.endsWith("/api/auth/refresh")
    }
}