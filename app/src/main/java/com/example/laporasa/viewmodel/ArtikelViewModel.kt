package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.ArtikelRequest
import com.example.laporasa.modeldata.DataArtikel
import com.example.laporasa.modeldata.KategoriDirektori
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriDirektori
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArtikelUiState(
    val bolehKelola: Boolean = false,
    val daftarArtikel: List<DataArtikel> = emptyList(),
    val artikelTerpilih: DataArtikel? = null,
    val query: String = "",
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val idSedangDiedit: Int? = null,
    val judul: String = "",
    val kategori: String = KategoriDirektori.ARTIKEL.first(),
    val konten: String = "",
    val errorField: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
)