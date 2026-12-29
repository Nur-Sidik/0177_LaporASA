package com.example.laporasa.modeldata

import com.google.gson.annotations.JsonAdapter

object StatusAduan {
    const val SUBMITTED = "submitted"
    const val VERIFIED = "verified"
    const val IN_INVESTIGATION = "in_investigation"
    const val RESOLVED = "resolved"
    const val ESCALATED = "escalated"

    val SEMUA_STATUS = listOf(
        SUBMITTED,
        VERIFIED,
        IN_INVESTIGATION,
        RESOLVED,
        ESCALATED
    )

    fun opsiTransisiBerikutnya(statusSaatIni: String): List<String> = when (statusSaatIni) {
        VERIFIED -> listOf(IN_INVESTIGATION)
        IN_INVESTIGATION -> listOf(RESOLVED, ESCALATED)
        else -> emptyList()
    }

    fun labelTampilan(status: String): String = when (status) {
        SUBMITTED -> "Menunggu Verifikasi"
        VERIFIED -> "Terverifikasi"
        IN_INVESTIGATION -> "Dalam Investigasi"
        RESOLVED -> "Selesai"
        ESCALATED -> "Dieskalasi"
        else -> status
    }
}

data class DataAduan(
    val id: Int,
    val ticket_code: String,
    val reporter_id: Int,
    val handler_id: Int? = null,
    val judul: String,
    val kategori: String,
    val tanggal_kejadian: String,
    val lokasi_kejadian: String,
    val kronologi: String,
    @field:JsonAdapter(BooleanIntTypeAdapter::class)
    val is_anonymous: Boolean = true,
    val status: String = StatusAduan.SUBMITTED,
    val created_at: String? = null,
    val updated_at: String? = null,
    val reporter: DataPenggunaRingkas? = null,
    val handler: DataPenggunaRingkas? = null,
    val evidences: List<DataBukti>? = null
) {
    /**
     * Aturan F4: di sisi SATGAS_BEM, identitas pelapor ditampilkan
     * sebagai inisial / kode tiket meskipun backend mengirim nama asli.
     */
    fun identitasPelaporUntukSatgas(): String {
        val inisial = reporter?.inisial?.takeIf { it.isNotBlank() }
        return if (inisial != null) "Pelapor $inisial" else "Tiket $ticket_code"
    }
}

data class AduanRequest(
    val judul: String,
    val kategori: String,
    val tanggal_kejadian: String,
    val lokasi_kejadian: String,
    val kronologi: String,
    val is_anonymous: Boolean = true
)

data class UbahStatusRequest(
    val status: String,
    val notes: String
)

object KategoriAduan {
    val DAFTAR = listOf(
        "Pelecehan Verbal",
        "Pelecehan Fisik",
        "Pelecehan Siber",
        "Kekerasan Seksual",
        "Lainnya"
    )
}