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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.StatusAduan
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.ChipStatus
import com.example.laporasa.view.komponen.KomponenSearchBar
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.DaftarAduanViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import com.example.laporasa.viewmodel.TabDaftarAduan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanDaftarAduan(
    onKembali: () -> Unit,
    onBukaDetail: (Int) -> Unit,
    onTambahAduan: () -> Unit,
    tabAwal: TabDaftarAduan? = null,
    viewModel: DaftarAduanViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }

    LaunchedEffect(tabAwal) {
        if (tabAwal != null) {
            viewModel.pilihTab(tabAwal)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatUlang()
                } else {
                    sudahLewatiResumeAwal = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = if (uiState.isSatgas) "Manajemen Aduan" else "Daftar Aduan")
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.muatUlang() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        floatingActionButton = {
            if (!uiState.isSatgas) {
                FloatingActionButton(onClick = onTambahAduan) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Buat aduan baru")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isSatgas) {
                val selectedIndex = if (uiState.tabAktif == TabDaftarAduan.ANTREAN) 0 else 1
                TabRow(selectedTabIndex = selectedIndex) {
                    Tab(
                        selected = selectedIndex == 0,
                        onClick = { viewModel.pilihTab(TabDaftarAduan.ANTREAN) },
                        text = { Text(text = "Antrean") }
                    )
                    Tab(
                        selected = selectedIndex == 1,
                        onClick = { viewModel.pilihTab(TabDaftarAduan.KASUS_SAYA) },
                        text = { Text(text = "Kasus Saya") }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KomponenSearchBar(
                    query = uiState.query,
                    onQueryChange = viewModel::ubahQuery,
                    placeholder = "Cari tiket, judul, kategori, lokasi...",
                    onCari = { viewModel.cariSekarang() }
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.filterStatus == null,
                            onClick = { viewModel.pilihFilterStatus(null) },
                            label = { Text(text = "Semua") }
                        )
                    }
                    items(StatusAduan.SEMUA_STATUS) { status ->
                        FilterChip(
                            selected = uiState.filterStatus == status,
                            onClick = { viewModel.pilihFilterStatus(status) },
                            label = { Text(text = StatusAduan.labelTampilan(status)) }
                        )
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.sedangMemuat && uiState.semuaAduan.isNotEmpty(),
                onRefresh = { viewModel.muatUlang() },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    uiState.sedangMemuat && uiState.semuaAduan.isEmpty() -> {
                        TampilanLoading(pesan = "Memuat daftar aduan...")
                    }
                    !uiState.pesanError.isNullOrBlank() && uiState.semuaAduan.isEmpty() -> {
                        TampilanError(
                            pesan = uiState.pesanError.orEmpty(),
                            onUlangi = { viewModel.muatUlang() }
                        )
                    }
                    uiState.daftarDitampilkan.isEmpty() -> {
                        val adaFilter = uiState.query.isNotBlank() || uiState.filterStatus != null
                        val judulKosong = when {
                            uiState.isSatgas && uiState.tabAktif == TabDaftarAduan.ANTREAN ->
                                "Antrean kosong"
                            uiState.isSatgas ->
                                "Belum ada kasus yang Anda tangani"
                            else ->
                                "Belum ada aduan"
                        }
                        val deskripsiKosong = when {
                            uiState.bisaMuatLagi ->
                                "Tidak ada kecocokan di halaman yang sudah dimuat. Coba muat halaman berikutnya."
                            adaFilter ->
                                "Coba ubah kata kunci pencarian atau filter status."
                            uiState.isSatgas && uiState.tabAktif == TabDaftarAduan.ANTREAN ->
                                "Semua laporan yang masuk sudah ditangani atau belum ada laporan baru."
                            uiState.isSatgas ->
                                "Klaim laporan dari tab Antrean untuk mulai melakukan pendampingan."
                            else ->
                                "Jika Anda mengalami atau menyaksikan pelecehan seksual, silakan ajukan laporan."
                        }
                        val labelAksi = when {
                            uiState.bisaMuatLagi -> "Muat Halaman Berikutnya"
                            !uiState.isSatgas && !adaFilter -> "Buat Aduan Baru"
                            else -> null
                        }
                        val onAksi: (() -> Unit)? = when {
                            uiState.bisaMuatLagi -> { { viewModel.muatHalamanBerikutnya() } }
                            !uiState.isSatgas && !adaFilter -> onTambahAduan
                            else -> null
                        }
                        TampilanKosong(
                            judul = judulKosong,
                            deskripsi = deskripsiKosong,
                            ikon = Icons.Default.List,
                            labelAksi = labelAksi,
                            onAksi = onAksi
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

                            items(uiState.daftarDitampilkan, key = { it.id }) { aduan ->
                                val unread = uiState.unreadPerAduan[aduan.id] ?: 0
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onBukaDetail(aduan.id) }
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
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${aduan.kategori} • ${
                                                FormatTanggal.formatTanggalTampilan(aduan.tanggal_kejadian)
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = aduan.lokasi_kejadian,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (uiState.isSatgas) {
                                                Text(
                                                    text = aduan.identitasPelaporUntukSatgas(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            } else {
                                                Text(
                                                    text = if (aduan.is_anonymous) "Anonim" else "Identitas terbuka",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (unread > 0) {
                                                BadgeUnreadKecil(jumlah = unread)
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Halaman ${uiState.halamanSaatIni} dari ${uiState.totalHalaman} (${uiState.totalData} aduan)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (uiState.bisaMuatLagi) {
                                        OutlinedButton(
                                            onClick = { viewModel.muatHalamanBerikutnya() },
                                            enabled = !uiState.sedangMuatLagi,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (uiState.sedangMuatLagi) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(text = "Memuat...")
                                            } else {
                                                Text(text = "Muat Lebih Banyak")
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