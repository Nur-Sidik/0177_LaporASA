package com.example.laporasa.view.komponen

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

@Composable
fun DialogKonfirmasi(
    judul: String,
    pesan: String,
    onKonfirmasi: () -> Unit,
    onBatal: () -> Unit,
    labelKonfirmasi: String = "Ya, Lanjutkan",
    labelBatal: String = "Batal",
    berbahaya: Boolean = false,
    sedangMemproses: Boolean = false
) {
    val warnaAksi = if (berbahaya) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val warnaTeksAksi = if (berbahaya) {
        MaterialTheme.colorScheme.onError
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    AlertDialog(
        onDismissRequest = {
            if (!sedangMemproses) onBatal()
        },
        properties = DialogProperties(
            dismissOnBackPress = !sedangMemproses,
            dismissOnClickOutside = !sedangMemproses
        ),
        title = { Text(text = judul) },
        text = { Text(text = pesan) },
        confirmButton = {
            Button(
                onClick = onKonfirmasi,
                enabled = !sedangMemproses,
                colors = ButtonDefaults.buttonColors(
                    containerColor = warnaAksi,
                    contentColor = warnaTeksAksi
                )
            ) {
                if (sedangMemproses) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = warnaTeksAksi
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = labelKonfirmasi)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBatal,
                enabled = !sedangMemproses
            ) {
                Text(text = labelBatal)
            }
        }
    )
}