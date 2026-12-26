package com.example.laporasa.view

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataBerkasLokal
import com.example.laporasa.repositori.FileStorageHelper
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.BerkasLokalViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import kotlinx.coroutines.launch
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanBerkasLokal(
    onKembali: () -> Unit,
    viewModel: BerkasLokalViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }
    var berkasAkanDihapus by remember { mutableStateOf<DataBerkasLokal?>(null) }

    val pemilihCadangan = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.simpanSalinanDariUri(uri)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sudahLewatiResumeAwal) {
                    viewModel.muatBerkas()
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
        } else if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    berkasAkanDihapus?.let { target ->
        DialogKonfirmasi(
            judul = "Hapus Berkas Lokal?",
            pesan = "Salinan \"${target.namaFile}\" akan dihapus dari perangkat Anda. Salinan di server (jika ada) tidak ikut terhapus.",
            labelKonfirmasi = "Ya, Hapus",
            berbahaya = true,
            sedangMemproses = uiState.sedangMemproses,
            onKonfirmasi = {
                viewModel.hapusBerkas(target.pathAbsolut)
                berkasAkanDihapus = null
            },
            onBatal = { berkasAkanDihapus = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Berkas Lokal") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.muatBerkas() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (!uiState.sedangMemproses) {
                        pemilihCadangan.launch(arrayOf("*/*"))
                    }
                }
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Simpan salinan bukti")
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = uiState.filterKategori == null,
                        onClick = { viewModel.pilihFilterKategori(null) },
                        label = { Text(text = "Semua") }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.filterKategori == FileStorageHelper.KATEGORI_BUKTI,
                        onClick = { viewModel.pilihFilterKategori(FileStorageHelper.KATEGORI_BUKTI) },
                        label = { Text(text = FileStorageHelper.KATEGORI_BUKTI) }
                    )
                }
                item {
                    FilterChip(
                        selected = uiState.filterKategori == FileStorageHelper.KATEGORI_TANDA_TERIMA,
                        onClick = { viewModel.pilihFilterKategori(FileStorageHelper.KATEGORI_TANDA_TERIMA) },
                        label = { Text(text = FileStorageHelper.KATEGORI_TANDA_TERIMA) }
                    )
                }
            }

            when {
                uiState.sedangMemuat -> {
                    TampilanLoading(pesan = "Membaca berkas lokal...")
                }
                uiState.daftarDitampilkan.isEmpty() -> {
                    TampilanKosong(
                        judul = "Belum ada berkas tersimpan",
                        deskripsi = "Simpan tanda terima tiket dari Detail Aduan atau salinan bukti digital agar mudah dibuka kembali secara luring.",
                        ikon = Icons.Default.FolderOpen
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
                        items(uiState.daftarDitampilkan, key = { it.pathAbsolut }) { berkas ->
                            val waktuString = remember(berkas.terakhirDiubahMillis) {
                                FormatTanggal.formatWaktuTampilan(
                                    Instant.ofEpochMilli(berkas.terakhirDiubahMillis)
                                        .atZone(FormatTanggal.ZONA_WIB)
                                        .toOffsetDateTime()
                                        .toString()
                                )
                            }
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = berkas.namaFile,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${FormatTanggal.formatUkuranBerkas(berkas.ukuranByte)} • $waktuString",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = berkas.kategori,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }

                                    HorizontalDivider()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                val intent = viewModel.buatIntentBuka(berkas)
                                                if (intent == null) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            "Berkas tidak ditemukan di penyimpanan perangkat."
                                                        )
                                                    }
                                                } else {
                                                    try {
                                                        context.startActivity(intent)
                                                    } catch (_: ActivityNotFoundException) {
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                "Tidak ada aplikasi yang dapat membuka tipe berkas ini."
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            enabled = !uiState.sedangMemproses
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(text = "Buka")
                                        }
                                        TextButton(
                                            onClick = { berkasAkanDihapus = berkas },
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