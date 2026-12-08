package com.vxnkat.coveup.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vxnkat.coveup.AppState

/** One pop-up for every password question: lock a file, unlock it, protect a backup... */
@Composable
fun PasswordDialog(s: AppState) {
    val r = s.passwordRequest ?: return
    var pw by remember(r) { mutableStateOf("") }
    var pw2 by remember(r) { mutableStateOf("") }
    var error by remember(r) { mutableStateOf<String?>(null) }
    var busy by remember(r) { mutableStateOf(false) }
    var show by remember(r) { mutableStateOf(false) }

    fun submit(text: String) {
        busy = true
        error = null
        r.onSubmit(text) { err ->
            busy = false
            if (err == null) {
                if (s.passwordRequest === r) s.passwordRequest = null
            } else {
                error = err
            }
        }
    }

    fun validateAndSubmit() {
        if (pw.isEmpty()) {
            error = if (r.optional) "Type a password, or choose No password" else "Enter a password"
        } else if (pw.length < r.minLength) {
            error = "Use at least ${r.minLength} characters"
        } else if (r.confirm && pw != pw2) {
            error = "The two passwords don't match"
        } else {
            submit(pw)
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) s.passwordRequest = null },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            Modifier.padding(horizontal = 24.dp).fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(r.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(r.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = pw,
                    onValueChange = {
                        pw = it
                        error = null
                    },
                    singleLine = true,
                    enabled = !busy,
                    placeholder = { Text("Password") },
                    visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (r.confirm) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pw2,
                        onValueChange = {
                            pw2 = it
                            error = null
                        },
                        singleLine = true,
                        enabled = !busy,
                        placeholder = { Text("Type it again") },
                        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { show = !show }) {
                        Text(if (show) "Hide" else "Show", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (error != null) {
                    Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !busy, onClick = { s.passwordRequest = null }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (r.optional) {
                        TextButton(enabled = !busy, onClick = { submit("") }) {
                            Text("No password", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Button(
                        enabled = !busy,
                        onClick = { validateAndSubmit() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onSurface,
                            contentColor = MaterialTheme.colorScheme.surface,
                        ),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.surface)
                        } else {
                            Text(r.okLabel)
                        }
                    }
                }
            }
        }
    }
}
