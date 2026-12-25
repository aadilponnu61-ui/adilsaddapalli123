package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CompanionProfile
import com.example.data.FamilyRoomItem
import com.example.data.MemoryItem
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.DigitalHumanPortrait
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.components.InteractiveNeuralCore
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CeruleanGlow
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.PrismMagenta
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.EternalDestination

@Composable
fun HomeScreen(
    displayName: String,
    activeCompanion: CompanionProfile?,
    memories: List<MemoryItem>,
    companions: List<CompanionProfile>,
    rooms: List<FamilyRoomItem>,
    voiceModelsCount: Int,
    reducedMotion: Boolean,
    onNavigate: (EternalDestination) -> Unit,
    onOpenMenu: () -> Unit
) {
    val approvedMemoriesCount = memories.count { it.approvedForAi }
    val latestMemory = memories.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header Greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ETERNAL SANCTUARY",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Welcome back, $displayName",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StarlightWhite
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier.testTag("home_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Open all studios",
                            tint = ElectricCyan
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(EternalDestination.SETTINGS) },
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Privacy and Settings",
                            tint = StarlightWhite
                        )
                    }
                }
            }
        }

        // Hero Active Companion Portal
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_hero_companion_card"),
                borderColor = ElectricCyan.copy(alpha = 0.4f),
                cornerRadius = 28.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle interactive holographic aura behind portrait
                    InteractiveNeuralCore(
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(180.dp)
                            .padding(end = 6.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AiTransparencyBadge(text = "AI Companion • ${approvedMemoriesCount} approved memories")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DigitalHumanPortrait(
                                companion = activeCompanion,
                                reducedMotion = reducedMotion,
                                borderWidth = 2.dp,
                                modifier = Modifier.size(72.dp),
                                contentDescription = activeCompanion?.name ?: "Aria"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = activeCompanion?.name ?: "Aria",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = StarlightWhite
                                )
                                Text(
                                    text = activeCompanion?.speakingStyle ?: "Warm, reflective, poetic clarity",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverMist,
                                    maxLines = 2
                                )
                            }
                        }

                        HologramGradientButton(
                            text = "Enter Companion Dialogue",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enter_companion_button"),
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = CosmicVoid,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = { onNavigate(EternalDestination.COMPANION) }
                        )
                    }
                }
            }
        }

        // Live Sanctuary Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "HUMANS",
                    value = companions.size.toString(),
                    accent = AstralViolet,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "VOICES",
                    value = voiceModelsCount.toString(),
                    accent = PrismMagenta,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "MEMORIES",
                    value = memories.size.toString(),
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Portal Directory Header
        item {
            Text(
                text = "CREATION STUDIOS",
                style = MaterialTheme.typography.labelMedium,
                color = SilverMist
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PortalCard(
                    title = "Create Avatar",
                    subtitle = "5-step Gemini studio",
                    icon = Icons.Outlined.FaceRetouchingNatural,
                    accent = ElectricCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_create_avatar"),
                    onClick = { onNavigate(EternalDestination.CREATE_AVATAR) }
                )
                PortalCard(
                    title = "Voice DNA",
                    subtitle = "Authorized cloning",
                    icon = Icons.Outlined.GraphicEq,
                    accent = PrismMagenta,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_voice_studio"),
                    onClick = { onNavigate(EternalDestination.VOICE_STUDIO) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PortalCard(
                    title = "My Humans",
                    subtitle = "Manage & customize",
                    icon = Icons.Outlined.PeopleOutline,
                    accent = EmeraldConsent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_humans"),
                    onClick = { onNavigate(EternalDestination.HUMANS) }
                )
                PortalCard(
                    title = "Memory Studio",
                    subtitle = "Photos, voice & stories",
                    icon = Icons.Outlined.Memory,
                    accent = ElectricCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_memories"),
                    onClick = { onNavigate(EternalDestination.MEMORIES) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PortalCard(
                    title = "Personality DNA",
                    subtitle = "3D helix & 8 traits",
                    icon = Icons.Outlined.Fingerprint,
                    accent = AstralViolet,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_dna"),
                    onClick = { onNavigate(EternalDestination.DNA) }
                )
                PortalCard(
                    title = "Family Room (${rooms.size})",
                    subtitle = "Spatial & TV lounge",
                    icon = Icons.Outlined.Groups,
                    accent = CeruleanGlow,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_rooms"),
                    onClick = { onNavigate(EternalDestination.ROOMS) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PortalCard(
                    title = "Digital Twin",
                    subtitle = "Consent & permissions",
                    icon = Icons.Outlined.VerifiedUser,
                    accent = PrismMagenta,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_twin"),
                    onClick = { onNavigate(EternalDestination.TWIN) }
                )
                PortalCard(
                    title = "Privacy & APIs",
                    subtitle = "Status & consent log",
                    icon = Icons.Outlined.Settings,
                    accent = SilverMist,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("portal_settings"),
                    onClick = { onNavigate(EternalDestination.SETTINGS) }
                )
            }
        }

        // Latest Memory Highlight or Empty CTA
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_latest_memory_card"),
                onClick = { onNavigate(EternalDestination.MEMORIES) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (latestMemory != null) "LATEST PRESERVED MEMORY" else "START YOUR VAULT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Text(
                            text = latestMemory?.title ?: "Preserve your first photo, voice note, or story",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightWhite
                        )
                        Text(
                            text = latestMemory?.content?.ifBlank { "${latestMemory.category} • ${latestMemory.yearLabel}" }
                                ?: "Choose which memories your AI companion may reference.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist,
                            maxLines = 2
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open Memory Studio",
                        tint = ElectricCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        borderColor = accent.copy(alpha = 0.25f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = StarlightWhite
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun PortalCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        borderColor = accent.copy(alpha = 0.3f),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier
                        .padding(9.dp)
                        .size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = StarlightWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                    maxLines = 2
                )
            }
        }
    }
}
