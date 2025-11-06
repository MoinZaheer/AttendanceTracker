package com.example.attendancetracker.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.example.attendancetracker.AttendanceApplication
import com.example.attendancetracker.data.db.entities.Person
import com.example.attendancetracker.data.db.entities.Role
import com.example.attendancetracker.data.db.entities.Status
import kotlinx.coroutines.launch

@Composable
fun PersonsScreen() {
    val app = LocalContext.current.applicationContext as AttendanceApplication
    val repo = app.personRepository
    val scope = rememberCoroutineScope()

    val persons by repo.observeAllPersons().collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Persons (${persons.size})")
            Button(onClick = { scope.launch { repo.insert(samplePerson()) } }) { Text("Add sample") }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(persons, key = { it.personId }) { p ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("${p.firstName} ${p.surName} • ${p.role} • ${p.status}")
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { scope.launch { repo.deleteById(p.personId) } }) { Text("Delete") }
                }
            }
        }
    }
}

private fun samplePerson(): Person {
    // Creates a quick random person for demo; in real UI we will add proper add/edit dialogs
    val first = listOf("Alex","Sam","Taylor","Jordan").random()
    val last = listOf("Lee","Patel","Khan","Smith").random()
    val pin = (1000..9999).random().toString()
    return Person.create(
        firstName = first,
        surName = last,
        dob = java.time.LocalDate.now().minusYears((20..50).random().toLong()),
        role = Role.STAFF,
        status = Status.ACTIVE,
        rawPin = pin
    )
}

