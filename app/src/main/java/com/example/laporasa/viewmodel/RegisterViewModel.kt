package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val nim: String = "",
    val namaLengkap: String = "",
    val email: String = "",
    val password: String = "",
    val errorField: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanSukses: String? = null,
    val sedangMengirim: Boolean = false,
    val registerBerhasil: Boolean = false
)

class RegisterViewModel(
    private val repositoriAuth: RepositoriAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun ubahNim(nilai: String) {
        _uiState.update {
            it.copy(nim = nilai, errorField = it.errorField - "nim", pesanError = null)
        }
    }

    fun ubahNamaLengkap(nilai: String) {
        _uiState.update {
            it.copy(
                namaLengkap = nilai,
                errorField = it.errorField - "nama_lengkap",
                pesanError = null
            )
        }
    }

    fun ubahEmail(nilai: String) {
        _uiState.update {
            it.copy(email = nilai, errorField = it.errorField - "email", pesanError = null)
        }
    }

    fun ubahPassword(nilai: String) {
        _uiState.update {
            it.copy(
                password = nilai,
                errorField = it.errorField - "password",
                pesanError = null
            )
        }
    }
}