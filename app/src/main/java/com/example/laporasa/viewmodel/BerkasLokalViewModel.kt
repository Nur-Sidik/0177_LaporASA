package com.example.laporasa.viewmodel

import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataBerkasLokal
import com.example.laporasa.repositori.FileStorageHelper
import com.example.laporasa.repositori.RepositoriBukti
import com.example.laporasa.util.HasilApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BerkasLokalUiState(
    val semuaBerkas: List<DataBerkasLokal> = emptyList(),
    val filterKategori: String? = null,
    val sedangMemuat: Boolean = false,
    val sedangMemproses: Boolean = false,
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val daftarDitampilkan: List<DataBerkasLokal>
        get() = if (filterKategori == null) {
            semuaBerkas
        } else {
            semuaBerkas.filter { it.kategori == filterKategori }
        }
}

class BerkasLokalViewModel(
    private val repositoriBukti: RepositoriBukti,
    private val fileStorageHelper: FileStorageHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(BerkasLokalUiState())
    val uiState: StateFlow<BerkasLokalUiState> = _uiState.asStateFlow()

    init {
        muatBerkas()
    }

    fun muatBerkas() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true) }
            val daftar = withContext(Dispatchers.IO) {
                repositoriBukti.ambilDaftarBerkasLokal()
            }
            _uiState.update {
                it.copy(sedangMemuat = false, semuaBerkas = daftar)
            }
        }
    }

    fun pilihFilterKategori(kategori: String?) {
        _uiState.update { it.copy(filterKategori = kategori) }
    }

    fun simpanSalinanDariUri(uri: Uri) {
        if (_uiState.value.sedangMemproses) return
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            when (val hasil = repositoriBukti.simpanSalinanDariUri(uri)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            pesanInfo = "Berkas disimpan: ${hasil.data.namaFile}"
                        )
                    }
                    muatBerkas()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun hapusBerkas(pathAbsolut: String) {
        if (_uiState.value.sedangMemproses) return
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            val berhasil = withContext(Dispatchers.IO) {
                repositoriBukti.hapusBerkasLokal(pathAbsolut)
            }
            _uiState.update {
                it.copy(
                    sedangMemproses = false,
                    pesanInfo = if (berhasil) "Berkas lokal berhasil dihapus." else null,
                    pesanError = if (!berhasil) "Gagal menghapus berkas lokal." else null
                )
            }
            muatBerkas()
        }
    }

    fun buatIntentBuka(berkas: DataBerkasLokal): Intent? =
        fileStorageHelper.buatIntentBukaBerkas(berkas)

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }
}