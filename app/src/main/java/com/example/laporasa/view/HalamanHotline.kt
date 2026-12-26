package com.example.laporasa.view

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataHotline
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.KomponenSearchBar
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.HotlineViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanHotline(
    onKembali: () -> Unit,
    onTambahHotline: () -> Unit,
    onEditHotline: (Int) -> Unit,
    viewModel: HotlineViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }
    var hotlineAkanDihapus by remember { mutableStateOf<DataHotline?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatHotline()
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
        } else if (!err.isNullOrBlank() && uiState.daftarHotline.isNotEmpty()) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    hotlineAkanDihapus?.let { target ->
        DialogKonfirmasi(
            judul = "Hapus Kontak Darurat?",
            pesan = "Unit \"${target.unit_name}\" akan dihapus dari direktori layanan.",
            labelKonfirmasi = "Ya, Hapus",
            berbahaya = true,
            sedangMemproses = uiState.sedangMengirim,
            onKonfirmasi = {
                viewModel.hapusHotline(target.id)
                hotlineAkanDihapus = null
            },
            onBatal = { hotlineAkanDihapus = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Kontak Darurat") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.muatHotline() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        floatingActionButton = {
            // Aturan F8: tambah/edit/hapus hanya SATGAS_BEM
            if (uiState.bolehKelola) {
                FloatingActionButton(onClick = onTambahHotline) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Tambah hotline")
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
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                KomponenSearchBar(
                    query = uiState.query,
                    onQueryChange = viewModel::ubahQuery,
                    placeholder = "Cari unit atau kategori layanan...",
                    onCari = { viewModel.muatHotline() }
                )
            }

            PullToRefreshBox(
                isRefreshing = uiState.sedangMemuat && uiState.daftarHotline.isNotEmpty(),
                onRefresh = { viewModel.muatHotline() },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    uiState.sedangMemuat && uiState.daftarHotline.isEmpty() -> {
                        TampilanLoading(pesan = "Memuat kontak darurat...")
                    }
                    !uiState.pesanError.isNullOrBlank() && uiState.daftarHotline.isEmpty() -> {
                        TampilanError(
                            pesan = uiState.pesanError.orEmpty(),
                            onUlangi = { viewModel.muatHotline() }
                        )
                    }
                    uiState.daftarHotline.isEmpty() -> {
                        TampilanKosong(
                            judul = "Belum ada kontak darurat",
                            deskripsi = if (uiState.query.isNotBlank()) {
                                "Tidak ditemukan kontak yang sesuai dengan pencarian."
                            } else {
                                "Daftar layanan keamanan, medis, advokasi, dan konseling akan tampil di sini."
                            },
                            ikon = Icons.Default.Call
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
                            items(uiState.daftarHotline, key = { it.id }) { hotline ->
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = hotline.kategori,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text(
                                            text = hotline.unit_name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = hotline.operational_hours,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                // Aturan F8: ketuk nomor membuka dialer (ACTION_DIAL)
                                                val dialIntent = Intent(
                                                    Intent.ACTION_DIAL,
                                                    Uri.parse("tel:${Uri.encode(hotline.phone_number)}")
                                                )
                                                try {
                                                    context.startActivity(dialIntent)
                                                } catch (_: ActivityNotFoundException) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            "Aplikasi telepon tidak tersedia pada perangkat ini."
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = hotline.phone_number)
                                        }

                                        if (uiState.bolehKelola) {
                                            HorizontalDivider()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(
                                                    onClick = { onEditHotline(hotline.id) },
                                                    enabled = !uiState.sedangMengirim
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(text = "Edit")
                                                }
                                                TextButton(
                                                    onClick = { hotlineAkanDihapus = hotline },
                                                    enabled = !uiState.sedangMengirim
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