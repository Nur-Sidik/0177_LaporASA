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

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val errorField: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val sedangMengirim: Boolean = false,
    val loginBerhasilRole: String? = null
)

class LoginViewModel(
    private val repositoriAuth: RepositoriAuth
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun ubahEmail(nilai: String) {
        _uiState.update { state ->
            state.copy(
                email = nilai,
                errorField = state.errorField - "email",
                pesanError = null
            )
        }
    }
}