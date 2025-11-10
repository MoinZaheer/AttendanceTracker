package com.example.attendancetracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.attendancetracker.data.db.entities.Status

@Composable
fun StatusRadioGroup(
    value: Status,
    onValueChange: (Status) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Status"
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilterChip(
                selected = value == Status.ACTIVE,
                onClick = { onValueChange(Status.ACTIVE) },
                label = { Text("Active") }
            )
            FilterChip(
                selected = value == Status.INACTIVE,
                onClick = { onValueChange(Status.INACTIVE) },
                label = { Text("Inactive") }
            )
        }
    }
}
