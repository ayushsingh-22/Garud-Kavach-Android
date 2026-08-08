package com.garudkavach.feature.customer.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.designsystem.theme.AccentIndigo
import com.garudkavach.core.designsystem.theme.AccentRose
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.designsystem.theme.GkAmber
import com.garudkavach.core.designsystem.theme.GkNavy
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.model.BookingQuery
import com.garudkavach.core.network.model.QueryStatus
import java.text.NumberFormat
import java.util.Locale

private val serviceOptions = listOf(
    "Bodyguard Services",
    "Transport Security",
    "Corporate Guards",
    "Society Guards",
    "Event Security",
    "CCTV Surveillance",
)

@Composable
fun MyBookingsRoute(
    modifier: Modifier = Modifier,
    viewModel: MyBookingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedBooking by remember { mutableStateOf<BookingQuery?>(null) }
    when {
        state.loading -> GkLoadingState(modifier)
        state.error != null -> RetryState(state.error!!, viewModel::retry, modifier)
        state.bookings.isEmpty() -> GkEmptyState("No bookings yet. Create your first security request.", modifier)
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text("My Bookings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            items(state.bookings, key = { it.id }) { booking -> BookingCard(booking, onClick = { selectedBooking = booking }) }
        }
    }
    selectedBooking?.let { booking -> BookingDetailSheet(booking, onDismiss = { selectedBooking = null }) }
}

@Composable
private fun BookingCard(booking: BookingQuery, onClick: () -> Unit) {
    val (accentColor, serviceIcon) = serviceAccent(booking.serviceType)
    GkCard(Modifier.fillMaxWidth(), onClick = onClick, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.16f)) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(serviceIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(booking.serviceType, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            StatusPill(booking.status)
        }
        Text("Reference #${booking.id} · ${booking.guardCount} guard(s) · ${booking.durationValue} ${booking.durationType}", style = MaterialTheme.typography.bodyMedium)
        if (booking.assignedGuards.isNotEmpty()) {
            Text("Assigned: ${booking.assignedGuards.joinToString { it.guardName }}", style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider(Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(booking.submittedAt.take(10), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(currency(booking.cost), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun StatusPill(status: QueryStatus) {
    val (container, foreground) = when (status) {
        QueryStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        QueryStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        QueryStatus.RESOLVED -> StatusOnDuty.copy(alpha = 0.16f) to StatusOnDuty
        QueryStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else -> StatusOffDuty.copy(alpha = 0.16f) to StatusOffDuty
    }
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(
            status.displayName,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun NewBookingRoute(
    onViewBookings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookingWizardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (state.loadingProfile) {
        GkLoadingState(modifier)
        return
    }
    state.submittedId?.let { id ->
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(id) { visible = true }
            AnimatedVisibility(visible, enter = fadeIn(tween(280)) + scaleIn(tween(280), initialScale = 0.9f)) {
                GkCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(shape = CircleShape, color = StatusOnDuty.copy(alpha = 0.16f)) {
                            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusOnDuty, modifier = Modifier.size(32.dp))
                            }
                        }
                        Text("Booking submitted", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Your reference is #$id. Our team will review it shortly.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Button(onClick = onViewBookings, modifier = Modifier.fillMaxWidth()) { Text("View bookings") }
                        OutlinedButton(onClick = viewModel::reset, modifier = Modifier.fillMaxWidth()) { Text("Create another") }
                    }
                }
            }
        }
        return
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("New Booking", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Step ${state.step} of 3", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(
                progress = { state.step / 3f },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
        state.profileLoadNotice?.let { com.garudkavach.core.designsystem.component.OverviewPartialWarning(it) }
        when (state.step) {
            1 -> BookingBasics(state.draft, viewModel::updateDraft)
            2 -> BookingAddOns(state.draft, viewModel::updateDraft)
            else -> BookingReview(state.draft)
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.step > 1) OutlinedButton(onClick = viewModel::back, modifier = Modifier.weight(1f)) { Text("Back") }
            Button(
                onClick = if (state.step < 3) viewModel::next else viewModel::submit,
                enabled = !state.submitting,
                modifier = Modifier.weight(1f),
            ) { Text(if (state.step < 3) "Continue" else if (state.submitting) "Submitting…" else "Confirm") }
        }
    }
}

@Composable
private fun BookingBasics(draft: BookingDraft, update: ((BookingDraft) -> BookingDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(draft.name, { value -> update { it.copy(name = value) } }, Modifier.fillMaxWidth(), label = { Text("Contact name") })
        OutlinedTextField(draft.email, { value -> update { it.copy(email = value) } }, Modifier.fillMaxWidth(), label = { Text("Email") })
        OutlinedTextField(draft.phone, { value -> update { it.copy(phone = value) } }, Modifier.fillMaxWidth(), label = { Text("Phone") })
        Text("Service", fontWeight = FontWeight.SemiBold)
        serviceOptions.forEach { service ->
            val (accentColor, serviceIcon) = serviceAccent(service)
            val selected = draft.service == service
            FilterChip(
                selected = selected,
                onClick = { update { it.copy(service = service) } },
                label = { Text(service) },
                leadingIcon = {
                    Icon(
                        serviceIcon,
                        contentDescription = null,
                        tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.16f),
                    selectedLabelColor = accentColor,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        OutlinedTextField(draft.guardCount, { value -> update { it.copy(guardCount = value.filter(Char::isDigit)) } }, Modifier.fillMaxWidth(), label = { Text("Number of guards") })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("hours", "days", "months")) { type ->
                FilterChip(draft.durationType == type, { update { it.copy(durationType = type) } }, { Text(type) })
            }
        }
        OutlinedTextField(draft.durationValue, { value -> update { it.copy(durationValue = value) } }, Modifier.fillMaxWidth(), label = { Text("Duration") })
    }
}

@Composable
private fun BookingAddOns(draft: BookingDraft, update: ((BookingDraft) -> BookingDraft) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Optional equipment", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        AddOn("CCTV Camera", Icons.Filled.Videocam, GkAmber, 500, draft.cameraRequired) { update { it.copy(cameraRequired = !it.cameraRequired) } }
        AddOn("Vehicle", Icons.Filled.DirectionsCar, AccentTeal, 2_500, draft.vehicleRequired) { update { it.copy(vehicleRequired = !it.vehicleRequired) } }
        AddOn("First Aid Kit", Icons.Filled.MedicalServices, AccentRose, 150, draft.firstAid) { update { it.copy(firstAid = !it.firstAid) } }
        AddOn("Walkie Talkie", Icons.Filled.Radio, AccentIndigo, 500, draft.walkieTalkie) { update { it.copy(walkieTalkie = !it.walkieTalkie) } }
        AddOn("Bulletproof Vest", Icons.Filled.Shield, GkNavy, 2_000, draft.bulletProof) { update { it.copy(bulletProof = !it.bulletProof) } }
        AddOn("Fire Safety", Icons.Filled.LocalFireDepartment, StatusSos, 750, draft.fireSafety) { update { it.copy(fireSafety = !it.fireSafety) } }
        OutlinedTextField(draft.message, { value -> update { it.copy(message = value) } }, Modifier.fillMaxWidth(), label = { Text("Additional instructions") }, minLines = 3)
    }
}

@Composable
private fun AddOn(label: String, icon: ImageVector, accentColor: Color, price: Int, checked: Boolean, onClick: () -> Unit) {
    GkCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (checked) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.18f)) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(label, Modifier.weight(1f))
            Text("+${currency(price.toDouble())}", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = checked, onCheckedChange = { onClick() })
        }
    }
}

@Composable
private fun BookingReview(draft: BookingDraft) {
    GkCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Review request", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(draft.service, fontWeight = FontWeight.SemiBold)
        Text("${draft.guardCount} guard(s) for ${draft.durationValue} ${draft.durationType}")
        Text("Contact: ${draft.name} · ${draft.phone}")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Base: ${currency((draft.guardCount.toIntOrNull() ?: 1) * 1_000.0)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Service fee: ${currency(1_000.0)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Total includes add-ons and 18% GST", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(currency(estimateBookingCost(draft).toDouble()), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

private enum class ProfileMode { VIEW, EDIT_PROFILE, CHANGE_PASSWORD }

@Composable
fun CustomerProfileRoute(
    modifier: Modifier = Modifier,
    viewModel: CustomerProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var mode by remember { mutableStateOf(ProfileMode.VIEW) }
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbar.showSnackbar(it)
            viewModel.dismissNotice()
        }
    }
    Scaffold(modifier = modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        when {
            state.loading -> GkLoadingState(Modifier.padding(padding))
            state.error != null -> RetryState(state.error!!, viewModel::retry, Modifier.padding(padding))
            else -> Column(
                Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("My Profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

                GkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                state.profile?.name?.takeIf { it.isNotBlank() } ?: "Customer",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(state.profile?.email.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                when (mode) {
                    ProfileMode.VIEW -> {
                        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Account details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            DetailRow("Phone", state.profile?.phone?.takeIf { it.isNotBlank() } ?: "Not provided")
                            DetailRow("Company", state.profile?.company?.takeIf { it.isNotBlank() } ?: "Not provided")
                            DetailRow("Address", state.profile?.address?.takeIf { it.isNotBlank() } ?: "Not provided")
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { mode = ProfileMode.EDIT_PROFILE }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Edit profile")
                            }
                            OutlinedButton(onClick = { mode = ProfileMode.CHANGE_PASSWORD }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Password")
                            }
                        }
                    }
                    ProfileMode.EDIT_PROFILE -> {
                        val draft = state.draft
                        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Edit profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(draft.name, { value -> viewModel.updateDraft { it.copy(name = value) } }, Modifier.fillMaxWidth(), label = { Text("Name") })
                            OutlinedTextField(draft.phone, { value -> viewModel.updateDraft { it.copy(phone = value) } }, Modifier.fillMaxWidth(), label = { Text("Phone") })
                            OutlinedTextField(draft.company, { value -> viewModel.updateDraft { it.copy(company = value) } }, Modifier.fillMaxWidth(), label = { Text("Company") })
                            OutlinedTextField(draft.address, { value -> viewModel.updateDraft { it.copy(address = value) } }, Modifier.fillMaxWidth(), label = { Text("Address") }, minLines = 2)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { mode = ProfileMode.VIEW }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                                Button(
                                    onClick = { viewModel.saveProfile(); mode = ProfileMode.VIEW },
                                    enabled = !state.saving,
                                    modifier = Modifier.weight(1f),
                                ) { Text(if (state.saving) "Saving…" else "Save") }
                            }
                        }
                    }
                    ProfileMode.CHANGE_PASSWORD -> {
                        GkCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Change password", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(oldPassword, { oldPassword = it }, Modifier.fillMaxWidth(), label = { Text("Current password") }, visualTransformation = PasswordVisualTransformation())
                            OutlinedTextField(newPassword, { newPassword = it }, Modifier.fillMaxWidth(), label = { Text("New password") }, visualTransformation = PasswordVisualTransformation())
                            OutlinedTextField(confirmation, { confirmation = it }, Modifier.fillMaxWidth(), label = { Text("Confirm new password") }, visualTransformation = PasswordVisualTransformation())
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        mode = ProfileMode.VIEW
                                        oldPassword = ""; newPassword = ""; confirmation = ""
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        viewModel.changePassword(oldPassword, newPassword, confirmation)
                                        mode = ProfileMode.VIEW
                                        oldPassword = ""; newPassword = ""; confirmation = ""
                                    },
                                    enabled = !state.saving,
                                    modifier = Modifier.weight(1f),
                                ) { Text("Update") }
                            }
                        }
                    }
                }

                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                com.garudkavach.core.designsystem.theme.GkThemeModePicker(Modifier.padding(horizontal = 0.dp))
            }
        }
    }
}

@Composable
private fun RetryState(message: String, retry: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(message, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = retry) { Text("Retry") }
        }
    }
}

private fun currency(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
