package com.example.attendancetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.ui.home.HomeScreen as NewHomeScreen
import com.example.attendancetracker.ui.TodayAttendanceScreen
import com.example.attendancetracker.ui.admin.AdminPanelScreen
import com.example.attendancetracker.ui.admin.AdminLoginScreen
import com.example.attendancetracker.ui.admin.AdminSetupScreen
import com.example.attendancetracker.ui.admin.PersonsScreen

import com.example.attendancetracker.ui.admin.SessionsScreen
import com.example.attendancetracker.ui.viewmodel.ClockViewModel
import com.example.attendancetracker.data.settings.AdminSettings

object Routes {
    const val HOME = "home"
    const val TODAY = "today"
    const val ADMIN_ENTRY = "admin_entry"
    const val ADMIN_LOGIN = "admin_login"
    const val ADMIN_SETUP = "admin_setup"
    const val ADMIN = "admin"
    const val PERSONS = "admin_persons"
    const val SESSIONS = "admin_sessions"
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    viewModel: ClockViewModel,
) {
    val app = (LocalContext.current.applicationContext as AttendanceApplication)
    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            NewHomeScreen(
                onOpenAdmin = { navController.navigate(Routes.ADMIN_ENTRY) },
                onViewPersons = { navController.navigate(Routes.PERSONS) },
                onViewSessions = { navController.navigate(Routes.SESSIONS) },
                onViewLogs = { navController.navigate(Routes.TODAY) }
            )
        }
        composable(Routes.TODAY) {
            TodayAttendanceScreen(LocalContext.current, app.attendanceLogRepository)
        }
        composable(Routes.ADMIN_ENTRY) {
            val ctx = LocalContext.current
            LaunchedEffect(Unit) {
                val hasPwd = AdminSettings(ctx).isAdminPasswordSet()
                if (hasPwd) {
                    navController.navigate(Routes.ADMIN_LOGIN) {
                        popUpTo(Routes.ADMIN_ENTRY) { inclusive = true }
                    }
                } else {
                    navController.navigate(Routes.ADMIN_SETUP) {
                        popUpTo(Routes.ADMIN_ENTRY) { inclusive = true }
                    }
                }
            }
        }
        composable(Routes.ADMIN_LOGIN) {
            AdminLoginScreen(
                onSuccess = {
                    navController.navigate(Routes.ADMIN) {
                        popUpTo(Routes.ADMIN_LOGIN) { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Routes.ADMIN_SETUP) {
            AdminSetupScreen(
                onSuccess = {
                    navController.navigate(Routes.ADMIN) {
                        popUpTo(Routes.ADMIN_SETUP) { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Routes.ADMIN) {
            AdminPanelScreen()
        }
        composable(Routes.PERSONS) { PersonsScreen() }
        composable(Routes.SESSIONS) { SessionsScreen() }
    }
}
