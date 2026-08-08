package com.garudkavach.feature.auth.guardlogin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun GuardLoginRoute(
    onBackToLogin: () -> Unit,
    viewModel: GuardLoginViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = "Guard Sign In", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Enter the license number issued to you.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 16.dp, top = 4.dp),
            )

            OutlinedTextField(
                value = uiState.licenseNumber,
                onValueChange = viewModel::onLicenseNumberChange,
                label = { Text("License number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            uiState.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
            }

            Button(
                onClick = viewModel::submit,
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Text(if (uiState.isLoading) "Checking..." else "Continue")
            }

            TextButton(onClick = onBackToLogin) { Text("Not a guard? Back to login") }
        }
    }
}
