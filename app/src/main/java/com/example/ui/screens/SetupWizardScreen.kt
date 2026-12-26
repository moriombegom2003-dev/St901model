package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppTab
import com.example.data.IntentHelpers
import com.example.data.St901SmsParser
import androidx.compose.material3.IconButton
import com.example.data.TrackingMode
import com.example.ui.TrackerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SetupWizardScreen(
    state: TrackerUiState,
    onSaveQuickSimInfo: (sim: String, password: String, deviceId: String, apn: String) -> Unit,
    onSelectMode: (TrackingMode) -> Unit,
    onSelectServer: (host: String, port: Int) -> Unit,
    onToggleStepDone: (step: Int, done: Boolean) -> Unit,
    onPasteSmsClick: () -> Unit,
    onSyncTraccarClick: () -> Unit,
    onGoToTab: (AppTab) -> Unit,
    onOpenTrackerSettings: () -> Unit,
    onLogCommand: (titleBn: String, cmd: String, type: String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val context = LocalContext.current
    val device = state.device
    val pw = St901SmsParser.normalizePassword(device.smsPassword)

    var expandedStep by remember {
        mutableIntStateOf(
            (1..5).firstOrNull { !state.completedSteps.contains(it) } ?: 1
        )
    }

    var simInput by remember(device.simNumber) { mutableStateOf(device.simNumber) }
    var pwInput by remember(device.smsPassword) { mutableStateOf(device.smsPassword) }
    var idInput by remember(device.deviceId) { mutableStateOf(device.deviceId) }
    var apnInput by remember(device.apn) { mutableStateOf(device.apn.ifBlank { "gpinternet" }) }
    var hostInput by remember(device.serverHost) { mutableStateOf(device.serverHost) }
    var portInput by remember(device.serverPort) { mutableStateOf(device.serverPort.toString()) }

    val progress = state.completedSteps.size / 5f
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Progress Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column {
                    Box {
                        AsyncImage(
                            model = R.drawable.img_hero_red_1798312985403,
                            contentDescription = "ST-901 সেটআপ গাইড",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7.5f)
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "গ্রামীণফোন (GP) রেডি",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (onBack != null) {
                                    IconButton(onClick = onBack) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                                    }
                                }
                                Text(
                                    text = "ধাপে ধাপে ST-901 সেটআপ",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Text(
                                text = "${state.completedSteps.size}/5 সম্পন্ন",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "পুরোনো বন্ধ সার্ভার থেকে সহজেই SMS ও নিজের সার্ভারে নিয়ে আসুন — নিচের ৫টি ধাপ একে একে সম্পন্ন করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            // STEP 1: Save SIM & Check old server with RCONF
            WizardStepCard(
                stepNumber = 1,
                titleBn = "গ্রামীণফোন সিম ও তথ্য যাচাই",
                subtitleBn = "সিম নম্বর সেভ করুন এবং RCONF দিয়ে পুরোনো সার্ভার দেখুন",
                isDone = state.completedSteps.contains(1),
                isExpanded = expandedStep == 1,
                onToggleExpand = { expandedStep = if (expandedStep == 1) 0 else 1 },
                onToggleDone = { onToggleStepDone(1, it) }
            ) {
                OutlinedTextField(
                    value = simInput,
                    onValueChange = { simInput = it },
                    label = { Text("ST-901 এর GP সিম নম্বর") },
                    placeholder = { Text("017XXXXXXXX") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_sim_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = pwInput,
                        onValueChange = { if (it.length <= 4) pwInput = it.filter(Char::isDigit) },
                        label = { Text("পাসওয়ার্ড (0000)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = idInput,
                        onValueChange = { idInput = it },
                        label = { Text("Device ID (ঐচ্ছিক)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveQuickSimInfo(simInput, pwInput, idInput, apnInput)
                            expandedStep = 2
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_save_step1")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সেভ করুন")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (IntentHelpers.openSmsCommand(context, simInput.ifBlank { device.simNumber }, "RCONF")) {
                                onLogCommand("কনফিগারেশন যাচাই (RCONF)", "RCONF", "SMS")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_send_rconf")
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("RCONF পাঠান")
                    }
                }
                OutlinedButton(
                    onClick = onPasteSmsClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("RCONF রিপ্লাই পেস্ট করে ID অটো-ফিল করুন")
                }
            }

            // STEP 2: Choose Unified Mode + GP APN
            WizardStepCard(
                stepNumber = 2,
                titleBn = "ব্যবহারের মোড ও GP ইন্টারনেট",
                subtitleBn = "শুধু SMS, অনলাইন সার্ভার, নাকি দুটোই একসাথে?",
                isDone = state.completedSteps.contains(2),
                isExpanded = expandedStep == 2,
                onToggleExpand = { expandedStep = if (expandedStep == 2) 0 else 2 },
                onToggleDone = { onToggleStepDone(2, it) }
            ) {
                TrackingMode.entries.forEach { mode ->
                    val selected = state.trackingMode == mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode(mode) }
                            .testTag("wizard_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.labelBn, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    mode.shortDescBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (state.trackingMode != TrackingMode.SMS_ONLY) {
                    Text(
                        text = "বাংলাদেশ সিম APN নির্বাচন (GP ডিফল্ট: gpinternet)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        St901SmsParser.bangladeshApnPresets.forEach { (label, value) ->
                            FilterChip(
                                selected = apnInput.equals(value, ignoreCase = true),
                                onClick = { apnInput = value },
                                label = { Text("$label ($value)") }
                            )
                        }
                    }
                    QuickCommandActionRow(
                        code = "803$pw $apnInput",
                        label = "GP APN সেট SMS পাঠান",
                        onClick = {
                            onSaveQuickSimInfo(simInput, pwInput, idInput, apnInput)
                            val cmd = "803$pw $apnInput"
                            if (IntentHelpers.openSmsCommand(context, simInput.ifBlank { device.simNumber }, cmd)) {
                                onLogCommand("APN সেট ($apnInput)", cmd, "SMS")
                                onToggleStepDone(2, true)
                            }
                        }
                    )
                }

                Button(
                    onClick = {
                        onToggleStepDone(2, true)
                        expandedStep = 3
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("পরবর্তী ধাপে যান (ধাপ ৩)")
                }
            }

            // STEP 3: Send Server / Mode SMS Commands
            WizardStepCard(
                stepNumber = 3,
                titleBn = "পুরোনো সার্ভার পরিবর্তন ও মোড চালু",
                subtitleBn = "এক ট্যাপে SMS পাঠিয়ে নতুন সেটিংস চালু করুন",
                isDone = state.completedSteps.contains(3),
                isExpanded = expandedStep == 3,
                onToggleExpand = { expandedStep = if (expandedStep == 3) 0 else 3 },
                onToggleDone = { onToggleStepDone(3, it) }
            ) {
                if (state.trackingMode == TrackingMode.SMS_ONLY) {
                    Text(
                        text = "কোনো সার্ভার বা মাসিক বিল ছাড়াই শুধু SMS-এ চালাতে নিচের কমান্ডটি পাঠান।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    QuickCommandActionRow(
                        code = "700$pw",
                        label = "SMS মোড চালু করুন",
                        onClick = {
                            val cmd = "700$pw"
                            if (IntentHelpers.openSmsCommand(context, device.simNumber, cmd)) {
                                onLogCommand("SMS মোড চালু", cmd, "SMS")
                                onToggleStepDone(3, true)
                            }
                        }
                    )
                } else {
                    Text(
                        text = "সার্ভার বেছে নিন (পুরোনো বন্ধ সার্ভারের বদলে এটি বসবে):",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = hostInput == "45.112.204.245" && portInput == "8090",
                            onClick = {
                                hostInput = "45.112.204.245"
                                portInput = "8090"
                                onSelectServer("45.112.204.245", 8090)
                            },
                            label = { Text("SinoTrack ফ্রি (8090)") }
                        )
                        FilterChip(
                            selected = portInput == "5013",
                            onClick = {
                                portInput = "5013"
                            },
                            label = { Text("নিজের Traccar (পোর্ট 5013)") }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it },
                            label = { Text("সার্ভার IP / Host") },
                            singleLine = true,
                            modifier = Modifier.weight(1.5f)
                        )
                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it.filter(Char::isDigit) },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    QuickCommandActionRow(
                        code = "804$pw $hostInput $portInput",
                        label = "১) নতুন সার্ভার সেট SMS",
                        onClick = {
                            val p = portInput.toIntOrNull() ?: 8090
                            onSelectServer(hostInput, p)
                            val cmd = "804$pw ${hostInput.trim()} $p"
                            if (IntentHelpers.openSmsCommand(context, device.simNumber, cmd)) {
                                onLogCommand("সার্ভার সেট ($hostInput:$p)", cmd, "SMS")
                            }
                        }
                    )
                    QuickCommandActionRow(
                        code = "710$pw",
                        label = "২) GPRS / অনলাইন মোড চালু",
                        onClick = {
                            val cmd = "710$pw"
                            if (IntentHelpers.openSmsCommand(context, device.simNumber, cmd)) {
                                onLogCommand("GPRS মোড চালু", cmd, "SMS")
                                onToggleStepDone(3, true)
                            }
                        }
                    )
                    QuickCommandActionRow(
                        code = "896$pw E06",
                        label = "৩) বাংলাদেশ সময় (UTC+6)",
                        onClick = {
                            val cmd = "896$pw E06"
                            if (IntentHelpers.openSmsCommand(context, device.simNumber, cmd)) {
                                onLogCommand("বাংলাদেশ টাইমজোন", cmd, "SMS")
                            }
                        }
                    )
                    if (state.trackingMode == TrackingMode.BOTH) {
                        Text(
                            text = "টিপস: GPRS মোডে থাকলেও যেকোনো সময় 669$pw SMS পাঠিয়ে বা কল করে সরাসরি লোকেশন পাবেন!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Button(
                    onClick = {
                        onToggleStepDone(3, true)
                        expandedStep = 4
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("পরবর্তী ধাপে যান (ধাপ ৪)")
                }
            }

            // STEP 4: Test First Live Location
            WizardStepCard(
                stepNumber = 4,
                titleBn = "প্রথম লোকেশন টেস্ট করুন",
                subtitleBn = "ST-901 থেকে লোকেশন এনে ম্যাপে নিশ্চিত করুন",
                isDone = state.completedSteps.contains(4) || state.locations.isNotEmpty(),
                isExpanded = expandedStep == 4,
                onToggleExpand = { expandedStep = if (expandedStep == 4) 0 else 4 },
                onToggleDone = { onToggleStepDone(4, it) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val cmd = "669$pw"
                            if (IntentHelpers.openSmsCommand(context, device.simNumber, cmd)) {
                                onLogCommand("লোকেশন টেস্ট ($cmd)", cmd, "SMS")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_test_669")
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("669$pw পাঠান")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (IntentHelpers.dialTracker(context, device.simNumber)) {
                                onLogCommand("কল টেস্ট", device.simNumber, "DIAL")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("কল করুন")
                    }
                }
                OutlinedButton(
                    onClick = onPasteSmsClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_paste_location")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("রিপ্লাই Google Maps SMS পেস্ট করুন")
                }
                if (device.traccarUrl.isNotBlank()) {
                    FilledTonalButton(
                        onClick = onSyncTraccarClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Traccar সার্ভার থেকে লাইভ সিঙ্ক করুন")
                    }
                }
            }

            // STEP 5: Security & Finish
            WizardStepCard(
                stepNumber = 5,
                titleBn = "পার্সোনাল লক ও সম্পন্ন",
                subtitleBn = "শুধু আপনার ব্যবহারের জন্য ৪ সংখ্যার PIN ও ম্যাপ",
                isDone = state.completedSteps.contains(5) || state.isPinEnabled,
                isExpanded = expandedStep == 5,
                onToggleExpand = { expandedStep = if (expandedStep == 5) 0 else 5 },
                onToggleDone = { onToggleStepDone(5, it) }
            ) {
                Text(
                    text = if (state.isPinEnabled) "আপনার পার্সোনাল PIN লক চালু আছে। এখন নিশ্চিন্তে ব্যবহার করুন!"
                    else "চাইলে ট্র্যাকার ট্যাবে গিয়ে নিজের ৪ সংখ্যার PIN লক এবং Traccar সার্ভার পাসওয়ার্ড যুক্ত করতে পারবেন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenTrackerSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PIN / সার্ভার")
                    }
                    Button(
                        onClick = {
                            onToggleStepDone(5, true)
                            onGoToTab(AppTab.MAP)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ম্যাপ দেখুন")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WizardStepCard(
    stepNumber: Int,
    titleBn: String,
    subtitleBn: String,
    isDone: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleDone: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surfaceContainer
        ),
        border = if (isExpanded) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) else null
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDone) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isDone) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "সম্পন্ন",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = "$stepNumber",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(titleBn, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitleBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "সংকুচিত করুন" else "বিস্তারিত দেখুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    content()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleDone(!isDone) }
                    ) {
                        Checkbox(
                            checked = isDone,
                            onCheckedChange = onToggleDone
                        )
                        Text(
                            text = "এই ধাপটি সম্পন্ন হিসেবে চিহ্নিত করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCommandActionRow(
    code: String,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = code,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FilledTonalButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("পাঠান")
            }
        }
    }
}
