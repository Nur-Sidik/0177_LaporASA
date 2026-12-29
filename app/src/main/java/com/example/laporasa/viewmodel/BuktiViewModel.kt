package com.example.laporasa.viewmodel

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.FileStorageHelper
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriBukti
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuktiUiState(
    val reportId: Int = 0,
    val aduan: DataAduan? = null,
    val role: String = "",
    val userId: Int = 0,
    val daftarBukti: List<DataBukti> = emptyList(),
    val query: String = "",
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val uriTerpilih: Uri? = null,
    val namaFileTerpilih: String? = null,
    val ukuranFileTerpilih: Long? = null,
    val deskripsiUpload: String = "",
    val simpanSalinanLokal: Boolean = true,
    val errorUpload: Map<String, String> = emptyMap(),
    val buktiSedangDiedit: DataBukti? = null,
    val deskripsiEdit: String = "",
    val errorEdit: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val adalahPemilik: Boolean
        get() = aduan != null &&
                role == PeranPengguna.MAHASISWA &&
                aduan.reporter_id == userId

    val bolehUpload: Boolean
        get() = adalahPemilik

    val bolehEditDeskripsi: Boolean
        get() = adalahPemilik &&
                (aduan?.status == StatusAduan.SUBMITTED || aduan?.status == StatusAduan.VERIFIED)

    val bolehHapus: Boolean
        get() = adalahPemilik && aduan?.status == StatusAduan.SUBMITTED
}

class BuktiViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriBukti: RepositoriBukti,
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0

    private val _uiState = MutableStateFlow(
        BuktiUiState(
            reportId = reportId,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty(),
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0
        )
    )
    val uiState: StateFlow<BuktiUiState> = _uiState.asStateFlow()

}