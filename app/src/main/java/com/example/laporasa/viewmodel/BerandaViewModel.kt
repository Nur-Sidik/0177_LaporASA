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
    }

    fun bersihkanError() {
        _uiState.update { it.copy(pesanError = null) }
    }
}