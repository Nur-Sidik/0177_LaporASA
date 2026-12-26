package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.KategoriDirektori
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.ArtikelViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormArtikel(
    articleId: Int?,
    onKembali: () -> Unit,
    onBerhasilSimpan: () -> Unit,
    viewModel: ArtikelViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var sudahInisialisasi by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(articleId) {
        if (!sudahInisialisasi) {
            if (articleId != null) {
                viewModel.siapkanFormEdit(articleId)
            } else {
                viewModel.siapkanFormTambah()
            }
            sudahInisialisasi = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(text = if (articleId != null) "Edit Artikel" else "Tambah Artikel")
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
            !uiState.bolehKelola -> {
                TampilanError(
                    modifier = Modifier.padding(innerPadding),
                    judul = "Akses Ditolak",
                    pesan = "Hanya Satgas BEM yang dapat mengelola artikel edukasi.",
                    labelUlangi = "Kembali",
                    onUlangi = onKembali
                )
            }
            uiState.sedangMemuat -> {
                TampilanLoading(
                    modifier = Modifier.padding(innerPadding),
                    pesan = "Memuat data artikel..."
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
                        label = "Judul Artikel",
                        value = uiState.judul,
                        onValueChange = viewModel::ubahJudul,
                        errorText = uiState.errorField["judul"],
                        helperText = "${uiState.judul.trim().length}/${Validator.MAKS_JUDUL_ARTIKEL} karakter",
                        enabled = !uiState.sedangMengirim
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kategori Artikel",
                            style = MaterialTheme.typography.labelLarge
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KategoriDirektori.ARTIKEL) { kat ->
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

                    TextFieldValidasi(
                        label = "Isi Artikel",
                        value = uiState.konten,
                        onValueChange = viewModel::ubahKonten,
                        errorText = uiState.errorField["konten"],
                        enabled = !uiState.sedangMengirim,
                        singleLine = false,
                        minLines = 8
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { viewModel.simpanArtikel(onBerhasilSimpan) },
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
                            Text(text = if (articleId != null) "Simpan Perubahan" else "Terbitkan Artikel")
                        }
                    }
                }
            }
        }
    }
}