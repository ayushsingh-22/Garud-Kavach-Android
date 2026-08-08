package com.garudkavach.feature.auth.signup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SignupRoute(
    onSignupComplete: () -> Unit,
    onBackToLogin: () -> Unit,
    viewModel: SignupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp)) {
            Text(text = "Create account", style = MaterialTheme.typography.titleLarge)

            when (uiState.step) {
                SignupStep.ACCOUNT_TYPE -> AccountTypeStep(onSelect = viewModel::selectAccountType)
                SignupStep.SECURITY_CODE -> SecurityCodeStep(
                    code = uiState.securityCode,
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    onCodeChange = viewModel::onSecurityCodeChange,
                    onSubmit = viewModel::submitSecurityCode,
                    onBack = viewModel::goBack,
                )
                SignupStep.ROLE_PICKER -> RolePickerStep(onSelect = viewModel::selectAdminRole, onBack = viewModel::goBack)
                SignupStep.DETAILS -> DetailsStep(
                    uiState = uiState,
                    onNameChange = viewModel::onNameChange,
                    onEmailChange = viewModel::onEmailChange,
                    onPasswordChange = viewModel::onPasswordChange,
                    onSubmit = viewModel::submitDetails,
                    onBack = viewModel::goBack,
                )
                SignupStep.DONE -> DoneStep(onContinue = onSignupComplete)
            }

            TextButton(onClick = onBackToLogin) { Text("Already have an account? Log in") }
        }
    }
}

@Composable
private fun AccountTypeStep(onSelect: (AccountType) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
        Text("I am signing up as a:", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { onSelect(AccountType.CUSTOMER) }, modifier = Modifier.fillMaxWidth()) {
            Text("Customer")
        }
        OutlinedButton(onClick = { onSelect(AccountType.ADMIN) }, modifier = Modifier.fillMaxWidth()) {
            Text("Staff member (Manager / HR / Finance)")
        }
    }
}

@Composable
private fun SecurityCodeStep(
    code: String,
    isLoading: Boolean,
    errorMessage: String?,
    onCodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Enter the admin security code provided by your organization.", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = code,
            onValueChange = onCodeChange,
            label = { Text("Security code") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
        Button(onClick = onSubmit, enabled = !isLoading, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text(if (isLoading) "Verifying..." else "Continue")
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun RolePickerStep(onSelect: (String) -> Unit, onBack: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
        Text("Select your role:", style = MaterialTheme.typography.bodyMedium)
        listOf("manager" to "Manager", "hr" to "HR", "finance" to "Finance").forEach { (value, label) ->
            OutlinedButton(onClick = { onSelect(value) }, modifier = Modifier.fillMaxWidth()) {
                Text(label)
            }
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun DetailsStep(
    uiState: SignupUiState,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        OutlinedTextField(
            value = uiState.name,
            onValueChange = onNameChange,
            label = { Text("Full name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = uiState.email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        OutlinedTextField(
            value = uiState.password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        uiState.errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
        }
        Button(onClick = onSubmit, enabled = !uiState.isLoading, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text(if (uiState.isLoading) "Creating account..." else "Create account")
        }
        TextButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun DoneStep(onContinue: () -> Unit) {
    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Account created. You can now log in.", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            Text("Go to login")
        }
    }
}
