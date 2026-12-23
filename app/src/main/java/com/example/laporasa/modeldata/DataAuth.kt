package com.example.laporasa.modeldata

object PeranPengguna {
    const val MAHASISWA = "mahasiswa"
    const val SATGAS_BEM = "satgas_bem"
}

data class DataUser(
    val id: Int,
    val nim: String,
    val nama_lengkap: String,
    val inisial: String,
    val email: String,
    val role: String
)

/**
 * Dipakai untuk relasi include di Report (reporter, handler),
 * ConsultationMessage (sender), dan AdvocacyLog (handler).
 */
data class DataPenggunaRingkas(
    val id: Int,
    val inisial: String = "",
    val nama_lengkap: String? = null,
    val role: String? = null
)

data class RegisterRequest(
    val nim: String,
    val nama_lengkap: String,
    val email: String,
    val password: String
)

data class RegisterData(
    val user: DataUser
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginData(
    val access_token: String,
    val refresh_token: String,
    val token_type: String = "Bearer",
    val expires_in: Int = 900,
    val user: DataUser
)

data class RefreshTokenRequest(
    val refresh_token: String
)

data class RefreshTokenData(
    val access_token: String,
    val token_type: String = "Bearer",
    val expires_in: Int = 900
)

data class LogoutRequest(
    val refresh_token: String? = null
)