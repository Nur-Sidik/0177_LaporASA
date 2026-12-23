package com.example.laporasa.modeldata

object KategoriDirektori {
    val HOTLINE = listOf("Keamanan", "Medis", "Advokasi", "Konseling")
    val ARTIKEL = listOf("Regulasi", "Hak Korban", "Alur Pelaporan")
}

data class DataHotline(
    val id: Int,
    val unit_name: String,
    val kategori: String,
    val phone_number: String,
    val operational_hours: String,
    val updated_by: Int,
    val updated_at: String? = null
)

data class HotlineRequest(
    val unit_name: String,
    val kategori: String,
    val phone_number: String,
    val operational_hours: String
)