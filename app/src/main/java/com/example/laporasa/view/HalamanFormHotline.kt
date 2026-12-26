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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.modeldata.KategoriDirektori
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.TampilanError
import com.example.laporasa.view.komponen.TampilanLoading
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.HotlineViewModel
import com.example.laporasa.viewmodel.PenyediaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanFormHotline(
    hotlineId: Int?,
    onKembali: () -> Unit,
    onBerhasilSimpan: () -> Unit,
    viewModel: HotlineViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    var sudahInisialisasi by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(hotlineId) {
        if (!sudahInisialisasi) {
            if (hotlineId != null) {
                viewModel.siapkanFormEdit(hotlineId)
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
                    Text(text = if (hotlineId != null) "Edit Kontak Darurat" else "Tambah Kontak Darurat")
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
                    pesan = "Hanya Satgas BEM yang dapat mengelola kontak darurat.",
                    labelUlangi = "Kembali",
                    onUlangi = onKembali
                )
            }
            uiState.sedangMemuat -> {
                TampilanLoading(
                    modifier = Modifier.padding(innerPadding),
                    pesan = "Memuat data kontak..."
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
                        label = "Nama Unit",
                        value = uiState.unitName,
                        onValueChange = viewModel::ubahUnitName,
                        errorText = uiState.errorField["unit_name"],
                        helperText = "${uiState.unitName.trim().length}/${Validator.MAKS_NAMA_UNIT_HOTLINE} karakter",
                        enabled = !uiState.sedangMengirim
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Kategori Layanan",
                            style = MaterialTheme.typography.labelLarge
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KategoriDirektori.HOTLINE) { kat ->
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
                        label = "Nomor Telepon",
                        value = uiState.phoneNumber,
                        onValueChange = viewModel::ubahPhoneNumber,
                        errorText = uiState.errorField["phone_number"],
                        helperText = "Hanya angka, boleh diawali + • maks. ${Validator.MAKS_NOMOR_HOTLINE} karakter",
                        placeholder = "+6281234567890",
                        enabled = !uiState.sedangMengirim,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )

                    TextFieldValidasi(
                        label = "Jam Operasional",
                        value = uiState.operationalHours,
                        onValueChange = viewModel::ubahOperationalHours,
                        errorText = uiState.errorField["operational_hours"],
                        helperText = "Contoh: 24 Jam / Senin–Jumat 08.00–16.00 • ${uiState.operationalHours.trim().length}/${Validator.MAKS_JAM_HOTLINE} karakter",
                        enabled = !uiState.sedangMengirim
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { viewModel.simpanHotline(onBerhasilSimpan) },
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
                            Text(text = if (hotlineId != null) "Simpan Perubahan" else "Tambah Kontak")
                        }
                    }
                }
            }
        }
    }
}