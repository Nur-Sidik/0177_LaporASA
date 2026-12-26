package com.example.laporasa.view.komponen

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.laporasa.modeldata.StatusAduan

@Composable
fun ChipStatus(
    status: String,
    modifier: Modifier = Modifier
) {
    val (warnaLatar, warnaTeks) = when (status) {
        StatusAduan.SUBMITTED -> Color(0xFFFFF3CD) to Color(0xFF7C4A03)
        StatusAduan.VERIFIED -> Color(0xFFD6E6F5) to Color(0xFF1B4D7E)
        StatusAduan.IN_INVESTIGATION -> Color(0xFFE0E7FF) to Color(0xFF3730A3)
        StatusAduan.RESOLVED -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        StatusAduan.ESCALATED -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
        else -> Color(0xFFE2E8F0) to Color(0xFF334155)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = warnaLatar
    ) {
        Text(
            text = StatusAduan.labelTampilan(status),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = warnaTeks
        )
    }
}