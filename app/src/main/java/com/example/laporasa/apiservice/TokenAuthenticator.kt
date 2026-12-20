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

        synchronized(refreshLock) {
            val currentAccessToken = tokenManager.ambilAccessToken()
            val currentRefreshToken = tokenManager.ambilRefreshToken()

            if (currentRefreshToken.isNullOrBlank()) {
                if (!currentAccessToken.isNullOrBlank()) {
                    tokenManager.hapusSesi()
                }
                return null
            }

            // Jika request paralel lain sudah berhasil refresh saat kita antre di lock,
            // langsung ulangi request dengan token terbaru tanpa memanggil /refresh lagi.
            if (!currentAccessToken.isNullOrBlank() && currentAccessToken != failedToken) {
                return request.newBuilder()
                    .header("Authorization", "Bearer $currentAccessToken")
                    .build()
            }

            val refreshResponse = try {
                authApiService
                    .refreshTokenCall(RefreshTokenRequest(currentRefreshToken))
                    .execute()
            } catch (e: IOException) {
                // Gangguan jaringan sementara tidak boleh menghapus sesi lokal pengguna
                return null
            }

            val body = refreshResponse.body()
            val newAccessToken = body?.data?.access_token

            if (refreshResponse.isSuccessful && body?.success == true && !newAccessToken.isNullOrBlank()) {
                tokenManager.perbaruiAccessToken(newAccessToken)
                return request.newBuilder()
                    .header("Authorization", "Bearer $newAccessToken")
                    .build()
            }

            // Token refresh ditolak server (400/401/403/404) atau payload tidak valid -> hapus sesi
            val httpCode = refreshResponse.code()
            if (httpCode in setOf(400, 401, 403, 404) || (refreshResponse.isSuccessful && body?.success != true)) {
                tokenManager.hapusSesi()
            }

            return null
        }
    }

    private fun isNoRefreshEndpoint(path: String): Boolean {
        return path.endsWith("/api/auth/login") ||
                path.endsWith("/api/auth/register") ||
                path.endsWith("/api/auth/refresh")
    }

    private fun hitungJumlahPercobaan(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}