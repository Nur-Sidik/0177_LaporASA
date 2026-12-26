package com.example.laporasa.view

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.DataBukti
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.KomponenSearchBar
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanKosong
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.BuktiViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanBukti(
    onKembali: () -> Unit,
    onBukaBerkasLokal: () -> Unit,
    viewModel: BuktiViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var buktiAkanDihapus by remember { mutableStateOf<DataBukti?>(null) }

    // Menggunakan */* agar validasi ekstensi, MIME, ukuran, dan 0 byte bisa diuji langsung di UI
    val pemilihBerkas = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.pilihBerkas(uri)
        }
    }

    LaunchedEffect(uiState.pesanInfo, uiState.pesanError) {
        val info = uiState.pesanInfo
        val err = uiState.pesanError
        if (!info.isNullOrBlank()) {
            snackbarHostState.showSnackbar(info)
            viewModel.bersihkanPesan()
        } else if (!err.isNullOrBlank() && (uiState.aduan != null || uiState.daftarBukti.isNotEmpty())) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    buktiAkanDihapus?.let { target ->
        DialogKonfirmasi(
            judul = "Hapus Bukti Digital?",
            pesan = "Berkas \"${target.file_name}\" akan dihapus permanen dari aduan ini.",
            labelKonfirmasi = "Ya, Hapus",
            berbahaya = true,
            sedangMemproses = uiState.sedangMengirim,
            onKonfirmasi = {
                viewModel.hapusBukti(target.id)
                buktiAkanDihapus = null
            },
            onBatal = { buktiAkanDihapus = null }
        )
    }

    uiState.buktiSedangDiedit?.let { target ->
        AlertDialog(
            onDismissRequest = {
                if (!uiState.sedangMengirim) viewModel.batalEditDeskripsi()
            },
            properties = DialogProperties(
                dismissOnBackPress = !uiState.sedangMengirim,
                dismissOnClickOutside = !uiState.sedangMengirim
            ),
            title = { Text(text = "Edit Deskripsi Bukti") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.file_name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextFieldValidasi(
                        label = "Deskripsi Bukti",
                        value = uiState.deskripsiEdit,
                        onValueChange = viewModel::ubahDeskripsiEdit,
                        errorText = uiState.errorEdit["deskripsi"],
                        helperText = "${uiState.deskripsiEdit.trim().length}/${Validator.MAKS_DESKRIPSI_BUKTI} karakter",
                        enabled = !uiState.sedangMengirim,
                        singleLine = false,
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.simpanEditDeskripsi() },
                    enabled = !uiState.sedangMengirim
                ) {
                    if (uiState.sedangMengirim) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(text = "Simpan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.batalEditDeskripsi() },
                    enabled = !uiState.sedangMengirim
                ) {
                    Text(text = "Batal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Bukti Digital") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (uiState.adalahPemilik) {
                        IconButton(onClick = onBukaBerkasLokal) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "Berkas lokal"
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.muatSemua() }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Muat ulang")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.sedangMemuat && uiState.daftarBukti.isNotEmpty(),
            onRefresh = { viewModel.muatSemua() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.sedangMemuat && uiState.aduan == null && uiState.daftarBukti.isEmpty() -> {
                    TampilanLoading(pesan = "Memuat daftar bukti...")
                }
                !uiState.pesanError.isNullOrBlank() && uiState.aduan == null && uiState.daftarBukti.isEmpty() -> {
                    TampilanError(
                        pesan = uiState.pesanError.orEmpty(),
                        onUlangi = { viewModel.muatSemua() }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!uiState.bolehUpload && uiState.aduan != null) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Mode baca saja. Hanya mahasiswa pemilik aduan yang dapat mengunggah atau mengubah bukti digital.",
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        if (uiState.bolehUpload) {
                            item {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Unggah Bukti Baru",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Format didukung: .jpg, .jpeg, .png, .pdf (maks. 5 MB, tidak kosong).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        OutlinedButton(
                                            onClick = { pemilihBerkas.launch(arrayOf("*/*")) },
                                            enabled = !uiState.sedangMengirim,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UploadFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = uiState.namaFileTerpilih ?: "Pilih Berkas Bukti",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (uiState.namaFileTerpilih != null && uiState.ukuranFileTerpilih != null) {
                                            Text(
                                                text = "Berkas terpilih: ${uiState.namaFileTerpilih} (${
                                                    FormatTanggal.formatUkuranBerkas(uiState.ukuranFileTerpilih ?: 0L)
                                                })",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        uiState.errorUpload["file"]?.let { errFile ->
                                            Text(
                                                text = errFile,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }

                                        TextFieldValidasi(
                                            label = "Deskripsi Bukti",
                                            value = uiState.deskripsiUpload,
                                            onValueChange = viewModel::ubahDeskripsiUpload,
                                            errorText = uiState.errorUpload["deskripsi"],
                                            helperText = "${uiState.deskripsiUpload.trim().length}/${Validator.MAKS_DESKRIPSI_BUKTI} karakter",
                                            enabled = !uiState.sedangMengirim,
                                            singleLine = false,
                                            minLines = 2
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Text(
                                                    text = "Simpan salinan di perangkat",
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                                Text(
                                                    text = "Dapat dibuka kembali lewat Berkas Lokal",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = uiState.simpanSalinanLokal,
                                                onCheckedChange = viewModel::ubahSimpanSalinanLokal,
                                                enabled = !uiState.sedangMengirim
                                            )
                                        }

                                        Button(
                                            onClick = { viewModel.unggahBukti() },
                                            enabled = !uiState.sedangMengirim,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                        ) {
                                            if (uiState.sedangMengirim) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(text = "Mengunggah...")
                                            } else {
                                                Text(text = "Unggah Bukti")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            KomponenSearchBar(
                                query = uiState.query,
                                onQueryChange = viewModel::ubahQuery,
                                placeholder = "Cari nama berkas atau deskripsi...",
                                onCari = { viewModel.muatDaftarBukti() }
                            )
                        }

                        if (uiState.daftarBukti.isEmpty() && !uiState.sedangMemuat) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    TampilanKosong(
                                        judul = "Belum ada bukti",
                                        deskripsi = if (uiState.query.isNotBlank()) {
                                            "Tidak ditemukan bukti yang cocok dengan kata kunci."
                                        } else {
                                            "Berkas bukti digital yang terkait dengan aduan ini akan tampil di sini."
                                        },
                                        ikon = Icons.Default.AttachFile
                                    )
                                }
                            }
                        } else {
                            items(uiState.daftarBukti, key = { it.id }) { bukti ->
                                KartuItemBukti(
                                    bukti = bukti,
                                    tampilkanSimpanLokal = uiState.adalahPemilik,
                                    bolehEdit = uiState.bolehEditDeskripsi,
                                    bolehHapus = uiState.bolehHapus,
                                    sedangMemproses = uiState.sedangMengirim,
                                    onSimpanLokal = { viewModel.simpanSalinanKeLokal(bukti) },
                                    onEdit = { viewModel.mulaiEditDeskripsi(bukti) },
                                    onHapus = { buktiAkanDihapus = bukti }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KartuItemBukti(
    bukti: DataBukti,
    tampilkanSimpanLokal: Boolean,
    bolehEdit: Boolean,
    bolehHapus: Boolean,
    sedangMemproses: Boolean,
    onSimpanLokal: () -> Unit,
    onEdit: () -> Unit,
    onHapus: () -> Unit
) {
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
                        text = bukti.file_name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${bukti.file_type} • ${FormatTanggal.formatWaktuTampilan(bukti.uploaded_at)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = bukti.deskripsi?.takeIf { it.isNotBlank() } ?: "Tanpa deskripsi",
                style = MaterialTheme.typography.bodyMedium
            )

            if (tampilkanSimpanLokal || bolehEdit || bolehHapus) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tampilkanSimpanLokal) {
                        TextButton(
                            onClick = onSimpanLokal,
                            enabled = !sedangMemproses
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Simpan Lokal")
                        }
                    }
                    if (bolehEdit) {
                        TextButton(
                            onClick = onEdit,
                            enabled = !sedangMemproses
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Edit")
                        }
                    }
                    if (bolehHapus) {
                        TextButton(
                            onClick = onHapus,
                            enabled = !sedangMemproses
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