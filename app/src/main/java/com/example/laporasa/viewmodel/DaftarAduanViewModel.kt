package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriPesan
import com.example.laporasa.util.HasilApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TabDaftarAduan {
    ANTREAN,
    KASUS_SAYA
}

data class DaftarAduanUiState(
    val role: String = "",
    val userId: Int = 0,
    val tabAktif: TabDaftarAduan = TabDaftarAduan.ANTREAN,
    val query: String = "",
    val filterStatus: String? = null,
    val semuaAduan: List<DataAduan> = emptyList(),
    val unreadPerAduan: Map<Int, Int> = emptyMap(),
    val halamanSaatIni: Int = 1,
    val totalHalaman: Int = 1,
    val totalData: Int = 0,
    val sedangMemuat: Boolean = false,
    val sedangMuatLagi: Boolean = false,
    val pesanError: String? = null
) {
    val isSatgas: Boolean
        get() = role == PeranPengguna.SATGAS_BEM

    val bisaMuatLagi: Boolean
        get() = halamanSaatIni < totalHalaman

    val daftarDitampilkan: List<DataAduan>
        get() = if (isSatgas) {
            when (tabAktif) {
                TabDaftarAduan.ANTREAN -> semuaAduan.filter { it.handler_id == null }
                TabDaftarAduan.KASUS_SAYA -> semuaAduan.filter { it.handler_id == userId }
            }
        } else {
            semuaAduan
        }
}

class DaftarAduanViewModel(
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriPesan: RepositoriPesan
) : ViewModel() {

    private val _uiState = MutableStateFlow(DaftarAduanUiState())
    val uiState: StateFlow<DaftarAduanUiState> = _uiState.asStateFlow()

    private var jobCari: Job? = null
    private var jobMuat: Job? = null

    init {
        val sesi = repositoriAuth.ambilSesiSaatIni()
        _uiState.update {
            it.copy(role = sesi.role.orEmpty(), userId = sesi.userId ?: 0)
        }
        muatUlang()
    }

    fun pilihTab(tab: TabDaftarAduan) {
        if (_uiState.value.tabAktif == tab) return
        _uiState.update { it.copy(tabAktif = tab) }
    }

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        jobCari = viewModelScope.launch {
            delay(350)
            muatHalaman(halaman = 1, tambahKeDaftar = false)
        }
    }

    fun cariSekarang() {
        jobCari?.cancel()
        muatHalaman(halaman = 1, tambahKeDaftar = false)
    }

    fun pilihFilterStatus(status: String?) {
        _uiState.update { it.copy(filterStatus = status) }
        muatHalaman(halaman = 1, tambahKeDaftar = false)
    }

    fun muatUlang() {
        muatHalaman(halaman = 1, tambahKeDaftar = false)
    }

    fun muatHalamanBerikutnya() {
        val state = _uiState.value
        if (state.sedangMemuat || state.sedangMuatLagi || !state.bisaMuatLagi) return
        muatHalaman(halaman = state.halamanSaatIni + 1, tambahKeDaftar = true)
    }

    private fun muatHalaman(halaman: Int, tambahKeDaftar: Boolean) {
        jobMuat?.cancel()
        jobMuat = viewModelScope.launch {
            val stateAwal = _uiState.value
            _uiState.update {
                if (tambahKeDaftar) {
                    it.copy(sedangMuatLagi = true, pesanError = null)
                } else {
                    it.copy(sedangMemuat = true, pesanError = null)
                }
            }

            val hasil = repositoriAduan.ambilDaftarAduan(
                query = stateAwal.query,
                status = stateAwal.filterStatus,
                page = halaman,
                limit = 20
            )

            when (hasil) {
                is HasilApi.Sukses -> {
                    val dataBaru = hasil.data
                    val gabungan = if (tambahKeDaftar) {
                        (stateAwal.semuaAduan + dataBaru).distinctBy { it.id }
                    } else {
                        dataBaru
                    }
                    val meta = hasil.meta
                    _uiState.update {
                        it.copy(
                            semuaAduan = gabungan,
                            halamanSaatIni = meta?.page ?: halaman,
                            totalHalaman = meta?.total_pages ?: 1,
                            totalData = meta?.total_data ?: gabungan.size,
                            sedangMemuat = false,
                            sedangMuatLagi = false
                        )
                    }
                    muatBadgePesanBelumDibaca(dataBaru)
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            sedangMuatLagi = false,
                            pesanError = hasil.pesan
                        )
                    }
                }
            }
        }
    }

    private fun muatBadgePesanBelumDibaca(targetAduan: List<DataAduan>) {
        val userId = _uiState.value.userId
        if (userId <= 0 || targetAduan.isEmpty()) return

        viewModelScope.launch {
            val tambahan = coroutineScope {
                targetAduan.map { aduan ->
                    async {
                        aduan.id to repositoriPesan.hitungPesanBelumDibaca(aduan.id, userId)
                    }
                }.awaitAll().toMap()
            }
            _uiState.update { state ->
                state.copy(unreadPerAduan = state.unreadPerAduan + tambahan)
            }
        }
    }

    fun bersihkanError() {
        _uiState.update { it.copy(pesanError = null) }
    }
}