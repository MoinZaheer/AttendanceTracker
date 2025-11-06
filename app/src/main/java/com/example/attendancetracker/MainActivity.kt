package com.example.attendancetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import com.example.attendancetracker.ui.theme.AttendanceTrackerTheme
import com.example.attendancetracker.ui.viewmodel.factories.ClockViewModelFactory
import com.example.attendancetracker.ui.viewmodel.ClockViewModel
import com.example.attendancetracker.data.usecase.ClockInUseCase
import com.example.attendancetracker.ui.navigation.AppNavHost
import com.example.attendancetracker.ui.navigation.Routes

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AttendanceApplication
        val useCase = ClockInUseCase(app.personRepository, app.attendanceLogRepository, app.sessionRepository)
        val vmFactory = ClockViewModelFactory(useCase)
        val viewModel = ViewModelProvider(this, vmFactory).get(ClockViewModel::class.java)

        setContent {
            AttendanceTrackerTheme {
                val navController = rememberNavController()
                Scaffold(
                    topBar = {
                        TopAppBar(title = { Text("Attendance") }, actions = {
                            TextButton(onClick = { navController.navigate(Routes.TODAY) }) {
                                Text("Today")
                            }
                        })
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        AppNavHost(navController = navController, viewModel = viewModel)
                    }
                }
            }
        }
    }
}
