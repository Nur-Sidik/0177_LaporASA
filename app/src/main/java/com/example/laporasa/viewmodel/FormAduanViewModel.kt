package com.example.laporasa.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.AduanRequest
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormAduanUiState(
    val reportIdEdit: Int? = null,
    val judul: String = "",
    val kategori: String = "",
    val tanggalKejadian: String = "",
    val lokasiKejadian: String = "",
    val kronologi: String = "",
    val isAnonymous: Boolean = true,
    val errorField: Map<String, String> = emptyMap(),
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val tidakDiizinkan: Boolean = false,
    val pesanError: String? = null
) {
    val modeEdit: Boolean
        get() = reportIdEdit != null

    val jumlahByteKronologi: Int
        get() = kronologi.trim().toByteArray(Charsets.UTF_8).size
}

class FormAduanViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan
) : ViewModel() {

    private val reportIdEdit: Int? = savedStateHandle.get<Int>("reportId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(FormAduanUiState(reportIdEdit = reportIdEdit))
    val uiState: StateFlow<FormAduanUiState> = _uiState.asStateFlow()

    init {
        if (reportIdEdit != null) {
            muatDataEdit(reportIdEdit)
        }
    }

    private fun muatDataEdit(reportId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriAduan.ambilDetailAduan(reportId)) {
                is HasilApi.Sukses -> {
                    val data = hasil.data
                    val sesi = repositoriAuth.ambilSesiSaatIni()
                    val diizinkan = sesi.role == PeranPengguna.MAHASISWA &&
                            data.reporter_id == (sesi.userId ?: -1) &&
                            data.status == StatusAduan.SUBMITTED

                    if (!diizinkan) {
                        _uiState.update {
                            it.copy(
                                sedangMemuat = false,
                                tidakDiizinkan = true,
                                pesanError = "Aduan ini tidak dapat diubah karena sudah diproses atau bukan milik Anda."
                            )
                        }
                        return@launch
                    }

                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            judul = data.judul,
                            kategori = data.kategori,
                            tanggalKejadian = data.tanggal_kejadian.take(10),
                            lokasiKejadian = data.lokasi_kejadian,
                            kronologi = data.kronologi,
                            isAnonymous = data.is_anonymous
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun ubahJudul(nilai: String) {
        _uiState.update {
            it.copy(judul = nilai, errorField = it.errorField - "judul", pesanError = null)
        }
    }

    fun ubahKategori(nilai: String) {
        _uiState.update {
            it.copy(kategori = nilai, errorField = it.errorField - "kategori", pesanError = null)
        }
    }

    fun pilihTanggalMillis(epochMillis: Long) {
        val tanggalApi = FormatTanggal.millisKeTanggalApi(epochMillis)
        val error = Validator.validasiTanggalKejadian(tanggalApi)
        _uiState.update { state ->
            val errorsBaru = if (error != null) {
                state.errorField + ("tanggal_kejadian" to error)
            } else {
                state.errorField - "tanggal_kejadian"
            }
            state.copy(
                tanggalKejadian = tanggalApi,
                errorField = errorsBaru,
                pesanError = null
            )
        }
    }

    fun ubahLokasi(nilai: String) {
        _uiState.update {
            it.copy(
                lokasiKejadian = nilai,
                errorField = it.errorField - "lokasi_kejadian",
                pesanError = null
            )
        }
    }

    fun ubahKronologi(nilai: String) {
        _uiState.update {
            it.copy(
                kronologi = nilai,
                errorField = it.errorField - "kronologi",
                pesanError = null
            )
        }
    }

    fun ubahModeAnonim(aktif: Boolean) {
        _uiState.update { it.copy(isAnonymous = aktif) }
    }

    fun simpan(onBerhasil: (DataAduan) -> Unit) {
        val state = _uiState.value
        if (state.sedangMengirim || state.tidakDiizinkan) return

        // Form tambah dan edit memakai aturan validasi yang sama persis
        val errorValidasi = Validator.validasiFormAduan(
            judul = state.judul,
            kategori = state.kategori,
            tanggalKejadian = state.tanggalKejadian,
            lokasiKejadian = state.lokasiKejadian,
            kronologi = state.kronologi
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update {
                it.copy(errorField = errorValidasi, pesanError = null)
            }
            return
        }

        val request = AduanRequest(
            judul = state.judul,
            kategori = state.kategori,
            tanggal_kejadian = state.tanggalKejadian,
            lokasi_kejadian = state.lokasiKejadian,
            kronologi = state.kronologi,
            is_anonymous = state.isAnonymous
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorField = emptyMap(), pesanError = null)
            }
            val hasil = if (reportIdEdit != null) {
                repositoriAduan.perbaruiAduan(reportIdEdit, request)
            } else {
                repositoriAduan.buatAduan(request)
            }

            when (hasil) {
                is HasilApi.Sukses -> {
                    _uiState.update { it.copy(sedangMengirim = false) }
                    onBerhasil(hasil.data)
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

    fun bersihkanError() {
        _uiState.update { it.copy(pesanError = null) }
    }
}