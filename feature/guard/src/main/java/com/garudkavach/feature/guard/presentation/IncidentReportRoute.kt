package com.garudkavach.feature.guard.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.network.model.IncidentSeverity
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncidentReportRoute(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IncidentReportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var cameraPermissionGranted by remember {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        androidx.compose.runtime.mutableStateOf(granted)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraPermissionGranted = granted
        if (!granted) viewModel.skipPhoto()
    }

    when {
        state.submitted -> IncidentSubmittedScreen(
            queuedOffline = state.queuedOffline,
            onDone = { viewModel.reset(); onDone() },
            modifier = modifier,
        )
        state.step is IncidentStep.Camera -> {
            if (cameraPermissionGranted) {
                IncidentCameraCapture(
                    onCaptured = viewModel::onPhotoCaptured,
                    onCancel = onDone,
                    onSkip = viewModel::skipPhoto,
                    modifier = modifier,
                )
            } else {
                CameraPermissionRequest(
                    onRequest = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onSkip = viewModel::skipPhoto,
                    modifier = modifier,
                )
            }
        }
        else -> IncidentFormScreen(
            state = state,
            onTitleChange = { title -> viewModel.updateDraft { it.copy(title = title) } },
            onDescriptionChange = { desc -> viewModel.updateDraft { it.copy(description = desc) } },
            onSeverityChange = { sev -> viewModel.updateDraft { it.copy(severity = sev) } },
            onRetakePhoto = viewModel::retakePhoto,
            onSubmit = viewModel::submit,
            modifier = modifier,
        )
    }
}

@Composable
private fun CameraPermissionRequest(onRequest: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Camera access needed", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Attach a photo to your incident report. You can also continue without one.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) { Text("Allow camera access") }
        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onSkip) { Text("Continue without a photo") }
    }
}

@Composable
private fun IncidentFormScreen(
    state: IncidentReportState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSeverityChange: (IncidentSeverity) -> Unit,
    onRetakePhoto: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Report an incident", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }

        state.photo?.let { photo ->
            item {
                val bitmap = remember(photo) { BitmapFactory.decodeByteArray(photo.jpegBytes, 0, photo.jpegBytes.size) }
                GkCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Captured incident photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                        )
                    }
                    OutlinedButton(onClick = onRetakePhoto, modifier = Modifier.padding(12.dp)) { Text("Retake photo") }
                }
            }
        }

        item {
            Text("Severity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IncidentSeverity.entries.forEach { severity ->
                    FilterChip(
                        selected = state.draft.severity == severity,
                        onClick = { onSeverityChange(severity) },
                        label = { Text(severity.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.draft.title,
                onValueChange = onTitleChange,
                label = { Text("Title") },
                isError = state.errors.title != null,
                supportingText = { state.errors.title?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
        item {
            OutlinedTextField(
                value = state.draft.description,
                onValueChange = onDescriptionChange,
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth().height(140.dp),
            )
        }

        state.submitError?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

        item {
            Button(onClick = onSubmit, enabled = !state.submitting, modifier = Modifier.fillMaxWidth()) {
                if (state.submitting) {
                    CircularProgressIndicator(modifier = Modifier.height(20.dp).aspectRatio(1f), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Submit report")
                }
            }
        }
    }
}

@Composable
private fun IncidentSubmittedScreen(queuedOffline: Boolean, onDone: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            if (queuedOffline) "Report saved" else "Report submitted",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            if (queuedOffline) {
                "You're offline — this report will be sent automatically once you're back online."
            } else {
                "Your incident report has been sent to the operations team."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
        Button(onClick = onDone) { Text("Done") }
    }
}
