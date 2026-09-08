package com.simplereminder.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.simplereminder.ui.theme.AccentGreen
import com.simplereminder.ui.theme.AccentOrange
import com.simplereminder.ui.theme.AccentRed
import com.simplereminder.ui.theme.CardBackground
import com.simplereminder.ui.theme.PrimaryBackground
import com.simplereminder.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val healthStatus by viewModel.healthStatus.collectAsState()
    val signedOut by viewModel.signedOut.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Navigate to auth after sign-out
    LaunchedEffect(signedOut) {
        if (signedOut) onSignOut()
    }

    // Refresh status whenever we return to foreground (e.g. from system settings)
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshHealthStatus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PrimaryBackground),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = PrimaryBackground
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Reliability Health Check",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (healthStatus.allGood) {
                Text(
                    text = "All checks passed - reminders will fire reliably.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentGreen,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            // Notifications
            HealthCheckItem(
                title = "Notifications",
                description = if (healthStatus.notificationsEnabled)
                    "Enabled" else "Disabled - tap to fix",
                isOk = healthStatus.notificationsEnabled,
                onFix = if (!healthStatus.notificationsEnabled) {
                    { context.startActivity(viewModel.getNotificationSettingsIntent()) }
                } else null
            )

            // Exact alarms
            HealthCheckItem(
                title = "Exact Alarms",
                description = if (healthStatus.exactAlarmsAllowed)
                    "Allowed" else "Not allowed - reminders may be delayed",
                isOk = healthStatus.exactAlarmsAllowed,
                onFix = if (!healthStatus.exactAlarmsAllowed) {
                    {
                        viewModel.getExactAlarmSettingsIntent()?.let {
                            context.startActivity(it)
                        }
                    }
                } else null
            )

            // Battery optimization
            HealthCheckItem(
                title = "Battery Optimization",
                description = if (healthStatus.batteryOptimizationExempt)
                    "Unrestricted" else "Restricted - may prevent background alarms",
                isOk = healthStatus.batteryOptimizationExempt,
                onFix = if (!healthStatus.batteryOptimizationExempt) {
                    { context.startActivity(viewModel.getBatteryOptimizationIntent()) }
                } else null
            )

            // Samsung-specific guidance
            if (healthStatus.isSamsung) {
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = AccentOrange.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Samsung Device Detected",
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentOrange
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "For reliable notifications, please also:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "1. Go to Settings > Battery > Background usage limits",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "2. Remove Simple Reminder from \"Sleeping apps\" and \"Deep sleeping apps\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(viewModel.getSamsungBatterySettingsIntent())
                            }
                        ) {
                            Text("Open Battery Settings")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Account Section
            Text(
                text = "Account",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    viewModel.userEmail?.let { email ->
                        Text(
                            text = "Signed in as",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.signOut() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Sign Out", color = AccentRed)
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Text(
                text = "Simple Reminder v1.0.3",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = "Reliable reminders for Android with cloud sync.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HealthCheckItem(
    title: String,
    description: String,
    isOk: Boolean,
    onFix: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isOk) AccentGreen else AccentRed,
                modifier = Modifier.size(24.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOk) AccentGreen else AccentRed
                )
            }

            if (onFix != null) {
                OutlinedButton(onClick = onFix) {
                    Text("Fix")
                }
            }
        }
    }
}

