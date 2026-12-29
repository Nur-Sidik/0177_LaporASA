package com.example.laporasa.view

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataAduan
import com.example.laporasa.modeldata.KategoriAduan
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.FormAduanViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormAduan(
    onKembali: () -> Unit,
    onBerhasilSimpan: (DataAduan, Boolean) -> Unit,
    viewModel: FormAduanViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var tampilDatePicker by remember { mutableStateOf(false) }

    val interaksiTanggal = remember { MutableInteractionSource() }
    LaunchedEffect(interaksiTanggal) {
        interaksiTanggal.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release && !uiState.sedangMengirim) {
                tampilDatePicker = true
            }
        }
    }

    if (tampilDatePicker) {
        val hariIni = remember { FormatTanggal.tanggalHariIniWib() }
        val rentangTahunAduan = remember(hariIni.year) {
            Validator.TAHUN_MIN_KEJADIAN..hariIni.year
        }
        val millisAwal = remember(uiState.tanggalKejadian, rentangTahunAduan) {
            FormatTanggal.parseTanggalApi(uiState.tanggalKejadian)
                ?.takeIf { it.year in rentangTahunAduan }
                ?.atStartOfDay(ZoneId.of("UTC"))
                ?.toInstant()
                ?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = millisAwal,
            yearRange = rentangTahunAduan,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val hariDipilih = Instant.ofEpochMilli(utcTimeMillis)
                        .atZone(ZoneId.of("UTC"))
                        .toLocalDate()
                    return hariDipilih.year in rentangTahunAduan &&
                            !hariDipilih.isAfter(hariIni)
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in rentangTahunAduan
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { tampilDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.pilihTanggalMillis(millis)
                        }
                        tampilDatePicker = false
                    }
                ) {
                    Text(text = "Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { tampilDatePicker = false }) {
                    Text(text = "Batal")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = if (uiState.modeEdit) "Edit Aduan" else "Buat Aduan Baru")
                },
                navigationIcon = {
                    IconButton(
                        onClick = onKembali,
                        enabled = !uiState.sedangMengirim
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
                    pesan = "Memuat data aduan..."
                )
            }
            uiState.tidakDiizinkan -> {
                TampilanError(
                    modifier = Modifier.padding(innerPadding),
                    judul = "Tidak Dapat Diubah",
                    pesan = uiState.pesanError ?: "Aduan ini sudah tidak dapat diedit.",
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
                    Text(
                        text = "Ceritakan kejadian sesuai kenyamanan Anda. Anda dapat memilih menyamarkan identitas pada laporan ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
                        label = "Judul Aduan",
                        value = uiState.judul,
                        onValueChange = viewModel::ubahJudul,
                        errorText = uiState.errorField["judul"],
                        helperText = "${uiState.judul.trim().length}/${Validator.MAKS_JUDUL_ADUAN} karakter",
                        enabled = !uiState.sedangMengirim
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kategori Aduan",
                            style = MaterialTheme.typography.labelLarge
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KategoriAduan.DAFTAR) { kat ->
                                FilterChip(
                                    selected = uiState.kategori == kat,
                                    onClick = { viewModel.ubahKategori(kat) },
                                    enabled = !uiState.sedangMengirim,
                                    label = { Text(text = kat) }
                                )
                            }
                        }
                        uiState.errorField["kategori"]?.let { errKat ->
                            Text(
                                text = errKat,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    val errorTanggal = uiState.errorField["tanggal_kejadian"]
                    OutlinedTextField(
                        value = if (uiState.tanggalKejadian.isNotBlank()) {
                            "${FormatTanggal.formatTanggalTampilan(uiState.tanggalKejadian)} (${uiState.tanggalKejadian})"
                        } else {
                            ""
                        },
                        onValueChange = {},
                        readOnly = true,
                        enabled = !uiState.sedangMengirim,
                        interactionSource = interaksiTanggal,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = "Tanggal Kejadian") },
                        placeholder = { Text(text = "Pilih tanggal kejadian") },
                        isError = !errorTanggal.isNullOrBlank(),
                        trailingIcon = {
                            IconButton(
                                onClick = { tampilDatePicker = true },
                                enabled = !uiState.sedangMengirim
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Pilih tanggal"
                                )
                            }
                        },
                        supportingText = {
                            if (!errorTanggal.isNullOrBlank()) {
                                Text(
                                    text = errorTanggal,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                Text(
                                    text = "Rentang ${Validator.TAHUN_MIN_KEJADIAN}–${FormatTanggal.tanggalHariIniWib().year}, tidak boleh tanggal masa depan"
                                )
                            }
                        }
                    )

                    TextFieldValidasi(
                        label = "Lokasi Kejadian",
                        value = uiState.lokasiKejadian,
                        onValueChange = viewModel::ubahLokasi,
                        errorText = uiState.errorField["lokasi_kejadian"],
                        helperText = "${uiState.lokasiKejadian.trim().length}/${Validator.MAKS_LOKASI_ADUAN} karakter",
                        enabled = !uiState.sedangMengirim
                    )

                    TextFieldValidasi(
                        label = "Kronologi Kejadian",
                        value = uiState.kronologi,
                        onValueChange = viewModel::ubahKronologi,
                        errorText = uiState.errorField["kronologi"],
                        helperText = "${uiState.jumlahByteKronologi}/${Validator.MAKS_KRONOLOGI_BYTE} byte UTF-8",
                        enabled = !uiState.sedangMengirim,
                        singleLine = false,
                        minLines = 5
                    )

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
                                    text = "Kirim sebagai Anonim",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Jika aktif, staf advokasi hanya melihat inisial dan kode tiket Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.isAnonymous,
                                onCheckedChange = viewModel::ubahModeAnonim,
                                enabled = !uiState.sedangMengirim
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            viewModel.simpan { aduan ->
                                onBerhasilSimpan(aduan, uiState.modeEdit)
                            }
                        },
                        enabled = !uiState.sedangMengirim,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (uiState.sedangMengirim) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Menyimpan...")
                        } else {
                            Text(text = if (uiState.modeEdit) "Simpan Perubahan" else "Kirim Aduan")
                        }
                    }
                }
            }
        }
    }
}