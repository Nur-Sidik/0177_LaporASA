package com.example.laporasa.repositori

import com.example.laporasa.apiservice.AuthApiService
import com.example.laporasa.modeldata.LoginData
import com.example.laporasa.modeldata.LoginRequest
import com.example.laporasa.modeldata.LogoutRequest
import com.example.laporasa.modeldata.RegisterData
import com.example.laporasa.modeldata.RegisterRequest
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.PemetaanError
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

class RepositoriAuth(
    private val authApiService: AuthApiService,
    private val tokenManager: TokenManager
) {
    val sesiFlow: StateFlow<SesiPengguna> = tokenManager.sesiFlow

    suspend fun muatSesiAwal(): SesiPengguna = tokenManager.muatSesiAwal()

    fun ambilSesiSaatIni(): SesiPengguna = tokenManager.sesiFlow.value

    suspend fun register(
        nim: String,
        namaLengkap: String,
        email: String,
        password: String
    ): HasilApi<RegisterData> = withContext(Dispatchers.IO) {
        PemetaanError.eksekusiApi(
            pesan409Kustom = "Email atau NIM sudah terdaftar"
        ) {
            authApiService.register(
                RegisterRequest(
                    nim = nim.trim(),
                    nama_lengkap = namaLengkap.trim(),
                    email = Validator.normalisasiEmail(email),
                    password = password.trim()
                )
            )
        }
    }

    suspend fun login(
        email: String,
        password: String
    ): HasilApi<LoginData> = withContext(Dispatchers.IO) {
        val hasil = PemetaanError.eksekusiApi(
            pesan401Kustom = "Email atau password salah"
        ) {
            authApiService.login(
                LoginRequest(
                    email = Validator.normalisasiEmail(email),
                    password = password.trim()
                )
            )
        }

        if (hasil is HasilApi.Sukses) {
            val data = hasil.data
            tokenManager.simpanSesi(
                accessToken = data.access_token,
                refreshToken = data.refresh_token,
                role = data.user.role,
                userId = data.user.id,
                inisial = data.user.inisial
            )
        }
        hasil
    }

    suspend fun logout(): HasilApi<Unit> = withContext(Dispatchers.IO) {
        val refreshToken = tokenManager.ambilRefreshToken()
        try {
            PemetaanError.eksekusiApiTanpaData {
                authApiService.logout(LogoutRequest(refresh_token = refreshToken))
            }
        } finally {
            // Sesi lokal wajib dibersihkan meski server sedang tidak terjangkau
            tokenManager.hapusSesi()
        }
    }
}