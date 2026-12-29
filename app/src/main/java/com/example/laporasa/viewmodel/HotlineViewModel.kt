package com.example.laporasa.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataHotline
import com.example.laporasa.modeldata.HotlineRequest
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

data class HotlineUiState(
    val bolehKelola: Boolean = false,
    val daftarHotline: List<DataHotline> = emptyList(),
    val query: String = "",
    val sedangMemuat: Boolean = false,
    val sedangMengirim: Boolean = false,
    val idSedangDiedit: Int? = null,
    val unitName: String = "",
    val kategori: String = KategoriDirektori.HOTLINE.first(),
    val phoneNumber: String = "",
    val operationalHours: String = "",
    val errorField: Map<String, String> = emptyMap(),
    val pesanError: String? = null,
    val pesanInfo: String? = null
)

class HotlineViewModel(
    private val repositoriAuth: RepositoriAuth,
    private val repositoriDirektori: RepositoriDirektori
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HotlineUiState(
            bolehKelola = repositoriAuth.ambilSesiSaatIni().role == PeranPengguna.SATGAS_BEM
        )
    )
    val uiState: StateFlow<HotlineUiState> = _uiState.asStateFlow()

    private var jobCari: Job? = null

    init {
        muatHotline()
    }

    fun muatHotline() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriDirektori.ambilHotline(_uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, daftarHotline = hasil.data)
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

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        jobCari = viewModelScope.launch {
            delay(350)
            muatHotline()
        }
    }

    fun siapkanFormTambah() {
        _uiState.update {
            it.copy(
                idSedangDiedit = null,
                unitName = "",
                kategori = KategoriDirektori.HOTLINE.first(),
                phoneNumber = "",
                operationalHours = "",
                errorField = emptyMap(),
                pesanError = null
            )
        }
    }

    fun siapkanFormEdit(hotlineId: Int) {
        viewModelScope.launch {
            val cached = _uiState.value.daftarHotline.find { it.id == hotlineId }
            if (cached != null) {
                isiForm(cached)
                return@launch
            }
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriDirektori.ambilHotline()) {
                is HasilApi.Sukses -> {
                    _uiState.update { it.copy(sedangMemuat = false, daftarHotline = hasil.data) }
                    val target = hasil.data.find { it.id == hotlineId }
                    if (target != null) {
                        isiForm(target)
                    } else {
                        _uiState.update { it.copy(pesanError = "Kontak darurat tidak ditemukan.") }
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update { it.copy(sedangMemuat = false, pesanError = hasil.pesan) }
                }
            }
        }
    }

    private fun isiForm(data: DataHotline) {
        _uiState.update {
            it.copy(
                idSedangDiedit = data.id,
                unitName = data.unit_name,
                kategori = data.kategori,
                phoneNumber = data.phone_number,
                operationalHours = data.operational_hours,
                errorField = emptyMap(),
                pesanError = null
            )
        }
    }

    fun ubahUnitName(nilai: String) {
        _uiState.update {
            it.copy(unitName = nilai, errorField = it.errorField - "unit_name", pesanError = null)
        }
    }

    fun ubahKategori(nilai: String) {
        _uiState.update {
            it.copy(kategori = nilai, errorField = it.errorField - "kategori", pesanError = null)
        }
    }

    fun ubahPhoneNumber(nilai: String) {
        _uiState.update {
            it.copy(
                phoneNumber = nilai,
                errorField = it.errorField - "phone_number",
                pesanError = null
            )
        }
    }

    fun ubahOperationalHours(nilai: String) {
        _uiState.update {
            it.copy(
                operationalHours = nilai,
                errorField = it.errorField - "operational_hours",
                pesanError = null
            )
        }
    }

    fun simpanHotline(onBerhasil: () -> Unit) {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehKelola) return

        val errorValidasi = Validator.validasiFormHotline(
            unitName = state.unitName,
            kategori = state.kategori,
            phoneNumber = state.phoneNumber,
            operationalHours = state.operationalHours
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update { it.copy(errorField = errorValidasi) }
            return
        }

        val request = HotlineRequest(
            unit_name = state.unitName,
            kategori = state.kategori,
            phone_number = state.phoneNumber,
            operational_hours = state.operationalHours
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorField = emptyMap(), pesanError = null)
            }
            val editId = state.idSedangDiedit
            val hasil = if (editId != null) {
                repositoriDirektori.perbaruiHotline(editId, request)
            } else {
                repositoriDirektori.buatHotline(request)
            }

            when (hasil) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            pesanInfo = if (editId != null) {
                                "Kontak darurat diperbarui."
                            } else {
                                "Kontak darurat ditambahkan."
                            }
                        )
                    }
                    onBerhasil()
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

    fun hapusHotline(hotlineId: Int) {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehKelola) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, pesanError = null) }
            when (val hasil = repositoriDirektori.hapusHotline(hotlineId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanInfo = "Kontak darurat dihapus.")
                    }
                    muatHotline()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }
}