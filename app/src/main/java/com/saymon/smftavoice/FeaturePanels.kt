package com.saymon.smftavoice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saymon.smftavoice.ui.theme.SmftaBgDark
import com.saymon.smftavoice.ui.theme.SmftaBorderSubtle
import com.saymon.smftavoice.ui.theme.SmftaCream
import com.saymon.smftavoice.ui.theme.SmftaDanger
import com.saymon.smftavoice.ui.theme.SmftaMutedText
import com.saymon.smftavoice.ui.theme.SmftaSuccess
import com.saymon.smftavoice.ui.theme.SmftaSurfaceDark
import com.saymon.smftavoice.ui.theme.SmftaSurfaceElevated
import com.saymon.smftavoice.ui.theme.SmftaTerracotta
import com.saymon.smftavoice.ui.theme.SmftaTerracottaSoft
import com.saymon.smftavoice.ui.theme.SmftaWarning
import java.util.Locale

@Composable
internal fun AgentExecutionCard(
    agentState: AgentExecutionState,
    onConfirm: (Boolean) -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!agentState.isActive && agentState.steps.isEmpty() && agentState.finalSummaryBn.isBlank()) return

    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(
            1.dp,
            if (agentState.pendingConfirmStep != null) SmftaWarning else SmftaTerracotta.copy(alpha = 0.6f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag("agent_execution_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (agentState.isActive) "Multi-Step Agent চলছে" else "Agent রিপোর্ট",
                        style = MaterialTheme.typography.titleMedium,
                        color = SmftaCream
                    )
                }
                if (agentState.isActive) {
                    Button(
                        onClick = onStop,
                        modifier = Modifier.testTag("agent_stop_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SmftaDanger, contentColor = SmftaBgDark)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", fontWeight = FontWeight.Bold)
                    }
                } else {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("agent_dismiss_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = SmftaMutedText)
                    }
                }
            }

            if (agentState.goal.isNotBlank()) {
                Text("লক্ষ্য: ${agentState.goal}", style = MaterialTheme.typography.labelMedium, color = SmftaMutedText)
            }

            agentState.steps.forEach { item ->
                val badgeColor = when (item.status) {
                    StepRunStatus.DONE -> SmftaSuccess
                    StepRunStatus.RUNNING, StepRunStatus.AWAITING_CONFIRM -> SmftaWarning
                    StepRunStatus.BLOCKED, StepRunStatus.FAILED -> SmftaDanger
                    StepRunStatus.STOPPED, StepRunStatus.PENDING -> SmftaMutedText
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${item.index + 1}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.step.summaryBn()} [${item.step.risk.wireName}]",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SmftaCream
                        )
                        if (item.detailBn.isNotBlank()) {
                            Text(
                                text = item.detailBn,
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor
                            )
                        }
                    }
                }
            }

            // Confirmation Gate (Section 10.3)
            if (agentState.pendingConfirmStep != null) {
                Surface(
                    color = SmftaWarning.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SmftaWarning.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = SmftaWarning, modifier = Modifier.size(18.dp))
                            Text(
                                text = agentState.pendingConfirmPromptBn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SmftaCream
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onConfirm(true) },
                                modifier = Modifier.testTag("agent_confirm_yes_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SmftaSuccess, contentColor = SmftaBgDark)
                            ) {
                                Text("হ্যাঁ, চালান", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onConfirm(false) },
                                modifier = Modifier.testTag("agent_confirm_no_button"),
                                border = BorderStroke(1.dp, SmftaDanger)
                            ) {
                                Text("বাতিল", color = SmftaDanger)
                            }
                        }
                    }
                }
            }

            if (agentState.finalSummaryBn.isNotBlank() && !agentState.isActive) {
                Text(
                    text = agentState.finalSummaryBn,
                    style = MaterialTheme.typography.labelMedium,
                    color = SmftaTerracottaSoft
                )
            }
        }
    }
}

@Composable
internal fun CommercialLicenseGateBanner(
    status: LicenseStatus,
    onOpenSettings: () -> Unit
) {
    if (status.isLicensed) return
    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaDanger.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, SmftaDanger.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag("license_gate_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SmftaDanger, modifier = Modifier.size(20.dp))
                Text("Commercial Activation প্রয়োজন", style = MaterialTheme.typography.titleMedium, color = SmftaCream)
            }
            Text(status.statusMessageBn, style = MaterialTheme.typography.bodyMedium, color = SmftaCream)
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("license_gate_open_settings"),
                colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
            ) {
                Text("Settings-এ License Activate করুন")
            }
        }
    }
}

@Composable
internal fun WakeWordSettingsSection(
    downloadState: WakeModelDownloadState,
    stats: WakeWordStats,
    onDownloadModel: () -> Unit,
    onDeleteModel: () -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onMarkFalseTrigger: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, SmftaBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(20.dp))
                Text("Offline Wake Word (“Hey SMFTA”)", style = MaterialTheme.typography.titleMedium, color = SmftaTerracottaSoft)
            }

            Text(
                text = "Vosk অফলাইন ইঞ্জিন (কোনো অডিও cloud-এ যায় না)। Android 14+ নিয়ম: reboot-এ নিজে চালু হয় না, user চালু করলে দৃশ্যমান microphone notification দেখায়।",
                style = MaterialTheme.typography.bodyMedium,
                color = SmftaMutedText
            )

            // Model status & on-demand downloader
            when (downloadState) {
                WakeModelDownloadState.NotDownloaded -> {
                    Text(
                        text = "মডেল স্ট্যাটাস: ডাউনলোড করা হয়নি (~40 MB internal storage)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaWarning
                    )
                    Button(
                        onClick = onDownloadModel,
                        modifier = Modifier.testTag("wake_download_model_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Vosk মডেল ডাউনলোড করুন")
                    }
                }

                is WakeModelDownloadState.Downloading -> {
                    Text(
                        text = String.format(
                            Locale.US,
                            "ডাউনলোড হচ্ছে: %d%% (%.1f / %.1f MB)",
                            downloadState.percent,
                            downloadState.downloadedMb,
                            downloadState.totalMb
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaTerracottaSoft
                    )
                    LinearProgressIndicator(
                        progress = { downloadState.percent / 100f },
                        color = SmftaTerracotta,
                        trackColor = SmftaSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                WakeModelDownloadState.Extracting -> {
                    Text("মডেল ফাইল extract হচ্ছে…", style = MaterialTheme.typography.labelMedium, color = SmftaTerracottaSoft)
                    LinearProgressIndicator(
                        color = SmftaTerracotta,
                        trackColor = SmftaSurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is WakeModelDownloadState.Error -> {
                    Text(downloadState.messageBn, style = MaterialTheme.typography.bodyMedium, color = SmftaDanger)
                    Button(
                        onClick = onDownloadModel,
                        modifier = Modifier.testTag("wake_retry_download_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
                    ) {
                        Text("আবার চেষ্টা করুন")
                    }
                }

                is WakeModelDownloadState.Ready -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "মডেল প্রস্তুত (%.1f MB)", downloadState.sizeMb),
                            style = MaterialTheme.typography.labelMedium,
                            color = SmftaSuccess
                        )
                        OutlinedButton(
                            onClick = onDeleteModel,
                            modifier = Modifier.testTag("wake_delete_model_button"),
                            border = BorderStroke(1.dp, SmftaDanger)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = SmftaDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("মডেল মুছুন", color = SmftaDanger)
                        }
                    }
                }
            }

            HorizontalDivider(color = SmftaBorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (stats.isRunning) "“Hey SMFTA” শুনছে" else "Wake Word বন্ধ আছে",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (stats.isRunning) SmftaSuccess else SmftaCream
                    )
                    Text(stats.statusMessageBn, style = MaterialTheme.typography.labelMedium, color = SmftaMutedText)
                }
                Switch(
                    checked = stats.isRunning,
                    onCheckedChange = onToggleWakeWord,
                    modifier = Modifier.testTag("settings_wake_word_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SmftaBgDark,
                        checkedTrackColor = SmftaTerracotta
                    )
                )
            }

            // Runtime trigger, false-trigger rate & battery stats (Section 3.2 & 12.7)
            if (stats.isRunning || stats.triggerCount > 0 || stats.falseTriggerCount > 0) {
                val batteryInfo = if (stats.batteryStartPct >= 0 && stats.batteryCurrentPct >= 0) {
                    val delta = stats.batteryStartPct - stats.batteryCurrentPct
                    "Battery: ${stats.batteryStartPct}% → ${stats.batteryCurrentPct}% (ব্যয়: ${delta.coerceAtLeast(0)}%)"
                } else {
                    "Battery: তথ্য নেই"
                }
                val durationMin = if (stats.sessionStartMs > 0L && stats.isRunning) {
                    ((System.currentTimeMillis() - stats.sessionStartMs) / 60_000L).coerceAtLeast(0L)
                } else 0L
                val falseRate = stats.falseTriggerRatePercent()
                Text(
                    text = "সেশন রিপোর্ট: Trigger=${stats.triggerCount} বার | False=${stats.falseTriggerCount} ($falseRate%) | সেশন=${durationMin} মি. | $batteryInfo",
                    style = MaterialTheme.typography.labelMedium,
                    color = SmftaMutedText,
                    modifier = Modifier.testTag("wake_stats_report")
                )
                OutlinedButton(
                    onClick = onMarkFalseTrigger,
                    modifier = Modifier.testTag("wake_mark_false_trigger_button"),
                    border = BorderStroke(1.dp, SmftaWarning.copy(alpha = 0.7f))
                ) {
                    Text("ভুল Trigger (+1) রিপোর্ট করুন", color = SmftaWarning)
                }
            }
        }
    }
}

@Composable
internal fun LocalMemorySettingsSection(
    memories: List<MemoryItem>,
    onAddMemory: (MemoryCategory, String, String) -> String?,
    onUpdateMemory: (String, MemoryCategory, String, String) -> String?,
    onDeleteMemory: (String) -> Unit
) {
    var editingItem by remember { mutableStateOf<MemoryItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog || editingItem != null) {
        val current = editingItem
        MemoryEditorDialog(
            initial = current,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { category, key, value ->
                val error = if (current == null) {
                    onAddMemory(category, key, value)
                } else {
                    onUpdateMemory(current.id, category, key, value)
                }
                if (error == null) {
                    showAddDialog = false
                    editingItem = null
                }
                error
            }
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, SmftaBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(20.dp))
                    Text("Local Memory (${memories.size})", style = MaterialTheme.typography.titleMedium, color = SmftaTerracottaSoft)
                }
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("memory_add_button"),
                    border = BorderStroke(1.dp, SmftaTerracotta)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = SmftaTerracotta, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("যোগ করুন", color = SmftaTerracotta)
                }
            }

            Text(
                text = "নাম, প্রজেক্ট বা পছন্দ শুধু এই ফোনে সংরক্ষিত থাকে এবং AI chat-এ প্রসঙ্গ হিসেবে ব্যবহৃত হয়। Password/OTP/API key সংরক্ষণ করা নিষিদ্ধ।",
                style = MaterialTheme.typography.bodyMedium,
                color = SmftaMutedText
            )

            if (memories.isEmpty()) {
                Text(
                    text = "এখনো কোনো memory যোগ করা হয়নি। যেমন: নাম = Saymon Hasan, ফোন = POCO C81 Pro।",
                    style = MaterialTheme.typography.labelMedium,
                    color = SmftaMutedText
                )
            } else {
                memories.forEach { item ->
                    Surface(
                        color = SmftaSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[${item.category.labelBn}] ${item.key}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SmftaTerracottaSoft
                                )
                                Text(
                                    text = item.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SmftaCream
                                )
                            }
                            IconButton(
                                onClick = { editingItem = item },
                                modifier = Modifier.testTag("memory_edit_${item.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = SmftaCream, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDeleteMemory(item.id) },
                                modifier = Modifier.testTag("memory_delete_${item.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete", tint = SmftaDanger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryEditorDialog(
    initial: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String) -> String?
) {
    var category by remember(initial) { mutableStateOf(initial?.category ?: MemoryCategory.NAME) }
    var key by remember(initial) { mutableStateOf(initial?.key ?: "") }
    var value by remember(initial) { mutableStateOf(initial?.value ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SmftaSurfaceDark,
        title = {
            Text(
                text = if (initial == null) "নতুন Local Memory" else "Memory সম্পাদনা",
                color = SmftaCream
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelBn) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SmftaTerracotta,
                                selectedLabelColor = SmftaBgDark,
                                containerColor = SmftaSurfaceElevated,
                                labelColor = SmftaCream
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("শিরোনাম (যেমন: নাম / প্রজেক্ট)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmftaTerracotta,
                        unfocusedBorderColor = SmftaBorderSubtle,
                        focusedTextColor = SmftaCream,
                        unfocusedTextColor = SmftaCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("তথ্য") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmftaTerracotta,
                        unfocusedBorderColor = SmftaBorderSubtle,
                        focusedTextColor = SmftaCream,
                        unfocusedTextColor = SmftaCream
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.labelMedium, color = SmftaDanger)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val err = onSave(category, key, value)
                    errorMsg = err
                }
            ) {
                Text("সংরক্ষণ", color = SmftaTerracotta, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = SmftaMutedText)
            }
        }
    )
}

@Composable
internal fun LicenseSettingsSection(
    status: LicenseStatus,
    onSelectMode: (LicenseMode) -> Unit,
    onActivateKey: (String) -> String?,
    onDeactivateKey: () -> Unit
) {
    var keyDraft by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, if (status.isLicensed) SmftaBorderSubtle else SmftaDanger.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (status.isLicensed) Icons.Filled.VerifiedUser else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (status.isLicensed) SmftaSuccess else SmftaWarning,
                    modifier = Modifier.size(20.dp)
                )
                Text("Licensing ও BYO API নীতি (Phase 4)", style = MaterialTheme.typography.titleMedium, color = SmftaTerracottaSoft)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LicenseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = status.mode == mode,
                        onClick = {
                            feedback = null
                            onSelectMode(mode)
                        },
                        modifier = Modifier.testTag("license_mode_${mode.key}"),
                        label = { Text(if (mode == LicenseMode.OWNER_PERSONAL) "Owner / Personal" else "Commercial") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SmftaTerracotta,
                            selectedLabelColor = SmftaBgDark,
                            containerColor = SmftaSurfaceElevated,
                            labelColor = SmftaCream
                        )
                    )
                }
            }

            Text(
                text = status.statusMessageBn,
                style = MaterialTheme.typography.bodyMedium,
                color = if (status.isLicensed) SmftaSuccess else SmftaWarning
            )

            if (status.mode == LicenseMode.COMMERCIAL) {
                if (status.maskedKey.isNotBlank()) {
                    Text(
                        text = "সংরক্ষিত Key: ${status.maskedKey}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SmftaCream
                    )
                }

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("License Key (SMFTA-PRO-XXXX-YYYYMM-SIG8)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SmftaTerracotta,
                        unfocusedBorderColor = SmftaBorderSubtle,
                        focusedTextColor = SmftaCream,
                        unfocusedTextColor = SmftaCream
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("license_key_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val err = onActivateKey(keyDraft)
                            if (err == null) {
                                keyDraft = ""
                                feedback = "License key সফলভাবে activate হয়েছে।"
                            } else {
                                feedback = err
                            }
                        },
                        enabled = keyDraft.isNotBlank(),
                        modifier = Modifier.testTag("license_activate_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SmftaTerracotta, contentColor = SmftaBgDark)
                    ) {
                        Text("Activate করুন")
                    }
                    if (status.maskedKey.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                onDeactivateKey()
                                feedback = "License key সরানো হয়েছে।"
                            },
                            modifier = Modifier.testTag("license_deactivate_button"),
                            border = BorderStroke(1.dp, SmftaDanger)
                        ) {
                            Text("মুছুন", color = SmftaDanger)
                        }
                    }
                }

                if (!feedback.isNullOrBlank()) {
                    Text(feedback.orEmpty(), style = MaterialTheme.typography.labelMedium, color = SmftaTerracottaSoft)
                }
            }
        }
    }
}

@Composable
internal fun ActionLogSettingsSection(
    logs: List<String>,
    onRefreshLogs: () -> Unit,
    onClearLogs: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SmftaSurfaceDark),
        border = BorderStroke(1.dp, SmftaBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Action Log (সর্বশেষ ${logs.size}টি)",
                    style = MaterialTheme.typography.titleMedium,
                    color = SmftaTerracottaSoft
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onRefreshLogs, modifier = Modifier.testTag("action_log_refresh")) {
                        Text("Refresh", color = SmftaTerracotta)
                    }
                    if (logs.isNotEmpty()) {
                        TextButton(onClick = onClearLogs, modifier = Modifier.testTag("action_log_clear")) {
                            Text("Clear", color = SmftaDanger)
                        }
                    }
                }
            }

            if (logs.isEmpty()) {
                Text(
                    text = "এখনো কোনো action log জমা হয়নি। API key বা password কখনো log হয় না।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SmftaMutedText
                )
            } else {
                logs.take(15).forEach { line ->
                    Surface(
                        color = SmftaSurfaceElevated,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelMedium,
                            color = SmftaCream,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
