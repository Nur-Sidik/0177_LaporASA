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