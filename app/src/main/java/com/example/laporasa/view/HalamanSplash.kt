package com.example.laporasa.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.laporasa.modeldata.PeranPengguna
import com.example.laporasa.uicontroller.route.DestinasiNavigasi
import com.example.laporasa.viewmodel.SesiUiState

@Composable
fun HalamanSplash(
    sesiUiState: SesiUiState,
    onArahkan: (String) -> Unit
) {
    LaunchedEffect(
        sesiUiState.memuatAwal,
        sesiUiState.sesi.sudahLogin,
        sesiUiState.sesi.role
    ) {
        if (!sesiUiState.memuatAwal) {
            val tujuan = when {
                !sesiUiState.sesi.sudahLogin -> DestinasiNavigasi.LOGIN
                sesiUiState.sesi.role == PeranPengguna.SATGAS_BEM -> DestinasiNavigasi.BERANDA_SATGAS
                else -> DestinasiNavigasi.BERANDA_MAHASISWA
            }
            onArahkan(tujuan)
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "Ikon LaporASA",
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "LaporASA",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Ruang aman untuk melapor, berkonsultasi, dan memperoleh pendampingan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Memeriksa sesi aman Anda...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}