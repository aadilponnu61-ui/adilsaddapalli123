package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AvatarChoice
import com.example.data.CompanionKind
import com.example.data.CompanionProfile
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.EternalAsyncDrawable
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.components.avatarDrawableRes
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.PrismMagenta
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite

@Composable
fun DigitalTwinScreen(
    companions: List<CompanionProfile>,
    onCreateTwin: (
        name: String,
        avatarChoice: AvatarChoice,
        relationLabel: String,
        speakingStyle: String,
        bioNote: String,
        kind: CompanionKind,
        warmth: Int,
        humor: Int,
        analytical: Int,
        empathy: Int,
        consentVerified: Boolean,
        consentStatement: String,
        voicePermission: Boolean,
        avatarPermission: Boolean,
        sampleMediaUri: String?
    ) -> Unit,
    onRevokeConsent: (String, Boolean) -> Unit,
    onDeleteCompanion: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var relationLabel by remember { mutableStateOf("") }
    var speakingStyle by remember { mutableStateOf("") }
    var bioNote by remember { mutableStateOf("") }
    var consentStatement by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(CompanionKind.LIVING_TWIN) }
    var avatarChoice by remember { mutableStateOf(AvatarChoice.ARIA) }
    var voicePermission by remember { mutableStateOf(true) }
    var avatarPermission by remember { mutableStateOf(true) }
    var consentChecked by remember { mutableStateOf(false) }
    var sampleMediaUri by remember { mutableStateOf<String?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) sampleMediaUri = uri.toString()
    }

    val customRepresentations = remember(companions) {
        companions.filter { it.id != "aria" && it.id != "julian" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "LIVING DIGITAL TWIN",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrismMagenta
                )
                Text(
                    text = "Consent-Verified Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = StarlightWhite
                )
                AiTransparencyBadge(text = "Never imitate anyone without explicit consent")
            }
        }

        // Creation Workflow Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = PrismMagenta.copy(alpha = 0.38f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1. IDENTITY TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CompanionKind.entries) { k ->
                            FilterChip(
                                selected = kind == k,
                                onClick = { kind = k },
                                label = { Text(k.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Representation Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("twin_name_input")
                    )
                    OutlinedTextField(
                        value = relationLabel,
                        onValueChange = { relationLabel = it },
                        label = { Text("Relationship Context (e.g., Self Twin, Mentor)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = speakingStyle,
                        onValueChange = { speakingStyle = it },
                        label = { Text("Speaking Style & Cadence") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioNote,
                        onValueChange = { bioNote = it },
                        label = { Text("Authorized Background Notes") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "2. AVATAR APPEARANCE (MALE / FEMALE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AvatarChoice.entries) { choice ->
                            val selected = avatarChoice == choice
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) ElectricCyan.copy(alpha = 0.16f) else GlassBorder.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder),
                                onClick = { avatarChoice = choice }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EternalAsyncDrawable(
                                        drawableRes = avatarDrawableRes(choice.key),
                                        contentDescription = choice.displayName,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                    )
                                    Column {
                                        Text(choice.displayName, style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                                        Text(choice.presentation, style = MaterialTheme.typography.labelSmall, color = SilverMist)
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            mediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (sampleMediaUri != null) "Authorized Reference Attached" else "Attach Authorized Photo Reference")
                    }

                    Text(
                        text = "3. DATA PERMISSIONS & CONSENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldConsent
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow voice interaction", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                        Switch(checked = voicePermission, onCheckedChange = { voicePermission = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow visual avatar display", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                        Switch(checked = avatarPermission, onCheckedChange = { avatarPermission = it })
                    }
                    OutlinedTextField(
                        value = consentStatement,
                        onValueChange = { consentStatement = it },
                        label = { Text("Authorization / Consent Statement") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = consentChecked,
                            onCheckedChange = { consentChecked = it },
                            colors = CheckboxDefaults.colors(checkedColor = EmeraldConsent)
                        )
                        Text(
                            text = "I verify explicit authorization to create this AI representation and understand it is not a conscious copy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }

                    HologramGradientButton(
                        text = "Create Consent-Verified Representation",
                        enabled = name.isNotBlank() && consentChecked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_twin_button"),
                        leadingContent = {
                            Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        onClick = {
                            onCreateTwin(
                                name, avatarChoice, relationLabel, speakingStyle, bioNote,
                                kind, 80, 68, 76, 86,
                                consentChecked, consentStatement,
                                voicePermission, avatarPermission, sampleMediaUri
                            )
                            name = ""
                            relationLabel = ""
                            speakingStyle = ""
                            bioNote = ""
                            consentStatement = ""
                            sampleMediaUri = null
                            consentChecked = false
                        }
                    )
                }
            }
        }

        // Active / Revocable Custom Representations
        item {
            Text(
                text = "AUTHORIZED REPRESENTATIONS (${customRepresentations.size})",
                style = MaterialTheme.typography.labelMedium,
                color = SilverMist
            )
        }

        if (customRepresentations.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text(
                        text = "No custom twins or memorial tributes created yet. Default fictional companions (Aria & Julian) remain available.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(customRepresentations, key = { it.id }) { rep ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = if (rep.revoked) RoseRevoke.copy(alpha = 0.55f) else EmeraldConsent.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EternalAsyncDrawable(
                                drawableRes = avatarDrawableRes(rep.avatarKey),
                                contentDescription = rep.name,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                            )
                            Column {
                                Text(rep.name, style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                                Text(
                                    text = "${CompanionKind.fromRaw(rep.kind).label} • ${if (rep.revoked) "REVOKED" else "ACTIVE"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rep.revoked) RoseRevoke else EmeraldConsent
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onRevokeConsent(rep.id, !rep.revoked) }) {
                                Icon(
                                    imageVector = if (rep.revoked) Icons.Outlined.Restore else Icons.Outlined.Block,
                                    contentDescription = if (rep.revoked) "Restore consent" else "Revoke consent",
                                    tint = if (rep.revoked) EmeraldConsent else RoseRevoke
                                )
                            }
                            IconButton(onClick = { onDeleteCompanion(rep.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete representation",
                                    tint = SilverMist
                                )
                            }
                        }
                    }
                    if (rep.consentStatement.isNotBlank()) {
                        Text(
                            text = rep.consentStatement,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }
                }
            }
        }
    }
}
