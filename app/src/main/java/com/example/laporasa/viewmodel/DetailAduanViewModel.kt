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
) {
    val isSatgas: Boolean
        get() = role == PeranPengguna.SATGAS_BEM

    val bolehEditAtauBatal: Boolean
        get() = aduan != null &&
                role == PeranPengguna.MAHASISWA &&
                aduan.reporter_id == userId &&
                aduan.status == StatusAduan.SUBMITTED

    val bolehKlaim: Boolean
        get() = aduan != null && isSatgas && aduan.handler_id == null

    val adalahPenangan: Boolean
        get() = aduan != null && isSatgas && aduan.handler_id == userId

    val opsiStatusBerikutnya: List<String>
        get() = if (adalahPenangan && aduan != null) {
            StatusAduan.opsiTransisiBerikutnya(aduan.status)
        } else {
            emptyList()
        }

    val identitasPelaporTampil: String
        get() {
            val data = aduan ?: return "-"
            return if (isSatgas) {
                data.identitasPelaporUntukSatgas()
            } else {
                data.reporter?.nama_lengkap?.takeIf { it.isNotBlank() }
                    ?: data.reporter?.inisial
                    ?: "-"
            }
        }
}

class DetailAduanViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriBukti: RepositoriBukti,
    private val repositoriPesan: RepositoriPesan
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0

    private val _uiState = MutableStateFlow(
        DetailAduanUiState(
            reportId = reportId,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty(),
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0
        )
    )
    val uiState: StateFlow<DetailAduanUiState> = _uiState.asStateFlow()

    init {
        muatDetail()
    }

}