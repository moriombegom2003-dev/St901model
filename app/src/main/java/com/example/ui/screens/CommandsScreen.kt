package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommandCategory
import com.example.data.IntentHelpers
import com.example.data.St901CommandSpec
import com.example.data.St901SmsParser
import com.example.ui.TrackerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CommandsScreen(
    state: TrackerUiState,
    onApnSelected: (String) -> Unit,
    onPasteSmsClick: () -> Unit,
    onLogCommand: (titleBn: String, cmd: String, type: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val commands = remember(state.device) { St901SmsParser.buildCommandCatalog(state.device) }
    var pendingDangerCommand by remember { mutableStateOf<St901CommandSpec?>(null) }
    val pw = St901SmsParser.normalizePassword(state.device.smsPassword)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ST-901 কমান্ড সেন্টার",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "সিম: ${state.device.simNumber.ifBlank { "সেট করা হয়নি" }}  •  পাসওয়ার্ড: $pw  •  ${state.trackingMode.labelBn}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onPasteSmsClick,
                        modifier = Modifier.testTag("commands_paste_button")
                    ) {
                        Icon(
                            Icons.Filled.ContentPaste,
                            contentDescription = "রিপ্লাই SMS পেস্ট করুন",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Bangladesh Carrier APN Quick Presets
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "বাংলাদেশ সিম APN দ্রুত নির্বাচন (803$pw)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            St901SmsParser.bangladeshApnPresets.forEach { (label, apnValue) ->
                                FilterChip(
                                    selected = state.device.apn.equals(apnValue, ignoreCase = true),
                                    onClick = { onApnSelected(apnValue) },
                                    label = { Text("$label ($apnValue)") },
                                    modifier = Modifier.testTag("apn_chip_$apnValue")
                                )
                            }
                        }
                    }
                }
            }
        }

        CommandCategory.entries.forEach { category ->
            val sectionItems = commands.filter { it.category == category }
            item {
                Text(
                    text = category.titleBn,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
            items(sectionItems, key = { it.id }) { spec ->
                CommandCard(
                    spec = spec,
                    simNumber = state.device.simNumber,
                    onCopy = {
                        IntentHelpers.copyToClipboard(context, spec.titleBn, spec.smsText)
                        onLogCommand(spec.titleBn, spec.smsText, "COPY")
                    },
                    onPrimaryAction = {
                        if (spec.isDialAction) {
                            if (IntentHelpers.dialTracker(context, state.device.simNumber)) {
                                onLogCommand(spec.titleBn, state.device.simNumber, "DIAL")
                            }
                        } else if (spec.isDangerous) {
                            pendingDangerCommand = spec
                        } else {
                            if (IntentHelpers.openSmsCommand(context, state.device.simNumber, spec.smsText)) {
                                onLogCommand(spec.titleBn, spec.smsText, "SMS")
                            }
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    pendingDangerCommand?.let { danger ->
        AlertDialog(
            onDismissRequest = { pendingDangerCommand = null },
            icon = {
                Icon(
                    Icons.Filled.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(danger.titleBn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = danger.safetyNoteBn ?: "আপনি কি নিশ্চিতভাবে এই কমান্ডটি পাঠাতে চান?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = "SMS: ${danger.smsText}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val cmd = danger
                        pendingDangerCommand = null
                        if (IntentHelpers.openSmsCommand(context, state.device.simNumber, cmd.smsText)) {
                            onLogCommand(cmd.titleBn, cmd.smsText, "SMS")
                        }
                    },
                    modifier = Modifier.testTag("confirm_danger_command_button")
                ) {
                    Text("নিশ্চিত, SMS খুলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDangerCommand = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun CommandCard(
    spec: St901CommandSpec,
    simNumber: String,
    onCopy: () -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (spec.isDangerous) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.titleBn,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (spec.isDangerous) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = spec.descriptionBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = spec.smsText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (spec.isDangerous) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!spec.isDialAction) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.testTag("copy_cmd_${spec.id}")
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = "কমান্ড কপি করুন",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Button(
                        onClick = onPrimaryAction,
                        colors = if (spec.isDangerous) {
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("send_cmd_${spec.id}")
                    ) {
                        Icon(
                            if (spec.isDialAction) Icons.Filled.Call else Icons.Filled.Sms,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (spec.isDialAction) "কল করুন" else "পাঠান",
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
