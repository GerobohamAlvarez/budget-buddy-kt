package com.budgetbuddy.frontend

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Fake login of the UI spike (T0.1). */
@Composable
fun SpikeLogin() {
    var email by remember { mutableStateOf("") }
    var greeting by remember { mutableStateOf("") }
    MaterialTheme {
        Column(Modifier.padding(32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Iniciar sesión", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                email,
                { email = it },
                Modifier.testTag("email"),
                label = { Text("Correo") },
                singleLine = true,
            )
            Button({ greeting = "Hola, $email!" }, Modifier.testTag("submit")) { Text("Entrar") }
            Text(greeting, Modifier.testTag("greeting"))
        }
    }
}
