package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.IntentHelpers
import com.example.data.MoreSubScreen
import com.example.data.St901SmsParser
import com.example.ui.TrackerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MoreHubScreen(
    state: TrackerUiState,
    onOpenSubScreen: (MoreSubScreen) -> Unit,
    onToggleGeofence: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onEnablePin: (String) -> Boolean,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    val pw = St901SmsParser.normalizePassword(state.device.smsPassword)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header (Exact Screenshot 1!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("আরও", style = MaterialTheme.typography.headlineSmall)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = state.trackingMode.labelBn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 2x2 Feature Card Grid (Exact Screenshot 1 Layout!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreFeatureTile(
                    icon = Icons.Filled.BarChart,
                    iconBg = Color(0xFFFFEDE8),
                    iconTint = Color(0xFFD9532F),
                    title = "KM রিপোর্ট",
                    onClick = { onOpenSubScreen(MoreSubScreen.KM_SUMMARY) },
                    testTag = "more_tile_reports",
                    modifier = Modifier.weight(1f)
                )
                MoreFeatureTile(
                    icon = Icons.Filled.Build,
                    iconBg = Color(0xFFE7F6EC),
                    iconTint = Color(0xFF1F7A3E),
                    title = "মেইনটেন্যান্স",
                    onClick = { onOpenSubScreen(MoreSubScreen.MAINTENANCE) },
                    testTag = "more_tile_maintenance",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoreFeatureTile(
                    icon = Icons.Filled.Checklist,
                    iconBg = Color(0xFFFFF3DC),
                    iconTint = Color(0xFFC27803),
                    title = "সেটআপ গাইড",
                    onClick = { onOpenSubScreen(MoreSubScreen.SETUP_WIZARD) },
                    testTag = "more_tile_setup",
                    modifier = Modifier.weight(1f)
                )
                MoreFeatureTile(
                    icon = Icons.Filled.Settings,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "ট্র্যাকার সেটিংস",
                    onClick = { onOpenSubScreen(MoreSubScreen.TRACKER_SETTINGS) },
                    testTag = "more_tile_tracker",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(2.dp))

            // Quick Toggle Rows (Screenshot 1!)
            MoreSwitchRow(
                icon = Icons.Filled.Radar,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "জিও-ফেন্স অ্যালার্ট",
                subtitle = "সীমানা: ${state.device.geofenceRadiusMeters} মিটার",
                checked = state.device.geofenceEnabled,
                onCheckedChange = onToggleGeofence,
                testTag = "more_switch_geofence"
            )
            MoreSwitchRow(
                icon = Icons.Filled.DarkMode,
                iconBg = Color(0xFFFFF3DC),
                iconTint = Color(0xFFB86B00),
                title = "ডার্ক মোড",
                subtitle = if (state.darkMode) "চালু আছে" else "হালকা থিম চালু আছে",
                checked = state.darkMode,
                onCheckedChange = onToggleDarkMode,
                testTag = "more_switch_darkmode"
            )
            MoreSwitchRow(
                icon = Icons.Filled.Lock,
                iconBg = Color(0xFFE7F6EC),
                iconTint = Color(0xFF1F7A3E),
                title = "পার্সোনাল PIN লক",
                subtitle = if (state.isPinEnabled) "চালু আছে — শুধু আপনি ঢুকবেন" else "৪ সংখ্যার PIN দিয়ে লক করুন",
                checked = state.isPinEnabled,
                onCheckedChange = { enable ->
                    if (enable) {
                        pinInput = ""
                        showPinDialog = true
                    } else {
                        onDisablePin()
                    }
                },
                testTag = "more_switch_pin"
            )

            if (state.isPinEnabled) {
                OutlinedButton(
                    onClick = onLockNow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("এখনই অ্যাপ লক করুন")
                }
            }

            // Quick Copy Card (Screenshot 6 style!)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSubScreen(MoreSubScreen.TRACKER_SETTINGS) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("আমার ST-901 তথ্য", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "এক ট্যাপে SIM নম্বর ও Device ID কপি করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                    CopyInfoField(
                        label = "GP সিম নম্বর",
                        value = state.device.simNumber.ifBlank { "সেট করা হয়নি" },
                        onCopy = {
                            if (state.device.simNumber.isNotBlank()) {
                                IntentHelpers.copyToClipboard(context, "SIM", state.device.simNumber)
                            }
                        }
                    )
                    CopyInfoField(
                        label = "Device ID / IMEI • SMS PIN: $pw",
                        value = state.device.deviceId.ifBlank { "সেট করা হয়নি" },
                        onCopy = {
                            if (state.device.deviceId.isNotBlank()) {
                                IntentHelpers.copyToClipboard(context, "Device ID", state.device.deviceId)
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("৪ সংখ্যার PIN সেট করুন") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4) pinInput = it.filter(Char::isDigit) },
                    label = { Text("নতুন PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onEnablePin(pinInput)) showPinDialog = false
                    },
                    enabled = pinInput.length == 4
                ) {
                    Text("চালু করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("বাতিল") }
            }
        )
    }
}

@Composable
private fun MoreFeatureTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MoreSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = iconBg,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun CopyInfoField(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    value,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "কপি", modifier = Modifier.size(18.dp))
            }
        }
    }
}
