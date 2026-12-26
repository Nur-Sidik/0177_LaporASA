package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.util.FormatTanggal
import com.example.laporasa.view.komponen.DialogKonfirmasi
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.viewmodel.ArtikelViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanDetailArtikel(
    articleId: Int,
    onKembali: () -> Unit,
    onEditArtikel: (Int) -> Unit,
    viewModel: ArtikelViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var tampilDialogHapus by remember { mutableStateOf(false) }

    LaunchedEffect(articleId) {
        viewModel.muatDetailArtikel(articleId)
    }

    LaunchedEffect(uiState.pesanError) {
        val err = uiState.pesanError
        if (!err.isNullOrBlank() && uiState.artikelTerpilih != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.bersihkanPesan()
        }
    }

    val artikel = uiState.artikelTerpilih

    if (tampilDialogHapus && artikel != null) {
        DialogKonfirmasi(
            judul = "Hapus Artikel Edukasi?",
            pesan = "Artikel \"${artikel.judul}\" akan dihapus permanen.",
            labelKonfirmasi = "Ya, Hapus",
            berbahaya = true,
            sedangMemproses = uiState.sedangMengirim,
            onKonfirmasi = {
                viewModel.hapusArtikel(artikel.id) {
                    tampilDialogHapus = false
                    onKembali()
                }
            },
            onBatal = { tampilDialogHapus = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Detail Artikel") },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (uiState.bolehKelola && artikel != null) {
                        IconButton(
                            onClick = { onEditArtikel(artikel.id) },
                            enabled = !uiState.sedangMengirim
                        ) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit artikel")
                        }
                        IconButton(
                            onClick = { tampilDialogHapus = true },
                            enabled = !uiState.sedangMengirim
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Hapus artikel",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        when {
            uiState.sedangMemuat && artikel == null -> {
                TampilanLoading(
                    modifier = Modifier.padding(innerPadding),
                    pesan = "Memuat artikel..."
                )
            }
            !uiState.pesanError.isNullOrBlank() && artikel == null -> {
                TampilanError(
                    modifier = Modifier.padding(innerPadding),
                    pesan = uiState.pesanError.orEmpty(),
                    onUlangi = { viewModel.muatDetailArtikel(articleId) }
                )
            }
            artikel != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = artikel.kategori,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = artikel.judul,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Diterbitkan: ${FormatTanggal.formatWaktuTampilan(artikel.created_at)}" +
                                if (!artikel.updated_at.isNullOrBlank() && artikel.updated_at != artikel.created_at) {
                                    "\nDiperbarui: ${FormatTanggal.formatWaktuTampilan(artikel.updated_at)}"
                                } else {
                                    ""
                                },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    Text(
                        text = artikel.konten,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}