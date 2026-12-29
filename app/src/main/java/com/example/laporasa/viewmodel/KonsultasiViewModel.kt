package com.example.laporasa.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataPesan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriPesan
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PesanGagalLokal(
    val idLokal: Long,
    val isiPesan: String,
    val alasanGagal: String
)

data class KonsultasiUiState(
    val reportId: Int = 0,
    val userId: Int = 0,
    val role: String = "",
    val aduan: DataAduan? = null,
    val daftarPesan: List<DataPesan> = emptyList(),
    val pesanGagalList: List<PesanGagalLokal> = emptyList(),
    val hasilPencarian: List<DataPesan>? = null,
    val query: String = "",
    val draftPesan: String = "",
    val errorDraft: String? = null,
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val sedangMenarik: Boolean = false,
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val bolehKirim: Boolean
        get() {
            val data = aduan ?: return false
            return when (role) {
                PeranPengguna.MAHASISWA -> data.reporter_id == userId
                PeranPengguna.SATGAS_BEM -> data.handler_id == userId
                else -> false
            }
        }

    val alasanTerkunci: String?
        get() {
            val data = aduan ?: return null
            if (role == PeranPengguna.SATGAS_BEM && data.handler_id == null) {
                return "Klaim kasus ini terlebih dahulu sebelum dapat mengirim pesan konsultasi."
            }
            if (role == PeranPengguna.SATGAS_BEM && data.handler_id != userId) {
                return "Ruang konsultasi ini sedang ditangani oleh staf advokasi lain."
            }
            return null
        }

    val daftarTampil: List<DataPesan>
        get() = hasilPencarian ?: daftarPesan

    fun bolehTarikPesan(pesan: DataPesan): Boolean =
        pesan.sender_id == userId && !pesan.is_deleted && !pesan.is_auto_reply
}

class KonsultasiViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriPesan: RepositoriPesan
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0

    private val _uiState = MutableStateFlow(
        KonsultasiUiState(
            reportId = reportId,
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty()
        )
    )
    val uiState: StateFlow<KonsultasiUiState> = _uiState.asStateFlow()

    private var jobPolling: Job? = null
    private var jobCari: Job? = null
    private var hitungSiklusPolling = 0
    private var counterIdLokal = 1L

    init {
        muatAwal()
    }

    fun muatAwal() {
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
            muatUlangPenuh(tampilkanLoading = false)
            _uiState.update { it.copy(sedangMemuat = false) }
        }
    }

    fun mulaiPolling() {
        if (jobPolling?.isActive == true || reportId <= 0) return
        jobPolling = viewModelScope.launch {
            while (isActive) {
                delay(INTERVAL_POLLING_MS)
                hitungSiklusPolling++
                // Muat ulang penuh tiap ~12 detik agar status is_read & is_deleted ikut sinkron
                if (hitungSiklusPolling % SIKLUS_SYNC_PENUH == 0) {
                    muatUlangPenuh(tampilkanLoading = false)
                } else {
                    ambilPesanBaruInkremental()
                }
            }
        }
    }

    fun hentikanPolling() {
        jobPolling?.cancel()
        jobPolling = null
    }

    fun muatUlangPenuh(tampilkanLoading: Boolean = true) {
        if (reportId <= 0) return
        viewModelScope.launch {
            if (tampilkanLoading) {
                _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            }
            when (val hasil = repositoriPesan.ambilPesan(reportId)) {
                is HasilApi.Sukses -> {
                    val terurut = hasil.data.distinctBy { it.id }.sortedBy { it.id }
                    _uiState.update {
                        it.copy(
                            daftarPesan = terurut,
                            sedangMemuat = if (tampilkanLoading) false else it.sedangMemuat
                        )
                    }
                    tandaiBacaJikaPerlu(terurut)
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMemuat = if (tampilkanLoading) false else it.sedangMemuat,
                            pesanError = if (tampilkanLoading) hasil.pesan else it.pesanError
                        )
                    }
                }
            }
        }
    }

    private suspend fun ambilPesanBaruInkremental() {
        val lastId = _uiState.value.daftarPesan.maxOfOrNull { it.id } ?: 0
        val hasil = repositoriPesan.ambilPesan(
            reportId = reportId,
            afterId = lastId.takeIf { it > 0 }
        )
        if (hasil is HasilApi.Sukses && hasil.data.isNotEmpty()) {
            val gabungan = (_uiState.value.daftarPesan + hasil.data)
                .associateBy { it.id }
                .values
                .sortedBy { it.id }
            _uiState.update { it.copy(daftarPesan = gabungan) }
            tandaiBacaJikaPerlu(hasil.data)
        }
    }

    private suspend fun tandaiBacaJikaPerlu(pesanList: List<DataPesan>) {
        val userId = _uiState.value.userId
        val adaBelumDibaca = pesanList.any {
            !it.is_read && !it.is_deleted && it.sender_id != userId
        }
        if (adaBelumDibaca) {
            repositoriPesan.tandaiSudahDibaca(reportId)
        }
    }

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        if (nilai.trim().isEmpty()) {
            _uiState.update { it.copy(hasilPencarian = null) }
            return
        }
        jobCari = viewModelScope.launch {
            delay(350)
            when (val hasil = repositoriPesan.ambilPesan(reportId = reportId, query = nilai)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(hasilPencarian = hasil.data.distinctBy { p -> p.id }.sortedBy { p -> p.id })
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update { it.copy(pesanError = hasil.pesan) }
                }
            }
        }
    }

    fun ubahDraftPesan(nilai: String) {
        _uiState.update { it.copy(draftPesan = nilai, errorDraft = null) }
    }

    fun kirimPesan() {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehKirim) return

        val error = Validator.validasiPesanKonsultasi(state.draftPesan)
        if (error != null) {
            _uiState.update { it.copy(errorDraft = error) }
            return
        }

        val isiBersih = state.draftPesan.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, errorDraft = null, pesanError = null) }
            when (val hasil = repositoriPesan.kirimPesan(reportId, isiBersih)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            draftPesan = "",
                            hasilPencarian = null,
                            query = ""
                        )
                    }
                    // Muat ulang agar pesan auto-reply sistem (jika ada) ikut muncul tanpa duplikat
                    muatUlangPenuh(tampilkanLoading = false)
                }
                is HasilApi.Gagal -> {
                    val gagalBaru = PesanGagalLokal(
                        idLokal = counterIdLokal++,
                        isiPesan = isiBersih,
                        alasanGagal = hasil.pesan
                    )
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            draftPesan = "",
                            pesanGagalList = it.pesanGagalList + gagalBaru,
                            pesanError = "Pesan gagal dikirim. Ketuk Kirim Ulang pada pesan bertanda gagal."
                        )
                    }
                }
            }
        }
    }

    fun kirimUlangPesanGagal(idLokal: Long) {
        val state = _uiState.value
        val target = state.pesanGagalList.find { it.idLokal == idLokal } ?: return
        if (state.sedangMengirim || !state.bolehKirim) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, pesanError = null) }
            when (val hasil = repositoriPesan.kirimPesan(reportId, target.isiPesan)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            pesanGagalList = it.pesanGagalList.filterNot { p -> p.idLokal == idLokal }
                        )
                    }
                    muatUlangPenuh(tampilkanLoading = false)
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            pesanGagalList = it.pesanGagalList.map { p ->
                                if (p.idLokal == idLokal) p.copy(alasanGagal = hasil.pesan) else p
                            },
                            pesanError = hasil.pesan
                        )
                    }
                }
            }
        }
    }

    fun hapusPesanGagal(idLokal: Long) {
        _uiState.update { state ->
            state.copy(pesanGagalList = state.pesanGagalList.filterNot { it.idLokal == idLokal })
        }
    }

    fun tarikPesan(messageId: Int) {
        val state = _uiState.value
        val target = state.daftarPesan.find { it.id == messageId } ?: return
        if (state.sedangMenarik || !state.bolehTarikPesan(target)) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMenarik = true, pesanError = null) }
            when (val hasil = repositoriPesan.tarikPesan(messageId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMenarik = false, pesanInfo = "Pesan berhasil ditarik.")
                    }
                    muatUlangPenuh(tampilkanLoading = false)
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMenarik = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }

    override fun onCleared() {
        hentikanPolling()
        super.onCleared()
    }

    companion object {
        private const val INTERVAL_POLLING_MS = 3_000L
        private const val SIKLUS_SYNC_PENUH = 4
    }
}