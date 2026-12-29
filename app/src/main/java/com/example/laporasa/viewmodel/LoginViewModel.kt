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

    fun ubahPassword(nilai: String) {
        _uiState.update { state ->
            state.copy(
                password = nilai,
                errorField = state.errorField - "password",
                pesanError = null
            )
        }
    }

    fun kirimLogin() {
        val state = _uiState.value
        if (state.sedangMengirim) return

        val errorValidasi = Validator.validasiFormLogin(
            email = state.email,
            password = state.password
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update {
                it.copy(errorField = errorValidasi, pesanError = null)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorField = emptyMap(), pesanError = null)
            }
            when (val hasil = repositoriAuth.login(state.email, state.password)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            loginBerhasilRole = hasil.data.user.role
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            errorField = hasil.errorField,
                            pesanError = if (hasil.errorField.isEmpty()) hasil.pesan else null
                        )
                    }
                }
            }
        }
    }

    fun konsumsiNavigasiLogin() {
        _uiState.update { it.copy(loginBerhasilRole = null) }
    }

    fun bersihkanError() {
        _uiState.update { it.copy(pesanError = null) }
    }
}