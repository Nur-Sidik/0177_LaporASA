package com.example.laporasa.apiservice

import com.example.laporasa.modeldata.RefreshTokenRequest
import com.example.laporasa.repositori.TokenManager
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * authApiService WAJIB dibuat memakai OkHttpClient terpisah TANPA AuthInterceptor
 * maupun TokenAuthenticator agar tidak terjadi rekursi saat refresh token.
 */
class TokenAuthenticator(
    private val tokenManager: TokenManager,
    private val authApiService: AuthApiService
) : Authenticator {

    private val refreshLock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        // Jangan memicu refresh pada login, register, maupun endpoint refresh itu sendiri
        if (isNoRefreshEndpoint(path)) return null

        // Abaikan jika request awal tidak mengirim header Bearer
        val authHeader = request.header("Authorization") ?: return null
        if (!authHeader.startsWith("Bearer ")) return null

        // Batasi maksimal 1 kali retry setelah 401
        if (hitungJumlahPercobaan(response) >= 2) return null

        val failedToken = authHeader.removePrefix("Bearer ").trim()
    }
}