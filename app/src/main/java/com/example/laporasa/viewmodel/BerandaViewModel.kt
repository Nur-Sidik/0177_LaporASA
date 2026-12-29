package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriPesan
import com.example.laporasa.util.HasilApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BerandaUiState(
    val sedangMemuat: Boolean = false,
    val role: String = "",
    val inisial: String = "",
    val totalAduan: Int = 0,
    val jumlahMenunggu: Int = 0,
    val jumlahDiproses: Int = 0,
    val jumlahSelesai: Int = 0,
    val jumlahAntrean: Int = 0,
    val jumlahKasusSaya: Int = 0,
    val totalPesanBelumDibaca: Int = 0,
    val daftarTerbaru: List<DataAduan> = emptyList(),
    val unreadPerAduan: Map<Int, Int> = emptyMap(),
    val pesanError: String? = null
)

class BerandaViewModel(
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriPesan: RepositoriPesan
) : ViewModel() {

    private val _uiState = MutableStateFlow(BerandaUiState())
    val uiState: StateFlow<BerandaUiState> = _uiState.asStateFlow()

    init {
        muatRingkasan()
    }

    fun muatRingkasan() {
        viewModelScope.launch {
            val sesi = repositoriAuth.ambilSesiSaatIni()
            val userId = sesi.userId ?: 0
            val role = sesi.role.orEmpty()

            _uiState.update {
                it.copy(
                    sedangMemuat = true,
                    role = role,
                    inisial = sesi.inisial.orEmpty(),
                    pesanError = null
                )
            }

            when (val hasil = repositoriAduan.ambilDaftarAduan(page = 1, limit = 20)) {
                is HasilApi.Sukses -> {
                    val daftar = hasil.data
                    val totalMeta = hasil.meta?.total_data ?: daftar.size

                    val unreadMap = coroutineScope {
                        daftar.take(10).map { aduan ->
                            async {
                                aduan.id to if (userId > 0) {
                                    repositoriPesan.hitungPesanBelumDibaca(aduan.id, userId)
                                } else {
                                    0
                                }
                            }
                        }.awaitAll().toMap()
                    }

                    val menunggu = daftar.count { it.status == StatusAduan.SUBMITTED }
                    val diproses = daftar.count {
                        it.status == StatusAduan.VERIFIED ||
                                it.status == StatusAduan.IN_INVESTIGATION
                    }
                    val selesai = daftar.count {
                        it.status == StatusAduan.RESOLVED ||
                                it.status == StatusAduan.ESCALATED
                    }

                    val antrean = if (role == PeranPengguna.SATGAS_BEM) {
                        daftar.count { it.handler_id == null }
                    } else {
                        0
                    }
                    val kasusSaya = if (role == PeranPengguna.SATGAS_BEM) {
                        daftar.count { it.handler_id == userId }
                    } else {
                        0
                    }

                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            totalAduan = totalMeta,
                            jumlahMenunggu = menunggu,
                            jumlahDiproses = diproses,
                            jumlahSelesai = selesai,
                            jumlahAntrean = antrean,
                            jumlahKasusSaya = kasusSaya,
                            totalPesanBelumDibaca = unreadMap.values.sum(),
                            daftarTerbaru = daftar.take(5),
                            unreadPerAduan = unreadMap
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

    fun bersihkanError() {
        _uiState.update { it.copy(pesanError = null) }
    }
}