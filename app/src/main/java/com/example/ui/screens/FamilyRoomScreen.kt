package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompanionProfile
import com.example.data.FamilyRoomItem
import com.example.data.MemoryItem
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.DigitalHumanPortrait
import com.example.ui.components.EternalAsyncDrawable
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.FamilyReplyState

@Composable
fun FamilyRoomScreen(
    rooms: List<FamilyRoomItem>,
    companions: List<CompanionProfile>,
    memories: List<MemoryItem>,
    familyReplyState: FamilyReplyState,
    reducedMotion: Boolean,
    onAskRoundTable: (FamilyRoomItem, CompanionProfile, String) -> Unit,
    onSaveRoom: (
        roomId: String?,
        name: String,
        description: String,
        participantsRaw: String,
        activeCompanionName: String,
        sharedMemoryTitle: String,
        tvModeReady: Boolean
    ) -> Unit,
    onDeleteRoom: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var tvPreviewMode by remember { mutableStateOf(false) }
    var roundTablePrompt by remember { mutableStateOf("") }
    var selectedSpeakerId by remember(companions.size) { mutableStateOf(companions.firstOrNull { !it.revoked }?.id) }
    val featuredRoom = rooms.firstOrNull()
    val activeSpeaker = companions.firstOrNull { it.id == selectedSpeakerId } ?: companions.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "FAMILY ROOM",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Spatial Sanctuary",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StarlightWhite
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { tvPreviewMode = !tvPreviewMode },
                        modifier = Modifier.testTag("toggle_tv_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tv,
                            contentDescription = "Toggle Living Room TV preview",
                            tint = if (tvPreviewMode) ElectricCyan else SilverMist
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_room_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Create Room", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New", style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                        }
                    }
                }
            }
        }

        // Cinematic Spatial Lounge Stage
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = if (tvPreviewMode) ElectricCyan.copy(alpha = 0.7f) else AstralViolet.copy(alpha = 0.35f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (tvPreviewMode) 16f / 9f else 16f / 10f)
                ) {
                    EternalAsyncDrawable(
                        drawableRes = R.drawable.img_family_room,
                        contentDescription = "Spatial holographic family lounge",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        CosmicVoid.copy(alpha = 0.25f),
                                        CosmicVoid.copy(alpha = 0.15f),
                                        CosmicVoid.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiTransparencyBadge(
                            text = if (tvPreviewMode) "TV / 16:9 Living Room Stage" else "Shared Spatial Room Preview"
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = featuredRoom?.name ?: "Create a Shared Family Room",
                            style = MaterialTheme.typography.titleLarge,
                            color = StarlightWhite
                        )
                        Text(
                            text = if (featuredRoom != null) {
                                "${featuredRoom.participantNames.size} participants • AI host: ${featuredRoom.activeCompanionName}" +
                                    if (featuredRoom.sharedMemoryTitle.isNotBlank()) " • Viewing: ${featuredRoom.sharedMemoryTitle}" else ""
                            } else {
                                "Invite family profiles, attach an AI companion, and project approved memories onto the center stage."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }
                }
            }
        }

        // Multi-Participant Digital Human Round-Table Stage
        if (featuredRoom != null && companions.isNotEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "LIVE ROUND-TABLE STAGE • ${featuredRoom.name.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(companions.filter { !it.revoked }, key = { it.id }) { comp ->
                                val isActive = comp.id == activeSpeaker?.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .padding(4.dp)
                                ) {
                                    Surface(
                                        onClick = { selectedSpeakerId = comp.id },
                                        shape = CircleShape,
                                        color = androidx.compose.ui.graphics.Color.Transparent
                                    ) {
                                        DigitalHumanPortrait(
                                            companion = comp,
                                            isSpeaking = isActive && familyReplyState is FamilyReplyState.Ready,
                                            reducedMotion = reducedMotion,
                                            borderWidth = if (isActive) 3.dp else 1.5.dp,
                                            modifier = Modifier.size(if (isActive) 66.dp else 56.dp)
                                        )
                                    }
                                    Text(
                                        text = comp.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) ElectricCyan else SilverMist
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = roundTablePrompt,
                            onValueChange = { roundTablePrompt = it },
                            placeholder = { Text("Ask ${activeSpeaker?.name ?: "host"} to speak to the room…") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("family_roundtable_input")
                        )
                        HologramGradientButton(
                            text = if (familyReplyState is FamilyReplyState.Thinking) "Generating Room Reply…" else "Speak with ${activeSpeaker?.name ?: "Host"}",
                            enabled = roundTablePrompt.isNotBlank() && activeSpeaker != null && familyReplyState !is FamilyReplyState.Thinking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("family_roundtable_send"),
                            onClick = {
                                val spk = activeSpeaker ?: return@HologramGradientButton
                                val prompt = roundTablePrompt.trim()
                                roundTablePrompt = ""
                                onAskRoundTable(featuredRoom, spk, prompt)
                            }
                        )

                        when (familyReplyState) {
                            is FamilyReplyState.Ready -> Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianGlass,
                                border = BorderStroke(1.dp, EmeraldConsent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${familyReplyState.speakerName} • AI Participant",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldConsent
                                    )
                                    Text(
                                        text = familyReplyState.reply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite
                                    )
                                }
                            }
                            is FamilyReplyState.Error -> Text(
                                text = familyReplyState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseRevoke
                            )
                            else -> Unit
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Text(
                    text = "Prototype scope: Multi-device live video/audio streaming requires an external WebRTC signaling server. Multi-digital-human Gemini round-table replies, room layouts, shared memory spotlights, and TV-ready configs are live and synced in Cloud Firestore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (rooms.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(34.dp))
                        Text("No rooms configured yet", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                        Text(
                            text = "Set up a sanctuary room to organize family members, choose a companion host, and pin shared memories.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                        HologramGradientButton(
                            text = "Create Family Room",
                            onClick = { showCreateDialog = true }
                        )
                    }
                }
            }
        }

        items(rooms, key = { it.id }) { room ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = if (room.tvModeReady) ElectricCyan.copy(alpha = 0.35f) else GlassBorder
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.name, style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                            if (room.description.isNotBlank()) {
                                Text(room.description, style = MaterialTheme.typography.bodyMedium, color = SilverMist)
                            }
                        }
                        IconButton(onClick = { onDeleteRoom(room.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete room", tint = SilverMist)
                        }
                    }

                    // Participant pills
                    if (room.participantNames.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(room.participantNames) { member ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ObsidianGlass,
                                    border = BorderStroke(1.dp, GlassBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(ElectricCyan.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = member.take(1).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan
                                            )
                                        }
                                        Text(member, style = MaterialTheme.typography.labelSmall, color = StarlightWhite)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = AstralViolet, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Host: ${room.activeCompanionName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AstralViolet
                            )
                        }
                        Text(
                            text = if (room.tvModeReady) "TV-READY" else "MOBILE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (room.tvModeReady) EmeraldConsent else SilverMist
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateFamilyRoomDialog(
            companions = companions,
            memories = memories,
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, participants, companionName, memoryTitle, tvReady ->
                onSaveRoom(null, name, desc, participants, companionName, memoryTitle, tvReady)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateFamilyRoomDialog(
    companions: List<CompanionProfile>,
    memories: List<MemoryItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var participants by remember { mutableStateOf("") }
    var selectedCompanion by remember { mutableStateOf(companions.firstOrNull()?.name ?: "Aria") }
    var selectedMemory by remember { mutableStateOf(memories.firstOrNull()?.title ?: "") }
    var tvReady by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurface,
        titleContentColor = StarlightWhite,
        textContentColor = SilverMist,
        title = { Text("Create Family Room", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Room Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Purpose / Atmosphere") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = participants,
                    onValueChange = { participants = it },
                    label = { Text("Participants (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (companions.isNotEmpty()) {
                    Text("AI Companion Host", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(companions) { comp ->
                            FilterChip(
                                selected = selectedCompanion == comp.name,
                                onClick = { selectedCompanion = comp.name },
                                label = { Text(comp.name) }
                            )
                        }
                    }
                }
                if (memories.isNotEmpty()) {
                    Text("Shared Memory Spotlight", style = MaterialTheme.typography.labelSmall, color = AstralViolet)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(memories.take(6)) { mem ->
                            FilterChip(
                                selected = selectedMemory == mem.title,
                                onClick = { selectedMemory = mem.title },
                                label = { Text(mem.title.take(18)) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Large-screen TV mode ready", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                    Switch(checked = tvReady, onCheckedChange = { tvReady = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, desc, participants, selectedCompanion, selectedMemory, tvReady)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Create", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SilverMist)
            }
        }
    )
}
