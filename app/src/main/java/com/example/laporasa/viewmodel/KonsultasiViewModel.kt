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

}