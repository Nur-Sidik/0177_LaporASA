package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataPesan
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.KomponenSearchBar
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.KonsultasiViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel
import com.example.laporasa.viewmodel.PesanGagalLokal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanKonsultasi(
    onKembali: () -> Unit,
    onBukaHotline: () -> Unit,
    viewModel: KonsultasiViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    var pesanAkanDitarik by remember { mutableStateOf<DataPesan?>(null) }
    var sudahLewatiResumeAwal by remember { mutableStateOf(false) }

    // Aturan F6: polling 3 detik hanya berjalan saat layar aktif (ON_RESUME..ON_PAUSE)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (sudahLewatiResumeAwal) {
                        viewModel.muatUlangPenuh(tampilkanLoading = false)
                    } else {
                        sudahLewatiResumeAwal = true
                    }
                    viewModel.mulaiPolling()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.hentikanPolling()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.hentikanPolling()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.pesanInfo, uiState.pesanError) {
        val info = uiState.pesanInfo
        val err = uiState.pesanError
        if (!info.isNullOrBlank()) {
            snackbarHostState.showSnackbar(info)
            viewModel.bersihkanPesan()
        } else if (!err.isNullOrBlank() && (uiState.daftarPesan.isNotEmpty() || uiState.aduan != null)) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    val totalItemDaftar = uiState.daftarTampil.size +
            if (uiState.hasilPencarian == null) uiState.pesanGagalList.size else 0
    LaunchedEffect(totalItemDaftar, uiState.hasilPencarian == null) {
        if (uiState.hasilPencarian == null && totalItemDaftar > 0) {
            listState.animateScrollToItem(totalItemDaftar - 1)
        }
    }

    pesanAkanDitarik?.let { target ->
        DialogKonfirmasi(
            judul = "Tarik Pesan?",
            pesan = "Pesan ini akan ditandai telah ditarik dan tidak lagi terlihat isinya oleh penerima.",
            labelKonfirmasi = "Ya, Tarik",
            berbahaya = true,
            sedangMemproses = uiState.sedangMenarik,
            onKonfirmasi = {
                viewModel.tarikPesan(target.id)
                pesanAkanDitarik = null
            },
            onBatal = { pesanAkanDitarik = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Ruang Konsultasi")
                        uiState.aduan?.ticket_code?.let { tiket ->
                            Text(
                                text = tiket,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                    IconButton(onClick = { viewModel.muatUlangPenuh(tampilkanLoading = true) }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                tonalElevation = 2.dp
            ) {
                val alasanKunci = uiState.alasanTerkunci
                if (!alasanKunci.isNullOrBlank()) {
                    Text(
                        text = alasanKunci,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.draftPesan,
                            onValueChange = viewModel::ubahDraftPesan,
                            modifier = Modifier.weight(1f),
                            enabled = uiState.bolehKirim && !uiState.sedangMengirim,
                            placeholder = { Text(text = "Tulis pesan konsultasi...") },
                            isError = !uiState.errorDraft.isNullOrBlank(),
                            supportingText = uiState.errorDraft?.let { err ->
                                { Text(text = err, color = MaterialTheme.colorScheme.error) }
                            },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = { viewModel.kirimPesan() }
                            )
                        )
                        FilledIconButton(
                            onClick = { viewModel.kirimPesan() },
                            enabled = uiState.bolehKirim &&
                                    !uiState.sedangMengirim &&
                                    uiState.draftPesan.trim().isNotEmpty(),
                            modifier = Modifier.size(48.dp)
                        ) {
                            if (uiState.sedangMengirim) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Kirim pesan"
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                KomponenSearchBar(
                    query = uiState.query,
                    onQueryChange = viewModel::ubahQuery,
                    placeholder = "Cari riwayat pesan..."
                )
            }

            PullToRefreshBox(
                isRefreshing = uiState.sedangMemuat && uiState.daftarPesan.isNotEmpty(),
                onRefresh = { viewModel.muatUlangPenuh(tampilkanLoading = true) },
                modifier = Modifier.weight(1f)
            ) {
                when {
                    uiState.sedangMemuat && uiState.daftarPesan.isEmpty() -> {
                        TampilanLoading(pesan = "Memuat percakapan...")
                    }
                    !uiState.pesanError.isNullOrBlank() && uiState.daftarPesan.isEmpty() && uiState.aduan == null -> {
                        TampilanError(
                            pesan = uiState.pesanError.orEmpty(),
                            onUlangi = { viewModel.muatAwal() }
                        )
                    }
                    uiState.daftarTampil.isEmpty() &&
                            (uiState.hasilPencarian != null || uiState.pesanGagalList.isEmpty()) -> {
                        TampilanKosong(
                            judul = if (uiState.hasilPencarian != null) {
                                "Pesan tidak ditemukan"
                            } else {
                                "Belum ada percakapan"
                            },
                            deskripsi = if (uiState.hasilPencarian != null) {
                                "Coba gunakan kata kunci lain."
                            } else {
                                "Kirim pesan untuk memulai konsultasi aman bersama tim advokasi."
                            },
                            ikon = Icons.Default.Email
                        )
                    }
                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.daftarTampil, key = { "srv_${it.id}" }) { pesan ->
                                val adalahMilikku = pesan.sender_id == uiState.userId && !pesan.is_auto_reply
                                GelembungPesan(
                                    pesan = pesan,
                                    adalahMilikku = adalahMilikku,
                                    bolehTarik = uiState.bolehTarikPesan(pesan),
                                    onTarik = { pesanAkanDitarik = pesan },
                                    onBukaHotline = onBukaHotline
                                )
                            }

                            if (uiState.hasilPencarian == null) {
                                items(uiState.pesanGagalList, key = { "err_${it.idLokal}" }) { gagal ->
                                    GelembungPesanGagal(
                                        pesanGagal = gagal,
                                        sedangMengirim = uiState.sedangMengirim,
                                        onKirimUlang = { viewModel.kirimUlangPesanGagal(gagal.idLokal) },
                                        onHapus = { viewModel.hapusPesanGagal(gagal.idLokal) }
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

@Composable
private fun GelembungPesan(
    pesan: DataPesan,
    adalahMilikku: Boolean,
    bolehTarik: Boolean,
    onTarik: () -> Unit,
    onBukaHotline: () -> Unit
) {
    val alignment = if (adalahMilikku) Arrangement.End else Arrangement.Start
    val warnaLatar = when {
        pesan.is_deleted -> MaterialTheme.colorScheme.surfaceContainerHigh
        pesan.is_auto_reply -> MaterialTheme.colorScheme.secondaryContainer
        adalahMilikku -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val warnaTeks = when {
        pesan.is_deleted -> MaterialTheme.colorScheme.onSurfaceVariant
        pesan.is_auto_reply -> MaterialTheme.colorScheme.onSecondaryContainer
        adalahMilikku -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = alignment
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (adalahMilikku) 14.dp else 4.dp,
                bottomEnd = if (adalahMilikku) 4.dp else 14.dp
            ),
            color = warnaLatar
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val labelPengirim = when {
                    pesan.is_auto_reply -> "Pesan Otomatis Sistem"
                    adalahMilikku -> "Anda"
                    else -> pesan.sender?.inisial?.takeIf { it.isNotBlank() } ?: "Pengirim"
                }
                Text(
                    text = labelPengirim,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = warnaTeks
                )

                Text(
                    text = if (pesan.is_deleted) "Pesan telah ditarik." else pesan.message_text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = if (pesan.is_deleted) FontStyle.Italic else FontStyle.Normal
                    ),
                    color = warnaTeks
                )

                if (pesan.is_auto_reply && !pesan.is_deleted) {
                    OutlinedButton(
                        onClick = onBukaHotline,
                        modifier = Modifier.padding(top = 4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Buka Kontak Darurat")
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = FormatTanggal.formatJamPesan(pesan.created_at),
                        style = MaterialTheme.typography.labelSmall,
                        color = warnaTeks.copy(alpha = 0.8f)
                    )
                    if (adalahMilikku && !pesan.is_deleted) {
                        Icon(
                            imageVector = if (pesan.is_read) Icons.Default.DoneAll else Icons.Default.Done,
                            contentDescription = if (pesan.is_read) "Sudah dibaca" else "Terkirim",
                            modifier = Modifier.size(14.dp),
                            tint = if (pesan.is_read) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                warnaTeks.copy(alpha = 0.7f)
                            }
                        )
                    }
                    if (bolehTarik) {
                        IconButton(
                            onClick = onTarik,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Tarik pesan",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GelembungPesanGagal(
    pesanGagal: PesanGagalLokal,
    sedangMengirim: Boolean,
    onKirimUlang: () -> Unit,
    onHapus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 300.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "Gagal terkirim",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Text(
                    text = pesanGagal.isiPesan,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = pesanGagal.alasanGagal,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                )
                Row(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onKirimUlang,
                        enabled = !sedangMengirim,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(text = "Kirim Ulang")
                    }
                    IconButton(
                        onClick = onHapus,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus pesan gagal",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}