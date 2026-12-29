package com.example.laporasa.viewmodel

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.FileStorageHelper
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriBukti
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuktiUiState(
    val reportId: Int = 0,
    val aduan: DataAduan? = null,
    val role: String = "",
    val userId: Int = 0,
    val daftarBukti: List<DataBukti> = emptyList(),
    val query: String = "",
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val uriTerpilih: Uri? = null,
    val namaFileTerpilih: String? = null,
    val ukuranFileTerpilih: Long? = null,
    val deskripsiUpload: String = "",
    val simpanSalinanLokal: Boolean = true,
    val errorUpload: Map<String, String> = emptyMap(),
    val buktiSedangDiedit: DataBukti? = null,
    val deskripsiEdit: String = "",
    val errorEdit: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val adalahPemilik: Boolean
        get() = aduan != null &&
                role == PeranPengguna.MAHASISWA &&
                aduan.reporter_id == userId

    val bolehUpload: Boolean
        get() = adalahPemilik

    val bolehEditDeskripsi: Boolean
        get() = adalahPemilik &&
                (aduan?.status == StatusAduan.SUBMITTED || aduan?.status == StatusAduan.VERIFIED)

    val bolehHapus: Boolean
        get() = adalahPemilik && aduan?.status == StatusAduan.SUBMITTED
}

class BuktiViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriBukti: RepositoriBukti,
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0

    private val _uiState = MutableStateFlow(
        BuktiUiState(
            reportId = reportId,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty(),
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0
        )
    )
    val uiState: StateFlow<BuktiUiState> = _uiState.asStateFlow()

    private var jobCari: Job? = null

    init {
        muatSemua()
    }

    fun muatSemua() {
        if (reportId <= 0) {
            _uiState.update { it.copy(pesanError = "ID aduan tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            val hasilAduan = repositoriAduan.ambilDetailAduan(reportId)
            if (hasilAduan is HasilApi.Sukses) {
                _uiState.update { it.copy(aduan = hasilAduan.data) }
            }
            when (val hasilBukti = repositoriBukti.ambilDaftarBukti(reportId, _uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, daftarBukti = hasilBukti.data)
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, pesanError = hasilBukti.pesan)
                    }
                }
            }
        }
    }

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        jobCari = viewModelScope.launch {
            delay(350)
            muatDaftarBukti()
        }
    }

    fun muatDaftarBukti() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriBukti.ambilDaftarBukti(reportId, _uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, daftarBukti = hasil.data)
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun pilihBerkas(uri: Uri) {
        viewModelScope.launch {
            when (val cek = fileStorageHelper.siapkanBerkasUntukUpload(uri)) {
                is HasilApi.Sukses -> {
                    val info = cek.data
                    // Hapus file cache pravalidasi agar tidak menumpuk bila pengguna batal mengunggah
                    info.fileTemp.delete()
                    _uiState.update { state ->
                        state.copy(
                            uriTerpilih = uri,
                            namaFileTerpilih = info.namaAsli,
                            ukuranFileTerpilih = info.ukuranByte,
                            errorUpload = state.errorUpload - "file",
                            pesanError = null
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update { state ->
                        state.copy(
                            uriTerpilih = null,
                            namaFileTerpilih = null,
                            ukuranFileTerpilih = null,
                            errorUpload = state.errorUpload + ("file" to cek.pesan)
                        )
                    }
                }
            }
        }
    }

    fun ubahDeskripsiUpload(nilai: String) {
        _uiState.update {
            it.copy(
                deskripsiUpload = nilai,
                errorUpload = it.errorUpload - "deskripsi",
                pesanError = null
            )
        }
    }

    fun ubahSimpanSalinanLokal(aktif: Boolean) {
        _uiState.update { it.copy(simpanSalinanLokal = aktif) }
    }

    fun unggahBukti() {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehUpload) return

        val errorMap = mutableMapOf<String, String>()
        if (state.uriTerpilih == null) {
            errorMap["file"] = "Berkas bukti wajib dipilih."
        }
        Validator.validasiDeskripsiBukti(state.deskripsiUpload)?.let {
            errorMap["deskripsi"] = it
        }
        if (errorMap.isNotEmpty()) {
            _uiState.update { it.copy(errorUpload = errorMap) }
            return
        }

        val uri = state.uriTerpilih ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorUpload = emptyMap(), pesanError = null)
            }
            when (val hasil = repositoriBukti.unggahBukti(reportId, uri, state.deskripsiUpload)) {
                is HasilApi.Sukses -> {
                    var infoTambahan = "Bukti digital berhasil diunggah."
                    if (state.simpanSalinanLokal) {
                        val simpan = repositoriBukti.simpanSalinanDariUri(
                            uri = uri,
                            namaTujuan = hasil.data.file_name
                        )
                        if (simpan is HasilApi.Sukses) {
                            infoTambahan = "Bukti diunggah & salinan disimpan ke Berkas Lokal."
                        }
                    }
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            uriTerpilih = null,
                            namaFileTerpilih = null,
                            ukuranFileTerpilih = null,
                            deskripsiUpload = "",
                            pesanInfo = infoTambahan
                        )
                    }
                    muatDaftarBukti()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            errorUpload = hasil.errorField,
                            pesanError = if (hasil.errorField.isEmpty()) hasil.pesan else null
                        )
                    }
                }
            }
        }
    }

    fun mulaiEditDeskripsi(bukti: DataBukti) {
        if (!_uiState.value.bolehEditDeskripsi) return
        _uiState.update {
            it.copy(
                buktiSedangDiedit = bukti,
                deskripsiEdit = bukti.deskripsi.orEmpty(),
                errorEdit = emptyMap()
            )
        }
    }

    fun ubahDeskripsiEdit(nilai: String) {
        _uiState.update {
            it.copy(deskripsiEdit = nilai, errorEdit = it.errorEdit - "deskripsi")
        }
    }

    fun batalEditDeskripsi() {
        _uiState.update {
            it.copy(buktiSedangDiedit = null, deskripsiEdit = "", errorEdit = emptyMap())
        }
    }

    fun simpanEditDeskripsi() {
        val state = _uiState.value
        val target = state.buktiSedangDiedit ?: return
        if (state.sedangMengirim || !state.bolehEditDeskripsi) return

        val errorValidasi = Validator.validasiFormEditBukti(state.deskripsiEdit)
        if (errorValidasi.isNotEmpty()) {
            _uiState.update { it.copy(errorEdit = errorValidasi) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorEdit = emptyMap(), pesanError = null)
            }
            when (val hasil = repositoriBukti.perbaruiDeskripsiBukti(target.id, state.deskripsiEdit)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            buktiSedangDiedit = null,
                            deskripsiEdit = "",
                            pesanInfo = "Deskripsi bukti berhasil diperbarui."
                        )
                    }
                    muatDaftarBukti()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            errorEdit = hasil.errorField,
                            pesanError = if (hasil.errorField.isEmpty()) hasil.pesan else null
                        )
                    }
                }
            }
        }
    }

    fun hapusBukti(evidenceId: Int) {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehHapus) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, pesanError = null) }
            when (val hasil = repositoriBukti.hapusBukti(evidenceId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanInfo = "Bukti digital berhasil dihapus.")
                    }
                    muatDaftarBukti()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun simpanSalinanKeLokal(bukti: DataBukti) {
        if (_uiState.value.sedangMengirim) return
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, pesanError = null) }
            when (val hasil = repositoriBukti.simpanSalinanDariServer(bukti)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            pesanInfo = "Tersimpan di Berkas Lokal: ${hasil.data.namaFile}"
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }
}