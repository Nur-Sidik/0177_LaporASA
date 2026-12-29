package com.example.laporasa.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriBukti
import com.example.laporasa.repositori.RepositoriPesan
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailAduanUiState(
    val reportId: Int = 0,
    val role: String = "",
    val userId: Int = 0,
    val aduan: DataAduan? = null,
    val jumlahPesanBelumDibaca: Int = 0,
    val sedangMemuat: Boolean = false,
    val sedangMemproses: Boolean = false,
    val statusDipilih: String = "",
    val catatanStatus: String = "",
    val errorStatus: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
)