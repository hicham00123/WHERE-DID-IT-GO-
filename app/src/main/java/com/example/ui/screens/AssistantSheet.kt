package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.CompanionConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantSheet(
    initialInput: String, hint: String, shortcuts: Map<String, String>, companion: CompanionConfig,
    onSaveShortcut: (String, String) -> Boolean, onDeleteShortcut: (String) -> Unit,
    onDismiss: () -> Unit, onCommand: (String) -> Unit
) {
    var input by remember(initialInput) { mutableStateOf(initialInput) }
    var teaching by remember { mutableStateOf(false) }
    var phrase by remember { mutableStateOf("") }
    var instruction by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CompanionAvatar(companion.species, companion.style, companion.power,
                Modifier.size(90.dp, 80.dp).align(Alignment.CenterHorizontally), powered = companion.ultraMode)
            Text("Type a command", style = MaterialTheme.typography.titleLarge)
            if (hint.isNotBlank()) Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(input, { input = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Transfer 50 from Cash to Bank Card") }, minLines = 2)
            Button(onClick = { onCommand(input) }, enabled = input.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Text("Run command")
            }
            Text("Try “Add 20 to salary” or “Remove 20 from salary”.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { teaching = !teaching; feedback = "" }) {
                Text(if (teaching) "Hide shortcuts" else "Teach a shortcut")
            }
            if (teaching) {
                Text("When I say", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(phrase, { phrase = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Payday bonus") }, singleLine = true)
                Text("Run this command", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(instruction, { instruction = it }, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add 100 to salary from Cash") }, minLines = 2)
                Button(onClick = {
                    if (onSaveShortcut(phrase, instruction)) {
                        phrase = ""; instruction = ""; feedback = "Shortcut saved"
                    } else feedback = "Enter a phrase and a different command."
                }, enabled = phrase.isNotBlank() && instruction.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text("Save shortcut")
                }
                if (feedback.isNotBlank()) Text(feedback, color = MaterialTheme.colorScheme.primary)
                shortcuts.forEach { (key, value) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(key, style = MaterialTheme.typography.titleSmall)
                            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { onDeleteShortcut(key) }) { Text("Remove") }
                    }
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Close") }
        }
    }
}
