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

}