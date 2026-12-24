package com.purecopy.reader.core.text

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*

@Composable
fun ConversionMenu(mode: ConversionMode, onChange: (ConversionMode) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text(mode.label + " ▾") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ConversionMode.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text((if (mode == item) "✓ " else "") + item.label) },
                    onClick = { expanded = false; onChange(item) }
                )
            }
        }
    }
}
