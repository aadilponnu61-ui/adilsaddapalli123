package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite

@Composable
fun MemoryStudioScreen(
    memories: List<MemoryItem>,
    onAddMemory: (
        title: String,
        content: String,
        category: MemoryCategory,
        yearLabel: String,
        tagsRaw: String,
        mediaUri: String?,
        approvedForAi: Boolean
    ) -> Unit,
    onToggleApproval: (String, Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(memories, searchQuery, selectedCategory) {
        memories.filter { mem ->
            val catMatch = selectedCategory == null || MemoryCategory.fromRaw(mem.category) == selectedCategory
            val q = searchQuery.trim().lowercase()
            val queryMatch = q.isEmpty() ||
                mem.title.lowercase().contains(q) ||
                mem.content.lowercase().contains(q) ||
                mem.yearLabel.lowercase().contains(q) ||
                mem.tags.any { it.lowercase().contains(q) }
            catMatch && queryMatch
        }
    }

    val spotlight = filtered.firstOrNull()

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
                        text = "MEMORY STUDIO",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Preserved Timeline",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StarlightWhite
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_memory_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add memory",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Preserve",
                            style = MaterialTheme.typography.labelLarge,
                            color = StarlightWhite
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search memories, years, or tags…", color = SilverMist) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = ElectricCyan)
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = ObsidianGlass.copy(alpha = 0.9f),
                    unfocusedContainerColor = ObsidianGlass.copy(alpha = 0.78f),
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_input")
            )
        }

        // Category filter row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${memories.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                            selectedLabelColor = StarlightWhite,
                            containerColor = ObsidianGlass,
                            labelColor = SilverMist
                        )
                    )
                }
                items(MemoryCategory.entries) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = if (selected) null else cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AstralViolet.copy(alpha = 0.25f),
                            selectedLabelColor = StarlightWhite,
                            containerColor = ObsidianGlass,
                            labelColor = SilverMist
                        )
                    )
                }
            }
        }

        // 3D-perspective holographic spotlight card
        if (spotlight != null) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationX = 4f
                            cameraDistance = 12f * density
                        },
                    cornerRadius = 26.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.48f)
                ) {
                    Column {
                        if (!spotlight.mediaUri.isNullOrBlank()) {
                            AsyncImage(
                                model = Uri.parse(spotlight.mediaUri),
                                contentDescription = spotlight.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                ElectricCyan.copy(alpha = 0.16f),
                                                AstralViolet.copy(alpha = 0.2f),
                                                ObsidianGlass
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = spotlight.yearLabel,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = ElectricCyan.copy(alpha = 0.35f),
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "SPATIAL SPOTLIGHT • ${spotlight.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            Text(
                                text = spotlight.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = StarlightWhite
                            )
                            Text(
                                text = spotlight.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist,
                                maxLines = 3
                            )
                        }
                    }
                }
            }
        }

        // Empty state
        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (memories.isEmpty()) "Your Memory Vault is ready"
                            else "No memories match this filter",
                            style = MaterialTheme.typography.titleMedium,
                            color = StarlightWhite
                        )
                        Text(
                            text = "Add photos or videos via Android Photo Picker, record voice memories, or preserve written stories with explicit AI recall control.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                        Spacer(Modifier.height(4.dp))
                        HologramGradientButton(
                            text = "Preserve First Memory",
                            onClick = { showAddDialog = true }
                        )
                    }
                }
            }
        }

        // Timeline Memory List
        items(filtered, key = { it.id }) { mem ->
            val category = MemoryCategory.fromRaw(mem.category)
            val icon = when (category) {
                MemoryCategory.PHOTO -> Icons.Outlined.PhotoCamera
                MemoryCategory.VIDEO -> Icons.Outlined.Videocam
                MemoryCategory.VOICE -> Icons.Outlined.GraphicEq
                MemoryCategory.STORY -> Icons.Outlined.AutoStories
            }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                borderColor = if (mem.approvedForAi) EmeraldConsent.copy(alpha = 0.35f) else GlassBorder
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElectricCyan.copy(alpha = 0.14f)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = category.label,
                                    tint = ElectricCyan,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = mem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite
                                )
                                Text(
                                    text = "${mem.yearLabel} • ${category.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteMemory(mem.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete memory",
                                tint = SilverMist
                            )
                        }
                    }

                    if (!mem.mediaUri.isNullOrBlank()) {
                        AsyncImage(
                            model = Uri.parse(mem.mediaUri),
                            contentDescription = mem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }

                    if (mem.content.isNotBlank()) {
                        Text(
                            text = mem.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }

                    if (mem.tags.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(mem.tags) { tag ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AstralViolet.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMist,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mem.approvedForAi) "Approved for AI companion recall"
                            else "Private — excluded from AI context",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mem.approvedForAi) EmeraldConsent else SilverMist
                        )
                        Switch(
                            checked = mem.approvedForAi,
                            onCheckedChange = { onToggleApproval(mem.id, it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StarlightWhite,
                                checkedTrackColor = EmeraldConsent.copy(alpha = 0.65f),
                                uncheckedTrackColor = ObsidianGlass
                            )
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMemoryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, content, cat, year, tags, uri, approved ->
                onAddMemory(title, content, cat, year, tags, uri, approved)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, MemoryCategory, String, String, String?, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("2026") }
    var tags by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(MemoryCategory.STORY) }
    var mediaUri by remember { mutableStateOf<String?>(null) }
    var approved by remember { mutableStateOf(true) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            mediaUri = uri.toString()
            if (category == MemoryCategory.STORY) category = MemoryCategory.PHOTO
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NebulaSurface,
        titleContentColor = StarlightWhite,
        textContentColor = SilverMist,
        title = { Text("Preserve Memory", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Memory Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Story, reflection, or voice transcript") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it.take(16) },
                        label = { Text("Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags (comma)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (mediaUri != null) "Media Attached" else "Pick Photo or Video")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Approve for AI recall", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                    Switch(checked = approved, onCheckedChange = { approved = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, content, category, year, tags, mediaUri, approved)
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Preserve", color = ElectricCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SilverMist)
            }
        }
    )
}
