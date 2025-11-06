package com.example.attendancetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModelProvider
import com.example.attendancetracker.ui.theme.AttendanceTrackerTheme
import com.example.attendancetracker.ui.viewmodel.factories.ClockViewModelFactory
import com.example.attendancetracker.ui.viewmodel.ClockViewModel
import com.example.attendancetracker.data.usecase.ClockInUseCase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // build use case from application-provided repositories
        val app = application as AttendanceApplication
        val useCase = ClockInUseCase(app.personRepository, app.attendanceLogRepository, app.sessionRepository)
        val vmFactory = ClockViewModelFactory(useCase)
        val viewModel = ViewModelProvider(this, vmFactory).get(ClockViewModel::class.java)

        setContent {
            AttendanceTrackerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val last by viewModel.lastResult.collectAsState()
                    Greeting(
                        name = last?.let { it.toString() } ?: "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AttendanceTrackerTheme {
        Greeting("Android")
    }
}