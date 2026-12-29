package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.SesiPengguna
import com.example.laporasa.util.HasilApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SesiUiState(
    val memuatAwal: Boolean = true,
    val sesi: SesiPengguna = SesiPengguna(),
    val sedangLogout: Boolean = false,
    val pesanError: String? = null
)

class SesiViewModel(
    private val repositoriAuth: RepositoriAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(SesiUiState())
    val uiState: StateFlow<SesiUiState> = _uiState.asStateFlow()

    init {
        pantauPerubahanSesi()
        muatSesiAwal()
    }

    private fun pantauPerubahanSesi() {
        viewModelScope.launch {
            repositoriAuth.sesiFlow.collect { sesiTerbaru ->
                _uiState.update { it.copy(sesi = sesiTerbaru) }
            }
        }
    }

    fun muatSesiAwal() {
        viewModelScope.launch {
            val sesi = repositoriAuth.muatSesiAwal()
            _uiState.update {
                it.copy(
                    memuatAwal = false,
                    sesi = sesi
                )
            }
        }
    }

}