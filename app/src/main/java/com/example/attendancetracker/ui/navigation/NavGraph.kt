package com.example.attendancetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.ui.HomeScreen
import com.example.attendancetracker.ui.TodayAttendanceScreen
import com.example.attendancetracker.ui.viewmodel.ClockViewModel

object Routes {
    const val HOME = "home"
    const val TODAY = "today"
    const val ADMIN = "admin"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    viewModel: ClockViewModel,
) {
    val app = (LocalContext.current.applicationContext as AttendanceApplication)
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(viewModel)
        }
        composable(Routes.TODAY) {
            TodayAttendanceScreen(LocalContext.current, app.attendanceLogRepository)
        }
        composable(Routes.ADMIN) {
            // TODO: AdminPanelScreen()
        }
    }
}
