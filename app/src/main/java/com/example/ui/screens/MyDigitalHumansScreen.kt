package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AvatarGenerationStatus
import com.example.data.CompanionProfile
import com.example.data.GenderPresentation
import com.example.data.LightingPreset
import com.example.ui.components.DigitalHumanPortrait
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite

@Composable
fun MyDigitalHumansScreen(
    companions: List<CompanionProfile>,
    reducedMotion: Boolean,
    onCreateNew: () -> Unit,
    onTalk: (CompanionProfile) -> Unit,
    onEdit: (CompanionProfile) -> Unit,
    onRevokeToggle: (CompanionProfile) -> Unit,
    onDelete: (CompanionProfile) -> Unit,
    onOpenVoiceStudio: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<CompanionProfile?>(null) }

    val userCreated = remember(companions) {
        companions.filter {
            it.id != "aria" && it.id != "julian" &&
                it.generationStatus != AvatarGenerationStatus.PREBUILT.name
        }
    }
    val starters = remember(companions) {
        companions.filter {
            it.id == "aria" || it.id == "julian" ||
                it.generationStatus == AvatarGenerationStatus.PREBUILT.name
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text("MY DIGITAL HUMANS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    Text("Identity Gallery", style = MaterialTheme.typography.headlineLarge, color = StarlightWhite)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    onClick = onCreateNew,
                    modifier = Modifier.testTag("humans_create_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Create Digital Human", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create", style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                    }
                }
            }
        }

        item {
            Text(
                text = "USER-CREATED (${userCreated.size})",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
        }

        if (userCreated.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Create your first custom digital human", style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                        Text(
                            text = "Upload authorized portrait photos, generate a photorealistic AI avatar, link a Voice DNA profile, and converse in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                        HologramGradientButton(
                            text = "Open Avatar Creation Studio",
                            onClick = onCreateNew,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_create_human_cta")
                        )
                    }
                }
            }
        } else {
            items(userCreated, key = { it.id }) { comp ->
                DigitalHumanCard(
                    companion = comp,
                    reducedMotion = reducedMotion,
                    isStarter = false,
                    onTalk = { onTalk(comp) },
                    onEdit = { onEdit(comp) },
                    onRevokeToggle = { onRevokeToggle(comp) },
                    onDelete = { pendingDelete = comp },
                    onOpenVoiceStudio = onOpenVoiceStudio
                )
            }
        }

        item {
            Text(
                text = "STARTER PERSONAS (${starters.size})",
                style = MaterialTheme.typography.labelMedium,
                color = SilverMist
            )
        }

        items(starters, key = { it.id }) { comp ->
            DigitalHumanCard(
                companion = comp,
                reducedMotion = reducedMotion,
                isStarter = true,
                onTalk = { onTalk(comp) },
                onEdit = { onEdit(comp) },
                onRevokeToggle = { onRevokeToggle(comp) },
                onDelete = { pendingDelete = comp },
                onOpenVoiceStudio = onOpenVoiceStudio
            )
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = NebulaSurface,
            titleContentColor = StarlightWhite,
            textContentColor = SilverMist,
            title = { Text("Delete ${target.name}?") },
            text = { Text("This removes the digital human profile and locally generated avatar files.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = RoseRevoke)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = SilverMist) }
            }
        )
    }
}

@Composable
private fun DigitalHumanCard(
    companion: CompanionProfile,
    reducedMotion: Boolean,
    isStarter: Boolean,
    onTalk: () -> Unit,
    onEdit: () -> Unit,
    onRevokeToggle: () -> Unit,
    onDelete: () -> Unit,
    onOpenVoiceStudio: () -> Unit
) {
    val status = AvatarGenerationStatus.fromRaw(companion.generationStatus)
    val badgeColor = when {
        companion.revoked -> RoseRevoke
        status == AvatarGenerationStatus.GENERATED -> EmeraldConsent
        status == AvatarGenerationStatus.PREBUILT -> AstralViolet
        else -> ElectricCyan
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        borderColor = badgeColor.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DigitalHumanPortrait(
                    companion = companion,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.size(72.dp),
                    borderWidth = 2.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(companion.name, style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                    Text(
                        text = "${companion.relationLabel} • ${GenderPresentation.fromRaw(companion.genderPresentation).label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = if (companion.revoked) "Paused" else status.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ElectricCyan.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text(
                                text = LightingPreset.fromRaw(companion.lightingPreset).label,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMist,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (!companion.linkedVoiceName.isNullOrBlank()) EmeraldConsent else SilverMist, modifier = Modifier.size(16.dp))
                Text(
                    text = if (!companion.linkedVoiceName.isNullOrBlank()) "Voice: ${companion.linkedVoiceName}"
                    else "Voice: Standard device TTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!companion.linkedVoiceName.isNullOrBlank()) EmeraldConsent else SilverMist,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenVoiceStudio) {
                    Text("Voice Studio", color = ElectricCyan)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTalk,
                    enabled = !companion.revoked,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Talk", color = StarlightWhite)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit digital human", tint = ElectricCyan)
                }
                IconButton(onClick = onRevokeToggle) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = if (companion.revoked) "Restore consent" else "Pause consent",
                        tint = if (companion.revoked) EmeraldConsent else RoseRevoke
                    )
                }
                if (!isStarter) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete digital human", tint = SilverMist)
                    }
                }
            }
        }
    }
}
