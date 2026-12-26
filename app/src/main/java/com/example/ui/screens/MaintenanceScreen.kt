package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MaintenanceItemEntity
import com.example.ui.TrackerUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val maintenancePresets = listOf(
    "ইঞ্জিন অয়েল ও ফিল্টার",
    "ট্যাক্স টোকেন",
    "ফিটনেস সার্টিফিকেট",
    "ইন্স্যুরেন্স",
    "ব্রেক প্যাড"
)

@Composable
fun MaintenanceScreen(
    state: TrackerUiState,
    onBack: () -> Unit,
    onSaveItem: (MaintenanceItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var editingItem by remember { mutableStateOf<MaintenanceItemEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top Header Bar (Exact Screenshot 2!)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("maint_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান")
                }
                Text(
                    text = "মেইনটেন্যান্স",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        editingItem = null
                        showEditor = true
                    },
                    modifier = Modifier.testTag("maint_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "নতুন যোগ করুন")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.maintenanceItems.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text("কোনো রিমাইন্ডার নেই", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "ইঞ্জিন অয়েল, ট্যাক্স টোকেন বা ফিটনেস সার্টিফিকেটের মেয়াদ এখানে লিখে রাখতে পারবেন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    editingItem = null
                                    showEditor = true
                                },
                                modifier = Modifier.testTag("maint_empty_add_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("প্রথম রিমাইন্ডার যোগ করুন")
                            }
                        }
                    }
                }
            } else {
                items(state.maintenanceItems, key = { it.id }) { item ->
                    MaintenanceItemCard(
                        item = item,
                        plateLabel = state.device.vehiclePlate.ifBlank { state.device.name },
                        onEdit = {
                            editingItem = item
                            showEditor = true
                        },
                        onDelete = { onDeleteItem(item.id) },
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showEditor) {
        MaintenanceEditorDialog(
            initial = editingItem,
            onDismiss = { showEditor = false },
            onSave = { item ->
                onSaveItem(item)
                showEditor = false
            }
        )
    }
}

@Composable
private fun MaintenanceItemCard(
    item: MaintenanceItemEntity,
    plateLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val kmDiff = item.targetKm - item.currentKm
    val daysDiff = item.dueDateMillis?.let { due ->
        ((due - System.currentTimeMillis()) / 86_400_000L).toInt()
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        plateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 8.dp)) {
                    if (item.targetKm > 0) {
                        Text(
                            text = "${item.targetKm} KM",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (kmDiff >= 0) "$kmDiff KM বাকি" else "মেয়াদোত্তীর্ণ (${-kmDiff} KM)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (kmDiff >= 0) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDFF4E5)
                ) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "সম্পাদনা",
                            tint = Color(0xFF1F7A3E),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (daysDiff != null && item.dueDateMillis != null) {
                        Text(
                            text = if (daysDiff >= 0) "$daysDiff দিন বাকি • ${dateFmt.format(Date(item.dueDateMillis))}"
                            else "মেয়াদোত্তীর্ণ (${-daysDiff} দিন আগে)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (daysDiff >= 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    } else if (item.notes.isNotBlank()) {
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                ) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceEditorDialog(
    initial: MaintenanceItemEntity?,
    onDismiss: () -> Unit,
    onSave: (MaintenanceItemEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var targetKm by remember { mutableStateOf(initial?.targetKm?.takeIf { it > 0 }?.toString().orEmpty()) }
    var currentKm by remember { mutableStateOf(initial?.currentKm?.takeIf { it > 0 }?.toString().orEmpty()) }
    var dueDateMillis by remember { mutableStateOf(initial?.dueDateMillis) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "নতুন রিমাইন্ডার" else "রিমাইন্ডার সম্পাদনা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    maintenancePresets.forEach { preset ->
                        FilterChip(
                            selected = title == preset,
                            onClick = { title = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("বিষয় (যেমন: ইঞ্জিন অয়েল)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentKm,
                        onValueChange = { currentKm = it.filter(Char::isDigit) },
                        label = { Text("বর্তমান KM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetKm,
                        onValueChange = { targetKm = it.filter(Char::isDigit) },
                        label = { Text("টার্গেট KM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply {
                            dueDateMillis?.let { timeInMillis = it }
                        }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply {
                                    set(y, m, d, 0, 0, 0)
                                }
                                dueDateMillis = picked.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        dueDateMillis?.let { "তারিখ: ${dateFmt.format(Date(it))}" } ?: "মেয়াদের তারিখ নির্বাচন (ঐচ্ছিক)"
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        MaintenanceItemEntity(
                            id = initial?.id ?: 0,
                            title = title.trim(),
                            currentKm = currentKm.toIntOrNull() ?: 0,
                            targetKm = targetKm.toIntOrNull() ?: 0,
                            dueDateMillis = dueDateMillis,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("সেভ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
