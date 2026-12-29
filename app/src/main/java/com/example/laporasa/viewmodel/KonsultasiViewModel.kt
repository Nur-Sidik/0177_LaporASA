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
)