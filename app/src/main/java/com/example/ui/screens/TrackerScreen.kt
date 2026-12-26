package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.TrackerDeviceEntity
import com.example.data.VehicleType
import com.example.ui.TrackerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TrackerScreen(
    state: TrackerUiState,
    initialTraccarPassword: String,
    onSaveDevice: (TrackerDeviceEntity, String?) -> Unit,
    onSyncTraccar: () -> Unit,
    onToggleGeofence: (enabled: Boolean, radiusMeters: Int) -> Unit,
    onSetCurrentLocationGeofence: (radiusMeters: Int) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onEnablePin: (String) -> Boolean,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onClearCommandLogs: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val device = state.device
    var name by remember(device.updatedAt) { mutableStateOf(device.name) }
    var vehiclePlate by remember(device.updatedAt) { mutableStateOf(device.vehiclePlate) }
    var simNumber by remember(device.updatedAt) { mutableStateOf(device.simNumber) }
    var deviceId by remember(device.updatedAt) { mutableStateOf(device.deviceId) }
    var smsPassword by remember(device.updatedAt) { mutableStateOf(device.smsPassword) }
    var vehicleType by remember(device.updatedAt) { mutableStateOf(device.vehicleTypeEnum()) }
    var apn by remember(device.updatedAt) { mutableStateOf(device.apn) }
    var serverHost by remember(device.updatedAt) { mutableStateOf(device.serverHost) }
    var serverPort by remember(device.updatedAt) { mutableStateOf(device.serverPort.toString()) }
    var timezoneOffset by remember(device.updatedAt) { mutableStateOf(device.timezoneOffset) }
    var traccarUrl by remember(device.updatedAt) { mutableStateOf(device.traccarUrl) }
    var traccarEmail by remember(device.updatedAt) { mutableStateOf(device.traccarEmail) }
    var traccarPass by remember { mutableStateOf(initialTraccarPassword) }
    var showTraccarPass by remember { mutableStateOf(false) }

    var radiusSlider by remember(device.geofenceRadiusMeters) {
        mutableFloatStateOf(device.geofenceRadiusMeters.toFloat())
    }
    var showPinDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }

    LaunchedEffect(initialTraccarPassword) {
        if (traccarPass.isEmpty() && initialTraccarPassword.isNotEmpty()) {
            traccarPass = initialTraccarPassword
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_red_1798312985403)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                    }
                }
                Text(
                    text = "আমার ST-901 ট্র্যাকার",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            // Hero hardware banner
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Box {
                    AsyncImage(
                        model = R.drawable.img_hero_red_1798312985403,
                        contentDescription = "SinoTrack ST-901 হার্ডওয়্যার ট্র্যাকার",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "SinoTrack ST-901",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${vehicleType.labelBn} • SMS ও Traccar API সমর্থিত",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Primary Device Config Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ডিভাইস তথ্য", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("ট্র্যাকারের নাম") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tracker_name_input")
                    )

                    OutlinedTextField(
                        value = vehiclePlate,
                        onValueChange = { vehiclePlate = it },
                        label = { Text("গাড়ি / বাইক নম্বর (যেমন: DM-GA-16-9495)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tracker_plate_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VehicleType.entries.forEach { type ->
                            FilterChip(
                                selected = vehicleType == type,
                                onClick = { vehicleType = type },
                                label = { Text(type.labelBn) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = simNumber,
                        onValueChange = { simNumber = it },
                        label = { Text("ST-901 সিম নম্বর") },
                        placeholder = { Text("01XXXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tracker_sim_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = deviceId,
                            onValueChange = { deviceId = it },
                            label = { Text("Device ID / IMEI") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("tracker_device_id_input")
                        )
                        OutlinedTextField(
                            value = smsPassword,
                            onValueChange = { if (it.length <= 4) smsPassword = it.filter(Char::isDigit) },
                            label = { Text("PIN (0000)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("tracker_password_input")
                        )
                    }

                    HorizontalDivider()
                    Text("নেটওয়ার্ক ও সার্ভার কমান্ড প্যারামিটার", style = MaterialTheme.typography.titleSmall)

                    OutlinedTextField(
                        value = apn,
                        onValueChange = { apn = it },
                        label = { Text("সিম APN (803 কমান্ড)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = serverHost,
                            onValueChange = { serverHost = it },
                            label = { Text("Server IP / Host") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f)
                        )
                        OutlinedTextField(
                            value = serverPort,
                            onValueChange = { serverPort = it.filter(Char::isDigit) },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = serverHost == "45.112.204.245" && serverPort == "8090",
                            onClick = {
                                serverHost = "45.112.204.245"
                                serverPort = "8090"
                            },
                            label = { Text("SinoTrack Pro (8090)") }
                        )
                        FilterChip(
                            selected = timezoneOffset == "E06",
                            onClick = { timezoneOffset = "E06" },
                            label = { Text("বাংলাদেশ UTC+6 (E06)") }
                        )
                    }

                    Button(
                        onClick = {
                            val updated = device.copy(
                                name = name.trim().ifBlank { "আমার ST-901" },
                                vehiclePlate = vehiclePlate.trim(),
                                simNumber = simNumber.trim(),
                                deviceId = deviceId.trim(),
                                smsPassword = smsPassword.ifBlank { "0000" },
                                vehicleType = vehicleType.name,
                                apn = apn.trim().ifBlank { "gpinternet" },
                                serverHost = serverHost.trim().ifBlank { "45.112.204.245" },
                                serverPort = serverPort.toIntOrNull() ?: 8090,
                                timezoneOffset = timezoneOffset.trim().ifBlank { "E06" },
                                traccarUrl = traccarUrl.trim(),
                                traccarEmail = traccarEmail.trim()
                            )
                            onSaveDevice(updated, traccarPass)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_tracker_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ট্র্যাকার তথ্য সেভ করুন")
                    }
                }
            }

            // Geofence Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ম্যাপ জিও-ফেন্স", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "ব্যাসার্ধ: ${radiusSlider.roundToInt()} মিটার",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = device.geofenceEnabled,
                            onCheckedChange = { onToggleGeofence(it, radiusSlider.roundToInt()) },
                            modifier = Modifier.testTag("geofence_switch")
                        )
                    }
                    Slider(
                        value = radiusSlider,
                        onValueChange = { radiusSlider = it },
                        valueRange = 100f..5000f,
                        onValueChangeFinished = {
                            if (device.geofenceEnabled) {
                                onToggleGeofence(true, radiusSlider.roundToInt())
                            }
                        }
                    )
                    OutlinedButton(
                        onClick = { onSetCurrentLocationGeofence(radiusSlider.roundToInt()) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("বর্তমান লোকেশনকে কেন্দ্র করুন")
                    }
                }
            }

            // Optional Traccar Server API Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("অনলাইন সার্ভার সিঙ্ক (ঐচ্ছিক - Traccar)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "আপনার ST-901 যদি কোনো Traccar সার্ভারে যুক্ত থাকে, তাহলে এখানে তথ্য দিয়ে সরাসরি লাইভ লোকেশন আনতে পারবেন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = traccarUrl,
                        onValueChange = { traccarUrl = it },
                        label = { Text("Traccar Server URL") },
                        placeholder = { Text("https://demo.traccar.org") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = traccarEmail,
                        onValueChange = { traccarEmail = it },
                        label = { Text("ইমেইল") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = traccarPass,
                        onValueChange = { traccarPass = it },
                        label = { Text("পাসওয়ার্ড") },
                        singleLine = true,
                        visualTransformation = if (showTraccarPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showTraccarPass = !showTraccarPass }) {
                                Icon(
                                    if (showTraccarPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "পাসওয়ার্ড দেখুন/লুকান"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledTonalButton(
                        onClick = {
                            val updated = device.copy(
                                traccarUrl = traccarUrl.trim(),
                                traccarEmail = traccarEmail.trim(),
                                deviceId = deviceId.trim()
                            )
                            onSaveDevice(updated, traccarPass)
                            onSyncTraccar()
                        },
                        enabled = !state.isSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tracker_sync_traccar_button")
                    ) {
                        if (state.isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("সেভ ও সিঙ্ক করুন")
                    }
                }
            }

            // Personal Privacy & Appearance Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("নিরাপত্তা ও থিম", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("ডার্ক মোড", style = MaterialTheme.typography.bodyLarge)
                        }
                        Switch(
                            checked = state.darkMode,
                            onCheckedChange = onToggleDarkMode,
                            modifier = Modifier.testTag("dark_mode_switch")
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("পার্সোনাল PIN লক", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (state.isPinEnabled) "চালু আছে — শুধু আপনি ঢুকতে পারবেন"
                                    else "অ্যাপ লক করতে ৪ সংখ্যার PIN দিন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = state.isPinEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    newPinInput = ""
                                    showPinDialog = true
                                } else {
                                    onDisablePin()
                                }
                            },
                            modifier = Modifier.testTag("pin_lock_switch")
                        )
                    }

                    if (state.isPinEnabled) {
                        OutlinedButton(
                            onClick = onLockNow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("এখনই লক করুন")
                        }
                    }
                }
            }

            // Recent Command Log Card
            if (state.commandLogs.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("সাম্প্রতিক কমান্ড লগ", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = onClearCommandLogs) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "লগ মুছুন",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }
                        state.commandLogs.take(8).forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.titleBn, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${log.actionType} • ${fmt.format(Date(log.timestampMillis))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = log.commandText,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("৪ সংখ্যার PIN সেট করুন") },
            text = {
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { if (it.length <= 4) newPinInput = it.filter(Char::isDigit) },
                    label = { Text("নতুন PIN") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_pin_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onEnablePin(newPinInput)) {
                            showPinDialog = false
                        }
                    },
                    enabled = newPinInput.length == 4,
                    modifier = Modifier.testTag("confirm_setup_pin_button")
                ) {
                    Text("চালু করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
