package com.example.laporasa.util

import com.example.laporasa.modeldata.KategoriDirektori
import com.example.laporasa.modeldata.StatusAduan
import java.util.Locale

object Validator {

    const val PANJANG_NIM_UMY = 11
    const val MAKS_NAMA_LENGKAP = 100
    const val MAKS_EMAIL = 120
    const val MIN_PASSWORD = 8
    const val MAKS_PASSWORD = 72

    const val MAKS_JUDUL_ADUAN = 150
    const val MAKS_KATEGORI_ADUAN = 60
    const val MAKS_LOKASI_ADUAN = 200
    const val MAKS_KRONOLOGI_BYTE = 60_000

    const val MAKS_UKURAN_BUKTI_BYTE = 5L * 1024L * 1024L
    const val MAKS_DESKRIPSI_BUKTI = 255

    const val MAKS_RINGKASAN_LOG = 150

    const val MAKS_NAMA_UNIT_HOTLINE = 100
    const val MAKS_KATEGORI_HOTLINE = 50
    const val MAKS_NOMOR_HOTLINE = 25
    const val MAKS_JAM_HOTLINE = 50

    const val MAKS_JUDUL_ARTIKEL = 150
    const val MAKS_KATEGORI_ARTIKEL = 60

    private val REGEX_ANGKA_11 = Regex("^\\d{11}$")
    private val REGEX_EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$")
    private val REGEX_NOMOR_TELEPON = Regex("^\\+?\\d+$")

    private val EKSTENSI_TO_MIME = mapOf(
        ".jpg" to "image/jpeg",
        ".jpeg" to "image/jpeg",
        ".png" to "image/png",
        ".pdf" to "application/pdf"
    )

    fun normalisasiEmail(email: String): String = email.trim().lowercase(Locale.ROOT)

    // --- F1: REGISTER ---
    fun validasiNim(nim: String): String? {
        val bersih = nim.trim()
        if (bersih.isEmpty()) return "NIM wajib diisi."
        if (!bersih.all { it.isDigit() }) return "NIM hanya boleh berisi angka."
        if (!REGEX_ANGKA_11.matches(bersih)) return "NIM harus terdiri dari $PANJANG_NIM_UMY digit angka."
        return null
    }

    fun validasiNamaLengkap(nama: String): String? {
        val bersih = nama.trim()
        if (bersih.isEmpty()) return "Nama lengkap wajib diisi."
        if (bersih.length > MAKS_NAMA_LENGKAP) return "Nama lengkap maksimal $MAKS_NAMA_LENGKAP karakter."
        return null
    }

    fun validasiEmail(email: String): String? {
        val bersih = normalisasiEmail(email)
        if (bersih.isEmpty()) return "Email wajib diisi."
        if (bersih.length > MAKS_EMAIL) return "Email maksimal $MAKS_EMAIL karakter."
        if (!REGEX_EMAIL.matches(bersih)) return "Format email tidak valid."
        return null
    }

    fun validasiPasswordRegister(password: String): String? {
        val bersih = password.trim()
        if (bersih.isEmpty()) return "Password wajib diisi."
        if (bersih.length < MIN_PASSWORD) return "Password minimal $MIN_PASSWORD karakter."
        if (bersih.length > MAKS_PASSWORD) return "Password maksimal $MAKS_PASSWORD karakter."
        return null
    }

    fun validasiFormRegister(
        nim: String,
        namaLengkap: String,
        email: String,
        password: String
    ): Map<String, String> = buildMap {
        validasiNim(nim)?.let { put("nim", it) }
        validasiNamaLengkap(namaLengkap)?.let { put("nama_lengkap", it) }
        validasiEmail(email)?.let { put("email", it) }
        validasiPasswordRegister(password)?.let { put("password", it) }
    }

    // --- F2: LOGIN ---
    fun validasiPasswordLogin(password: String): String? {
        if (password.trim().isEmpty()) return "Password wajib diisi."
        return null
    }

    fun validasiFormLogin(email: String, password: String): Map<String, String> = buildMap {
        validasiEmail(email)?.let { put("email", it) }
        validasiPasswordLogin(password)?.let { put("password", it) }
    }

    // --- F3: ADUAN (dipakai sama untuk tambah dan edit) ---
    fun validasiJudulAduan(judul: String): String? {
        val bersih = judul.trim()
        if (bersih.isEmpty()) return "Judul aduan wajib diisi."
        if (bersih.length > MAKS_JUDUL_ADUAN) return "Judul aduan maksimal $MAKS_JUDUL_ADUAN karakter."
        return null
    }

    fun validasiKategoriAduan(kategori: String): String? {
        val bersih = kategori.trim()
        if (bersih.isEmpty()) return "Kategori wajib diisi."
        if (bersih.length > MAKS_KATEGORI_ADUAN) return "Kategori maksimal $MAKS_KATEGORI_ADUAN karakter."
        return null
    }

    fun validasiLokasiAduan(lokasi: String): String? {
        val bersih = lokasi.trim()
        if (bersih.isEmpty()) return "Lokasi kejadian wajib diisi."
        if (bersih.length > MAKS_LOKASI_ADUAN) return "Lokasi kejadian maksimal $MAKS_LOKASI_ADUAN karakter."
        return null
    }

    fun validasiKronologiAduan(kronologi: String): String? {
        val bersih = kronologi.trim()
        if (bersih.isEmpty()) return "Kronologi kejadian wajib diisi."
        val jumlahByte = bersih.toByteArray(Charsets.UTF_8).size
        if (jumlahByte > MAKS_KRONOLOGI_BYTE) {
            return "Kronologi melebihi batas $MAKS_KRONOLOGI_BYTE byte (saat ini $jumlahByte byte)."
        }
        return null
    }

    fun validasiTanggalKejadian(tanggalApi: String): String? {
        val bersih = tanggalApi.trim()
        if (bersih.isEmpty()) return "Tanggal kejadian wajib dipilih."
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(bersih)) {
            return "Format tanggal harus YYYY-MM-DD."
        }
        val tanggal = FormatTanggal.parseTanggalApi(bersih)
            ?: return "Tanggal kejadian tidak valid."
        if (tanggal.isAfter(FormatTanggal.tanggalHariIniWib())) {
            return "Tanggal kejadian tidak boleh di masa depan."
        }
        return null
    }

    fun validasiFormAduan(
        judul: String,
        kategori: String,
        tanggalKejadian: String,
        lokasiKejadian: String,
        kronologi: String
    ): Map<String, String> = buildMap {
        validasiJudulAduan(judul)?.let { put("judul", it) }
        validasiKategoriAduan(kategori)?.let { put("kategori", it) }
        validasiTanggalKejadian(tanggalKejadian)?.let { put("tanggal_kejadian", it) }
        validasiLokasiAduan(lokasiKejadian)?.let { put("lokasi_kejadian", it) }
        validasiKronologiAduan(kronologi)?.let { put("kronologi", it) }
    }

    // --- F4: UBAH STATUS (SATGAS_BEM) ---
    fun validasiUbahStatus(statusSaatIni: String, statusTarget: String): String? {
        val bersih = statusTarget.trim().lowercase(Locale.ROOT)
        if (bersih.isEmpty()) return "Pilih status tujuan terlebih dahulu."
        val opsiValid = StatusAduan.opsiTransisiBerikutnya(statusSaatIni)
        if (bersih !in opsiValid) return "Perubahan status tidak diizinkan dari kondisi saat ini."
        return null
    }

    fun validasiCatatanStatus(notes: String): String? {
        if (notes.trim().isEmpty()) return "Catatan alasan perubahan status wajib diisi."
        return null
    }

    fun validasiFormUbahStatus(
        statusSaatIni: String,
        statusTarget: String,
        notes: String
    ): Map<String, String> = buildMap {
        validasiUbahStatus(statusSaatIni, statusTarget)?.let { put("status", it) }
        validasiCatatanStatus(notes)?.let { put("notes", it) }
    }

    // --- F5: BUKTI DIGITAL ---
    fun validasiBerkasBukti(
        namaFile: String?,
        mimeType: String?,
        ukuranByte: Long?
    ): String? {
        val namaBersih = namaFile?.trim().orEmpty()
        if (namaBersih.isEmpty()) return "Berkas bukti wajib dipilih."

        if (ukuranByte == null) return "Ukuran berkas tidak dapat dibaca. Pilih berkas lain."
        if (ukuranByte <= 0L) return "Berkas kosong (0 byte) tidak dapat diunggah."
        if (ukuranByte > MAKS_UKURAN_BUKTI_BYTE) {
            return "Ukuran berkas maksimal 5 MB."
        }

        val ekstensi = if (namaBersih.contains('.')) {
            ".${namaBersih.substringAfterLast('.').lowercase(Locale.ROOT)}"
        } else {
            ""
        }
        val mimeBersih = mimeType?.trim()?.lowercase(Locale.ROOT)?.substringBefore(';').orEmpty()

        val mimeDiharapkan = EKSTENSI_TO_MIME[ekstensi]
            ?: return "Ekstensi berkas harus .jpg, .jpeg, .png, atau .pdf."

        if (mimeBersih.isEmpty()) return "Tipe MIME berkas tidak dapat dikenali."
        if (mimeBersih != mimeDiharapkan) {
            return "Isi berkas ($mimeBersih) tidak sesuai dengan ekstensinya ($ekstensi)."
        }
        return null
    }

    fun validasiDeskripsiBukti(deskripsi: String): String? {
        val bersih = deskripsi.trim()
        if (bersih.isEmpty()) return "Deskripsi bukti wajib diisi."
        if (bersih.length > MAKS_DESKRIPSI_BUKTI) {
            return "Deskripsi bukti maksimal $MAKS_DESKRIPSI_BUKTI karakter."
        }
        return null
    }

    fun validasiFormUploadBukti(
        namaFile: String?,
        mimeType: String?,
        ukuranByte: Long?,
        deskripsi: String
    ): Map<String, String> = buildMap {
        validasiBerkasBukti(namaFile, mimeType, ukuranByte)?.let { put("file", it) }
        validasiDeskripsiBukti(deskripsi)?.let { put("deskripsi", it) }
    }

    fun validasiFormEditBukti(deskripsi: String): Map<String, String> = buildMap {
        validasiDeskripsiBukti(deskripsi)?.let { put("deskripsi", it) }
    }

    // --- F6: KONSULTASI ---
    fun validasiPesanKonsultasi(pesan: String): String? {
        if (pesan.trim().isEmpty()) return "Pesan tidak boleh kosong."
        return null
    }

    // --- F7: LINIMASA / LOG ADVOKASI ---
    fun validasiRingkasanTindakan(actionTaken: String): String? {
        val bersih = actionTaken.trim()
        if (bersih.isEmpty()) return "Ringkasan tindakan wajib diisi."
        if (bersih.length > MAKS_RINGKASAN_LOG) {
            return "Ringkasan tindakan maksimal $MAKS_RINGKASAN_LOG karakter."
        }
        return null
    }

    fun validasiCatatanLog(notes: String): String? {
        if (notes.trim().isEmpty()) return "Catatan penanganan wajib diisi."
        return null
    }

    fun validasiJadwalPendampingan(jadwalRaw: String?): String? {
        val bersih = jadwalRaw?.trim().orEmpty()
        if (bersih.isEmpty()) return null
        val jadwal = FormatTanggal.parseWaktuApi(bersih)
            ?: return "Format jadwal pendampingan tidak valid."
        if (jadwal.isBefore(FormatTanggal.waktuSekarangWib())) {
            return "Jadwal pendampingan tidak boleh pada waktu yang sudah lewat."
        }
        return null
    }

    fun validasiFormLog(
        actionTaken: String,
        notes: String,
        nextSchedule: String?
    ): Map<String, String> = buildMap {
        validasiRingkasanTindakan(actionTaken)?.let { put("action_taken", it) }
        validasiCatatanLog(notes)?.let { put("notes", it) }
        validasiJadwalPendampingan(nextSchedule)?.let { put("next_schedule", it) }
    }

    // --- F8: HOTLINE & ARTIKEL ---
    fun validasiNamaUnitHotline(unitName: String): String? {
        val bersih = unitName.trim()
        if (bersih.isEmpty()) return "Nama unit wajib diisi."
        if (bersih.length > MAKS_NAMA_UNIT_HOTLINE) {
            return "Nama unit maksimal $MAKS_NAMA_UNIT_HOTLINE karakter."
        }
        return null
    }

    fun validasiKategoriHotline(kategori: String): String? {
        val bersih = kategori.trim()
        if (bersih.isEmpty()) return "Kategori kontak darurat wajib dipilih."
        if (bersih.length > MAKS_KATEGORI_HOTLINE) {
            return "Kategori maksimal $MAKS_KATEGORI_HOTLINE karakter."
        }
        if (bersih !in KategoriDirektori.HOTLINE) {
            return "Pilih kategori: ${KategoriDirektori.HOTLINE.joinToString(", ")}."
        }
        return null
    }

    fun validasiNomorHotline(phoneNumber: String): String? {
        val bersih = phoneNumber.trim()
        if (bersih.isEmpty()) return "Nomor telepon wajib diisi."
        if (bersih.length > MAKS_NOMOR_HOTLINE) {
            return "Nomor telepon maksimal $MAKS_NOMOR_HOTLINE karakter."
        }
        if (!REGEX_NOMOR_TELEPON.matches(bersih)) {
            return "Nomor hanya boleh berisi angka dan boleh diawali tanda +."
        }
        return null
    }

    fun validasiJamOperasionalHotline(jam: String): String? {
        val bersih = jam.trim()
        if (bersih.isEmpty()) return "Jam operasional wajib diisi."
        if (bersih.length > MAKS_JAM_HOTLINE) {
            return "Jam operasional maksimal $MAKS_JAM_HOTLINE karakter."
        }
        return null
    }

    fun validasiFormHotline(
        unitName: String,
        kategori: String,
        phoneNumber: String,
        operationalHours: String
    ): Map<String, String> = buildMap {
        validasiNamaUnitHotline(unitName)?.let { put("unit_name", it) }
        validasiKategoriHotline(kategori)?.let { put("kategori", it) }
        validasiNomorHotline(phoneNumber)?.let { put("phone_number", it) }
        validasiJamOperasionalHotline(operationalHours)?.let { put("operational_hours", it) }
    }

    fun validasiJudulArtikel(judul: String): String? {
        val bersih = judul.trim()
        if (bersih.isEmpty()) return "Judul artikel wajib diisi."
        if (bersih.length > MAKS_JUDUL_ARTIKEL) {
            return "Judul artikel maksimal $MAKS_JUDUL_ARTIKEL karakter."
        }
        return null
    }

    fun validasiKategoriArtikel(kategori: String): String? {
        val bersih = kategori.trim()
        if (bersih.isEmpty()) return "Kategori artikel wajib dipilih."
        if (bersih.length > MAKS_KATEGORI_ARTIKEL) {
            return "Kategori maksimal $MAKS_KATEGORI_ARTIKEL karakter."
        }
        if (bersih !in KategoriDirektori.ARTIKEL) {
            return "Pilih kategori: ${KategoriDirektori.ARTIKEL.joinToString(", ")}."
        }
        return null
    }

    fun validasiKontenArtikel(konten: String): String? {
        if (konten.trim().isEmpty()) return "Isi artikel wajib diisi."
        return null
    }

    fun validasiFormArtikel(
        judul: String,
        kategori: String,
        konten: String
    ): Map<String, String> = buildMap {
        validasiJudulArtikel(judul)?.let { put("judul", it) }
        validasiKategoriArtikel(kategori)?.let { put("kategori", it) }
        validasiKontenArtikel(konten)?.let { put("konten", it) }
    }
}