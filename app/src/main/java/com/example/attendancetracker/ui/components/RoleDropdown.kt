package com.example.attendancetracker.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.attendancetracker.data.db.entities.Role

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleDropdown(
    value: Role,
    onValueChange: (Role) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Role"
) {
    val items = listOf(
        Role.STAFF to "Staff",
        Role.FACILITATOR to "Facilitator",
        Role.SERVICE_USER to "Service user",
        Role.VISITOR to "Visitor"
    )
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = items.firstOrNull { it.first == value }?.second ?: value.name

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = modifier) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEach { (role, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onValueChange(role)
                        expanded = false
                    }
                )
            }
        }
    }
}
