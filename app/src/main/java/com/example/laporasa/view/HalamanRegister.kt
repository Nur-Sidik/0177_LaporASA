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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.laporasa.util.Validator
import com.example.laporasa.view.komponen.TextFieldValidasi
import com.example.laporasa.viewmodel.PenyediaViewModel
import com.example.laporasa.viewmodel.RegisterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HalamanRegister(
    onRegisterBerhasil: (String) -> Unit,
    onKembaliLogin: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(uiState.registerBerhasil) {
        if (uiState.registerBerhasil) {
            val pesan = uiState.pesanSukses
                ?: "Akun berhasil dibuat. Silakan masuk menggunakan email dan password Anda."
            onRegisterBerhasil(pesan)
            viewModel.konsumsiNavigasiRegister()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Daftar Akun Mahasiswa") },
                navigationIcon = {
                    IconButton(
                        onClick = onKembaliLogin,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Identitas asli Anda disimpan secara aman dan tidak akan ditampilkan pada laporan anonim.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                label = "NIM",
                value = uiState.nim,
                onValueChange = viewModel::ubahNim,
                errorText = uiState.errorField["nim"],
                helperText = "Wajib ${Validator.PANJANG_NIM_UMY} digit angka (format NIM UMY)",
                enabled = !uiState.sedangMengirim,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.AccountCircle, contentDescription = null)
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            TextFieldValidasi(
                label = "Nama Lengkap",
                value = uiState.namaLengkap,
                onValueChange = viewModel::ubahNamaLengkap,
                errorText = uiState.errorField["nama_lengkap"],
                helperText = "Maksimal ${Validator.MAKS_NAMA_LENGKAP} karakter",
                enabled = !uiState.sedangMengirim,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Person, contentDescription = null)
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            TextFieldValidasi(
                label = "Email",
                value = uiState.email,
                onValueChange = viewModel::ubahEmail,
                errorText = uiState.errorField["email"],
                helperText = "Maksimal ${Validator.MAKS_EMAIL} karakter (otomatis huruf kecil)",
                placeholder = "nama@umy.ac.id",
                enabled = !uiState.sedangMengirim,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = null)
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            TextFieldValidasi(
                label = "Password",
                value = uiState.password,
                onValueChange = viewModel::ubahPassword,
                errorText = uiState.errorField["password"],
                helperText = "${Validator.MIN_PASSWORD}–${Validator.MAKS_PASSWORD} karakter",
                enabled = !uiState.sedangMengirim,
                isPassword = true,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = null)
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        viewModel.kirimRegister()
                    }
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.kirimRegister()
                },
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
                    Text(text = "Mendaftarkan...")
                } else {
                    Text(text = "Daftar Akun")
                }
            }

            TextButton(
                onClick = onKembaliLogin,
                enabled = !uiState.sedangMengirim,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Sudah punya akun? Masuk")
            }
        }
    }
}