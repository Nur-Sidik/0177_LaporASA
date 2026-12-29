package com.example.laporasa.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.DataLog
import com.example.laporasa.modeldata.LogRequest
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.repositori.RepositoriAduan
import com.example.laporasa.repositori.RepositoriAuth
import com.example.laporasa.repositori.RepositoriLog
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.HasilApi
import com.example.laporasa.util.Validator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class FilterStatusLog {
    SEMUA,
    RESMI,
    DRAF
}

data class LinimasaUiState(
    val reportId: Int = 0,
    val logIdEdit: Int? = null,
    val role: String = "",
    val userId: Int = 0,
    val aduan: DataAduan? = null,
    val semuaLog: List<DataLog> = emptyList(),
    val query: String = "",
    val filterTanggal: String? = null,
    val filterStatusLog: FilterStatusLog = FilterStatusLog.SEMUA,
    val sedangMemuat: Boolean = false,
    val sedangMemproses: Boolean = false,
    // State form tambah/edit log
    val actionTaken: String = "",
    val notes: String = "",
    val tanggalJadwal: LocalDate? = null,
    val jamJadwal: Int? = null,
    val menitJadwal: Int? = null,
    val simpanSebagaiDraf: Boolean = false,
    val errorField: Map<String, String> = emptyMap(),
    val tidakDiizinkan: Boolean = false,
    val pesanError: String? = null,
    val pesanInfo: String? = null
) {
    val isSatgas: Boolean
        get() = role == PeranPengguna.SATGAS_BEM

    val modeEdit: Boolean
        get() = logIdEdit != null

    val bolehBuatLog: Boolean
        get() = isSatgas && aduan?.handler_id == userId

    fun bolehEditAtauHapusLog(log: DataLog): Boolean =
        isSatgas && log.is_draft && log.handler_id == userId

    val jadwalApiTerpilih: String?
        get() {
            val tgl = tanggalJadwal ?: return null
            val jam = jamJadwal ?: return null
            val menit = menitJadwal ?: return null
            return FormatTanggal.keWaktuApi(tgl, jam, menit)
        }

    val daftarDitampilkan: List<DataLog>
        get() = semuaLog.filter { log ->
            val cocokStatus = when (filterStatusLog) {
                FilterStatusLog.SEMUA -> true
                FilterStatusLog.RESMI -> !log.is_draft
                FilterStatusLog.DRAF -> log.is_draft
            }
            val cocokTanggal = if (filterTanggal.isNullOrBlank()) {
                true
            } else {
                val tglBuat = FormatTanggal.formatTanggalSingkat(log.created_at)
                val tglJadwal = FormatTanggal.formatTanggalSingkat(log.next_schedule)
                tglBuat == filterTanggal || tglJadwal == filterTanggal
            }
            cocokStatus && cocokTanggal
        }
}

class LinimasaViewModel(
    savedStateHandle: SavedStateHandle,
    private val repositoriAuth: RepositoriAuth,
    private val repositoriAduan: RepositoriAduan,
    private val repositoriLog: RepositoriLog
) : ViewModel() {

    private val reportId: Int = savedStateHandle.get<Int>("reportId") ?: 0
    private val logIdEdit: Int? = savedStateHandle.get<Int>("logId")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(
        LinimasaUiState(
            reportId = reportId,
            logIdEdit = logIdEdit,
            role = repositoriAuth.ambilSesiSaatIni().role.orEmpty(),
            userId = repositoriAuth.ambilSesiSaatIni().userId ?: 0
        )
    )
    val uiState: StateFlow<LinimasaUiState> = _uiState.asStateFlow()

    private var jobCari: Job? = null

    init {
        muatSemua()
    }

    fun muatSemua() {
        if (reportId <= 0) {
            _uiState.update { it.copy(pesanError = "ID aduan tidak valid.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            val hasilAduan = repositoriAduan.ambilDetailAduan(reportId)
            val aduan = if (hasilAduan is HasilApi.Sukses) hasilAduan.data else null
            if (aduan != null) {
                _uiState.update { it.copy(aduan = aduan) }
            }

            when (val hasilLog = repositoriLog.ambilLog(reportId, _uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, semuaLog = hasilLog.data)
                    }
                    if (logIdEdit != null) {
                        isiFormDariLog(logIdEdit, hasilLog.data)
                    } else if (aduan != null && !_uiState.value.bolehBuatLog && _uiState.value.isSatgas) {
                        _uiState.update {
                            it.copy(
                                tidakDiizinkan = true,
                                pesanError = "Hanya penangan kasus ini yang dapat mencatat log penanganan."
                            )
                        }
                    }
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, pesanError = hasilLog.pesan)
                    }
                }
            }
        }
    }

    private fun isiFormDariLog(idTarget: Int, daftar: List<DataLog>) {
        val log = daftar.find { it.id == idTarget }
        if (log == null) {
            _uiState.update {
                it.copy(tidakDiizinkan = true, pesanError = "Data log draf tidak ditemukan.")
            }
            return
        }
        if (!_uiState.value.bolehEditAtauHapusLog(log)) {
            _uiState.update {
                it.copy(
                    tidakDiizinkan = true,
                    pesanError = "Log resmi bersifat permanen dan tidak dapat diubah."
                )
            }
            return
        }
        val jadwal = FormatTanggal.parseWaktuApi(log.next_schedule)
        _uiState.update {
            it.copy(
                actionTaken = log.action_taken,
                notes = log.notes.orEmpty(),
                tanggalJadwal = jadwal?.toLocalDate(),
                jamJadwal = jadwal?.hour,
                menitJadwal = jadwal?.minute,
                simpanSebagaiDraf = log.is_draft
            )
        }
    }

    fun ubahQuery(nilai: String) {
        _uiState.update { it.copy(query = nilai) }
        jobCari?.cancel()
        jobCari = viewModelScope.launch {
            delay(350)
            muatLogSaja()
        }
    }

    fun pilihFilterStatusLog(filter: FilterStatusLog) {
        _uiState.update { it.copy(filterStatusLog = filter) }
    }

    fun pilihFilterTanggalMillis(epochMillis: Long?) {
        val tglApi = epochMillis?.let { FormatTanggal.millisKeTanggalApi(it) }
        _uiState.update { it.copy(filterTanggal = tglApi) }
    }

    fun muatLogSaja() {
        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemuat = true, pesanError = null) }
            when (val hasil = repositoriLog.ambilLog(reportId, _uiState.value.query)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemuat = false, semuaLog = hasil.data)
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

    fun ubahActionTaken(nilai: String) {
        _uiState.update {
            it.copy(
                actionTaken = nilai,
                errorField = it.errorField - "action_taken",
                pesanError = null
            )
        }
    }

    fun ubahNotes(nilai: String) {
        _uiState.update {
            it.copy(notes = nilai, errorField = it.errorField - "notes", pesanError = null)
        }
    }

    fun pilihTanggalJadwalMillis(epochMillis: Long) {
        val tanggal = FormatTanggal.parseTanggalApi(FormatTanggal.millisKeTanggalApi(epochMillis))
        _uiState.update {
            it.copy(
                tanggalJadwal = tanggal,
                jamJadwal = it.jamJadwal ?: 9,
                menitJadwal = it.menitJadwal ?: 0,
                errorField = it.errorField - "next_schedule"
            )
        }
    }

    fun pilihWaktuJadwal(jam: Int, menit: Int) {
        _uiState.update {
            it.copy(
                jamJadwal = jam,
                menitJadwal = menit,
                errorField = it.errorField - "next_schedule"
            )
        }
    }

    fun hapusJadwal() {
        _uiState.update {
            it.copy(
                tanggalJadwal = null,
                jamJadwal = null,
                menitJadwal = null,
                errorField = it.errorField - "next_schedule"
            )
        }
    }

    fun ubahSimpanSebagaiDraf(draf: Boolean) {
        _uiState.update { it.copy(simpanSebagaiDraf = draf) }
    }

    fun simpanLog(onBerhasil: () -> Unit) {
        val state = _uiState.value
        if (state.sedangMemproses || state.tidakDiizinkan) return

        val jadwalApi = state.jadwalApiTerpilih
        val errorValidasi = Validator.validasiFormLog(
            actionTaken = state.actionTaken,
            notes = state.notes,
            nextSchedule = jadwalApi
        )
        if (errorValidasi.isNotEmpty()) {
            _uiState.update { it.copy(errorField = errorValidasi) }
            return
        }

        val request = LogRequest(
            action_taken = state.actionTaken,
            notes = state.notes,
            next_schedule = jadwalApi,
            is_draft = state.simpanSebagaiDraf
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(sedangMemproses = true, errorField = emptyMap(), pesanError = null)
            }
            val hasil = if (logIdEdit != null) {
                repositoriLog.perbaruiLog(logIdEdit, request)
            } else {
                repositoriLog.buatLog(reportId, request)
            }

            when (hasil) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            pesanInfo = if (logIdEdit != null) {
                                "Log draf berhasil diperbarui."
                            } else {
                                "Log penanganan berhasil ditambahkan."
                            }
                        )
                    }
                    onBerhasil()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(
                            sedangMemproses = false,
                            errorField = hasil.errorField,
                            pesanError = if (hasil.errorField.isEmpty()) hasil.pesan else null
                        )
                    }
                }
            }
        }
    }

    fun hapusLog(logId: Int) {
        val state = _uiState.value
        val target = state.semuaLog.find { it.id == logId } ?: return
        if (state.sedangMemproses || !state.bolehEditAtauHapusLog(target)) return

        viewModelScope.launch {
            _uiState.update { it.copy(sedangMemproses = true, pesanError = null) }
            when (val hasil = repositoriLog.hapusLog(logId)) {
                is HasilApi.Sukses -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanInfo = "Log draf berhasil dihapus.")
                    }
                    muatLogSaja()
                }
                is HasilApi.Gagal -> {
                    _uiState.update {
                        it.copy(sedangMemproses = false, pesanError = hasil.pesan)
                    }
                }
            }
        }
    }

    fun bersihkanPesan() {
        _uiState.update { it.copy(pesanError = null, pesanInfo = null) }
    }
}