package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataLog
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.KomponenSearchBar
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.FilterStatusLog
import com.example.laporasa.viewmodel.LinimasaViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanLinimasa(
    onKembali: () -> Unit,
    onTambahLog: (Int) -> Unit,
    onEditLog: (Int, Int) -> Unit,
    viewModel: LinimasaViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }
    var tampilDatePickerFilter by remember { mutableStateOf(false) }
    var logAkanDihapus by remember { mutableStateOf<DataLog?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatLogSaja()
                } else {
                    sudahLewatiResumeAwal = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.pesanInfo, uiState.pesanError) {
        val info = uiState.pesanInfo
        val err = uiState.pesanError
        if (!info.isNullOrBlank()) {
            snackbarHostState.showSnackbar(info)
            viewModel.bersihkanPesan()
        } else if (!err.isNullOrBlank() && uiState.semuaLog.isNotEmpty()) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    if (tampilDatePickerFilter) {
        val hariIni = remember { FormatTanggal.tanggalHariIniWib() }
        val rentangTahunLinimasa = remember(hariIni.year) {
            Validator.TAHUN_MIN_KEJADIAN..(hariIni.year + 1)
        }
        val millisAwal = remember(uiState.filterTanggal, rentangTahunLinimasa) {
            FormatTanggal.parseTanggalApi(uiState.filterTanggal)
                ?.takeIf { it.year in rentangTahunLinimasa }
                ?.atStartOfDay(ZoneId.of("UTC"))
                ?.toInstant()
                ?.toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = millisAwal,
            yearRange = rentangTahunLinimasa,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val hariDipilih = Instant.ofEpochMilli(utcTimeMillis)
                        .atZone(ZoneId.of("UTC"))
                        .toLocalDate()
                    return hariDipilih.year in rentangTahunLinimasa
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in rentangTahunLinimasa
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { tampilDatePickerFilter = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.pilihFilterTanggalMillis(datePickerState.selectedDateMillis)
                        tampilDatePickerFilter = false
                    }
                ) { Text(text = "Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { tampilDatePickerFilter = false }) { Text(text = "Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    logAkanDihapus?.let { target ->
        DialogKonfirmasi(
            judul = "Hapus Draf Log?",
            pesan = "Draf tindakan \"${target.action_taken}\" akan dihapus permanen.",
            labelKonfirmasi = "Ya, Hapus",
            berbahaya = true,
            sedangMemproses = uiState.sedangMemproses,
            onKonfirmasi = {
                viewModel.hapusLog(target.id)
                logAkanDihapus = null
            },
            onBatal = { logAkanDihapus = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Linimasa Penanganan") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.muatSemua() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        floatingActionButton = {
            // Aturan F7: buat log hanya boleh oleh penangan kasus
            if (uiState.bolehBuatLog) {
                FloatingActionButton(onClick = { onTambahLog(uiState.reportId) }) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah log")
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KomponenSearchBar(
                    query = uiState.query,
                    onQueryChange = viewModel::ubahQuery,
                    placeholder = "Cari tindakan atau catatan...",
                    onCari = { viewModel.muatLogSaja() }
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = uiState.filterTanggal != null,
                            onClick = { tampilDatePickerFilter = true },
                            label = {
                                Text(
                                    text = uiState.filterTanggal?.let {
                                        FormatTanggal.formatTanggalTampilan(it)
                                    } ?: "Filter Tanggal"
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (uiState.filterTanggal != null) {
                        item {
                            IconButton(
                                onClick = { viewModel.pilihFilterTanggalMillis(null) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Hapus filter tanggal",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    item {
                        FilterChip(
                            selected = uiState.filterStatusLog == FilterStatusLog.SEMUA,
                            onClick = { viewModel.pilihFilterStatusLog(FilterStatusLog.SEMUA) },
                            label = { Text(text = "Semua") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = uiState.filterStatusLog == FilterStatusLog.RESMI,
                            onClick = { viewModel.pilihFilterStatusLog(FilterStatusLog.RESMI) },
                            label = { Text(text = "Resmi") }
                        )
                    }
                    if (uiState.isSatgas) {
                        item {
                            FilterChip(
                                selected = uiState.filterStatusLog == FilterStatusLog.DRAF,
                                onClick = { viewModel.pilihFilterStatusLog(FilterStatusLog.DRAF) },
                                label = { Text(text = "Draf") }
                            )
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.sedangMemuat && uiState.semuaLog.isNotEmpty(),
                onRefresh = { viewModel.muatLogSaja() },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    uiState.sedangMemuat && uiState.semuaLog.isEmpty() -> {
                        TampilanLoading(pesan = "Memuat linimasa...")
                    }
                    !uiState.pesanError.isNullOrBlank() && uiState.semuaLog.isEmpty() -> {
                        TampilanError(
                            pesan = uiState.pesanError.orEmpty(),
                            onUlangi = { viewModel.muatSemua() }
                        )
                    }
                    uiState.daftarDitampilkan.isEmpty() -> {
                        TampilanKosong(
                            judul = "Belum ada catatan linimasa",
                            deskripsi = if (uiState.query.isNotBlank() ||
                                uiState.filterTanggal != null ||
                                uiState.filterStatusLog != FilterStatusLog.SEMUA
                            ) {
                                "Coba ubah kata kunci atau filter tanggal/status log."
                            } else {
                                "Riwayat tindakan penanganan akan tampil di sini."
                            },
                            ikon = Icons.Default.DateRange
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.daftarDitampilkan, key = { it.id }) { log ->
                                val bolehKelolaLog = uiState.bolehEditAtauHapusLog(log)
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (log.is_draft) {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                }
                                            ) {
                                                Text(
                                                    text = if (log.is_draft) "Draf Internal" else "Log Resmi",
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (log.is_draft) {
                                                        MaterialTheme.colorScheme.onTertiaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    }
                                                )
                                            }
                                            Text(
                                                text = FormatTanggal.formatWaktuTampilan(log.created_at),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Text(
                                            text = log.action_taken,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        Text(
                                            text = log.notes?.takeIf { it.isNotBlank() } ?: "-",
                                            style = MaterialTheme.typography.bodyMedium
                                        )

                                        if (!log.next_schedule.isNullOrBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Schedule,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "Jadwal pendampingan: ${
                                                        FormatTanggal.formatWaktuTampilan(log.next_schedule)
                                                    }",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Text(
                                            text = "Dicatat oleh: ${
                                                log.handler?.inisial?.takeIf { it.isNotBlank() } ?: "Tim Advokasi"
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        // Aturan F7: edit & hapus hanya untuk draf buatan sendiri
                                        if (bolehKelolaLog) {
                                            HorizontalDivider()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = { onEditLog(uiState.reportId, log.id) },
                                                    enabled = !uiState.sedangMemproses
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "Edit Draf")
                                                }
                                                TextButton(
                                                    onClick = { logAkanDihapus = log },
                                                    enabled = !uiState.sedangMemproses
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Hapus",
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}