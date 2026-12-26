package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.ChipStatus
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.DetailAduanViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanDetailAduan(
    onKembali: () -> Unit,
    onEditAduan: (Int) -> Unit,
    onBukaBukti: (Int) -> Unit,
    onBukaKonsultasi: (Int) -> Unit,
    onBukaLinimasa: (Int) -> Unit,
    onBukaBerkasLokal: () -> Unit,
    viewModel: DetailAduanViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }

    var dialogHapus by remember { mutableStateOf(false) }
    var dialogKlaim by remember { mutableStateOf(false) }
    var dialogUbahStatus by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatDetail()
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
        } else if (!err.isNullOrBlank() && uiState.aduan != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    if (dialogHapus) {
        DialogKonfirmasi(
            judul = "Batalkan Aduan?",
            pesan = "Aduan berstatus Menunggu Verifikasi ini akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.",
            labelKonfirmasi = "Ya, Batalkan",
            berbahaya = true,
            sedangMemproses = uiState.sedangMemproses,
            onKonfirmasi = {
                viewModel.hapusAduan {
                    dialogHapus = false
                    onKembali()
                }
            },
            onBatal = { dialogHapus = false }
        )
    }

    if (dialogKlaim) {
        DialogKonfirmasi(
            judul = "Klaim Kasus Ini?",
            pesan = "Setelah diklaim, status berubah menjadi Terverifikasi dan penanganan terkunci untuk akun Anda.",
            labelKonfirmasi = "Klaim Kasus",
            sedangMemproses = uiState.sedangMemproses,
            onKonfirmasi = {
                dialogKlaim = false
                viewModel.klaimAduan()
            },
            onBatal = { dialogKlaim = false }
        )
    }

    if (dialogUbahStatus) {
        val labelTujuan = StatusAduan.labelTampilan(uiState.statusDipilih)
        DialogKonfirmasi(
            judul = "Perbarui Status Kasus?",
            pesan = "Status aduan akan diubah menjadi \"$labelTujuan\" dan tercatat otomatis pada linimasa resmi.",
            labelKonfirmasi = "Perbarui Status",
            sedangMemproses = uiState.sedangMemproses,
            onKonfirmasi = {
                dialogUbahStatus = false
                viewModel.kirimUbahStatus()
            },
            onBatal = { dialogUbahStatus = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Detail Aduan") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.muatDetail() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                    // Aturan F3: tombol edit & batal hanya muncul untuk pemilik saat status submitted
                    if (uiState.bolehEditAtauBatal) {
                        uiState.aduan?.let { aduan ->
                            IconButton(
                                onClick = { onEditAduan(aduan.id) },
                                enabled = !uiState.sedangMemproses
                            ) {
                                Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit aduan")
                            }
                            IconButton(
                                onClick = { dialogHapus = true },
                                enabled = !uiState.sedangMemproses
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Batalkan aduan",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val aduan = uiState.aduan
        when {
            uiState.sedangMemuat && aduan == null -> {
                TampilanLoading(
                    modifier = Modifier.padding(innerPadding),
                    pesan = "Memuat detail aduan..."
                )
            }
            !uiState.pesanError.isNullOrBlank() && aduan == null -> {
                TampilanError(
                    modifier = Modifier.padding(innerPadding),
                    pesan = uiState.pesanError.orEmpty(),
                    onUlangi = { viewModel.muatDetail() }
                )
            }
            aduan != null -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = aduan.ticket_code,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    ChipStatus(status = aduan.status)
                                }
                                Text(
                                    text = aduan.judul,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                HorizontalDivider()
                                BarisInfoDetail("Kategori", aduan.kategori)
                                BarisInfoDetail(
                                    "Tanggal Kejadian",
                                    FormatTanggal.formatTanggalTampilan(aduan.tanggal_kejadian)
                                )
                                BarisInfoDetail("Lokasi Kejadian", aduan.lokasi_kejadian)
                                BarisInfoDetail("Pelapor", uiState.identitasPelaporTampil)
                                BarisInfoDetail(
                                    "Mode Anonim",
                                    if (aduan.is_anonymous) "Aktif" else "Tidak aktif"
                                )
                                BarisInfoDetail(
                                    "Staf Penangan",
                                    aduan.handler?.inisial?.takeIf { it.isNotBlank() } ?: "Belum diklaim"
                                )
                                BarisInfoDetail(
                                    "Waktu Kirim",
                                    FormatTanggal.formatWaktuTampilan(aduan.created_at)
                                )
                            }
                        }
                    }

                    item {
                        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Kronologi Kejadian",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = aduan.kronologi,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    // Aturan F5: simpan tanda terima tiket ke Berkas Lokal (untuk mahasiswa)
                    if (!uiState.isSatgas) {
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Tanda Terima Tiket",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Simpan salinan tanda terima laporan ini secara pribadi di perangkat Anda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { viewModel.simpanTandaTerimaTiket() },
                                            enabled = !uiState.sedangMemproses
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = "Simpan Lokal")
                                        }
                                        TextButton(onClick = onBukaBerkasLokal) {
                                            Text(text = "Lihat Berkas Lokal")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Aturan F4: aksi Klaim & Ubah Status khusus SATGAS_BEM
                    if (uiState.isSatgas) {
                        if (uiState.bolehKlaim) {
                            item {
                                Button(
                                    onClick = { dialogKlaim = true },
                                    enabled = !uiState.sedangMemproses,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Text(text = "Klaim Kasus Ini")
                                }
                            }
                        } else if (uiState.adalahPenangan) {
                            item {
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Ubah Status Penanganan",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (uiState.opsiStatusBerikutnya.isEmpty()) {
                                            Text(
                                                text = "Kasus sudah berada pada status akhir (${
                                                    StatusAduan.labelTampilan(aduan.status)
                                                }) dan tidak memiliki transisi lanjutan.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        } else {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                uiState.opsiStatusBerikutnya.forEach { opsi ->
                                                    FilterChip(
                                                        selected = uiState.statusDipilih == opsi,
                                                        onClick = { viewModel.pilihStatusTujuan(opsi) },
                                                        enabled = !uiState.sedangMemproses,
                                                        label = { Text(text = StatusAduan.labelTampilan(opsi)) }
                                                    )
                                                }
                                            }
                                            uiState.errorStatus["status"]?.let { pesan ->
                                                Text(
                                                    text = pesan,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            TextFieldValidasi(
                                                label = "Catatan Alasan Perubahan Status",
                                                value = uiState.catatanStatus,
                                                onValueChange = viewModel::ubahCatatanStatus,
                                                errorText = uiState.errorStatus["notes"],
                                                enabled = !uiState.sedangMemproses,
                                                singleLine = false,
                                                minLines = 2
                                            )
                                            Button(
                                                onClick = { dialogUbahStatus = true },
                                                enabled = !uiState.sedangMemproses,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(text = "Perbarui Status")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Layanan Kasus",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val jumlahBukti = aduan.evidences?.size
                            val subBukti = when {
                                uiState.isSatgas && jumlahBukti != null -> "Baca saja • $jumlahBukti berkas"
                                uiState.isSatgas -> "Baca saja"
                                jumlahBukti != null -> "Kelola & unggah bukti • $jumlahBukti berkas"
                                else -> "Kelola & unggah bukti digital"
                            }
                            ItemMenuBeranda(
                                judul = "Bukti Digital",
                                subjudul = subBukti,
                                ikon = Icons.Default.AttachFile,
                                onClick = { onBukaBukti(aduan.id) }
                            )
                            ItemMenuBeranda(
                                judul = "Ruang Konsultasi",
                                subjudul = "Komunikasi privat terkait kasus ini",
                                ikon = Icons.Default.Email,
                                badgeJumlah = uiState.jumlahPesanBelumDibaca,
                                onClick = { onBukaKonsultasi(aduan.id) }
                            )
                            ItemMenuBeranda(
                                judul = "Linimasa Penanganan",
                                subjudul = if (uiState.isSatgas) {
                                    "Catat perkembangan resmi atau draf internal"
                                } else {
                                    "Pantau riwayat tindakan resmi tim advokasi"
                                },
                                ikon = Icons.Default.DateRange,
                                onClick = { onBukaLinimasa(aduan.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarisInfoDetail(label: String, nilai: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = nilai,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.58f)
        )
    }
}