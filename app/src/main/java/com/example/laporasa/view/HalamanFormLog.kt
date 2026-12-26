package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.LinimasaViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormLog(
    onKembali: () -> Unit,
    onBerhasilSimpan: () -> Unit,
    viewModel: LinimasaViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var tampilDatePicker by remember { mutableStateOf(false) }
    var tampilTimePicker by remember { mutableStateOf(false) }

    if (tampilDatePicker) {
        val millisAwal = remember(uiState.tanggalJadwal) {
            uiState.tanggalJadwal
                ?.atStartOfDay(ZoneId.of("UTC"))
                ?.toInstant()
                ?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = millisAwal,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val hariDipilih = Instant.ofEpochMilli(utcTimeMillis)
                        .atZone(ZoneId.of("UTC"))
                        .toLocalDate()
                    return !hariDipilih.isBefore(FormatTanggal.tanggalHariIniWib())
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { tampilDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.pilihTanggalJadwalMillis(millis)
                        }
                        tampilDatePicker = false
                    }
                ) { Text(text = "Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { tampilDatePicker = false }) { Text(text = "Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (tampilTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = uiState.jamJadwal ?: 9,
            initialMinute = uiState.menitJadwal ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { tampilTimePicker = false },
            title = { Text(text = "Pilih Waktu Pendampingan") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.pilihWaktuJadwal(timeState.hour, timeState.minute)
                        tampilTimePicker = false
                    }
                ) { Text(text = "Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { tampilTimePicker = false }) { Text(text = "Batal") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = if (uiState.modeEdit) "Edit Draf Log" else "Tambah Log Penanganan") },
                navigationIcon = {
                    IconButton(
                        onClick = onKembali,
                        enabled = !uiState.sedangMemproses
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            uiState.sedangMemuat -> {
                TampilanLoading(
                    modifier = Modifier.padding(innerPadding),
                    pesan = "Memuat data log..."
                )
            }
            uiState.tidakDiizinkan -> {
                TampilanError(
                    modifier = Modifier.padding(innerPadding),
                    judul = "Akses Ditolak",
                    pesan = uiState.pesanError ?: "Anda tidak memiliki izin mengubah log ini.",
                    labelUlangi = "Kembali",
                    onUlangi = onKembali
                )
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!uiState.pesanError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = uiState.pesanError.orEmpty(),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    TextFieldValidasi(
                        label = "Ringkasan Tindakan",
                        value = uiState.actionTaken,
                        onValueChange = viewModel::ubahActionTaken,
                        errorText = uiState.errorField["action_taken"],
                        helperText = "${uiState.actionTaken.trim().length}/${Validator.MAKS_RINGKASAN_LOG} karakter",
                        enabled = !uiState.sedangMemproses
                    )

                    TextFieldValidasi(
                        label = "Catatan Penanganan",
                        value = uiState.notes,
                        onValueChange = viewModel::ubahNotes,
                        errorText = uiState.errorField["notes"],
                        enabled = !uiState.sedangMemproses,
                        singleLine = false,
                        minLines = 4
                    )

                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Jadwal Pendampingan (Opsional)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (uiState.tanggalJadwal != null) {
                                    IconButton(
                                        onClick = { viewModel.hapusJadwal() },
                                        enabled = !uiState.sedangMemproses,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Hapus jadwal",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { tampilDatePicker = true },
                                    enabled = !uiState.sedangMemproses,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = uiState.tanggalJadwal?.let {
                                            FormatTanggal.formatTanggalTampilan(FormatTanggal.keTanggalApi(it))
                                        } ?: "Pilih Tanggal"
                                    )
                                }
                                OutlinedButton(
                                    onClick = { tampilTimePicker = true },
                                    enabled = !uiState.sedangMemproses && uiState.tanggalJadwal != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val teksJam = if (uiState.jamJadwal != null && uiState.menitJadwal != null) {
                                        String.format(
                                            Locale.ROOT,
                                            "%02d:%02d WIB",
                                            uiState.jamJadwal,
                                            uiState.menitJadwal
                                        )
                                    } else {
                                        "Pilih Jam"
                                    }
                                    Text(text = teksJam)
                                }
                            }

                            val errJadwal = uiState.errorField["next_schedule"]
                            if (!errJadwal.isNullOrBlank()) {
                                Text(
                                    text = errJadwal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    text = "Pilih tanggal terlebih dahulu. Jadwal tidak boleh pada waktu yang sudah lewat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Simpan sebagai Draf",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Draf masih bisa diedit atau dihapus. Jika dinonaktifkan, log bersifat permanen dan terlihat oleh pelapor.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.simpanSebagaiDraf,
                                onCheckedChange = viewModel::ubahSimpanSebagaiDraf,
                                enabled = !uiState.sedangMemproses
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { viewModel.simpanLog(onBerhasilSimpan) },
                        enabled = !uiState.sedangMemproses,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (uiState.sedangMemproses) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Menyimpan...")
                        } else {
                            Text(
                                text = when {
                                    uiState.simpanSebagaiDraf -> "Simpan Draf"
                                    uiState.modeEdit -> "Terbitkan Log Resmi"
                                    else -> "Simpan Log Resmi"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}