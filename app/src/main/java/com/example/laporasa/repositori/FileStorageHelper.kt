package com.example.laporasa.repositori

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataBerkasLokal
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class BerkasSiapUpload(
    val fileTemp: File,
    val namaAsli: String,
    val mimeType: String,
    val ukuranByte: Long
)

class FileStorageHelper(context: Context) {

    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, FOLDER_ROOT).apply { mkdirs() }
    private val dirBukti = File(rootDir, FOLDER_BUKTI).apply { mkdirs() }
    private val dirTandaTerima = File(rootDir, FOLDER_TANDA_TERIMA).apply { mkdirs() }
    private val dirTemp = File(appContext.cacheDir, FOLDER_TEMP).apply { mkdirs() }

    /**
     * Membaca nama asli, MIME type, isi magic bytes, dan menyalin URI ke cache sementara
     * dengan batas baca MAX + 1 byte agar file raksasa tidak memenuhi memori/disk.
     */
    suspend fun siapkanBerkasUntukUpload(uri: Uri): HasilApi<BerkasSiapUpload> =
        withContext(Dispatchers.IO) {
            val namaAsli = bacaNamaFile(uri)?.trim().orEmpty()
            val mimeType = appContext.contentResolver.getType(uri)
                ?.trim()
                ?.lowercase(Locale.ROOT)
                ?.substringBefore(';')
                .orEmpty()
            val ukuranTerbaca = bacaUkuranFile(uri)

            // Cek awal cepat sebelum menyalin isi stream
            val errorAwal = Validator.validasiBerkasBukti(
                namaFile = namaAsli,
                mimeType = mimeType,
                ukuranByte = ukuranTerbaca ?: 1L
            )
            if (errorAwal != null) {
                return@withContext HasilApi.Gagal(
                    kodeHttp = 400,
                    pesan = errorAwal,
                    errorField = mapOf("file" to errorAwal)
                )
            }

            val ekstensi = namaAsli.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val fileTemp = File(dirTemp, "upload_${System.currentTimeMillis()}.$ekstensi")

            try {
                val inputStream = appContext.contentResolver.openInputStream(uri)
                    ?: return@withContext HasilApi.Gagal(
                        kodeHttp = 400,
                        pesan = "Berkas tidak dapat dibuka. Pilih berkas lain.",
                        errorField = mapOf("file" to "Berkas tidak dapat dibuka.")
                    )

                var totalByte = 0L
                val batasBaca = Validator.MAKS_UKURAN_BUKTI_BYTE + 1L
                val header = ByteArray(8)
                var headerTerbaca = 0

                inputStream.use { input ->
                    FileOutputStream(fileTemp).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val dibaca = input.read(buffer)
                            if (dibaca <= 0) break

                            if (headerTerbaca < header.size) {
                                val ambil = minOf(dibaca, header.size - headerTerbaca)
                                System.arraycopy(buffer, 0, header, headerTerbaca, ambil)
                                headerTerbaca += ambil
                            }

                            totalByte += dibaca
                            if (totalByte > batasBaca) {
                                break
                            }
                            output.write(buffer, 0, dibaca)
                        }
                    }
                }

                val errorFinal = Validator.validasiBerkasBukti(
                    namaFile = namaAsli,
                    mimeType = mimeType,
                    ukuranByte = totalByte
                )
                if (errorFinal != null) {
                    fileTemp.delete()
                    return@withContext HasilApi.Gagal(
                        kodeHttp = 400,
                        pesan = errorFinal,
                        errorField = mapOf("file" to errorFinal)
                    )
                }

                if (!cekMagicBytesSesuai(ekstensi, header, headerTerbaca)) {
                    fileTemp.delete()
                    val pesan = "Isi berkas tidak sesuai dengan format JPG, PNG, atau PDF."
                    return@withContext HasilApi.Gagal(
                        kodeHttp = 400,
                        pesan = pesan,
                        errorField = mapOf("file" to pesan)
                    )
                }

                HasilApi.Sukses(
                    BerkasSiapUpload(
                        fileTemp = fileTemp,
                        namaAsli = sanitasiNamaFile(namaAsli),
                        mimeType = mimeType,
                        ukuranByte = totalByte
                    )
                )
            } catch (_: Exception) {
                fileTemp.delete()
                HasilApi.Gagal(
                    kodeHttp = 400,
                    pesan = "Gagal membaca berkas yang dipilih. Silakan coba lagi.",
                    errorField = mapOf("file" to "Gagal membaca berkas.")
                )
            }
        }

    suspend fun simpanSalinanDariUri(
        uri: Uri,
        namaTujuan: String? = null
    ): HasilApi<DataBerkasLokal> = withContext(Dispatchers.IO) {
        val disiapkan = siapkanBerkasUntukUpload(uri)
        if (disiapkan is HasilApi.Gagal) return@withContext disiapkan

        val info = (disiapkan as HasilApi.Sukses).data
        try {
            val namaFinal = buatNamaUnik(dirBukti, sanitasiNamaFile(namaTujuan ?: info.namaAsli))
            val target = File(dirBukti, namaFinal)
            info.fileTemp.copyTo(target, overwrite = true)
            HasilApi.Sukses(
                data = keDataBerkasLokal(target, KATEGORI_BUKTI),
                pesan = "Salinan bukti disimpan di perangkat."
            )
        } catch (_: Exception) {
            HasilApi.Gagal(pesan = "Gagal menyimpan salinan bukti ke penyimpanan lokal.")
        } finally {
            info.fileTemp.delete()
        }
    }

    suspend fun simpanSalinanDariServer(
        okHttpClient: OkHttpClient,
        baseUrl: String,
        bukti: DataBukti
    ): HasilApi<DataBerkasLokal> = withContext(Dispatchers.IO) {
        val baseBersih = baseUrl.trimEnd('/')
        val pathBersih = bukti.file_path.trimStart('/')
        val urlLengkap = "$baseBersih/$pathBersih"

        if (!urlLengkap.startsWith(baseBersih)) {
            return@withContext HasilApi.Gagal(pesan = "Alamat berkas tidak valid.")
        }

        val request = Request.Builder().url(urlLengkap).get().build()
        val namaAman = sanitasiNamaFile(bukti.file_name.ifBlank { "bukti_${bukti.id}" })
        val namaFinal = buatNamaUnik(dirBukti, namaAman)
        val target = File(dirBukti, namaFinal)

        return@withContext try {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext HasilApi.Gagal(
                        kodeHttp = response.code,
                        pesan = "Gagal mengunduh berkas bukti (kode ${response.code})."
                    )
                }
                val body = response.body
                    ?: return@withContext HasilApi.Gagal(pesan = "Isi berkas dari server kosong.")

                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        input.copyTo(output)
                    }
                }
                if (target.length() <= 0L) {
                    target.delete()
                    return@withContext HasilApi.Gagal(pesan = "Berkas yang diunduh kosong.")
                }
                HasilApi.Sukses(
                    data = keDataBerkasLokal(target, KATEGORI_BUKTI),
                    pesan = "Salinan bukti berhasil disimpan ke Berkas Lokal."
                )
            }
        } catch (_: Exception) {
            target.delete()
            HasilApi.Gagal(
                pesan = "Gagal mengunduh berkas bukti. Periksa koneksi Anda.",
                tanpaKoneksi = true
            )
        }
    }

    suspend fun simpanTandaTerimaTiket(aduan: DataAduan): HasilApi<DataBerkasLokal> =
        withContext(Dispatchers.IO) {
            val kodeAman = sanitasiNamaFile(aduan.ticket_code)
            val namaFinal = buatNamaUnik(dirTandaTerima, "TandaTerima_$kodeAman.txt")
            val target = File(dirTandaTerima, namaFinal)

            val isi = buildString {
                appendLine("========================================")
                appendLine("       TANDA TERIMA ADUAN LAPORASA      ")
                appendLine("========================================")
                appendLine("Kode Tiket       : ${aduan.ticket_code}")
                appendLine("Judul Aduan      : ${aduan.judul}")
                appendLine("Kategori         : ${aduan.kategori}")
                appendLine("Tanggal Kejadian : ${FormatTanggal.formatTanggalTampilan(aduan.tanggal_kejadian)}")
                appendLine("Lokasi Kejadian  : ${aduan.lokasi_kejadian}")
                appendLine("Mode Anonim      : ${if (aduan.is_anonymous) "Ya" else "Tidak"}")
                appendLine("Status Terkini   : ${StatusAduan.labelTampilan(aduan.status)}")
                appendLine("Waktu Pengiriman : ${FormatTanggal.formatWaktuTampilan(aduan.created_at)}")
                appendLine("----------------------------------------")
                appendLine("Simpan tanda terima ini secara pribadi.")
                appendLine("Anda dapat memantau perkembangan laporan")
                appendLine("dan berkonsultasi aman melalui LaporASA.")
            }

            return@withContext try {
                target.writeText(isi, Charsets.UTF_8)
                HasilApi.Sukses(
                    data = keDataBerkasLokal(target, KATEGORI_TANDA_TERIMA),
                    pesan = "Tanda terima tiket disimpan ke Berkas Lokal."
                )
            } catch (_: Exception) {
                target.delete()
                HasilApi.Gagal(pesan = "Gagal menyimpan tanda terima tiket.")
            }
        }

    fun ambilDaftarBerkasLokal(): List<DataBerkasLokal> {
        val buktiList = dirBukti.listFiles()
            ?.filter { it.isFile }
            ?.map { keDataBerkasLokal(it, KATEGORI_BUKTI) }
            .orEmpty()
        val tandaTerimaList = dirTandaTerima.listFiles()
            ?.filter { it.isFile }
            ?.map { keDataBerkasLokal(it, KATEGORI_TANDA_TERIMA) }
            .orEmpty()

        return (buktiList + tandaTerimaList).sortedByDescending { it.terakhirDiubahMillis }
    }

    fun hapusBerkasLokal(pathAbsolut: String): Boolean {
        val target = File(pathAbsolut)
        val rootCanonical = rootDir.canonicalPath
        val targetCanonical = try {
            target.canonicalPath
        } catch (_: Exception) {
            return false
        }
        if (!targetCanonical.startsWith("$rootCanonical${File.separator}")) return false
        return target.exists() && target.delete()
    }

    fun buatIntentBukaBerkas(berkas: DataBerkasLokal): Intent? {
        val file = File(berkas.pathAbsolut)
        val rootCanonical = rootDir.canonicalPath
        val targetCanonical = try {
            file.canonicalPath
        } catch (_: Exception) {
            return null
        }
        if (!targetCanonical.startsWith("$rootCanonical${File.separator}") || !file.exists()) {
            return null
        }

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, berkas.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun bacaNamaFile(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            } ?: uri.lastPathSegment
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun bacaUkuranFile(uri: Uri): Long? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun cekMagicBytesSesuai(ekstensi: String, header: ByteArray, terbaca: Int): Boolean {
        return when (ekstensi) {
            "jpg", "jpeg" -> terbaca >= 3 &&
                    header[0] == 0xFF.toByte() &&
                    header[1] == 0xD8.toByte() &&
                    header[2] == 0xFF.toByte()
            "png" -> terbaca >= 8 &&
                    header[0] == 0x89.toByte() &&
                    header[1] == 0x50.toByte() &&
                    header[2] == 0x4E.toByte() &&
                    header[3] == 0x47.toByte() &&
                    header[4] == 0x0D.toByte() &&
                    header[5] == 0x0A.toByte() &&
                    header[6] == 0x1A.toByte() &&
                    header[7] == 0x0A.toByte()
            "pdf" -> terbaca >= 5 &&
                    header[0] == 0x25.toByte() && // %
                    header[1] == 0x50.toByte() && // P
                    header[2] == 0x44.toByte() && // D
                    header[3] == 0x46.toByte() && // F
                    header[4] == 0x2D.toByte()    // -
            else -> false
        }
    }

    private fun keDataBerkasLokal(file: File, kategori: String): DataBerkasLokal {
        val ext = file.extension.lowercase(Locale.ROOT)
        val mime = when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
        return DataBerkasLokal(
            namaFile = file.name,
            pathAbsolut = file.absolutePath,
            ukuranByte = file.length(),
            terakhirDiubahMillis = file.lastModified(),
            mimeType = mime,
            kategori = kategori
        )
    }

    private fun sanitasiNamaFile(nama: String): String {
        val bersih = nama
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .replace(Regex("\\.{2,}"), "_")
            .trim('_', '.')
        return bersih.ifBlank { "berkas_laporasa" }.take(120)
    }

    private fun buatNamaUnik(folder: File, namaDasar: String): String {
        var kandidat = File(folder, namaDasar)
        if (!kandidat.exists()) return kandidat.name

        val titik = namaDasar.lastIndexOf('.')
        val stem = if (titik > 0) namaDasar.substring(0, titik) else namaDasar
        val ext = if (titik > 0) namaDasar.substring(titik) else ""
        var counter = 1
        while (kandidat.exists()) {
            kandidat = File(folder, "${stem}_$counter$ext")
            counter++
        }
        return kandidat.name
    }

    companion object {
        private const val FOLDER_ROOT = "laporasa_berkas"
        private const val FOLDER_BUKTI = "bukti"
        private const val FOLDER_TANDA_TERIMA = "tanda_terima"
        private const val FOLDER_TEMP = "upload_temp"
        const val KATEGORI_BUKTI = "Salinan Bukti"
        const val KATEGORI_TANDA_TERIMA = "Tanda Terima"
    }
}