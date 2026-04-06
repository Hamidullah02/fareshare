package com.example.fareshare.rides

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared ride UI components used across multiple screens. */

@Composable
fun StatusChip(status: String) {
    val color = when (status) {
        "OPEN"     -> MaterialTheme.colorScheme.primary
        "ACTIVE"   -> MaterialTheme.colorScheme.secondary
        "LOCKED"   -> MaterialTheme.colorScheme.error
        "approved" -> MaterialTheme.colorScheme.primary
        "pending"  -> MaterialTheme.colorScheme.tertiary
        "rejected",
        "left"     -> MaterialTheme.colorScheme.outline
        else       -> MaterialTheme.colorScheme.outline
    }
    Surface(shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.12f)) {
        Text(
            text = status,
            fontSize = 11.sp,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun InfoChip(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
