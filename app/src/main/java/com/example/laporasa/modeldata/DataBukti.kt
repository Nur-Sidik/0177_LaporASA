package com.example.laporasa.modeldata

data class DataBukti(
    val id: Int,
    val report_id: Int,
    val file_name: String,
    val file_path: String,
    val file_type: String,
    val deskripsi: String? = null,
    val uploaded_at: String? = null
)

data class UpdateBuktiRequest(
    val deskripsi: String
)

/**
 * Representasi file lokal (salinan bukti / tanda terima tiket)
 * untuk ditampilkan pada Halaman Berkas Lokal tanpa Room.
 */
data class DataBerkasLokal(
    val namaFile: String,
    val pathAbsolut: String,
    val ukuranByte: Long,
    val terakhirDiubahMillis: Long,
    val mimeType: String,
    val kategori: String
)