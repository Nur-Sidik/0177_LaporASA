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

class ArtikelViewModel(
    private val repositoriAuth: RepositoriAuth,
    private val repositoriDirektori: RepositoriDirektori
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ArtikelUiState(
            bolehKelola = repositoriAuth.ambilSesiSaatIni().role == PeranPengguna.SATGAS_BEM
        )
    )
    val uiState: StateFlow<ArtikelUiState> = _uiState.asStateFlow()

    private var jobCari: Job? = null

    init {
        muatArtikel()
    }

    fun muatArtikel() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriDirektori.ambilArtikel(_uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, daftarArtikel = hasil.data)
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

    fun muatDetailArtikel(articleId: Int) {
        viewModelScope.launch {
            val cached = _uiState.value.daftarArtikel.find { it.id == articleId }
            if (cached != null) {
                _uiState.update { it.copy(artikelTerpilih = cached) }
                return@launch
            }
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriDirektori.ambilArtikel()) {
                is HasilApi.Sukses -> {
                    val target = hasil.data.find { it.id == articleId }
                    _uiState.update {
                        it.copy(
                            sedangMemuat = false,
                            daftarArtikel = hasil.data,
                            artikelTerpilih = target,
                            pesanError = if (target == null) "Artikel tidak ditemukan." else null
                        )
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update { it.copy(sedangMemuat = false, pesanError = hasil.pesan) }
                }
            }
        }
    }

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        jobCari = viewModelScope.launch {
            delay(350)
            muatArtikel()
        }
    }

    fun siapkanFormTambah() {
        _uiState.update {
            it.copy(
                idSedangDiedit = null,
                judul = "",
                kategori = KategoriDirektori.ARTIKEL.first(),
                konten = "",
                errorField = emptyMap(),
                pesanError = null
            )
        }
    }

    fun siapkanFormEdit(articleId: Int) {
        viewModelScope.launch {
            val cached = _uiState.value.daftarArtikel.find { it.id == articleId }
            if (cached != null) {
                isiForm(cached)
                return@launch
            }
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriDirektori.ambilArtikel()) {
                is HasilApi.Sukses -> {
                    _uiState.update { it.copy(sedangMemuat = false, daftarArtikel = hasil.data) }
                    val target = hasil.data.find { it.id == articleId }
                    if (target != null) {
                        isiForm(target)
                    } else {
                        _uiState.update { it.copy(pesanError = "Artikel edukasi tidak ditemukan.") }
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update { it.copy(sedangMemuat = false, pesanError = hasil.pesan) }
                }
            }
        }
    }

    private fun isiForm(data: DataArtikel) {
        _uiState.update {
            it.copy(
                idSedangDiedit = data.id,
                judul = data.judul,
                kategori = data.kategori,
                konten = data.konten,
                errorField = emptyMap(),
                pesanError = null
            )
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

    fun ubahKonten(nilai: String) {
        _uiState.update {
            it.copy(konten = nilai, errorField = it.errorField - "konten", pesanError = null)
        }
    }

    fun simpanArtikel(onBerhasil: () -> Unit) {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehKelola) return

        val errorValidasi = Validator.validasiFormArtikel(
            judul = state.judul,
            kategori = state.kategori,
            konten = state.konten
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update { it.copy(errorField = errorValidasi) }
            return
        }

        val request = ArtikelRequest(
            judul = state.judul,
            kategori = state.kategori,
            konten = state.konten
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMengirim = true, errorField = emptyMap(), pesanError = null)
            }
            val editId = state.idSedangDiedit
            val hasil = if (editId != null) {
                repositoriDirektori.perbaruiArtikel(editId, request)
            } else {
                repositoriDirektori.buatArtikel(request)
            }

            when (hasil) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMengirim = false,
                            artikelTerpilih = hasil.data,
                            pesanInfo = if (editId != null) {
                                "Artikel edukasi diperbarui."
                            } else {
                                "Artikel edukasi ditambahkan."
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

    fun hapusArtikel(articleId: Int, onBerhasil: () -> Unit = {}) {
        val state = _uiState.value
        if (state.sedangMengirim || !state.bolehKelola) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMengirim = true, pesanError = null) }
            when (val hasil = repositoriDirektori.hapusArtikel(articleId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMengirim = false, pesanInfo = "Artikel edukasi dihapus.")
                    }
                    muatArtikel()
                    onBerhasil()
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