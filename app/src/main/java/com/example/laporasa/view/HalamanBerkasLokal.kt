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
}