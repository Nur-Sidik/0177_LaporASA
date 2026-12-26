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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.vector.ImageVector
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
fun HalamanBerandaMahasiswa(
    inisialPengguna: String,
    sedangLogout: Boolean,
    onBukaDaftarAduan: () -> Unit,
    onBuatAduan: () -> Unit,
    onBukaDetailAduan: (Int) -> Unit,
    onBukaHotline: () -> Unit,
    onBukaArtikel: () -> Unit,
    onBukaBerkasLokal: () -> Unit,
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
            judul = "Keluar dari LaporASA?",
            pesan = "Sesi aman Anda pada perangkat ini akan dihapus. Anda dapat masuk kembali kapan saja.",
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
                title = { Text(text = "LaporASA") },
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
                                val namaTampil = inisialPengguna.ifBlank { uiState.inisial }.ifBlank { "Sahabat" }
                                Text(
                                    text = "Halo, $namaTampil",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Anda tidak sendiri. Laporan Anda ditangani secara rahasia oleh tim advokasi.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = onBuatAduan) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Buat Aduan Baru")
                                }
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
                                label = "Total",
                                nilai = uiState.totalAduan.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KartuStatistikBeranda(
                                label = "Menunggu",
                                nilai = uiState.jumlahMenunggu.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KartuStatistikBeranda(
                                label = "Diproses",
                                nilai = uiState.jumlahDiproses.toString(),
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
                            text = "Menu Layanan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ItemMenuBeranda(
                                judul = "Daftar Aduan Saya",
                                subjudul = "Pantau status, bukti, konsultasi, dan linimasa",
                                ikon = Icons.Default.List,
                                badgeJumlah = uiState.totalPesanBelumDibaca,
                                onClick = onBukaDaftarAduan
                            )
                            ItemMenuBeranda(
                                judul = "Kontak Darurat",
                                subjudul = "Hubungi layanan keamanan, medis, advokasi, dan konseling",
                                ikon = Icons.Default.Call,
                                onClick = onBukaHotline
                            )
                            ItemMenuBeranda(
                                judul = "Edukasi & Hak Korban",
                                subjudul = "Baca regulasi, hak korban, dan alur pelaporan",
                                ikon = Icons.Default.MenuBook,
                                onClick = onBukaArtikel
                            )
                            ItemMenuBeranda(
                                judul = "Berkas Lokal",
                                subjudul = "Akses salinan bukti dan tanda terima tiket di perangkat",
                                ikon = Icons.Default.AttachFile,
                                onClick = onBukaBerkasLokal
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
                                text = "Aduan Terbaru",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = onBukaDaftarAduan) {
                                Text(text = "Lihat Semua")
                            }
                        }
                    }

                    if (uiState.daftarTerbaru.isEmpty() && !uiState.sedangMemuat) {
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Belum ada aduan yang dikirim. Bila Anda membutuhkan bantuan, gunakan tombol Buat Aduan Baru atau Kontak Darurat.",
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
                                        Text(
                                            text = FormatTanggal.formatTanggalTampilan(aduan.tanggal_kejadian),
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

@Composable
internal fun KartuStatistikBeranda(
    label: String,
    nilai: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = nilai,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ItemMenuBeranda(
    judul: String,
    subjudul: String,
    ikon: ImageVector,
    onClick: () -> Unit,
    badgeJumlah: Int = 0
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = ikon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = judul,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subjudul,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badgeJumlah > 0) {
                BadgeUnreadKecil(jumlah = badgeJumlah)
            }
        }
    }
}

@Composable
internal fun BadgeUnreadKecil(jumlah: Int) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.error
    ) {
        Text(
            text = if (jumlah > 99) "99+" else "$jumlah baru",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onError,
            fontWeight = FontWeight.SemiBold
        )
    }
}