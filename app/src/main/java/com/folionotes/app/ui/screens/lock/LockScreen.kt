package com.folionotes.app.ui.screens.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun LockScreen(
    biometricEnabled: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onTriggerBiometric: () -> Unit,
    onUnlocked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) onTriggerBiometric()
    }

    fun submitPin() {
        if (entered.length < 4) return
        scope.launch {
            val ok = onVerifyPin(entered)
            if (ok) {
                entered = ""
                errorMessage = null
                onUnlocked()
            } else {
                entered = ""
                errorMessage = "Incorrect PIN. Try again."
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(32.dp))
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text("Folio Notes Locked", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = errorMessage ?: "Enter your PIN to continue",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val dots = maxOf(4, entered.length)
                    repeat(dots) { index ->
                        val filled = index < entered.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.background
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (errorMessage != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        row.forEach { digit ->
                            KeypadCircle(onClick = {
                                if (entered.length < 6) {
                                    entered += digit
                                    errorMessage = null
                                }
                            }) {
                                Text(digit, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    if (biometricEnabled) {
                        KeypadCircle(onClick = onTriggerBiometric, filled = false) {
                            Icon(Icons.Outlined.Fingerprint, contentDescription = "Biometric unlock", tint = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        Box(modifier = Modifier.size(72.dp))
                    }
                    KeypadCircle(onClick = {
                        if (entered.length < 6) {
                            entered += "0"
                            errorMessage = null
                        }
                    }) {
                        Text("0", fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                    if (entered.length >= 4) {
                        KeypadCircle(onClick = ::submitPin, filled = true, primary = true) {
                            Icon(Icons.Outlined.Check, contentDescription = "Unlock", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    } else {
                        KeypadCircle(
                            onClick = { if (entered.isNotEmpty()) entered = entered.dropLast(1) },
                            filled = false
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadCircle(
    onClick: () -> Unit,
    filled: Boolean = true,
    primary: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg = when {
        primary -> MaterialTheme.colorScheme.primary
        filled -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.background
    }
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
