package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun AdminPanelScreen() {
    val selected = remember { mutableStateOf(0) }
    val tabs = listOf("Persons", "Sessions", "Logs", "Settings")

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        TabRow(selectedTabIndex = selected.value) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selected.value == index,
                    onClick = { selected.value = index },
                    text = { Text(title) }
                )
            }
        }
        when (selected.value) {
            0 -> PersonsScreen()
            1 -> SessionsScreen()
            2 -> LogsScreen()
            3 -> com.example.attendancetracker.ui.admin.SettingsScreen()
        }
    }
}
