package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ConsentRecord
import com.example.data.RenderQuality
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite

@Composable
fun SettingsScreen(
    email: String?,
    profile: UserProfile?,
    memoriesCount: Int,
    companionsCount: Int,
    voiceModelsCount: Int,
    consentRecords: List<ConsentRecord>,
    isCustomVoiceProviderConfigured: Boolean,
    onUpdatePreferences: (
        reducedMotion: Boolean?,
        renderQuality: RenderQuality?,
        voiceOutputEnabled: Boolean?,
        displayName: String?
    ) -> Unit,
    onExportData: (onReady: (String) -> Unit) -> Unit,
    onSignOut: (() -> Unit)?,
    onDeleteAllData: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var editingName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }

    val reducedMotion = profile?.reducedMotion ?: false
    val voiceOutput = profile?.voiceOutputEnabled ?: true
    val renderQuality = RenderQuality.fromRaw(profile?.renderQuality ?: RenderQuality.CINEMATIC.name)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PRIVACY & SETTINGS",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = "Control & Security",
                    style = MaterialTheme.typography.headlineLarge,
                    color = StarlightWhite
                )
            }
        }

        // Account Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ACCOUNT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(
                        text = email ?: "Direct Access • On-Device Vault",
                        style = MaterialTheme.typography.bodyLarge,
                        color = StarlightWhite
                    )
                    OutlinedTextField(
                        value = editingName,
                        onValueChange = { editingName = it.take(80) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$memoriesCount memories • $companionsCount humans • $voiceModelsCount voices",
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist
                        )
                        TextButton(
                            onClick = { onUpdatePreferences(null, null, null, editingName) },
                            enabled = editingName.isNotBlank()
                        ) {
                            Text("Save Name", color = ElectricCyan)
                        }
                    }
                }
            }
        }

        // Experience & Performance
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("RENDERING & ACCESSIBILITY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced Motion", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                            Text("Pause particle drift & orbital animations", style = MaterialTheme.typography.bodyMedium, color = SilverMist)
                        }
                        Switch(
                            checked = reducedMotion,
                            onCheckedChange = { onUpdatePreferences(it, null, null, null) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Output (TTS)", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                            Text("Speak AI companion replies aloud", style = MaterialTheme.typography.bodyMedium, color = SilverMist)
                        }
                        Switch(
                            checked = voiceOutput,
                            onCheckedChange = { onUpdatePreferences(null, null, it, null) }
                        )
                    }
                    Text("Visual Quality Mode", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RenderQuality.entries.forEach { mode ->
                            FilterChip(
                                selected = renderQuality == mode,
                                onClick = { onUpdatePreferences(null, mode, null, null) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }
            }
        }

        // Provider Integration Status Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                borderColor = ElectricCyan.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("PROVIDER INTEGRATION STATUS", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    StatusRow("App Access Mode", "DIRECT (NO LOGIN)", EmeraldConsent)
                    StatusRow("On-Device Data Vault", "ACTIVE", EmeraldConsent)
                    StatusRow("Gemini AI Logic (App Check)", "CONNECTED", EmeraldConsent)
                    StatusRow(
                        "Avatar Generation (nano-banana)",
                        "REQUIRES BLAZE PLAN",
                        androidx.compose.ui.graphics.Color(0xFFF6B97A)
                    )
                    StatusRow(
                        "Voice Cloning (ElevenLabs)",
                        if (isCustomVoiceProviderConfigured) "CONNECTED" else "KEY REQUIRED",
                        if (isCustomVoiceProviderConfigured) EmeraldConsent else RoseRevoke
                    )
                    StatusRow("Multi-Device Live WebRTC", "EXTERNAL SERVER REQ.", SilverMist)
                }
            }
        }

        // Consent Audit Log
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CONSENT AUDIT LOG (${consentRecords.size})", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    if (consentRecords.isEmpty()) {
                        Text(
                            text = "Consent grants and revocations for custom digital humans and voice models will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    } else {
                        consentRecords.take(8).forEach { record ->
                            val isGranted = record.status == "GRANTED"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${record.targetName} (${if (record.targetType == "VOICE_MODEL") "Voice" else "Human"})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite
                                    )
                                    Text(
                                        text = record.statement.take(72),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMist
                                    )
                                }
                                Text(
                                    text = record.status,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isGranted) EmeraldConsent else RoseRevoke
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Transparency Notice
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                borderColor = EmeraldConsent.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = EmeraldConsent)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Security & AI Transparency", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            text = "Direct access mode is active — no sign-in or OTP required. Your avatars, voice samples, memories, chats, and consent records are stored privately on this device. Gemini AI runs through Firebase AI Logic secured by App Check with no embedded Gemini API keys.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }
                }
            }
        }

        // Export & Session Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        onExportData { json ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "Eternal AI Data Export")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Eternal AI Data"))
                        }
                    },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_data_button")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Export My Data (JSON)", color = StarlightWhite)
                }

                if (onSignOut != null) {
                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, GlassBorder),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = SilverMist)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out", color = StarlightWhite)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoseRevoke.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, RoseRevoke.copy(alpha = 0.45f)),
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_all_data_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = RoseRevoke)
                        Spacer(Modifier.width(8.dp))
                        Text("Erase All Local Data & Reset", style = MaterialTheme.typography.labelLarge, color = RoseRevoke)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = NebulaSurface,
            titleContentColor = StarlightWhite,
            textContentColor = SilverMist,
            title = { Text("Erase All Local Data?") },
            text = {
                Text("This permanently deletes your profile, preserved memories, conversations, custom humans, voice records, and family rooms from this device and resets starter companions.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = RoseRevoke)
                ) {
                    Text("Erase Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = SilverMist)
                }
            }
        )
    }
}
@Composable
private fun StatusRow(label: String, status: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
        Text(status, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
