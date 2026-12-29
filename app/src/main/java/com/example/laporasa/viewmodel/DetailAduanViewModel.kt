package com.example.laporasa.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriBukti
import com.example.laporasa.repositori.RepositoriPesan
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailAduanUiState(
    val reportId: Int = 0,
    val role: String = "",
    val userId: Int = 0,
    val aduan: DataAduan? = null,
    val jumlahPesanBelumDibaca: Int = 0,
    val sedangMemuat: Boolean = false,
    val sedangMemproses: Boolean = false,
    val statusDipilih: String = "",
    val catatanStatus: String = "",
    val errorStatus: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val isSatgas: Boolean
        get() = role == PeranPengguna.SATGAS_BEM

    val bolehEditAtauBatal: Boolean
        get() = aduan != null &&
                role == PeranPengguna.MAHASISWA &&
                aduan.reporter_id == userId &&
                aduan.status == StatusAduan.SUBMITTED

    val bolehKlaim: Boolean
        get() = aduan != null && isSatgas && aduan.handler_id == null

    val adalahPenangan: Boolean
        get() = aduan != null && isSatgas && aduan.handler_id == userId

    val opsiStatusBerikutnya: List<String>
        get() = if (adalahPenangan && aduan != null) {
            StatusAduan.opsiTransisiBerikutnya(aduan.status)
        } else {
            emptyList()
        }

    val identitasPelaporTampil: String
        get() {
            val data = aduan ?: return "-"
            return if (isSatgas) {
                data.identitasPelaporUntukSatgas()
            } else {
                val nama = data.reporter?.nama_lengkap?.takeIf { it.isNotBlank() }
                    ?: data.reporter?.inisial
                    ?: "-"
                if (data.is_anonymous && nama != "-") {
                    "$nama (Disamarkan ke Satgas)"
                } else {
                    nama
                }
            }
        }
}

class DetailAduanViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriBukti: RepositoriBukti,
    private val repositoriPesan: RepositoriPesan
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0

    private val _uiState = MutableStateFlow(
        DetailAduanUiState(
            reportId = reportId,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty(),
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0
        )
    )
    val uiState: StateFlow<DetailAduanUiState> = _uiState.asStateFlow()

    init {
        muatDetail()
    }

    fun muatDetail() {
        if (reportId <= 0) {
            _uiState.update { it.copy(pesanError = "ID aduan tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriAduan.ambilDetailAduan(reportId)) {
                is HasilApi.Sukses -> {
                    val userId = _uiState.value.userId
                    val opsiAwal = StatusAduan.opsiTransisiBerikutnya(hasil.data.status)
                    val unread = if (userId > 0) {
                        repositoriPesan.hitungPesanBelumDibaca(reportId, userId)
                    } else {
                        0
                    }
                    _uiState.update { state ->
                        val statusTetap = state.statusDipilih.takeIf { it in opsiAwal }
                            ?: opsiAwal.firstOrNull().orEmpty()
                        state.copy(
                            sedangMemuat = false,
                            aduan = hasil.data,
                            jumlahPesanBelumDibaca = unread,
                            statusDipilih = statusTetap
                        )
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

    fun hapusAduan(onBerhasil: () -> Unit) {
        val state = _uiState.value
        if (state.sedangMemproses || !state.bolehEditAtauBatal) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            when (val hasil = repositoriAduan.hapusAduan(reportId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            pesanInfo = "Aduan berhasil dibatalkan."
                        )
                    }
                    onBerhasil()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun klaimAduan() {
        val state = _uiState.value
        if (state.sedangMemproses || !state.bolehKlaim) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            when (val hasil = repositoriAduan.klaimAduan(reportId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            aduan = hasil.data,
                            statusDipilih = StatusAduan.opsiTransisiBerikutnya(hasil.data.status)
                                .firstOrNull().orEmpty(),
                            pesanInfo = "Kasus berhasil Anda klaim dan status menjadi Terverifikasi."
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanError = hasil.pesan)
                    }
                    // Aturan F4: saat 409 (sudah diklaim orang lain), muat ulang otomatis
                    if (hasil.kodeHttp == 409) {
                        muatDetail()
                    }
                }
            }
        }
    }

    fun pilihStatusTujuan(status: String) {
        _uiState.update {
            it.copy(statusDipilih = status, errorStatus = it.errorStatus - "status")
        }
    }

    fun ubahCatatanStatus(catatan: String) {
        _uiState.update {
            it.copy(catatanStatus = catatan, errorStatus = it.errorStatus - "notes")
        }
    }

    fun kirimUbahStatus(onBerhasil: () -> Unit = {}) {
        val state = _uiState.value
        val aduan = state.aduan ?: return
        if (state.sedangMemproses || !state.adalahPenangan) return

        val errorValidasi = Validator.validasiFormUbahStatus(
            statusSaatIni = aduan.status,
            statusTarget = state.statusDipilih,
            notes = state.catatanStatus
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update { it.copy(errorStatus = errorValidasi) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMemproses = true, errorStatus = emptyMap(), pesanError = null)
            }
            when (
                val hasil = repositoriAduan.ubahStatusAduan(
                    reportId = reportId,
                    statusTujuan = state.statusDipilih,
                    catatan = state.catatanStatus
                )
            ) {
                is HasilApi.Sukses -> {
                    val opsiBaru = StatusAduan.opsiTransisiBerikutnya(hasil.data.status)
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            aduan = hasil.data,
                            statusDipilih = opsiBaru.firstOrNull().orEmpty(),
                            catatanStatus = "",
                            pesanInfo = "Status aduan berhasil diperbarui."
                        )
                    }
                    onBerhasil()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            errorStatus = hasil.errorField,
                            pesanError = if (hasil.errorField.isEmpty()) hasil.pesan else null
                        )
                    }
                }
            }
        }
    }

    fun simpanTandaTerimaTiket() {
        val aduan = _uiState.value.aduan ?: return
        if (_uiState.value.sedangMemproses) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            when (val hasil = repositoriBukti.simpanTandaTerimaTiket(aduan)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            pesanInfo = "Tanda terima tersimpan: ${hasil.data.namaFile}"
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }
}