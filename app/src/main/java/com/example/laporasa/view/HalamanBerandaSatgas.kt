package com.example.laporasa.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.ChipStatus
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.viewmodel.BerandaViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanBerandaSatgas(
    inisialPengguna: String,
    sedangLogout: Boolean,
    onBukaAntrean: () -> Unit,
    onBukaKasusSaya: () -> Unit,
    onBukaDetailAduan: (Int) -> Unit,
    onBukaHotline: () -> Unit,
    onBukaArtikel: () -> Unit,
    onLogout: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var tampilDialogLogout by remember { mutableStateOf(false) }
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatRingkasan()
                } else {
                    sudahLewatiResumeAwal = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (tampilDialogLogout) {
        DialogKonfirmasi(
            judul = "Keluar dari Panel Satgas?",
            pesan = "Sesi aman Anda akan dicabut dari server dan perangkat ini.",
            labelKonfirmasi = "Keluar",
            berbahaya = true,
            sedangMemproses = sedangLogout,
            onKonfirmasi = {
                onLogout()
                tampilDialogLogout = false
            },
            onBatal = { tampilDialogLogout = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "LaporASA • Satgas") },
                actions = {
                    IconButton(onClick = { viewModel.muatRingkasan() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                    IconButton(
                        onClick = { tampilDialogLogout = true },
                        enabled = !sedangLogout
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Keluar"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.sedangMemuat,
            onRefresh = { viewModel.muatRingkasan() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.pesanError.isNullOrBlank() && uiState.daftarTerbaru.isEmpty() && !uiState.sedangMemuat) {
                TampilanError(
                    pesan = uiState.pesanError.orEmpty(),
                    onUlangi = { viewModel.muatRingkasan() }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                val kodeStaf = inisialPengguna.ifBlank { uiState.inisial }.ifBlank { "Staf" }
                                Text(
                                    text = "Panel Advokasi ($kodeStaf)",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Identitas pelapor ditampilkan sebagai inisial atau kode tiket untuk menjaga kerahasiaan korban.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (!uiState.pesanError.isNullOrBlank()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = uiState.pesanError.orEmpty(),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KartuStatistikBeranda(
                                label = "Antrean",
                                nilai = uiState.jumlahAntrean.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KartuStatistikBeranda(
                                label = "Kasus Saya",
                                nilai = uiState.jumlahKasusSaya.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KartuStatistikBeranda(
                                label = "Pesan Baru",
                                nilai = uiState.totalPesanBelumDibaca.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KartuStatistikBeranda(
                                label = "Selesai",
                                nilai = uiState.jumlahSelesai.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Manajemen Kasus & Direktori",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ItemMenuBeranda(
                                judul = "Antrean Aduan",
                                subjudul = "Laporan baru yang belum diklaim staf advokasi",
                                ikon = Icons.Default.Notifications,
                                onClick = onBukaAntrean
                            )
                            ItemMenuBeranda(
                                judul = "Kasus Saya",
                                subjudul = "Laporan aktif yang sedang Anda tangani",
                                ikon = Icons.Default.List,
                                badgeJumlah = uiState.totalPesanBelumDibaca,
                                onClick = onBukaKasusSaya
                            )
                            ItemMenuBeranda(
                                judul = "Kelola Kontak Darurat",
                                subjudul = "Tambah, ubah, dan hapus direktori hotline kampus",
                                ikon = Icons.Default.Call,
                                onClick = onBukaHotline
                            )
                            ItemMenuBeranda(
                                judul = "Kelola Artikel Edukasi",
                                subjudul = "Perbarui informasi regulasi, hak korban, dan alur",
                                ikon = Icons.Default.MenuBook,
                                onClick = onBukaArtikel
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Laporan Terkini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = onBukaAntrean) {
                                Text(text = "Buka Antrean")
                            }
                        }
                    }

                    if (uiState.daftarTerbaru.isEmpty() && !uiState.sedangMemuat) {
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Belum ada laporan yang masuk saat ini.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(uiState.daftarTerbaru, key = { it.id }) { aduan ->
                            val unread = uiState.unreadPerAduan[aduan.id] ?: 0
                            OutlinedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onBukaDetailAduan(aduan.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = aduan.ticket_code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ChipStatus(status = aduan.status)
                                    }
                                    Text(
                                        text = aduan.judul,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Aturan F4: selalu tampilkan inisial / kode tiket di sisi SATGAS_BEM
                                        Text(
                                            text = "${aduan.identitasPelaporUntukSatgas()} • ${
                                                FormatTanggal.formatTanggalTampilan(aduan.tanggal_kejadian)
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (unread > 0) {
                                            BadgeUnreadKecil(jumlah = unread)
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