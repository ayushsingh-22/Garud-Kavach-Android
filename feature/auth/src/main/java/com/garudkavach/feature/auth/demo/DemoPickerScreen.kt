package com.garudkavach.feature.auth.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.garudkavach.core.auth.repository.AuthRepository
import com.garudkavach.core.designsystem.R
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.theme.AccentIndigo
import com.garudkavach.core.designsystem.theme.AccentTeal
import com.garudkavach.core.designsystem.theme.AccentViolet
import com.garudkavach.core.designsystem.theme.SeverityLow
import com.garudkavach.core.network.demo.DemoMode
import com.garudkavach.core.network.model.Role
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class DemoPickerViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    /** Persists a local demo session; RootNavGraph then swaps to that role's nav host. */
    fun start(role: Role) {
        authRepository.startDemo(role)
    }
}

@Composable
fun DemoPickerRoute(
    onBack: () -> Unit,
    viewModel: DemoPickerViewModel = hiltViewModel(),
) {
    DemoPickerScreen(onBack = onBack, onPick = viewModel::start)
}

private data class RoleStyle(val icon: ImageVector, val tint: Color)

@Composable
private fun roleStyle(role: Role): RoleStyle = when (role) {
    Role.SUPERADMIN -> RoleStyle(Icons.Filled.AdminPanelSettings, MaterialTheme.colorScheme.primary)
    Role.MANAGER -> RoleStyle(Icons.Filled.Groups, SeverityLow)
    Role.HR -> RoleStyle(Icons.Filled.Badge, AccentViolet)
    Role.FINANCE -> RoleStyle(Icons.Filled.AccountBalance, AccentTeal)
    Role.CUSTOMER -> RoleStyle(Icons.Filled.Person, AccentIndigo)
    Role.GUARD -> RoleStyle(Icons.Filled.Person, MaterialTheme.colorScheme.primary)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DemoPickerScreen(onBack: () -> Unit, onPick: (Role) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Try the demo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to sign in")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.garud_kavach_logo),
                contentDescription = "Garud Kavach",
                modifier = Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(100.dp),
                contentScale = ContentScale.Fit,
            )
            Text(
                "Explore Garud Kavach as",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Text(
                "Pick a role to see the app with realistic sample data. No account needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp),
            )

            DemoMode.ROLES.forEach { role ->
                val style = roleStyle(role)
                GkCard(onClick = { onPick(role) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(style.tint.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(style.icon, contentDescription = null, tint = style.tint)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(DemoMode.displayName(role), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                DemoMode.description(role),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp).padding(top = 2.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Everything runs on your device. Nothing is sent to the server, and changes reset when you exit the demo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
