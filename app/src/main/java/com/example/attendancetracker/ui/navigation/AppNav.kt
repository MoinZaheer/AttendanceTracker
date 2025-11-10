package com.example.attendancetracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.attendancetracker.ui.admin.PersonsScreen
import com.example.attendancetracker.ui.admin.SessionsScreen
import com.example.attendancetracker.ui.admin.LogsScreen

sealed class AppRoute(val route: String) {
    object Home: AppRoute("home")
    object Admin: AppRoute("admin")
    object Persons: AppRoute("persons")
    object Sessions: AppRoute("sessions")
    object Logs: AppRoute("logs")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavRoot(isAdmin: Boolean, onLogoutAdmin: () -> Unit) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = AppRoute.Home.route) {
        composable(AppRoute.Home.route) {
            Scaffold(topBar = { TopAppBar(title = { Text("Home") }) }) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(onClick = { navController.navigate(AppRoute.Admin.route) }, modifier = Modifier.fillMaxWidth()) { Text("Admin Panel") }
                    Button(onClick = { navController.navigate(AppRoute.Persons.route) }, modifier = Modifier.fillMaxWidth()) { Text("Persons") }
                    Button(onClick = { navController.navigate(AppRoute.Sessions.route) }, modifier = Modifier.fillMaxWidth()) { Text("Sessions") }
                    Button(onClick = { navController.navigate(AppRoute.Logs.route) }, modifier = Modifier.fillMaxWidth()) { Text("Logs") }
                }
            }
        }
        composable(AppRoute.Admin.route) {
            AdminDashboard(
                onBack = { navController.popBackStack() },
                toPersons = { navController.navigate(AppRoute.Persons.route) },
                toSessions = { navController.navigate(AppRoute.Sessions.route) },
                toLogs = { navController.navigate(AppRoute.Logs.route) }
            )
        }
        composable(AppRoute.Persons.route) { PersonsScreen() }
        composable(AppRoute.Sessions.route) { SessionsScreen() }
        composable(AppRoute.Logs.route) { LogsScreen() }
    }
}

@Composable
private fun AdminDashboard(onBack: () -> Unit, toPersons: () -> Unit, toSessions: () -> Unit, toLogs: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Administration", style = MaterialTheme.typography.titleLarge)
            Button(onClick = toPersons, modifier = Modifier.fillMaxWidth()) { Text("Manage Persons") }
            Button(onClick = toSessions, modifier = Modifier.fillMaxWidth()) { Text("Manage Sessions") }
            Button(onClick = toLogs, modifier = Modifier.fillMaxWidth()) { Text("View Attendance Logs") }
        }
    }
}
