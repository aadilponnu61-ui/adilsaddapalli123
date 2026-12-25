package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FaceRetouchingNatural
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AvatarGenerationStatus
import com.example.data.CompanionKind
import com.example.data.CompanionProfile
import com.example.data.GenderPresentation
import com.example.data.LightingPreset
import com.example.data.PhotoQualityReport
import com.example.data.VoiceModelRecord
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.AudioWaveformBar
import com.example.ui.components.DigitalHumanPortrait
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.components.lightingAccentColor
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PrismMagenta
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.AvatarGenState
import kotlinx.coroutines.launch

private val CREATION_STEPS = listOf("Identity", "Capture", "Generate", "Preview", "Save")
private val BACKGROUND_PRESETS = listOf("Deep Cosmos", "Obsidian Nebula", "Quiet Studio", "Starlight Horizon")
private val EXPRESSIONS = listOf("Serene", "Warm Smile", "Thoughtful")

@Composable
fun CreateAvatarScreen(
    editingCompanion: CompanionProfile?,
    voiceModels: List<VoiceModelRecord>,
    avatarGenState: AvatarGenState,
    reducedMotion: Boolean,
    onValidatePhoto: suspend (Context, Uri) -> Pair<Bitmap, PhotoQualityReport>?,
    onSaveExactUploadedPhoto: suspend (Context, Bitmap) -> String,
    onAnalyzePhoto: (Bitmap, String, GenderPresentation) -> Unit,
    onGenerateAvatar: (Context, Bitmap, String, GenderPresentation, LightingPreset, String, Boolean) -> Unit,
    onResetGenState: () -> Unit,
    onSaveDigitalHuman: (
        editingId: String?,
        name: String,
        relationLabel: String,
        genderPresentation: GenderPresentation,
        kind: CompanionKind,
        speakingStyle: String,
        bioNote: String,
        lightingPreset: LightingPreset,
        backgroundPreset: String,
        generatedAvatarPath: String?,
        sideAvatarPath: String?,
        generationStatus: AvatarGenerationStatus,
        generationNotes: String?,
        referencePhotoCount: Int,
        referenceVideoSelected: Boolean,
        sampleMediaUri: String?,
        linkedVoiceId: String?,
        linkedVoiceName: String?,
        consentVerified: Boolean,
        consentStatement: String,
        voicePermission: Boolean,
        avatarPermission: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var name by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.name ?: "") }
    var relationLabel by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.relationLabel ?: "Personal Companion") }
    var gender by remember(editingCompanion?.id) {
        mutableStateOf(GenderPresentation.fromRaw(editingCompanion?.genderPresentation ?: GenderPresentation.FEMALE.name))
    }
    var kind by remember(editingCompanion?.id) {
        mutableStateOf(CompanionKind.fromRaw(editingCompanion?.kind ?: CompanionKind.COMPANION.name))
    }
    var speakingStyle by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.speakingStyle ?: "Warm, expressive, natural cadence") }
    var bioNote by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.bioNote ?: "") }

    var selectedPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var primaryBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exactUploadedPath by remember { mutableStateOf<String?>(null) }
    var useExactUploadedPhoto by remember { mutableStateOf(true) }
    var primaryReport by remember { mutableStateOf<PhotoQualityReport?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }

    var lightingPreset by remember(editingCompanion?.id) {
        mutableStateOf(LightingPreset.fromRaw(editingCompanion?.lightingPreset ?: LightingPreset.COSMIC_CYAN.name))
    }
    var backgroundPreset by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.backgroundPreset ?: "Deep Cosmos") }
    var generateSideView by remember { mutableStateOf(true) }

    var previewSideAngle by remember { mutableStateOf(false) }
    var previewSpeaking by remember { mutableStateOf(false) }
    var previewExpression by remember { mutableStateOf(EXPRESSIONS.first()) }
    var selectedVoiceId by remember(editingCompanion?.id) { mutableStateOf(editingCompanion?.linkedVoiceId) }

    var consentChecked by remember { mutableStateOf(editingCompanion?.consentVerified ?: false) }
    var voicePermission by remember { mutableStateOf(editingCompanion?.voicePermission ?: true) }
    var avatarPermission by remember { mutableStateOf(editingCompanion?.avatarPermission ?: true) }
    var consentStatement by remember {
        mutableStateOf(
            editingCompanion?.consentStatement
                ?: "I confirm I have explicit legal permission to create this AI digital human representation."
        )
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedPhotoUris = uris
            onResetGenState()
            scope.launch {
                val validated = onValidatePhoto(context, uris.first())
                primaryBitmap = validated?.first
                primaryReport = validated?.second
                if (validated?.first != null) {
                    exactUploadedPath = onSaveExactUploadedPhoto(context, validated.first)
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        videoUri = uri
    }

    val aiGeneratedFront = (avatarGenState as? AvatarGenState.Generated)?.result?.frontAvatarPath
    val generatedFront = if (useExactUploadedPhoto && !exactUploadedPath.isNullOrBlank()) {
        exactUploadedPath
    } else {
        aiGeneratedFront ?: exactUploadedPath ?: editingCompanion?.generatedAvatarPath
    }
    val generatedSide = if (useExactUploadedPhoto) {
        null
    } else {
        (avatarGenState as? AvatarGenState.Generated)?.result?.sideAvatarPath ?: editingCompanion?.sideAvatarPath
    }
    val analysisNotes = when (avatarGenState) {
        is AvatarGenState.Analyzed -> avatarGenState.notes
        is AvatarGenState.Generated -> avatarGenState.result.analysisSummary
        else -> if (useExactUploadedPhoto && !exactUploadedPath.isNullOrBlank()) {
            "Using exact uploaded authorized photo as avatar portrait."
        } else {
            editingCompanion?.generationNotes
        }
    }

    val previewCompanion = remember(
        name, gender, lightingPreset, backgroundPreset, generatedFront, generatedSide, previewExpression
    ) {
        CompanionProfile(
            id = editingCompanion?.id ?: "preview",
            name = name.ifBlank { "New Digital Human" },
            avatarKey = if (!generatedFront.isNullOrBlank()) "custom"
            else if (gender == GenderPresentation.MALE) "julian" else "aria",
            genderPresentation = gender.name,
            generatedAvatarPath = generatedFront,
            sideAvatarPath = generatedSide,
            lightingPreset = lightingPreset.name,
            backgroundPreset = backgroundPreset
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (editingCompanion != null) "EDIT DIGITAL HUMAN" else "AVATAR CREATION STUDIO",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = "Build Your Digital Human",
                    style = MaterialTheme.typography.headlineLarge,
                    color = StarlightWhite
                )
                Text(
                    text = "5-step identity, reference capture, Gemini avatar generation, interactive preview, and consent ledger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist
                )
            }
        }

        // 5-Step Progress Indicator
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CREATION_STEPS.indices.toList()) { idx ->
                    val active = step == idx
                    val completed = idx < step
                    Surface(
                        onClick = { step = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            active -> ElectricCyan.copy(alpha = 0.22f)
                            completed -> EmeraldConsent.copy(alpha = 0.16f)
                            else -> ObsidianGlass.copy(alpha = 0.7f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> ElectricCyan
                                completed -> EmeraldConsent.copy(alpha = 0.55f)
                                else -> GlassBorder
                            }
                        ),
                        modifier = Modifier.testTag("avatar_step_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. ${CREATION_STEPS[idx]}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) ElectricCyan else if (completed) EmeraldConsent else SilverMist
                            )
                        }
                    }
                }
            }
        }

        when (step) {
            0 -> item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("STEP 1 • PERSONAL IDENTITY", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(80) },
                            label = { Text("Display Name") },
                            placeholder = { Text("e.g., Elena, Marcus, Grandpa Leo") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("avatar_name_input")
                        )
                        OutlinedTextField(
                            value = relationLabel,
                            onValueChange = { relationLabel = it.take(60) },
                            label = { Text("Relationship / Identity Type") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Gender Presentation", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GenderPresentation.entries) { option ->
                                FilterChip(
                                    selected = gender == option,
                                    onClick = { gender = option },
                                    label = { Text(option.label) }
                                )
                            }
                        }
                        Text("Representation Category", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CompanionKind.entries) { option ->
                                FilterChip(
                                    selected = kind == option,
                                    onClick = { kind = option },
                                    label = { Text(option.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = speakingStyle,
                            onValueChange = { speakingStyle = it.take(120) },
                            label = { Text("Speaking Style & Cadence") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bioNote,
                            onValueChange = { bioNote = it.take(1200) },
                            label = { Text("Biography & Personality Description") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            1 -> item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("STEP 2 • APPEARANCE CAPTURE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(
                            text = "Select 1–4 authorized front/angle portrait photos via Android Photo Picker (no broad storage permission needed). Optionally attach a short reference video.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pick_reference_photos_button")
                            ) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Photos (${selectedPhotoUris.size})", color = StarlightWhite)
                            }
                            OutlinedButton(
                                onClick = {
                                    videoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pick_reference_video_button")
                            ) {
                                Icon(Icons.Outlined.Videocam, contentDescription = null, tint = AstralViolet, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (videoUri != null) "Video Added" else "Video Opt.", color = StarlightWhite)
                            }
                        }

                        if (selectedPhotoUris.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(selectedPhotoUris) { uri ->
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Uploaded reference photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                        }

                        primaryReport?.let { report ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (report.isAcceptable) EmeraldConsent.copy(alpha = 0.14f) else RoseRevoke.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (report.isAcceptable) EmeraldConsent.copy(alpha = 0.45f) else RoseRevoke.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (report.isAcceptable) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (report.isAcceptable) EmeraldConsent else RoseRevoke,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = report.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite
                                    )
                                }
                            }
                        }

                        if (primaryBitmap != null) {
                            OutlinedButton(
                                onClick = {
                                    primaryBitmap?.let { onAnalyzePhoto(it, name, gender) }
                                },
                                enabled = avatarGenState !is AvatarGenState.Analyzing,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("analyze_photo_button")
                            ) {
                                if (avatarGenState is AvatarGenState.Analyzing) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Analyzing with Gemini…", color = StarlightWhite)
                                } else {
                                    Icon(Icons.Outlined.FaceRetouchingNatural, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Analyze Photo Quality (Gemini)", color = StarlightWhite)
                                }
                            }
                        }

                        if (videoUri != null) {
                            Text(
                                text = "Video attached for reference metadata. Note: Full-body 3D skeletal motion rig reconstruction requires an external cloud motion-capture pipeline.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMist
                            )
                        }

                        if (!analysisNotes.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianGlass,
                                border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = analysisNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StarlightWhite,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            2 -> item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("STEP 3 • AVATAR IMAGE MODE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(
                            text = "Choose whether to keep your exact uploaded photo as the avatar portrait (default, works immediately with no extra billing), or optionally generate a studio-relit AI version via Firebase AI Logic (gemini-nano-banana-2.1).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = useExactUploadedPhoto,
                                onClick = { useExactUploadedPhoto = true },
                                label = { Text("Exact Uploaded Photo") },
                                modifier = Modifier.testTag("use_exact_photo_chip")
                            )
                            FilterChip(
                                selected = !useExactUploadedPhoto,
                                onClick = { useExactUploadedPhoto = false },
                                label = { Text("AI Studio Enhance") },
                                modifier = Modifier.testTag("use_ai_enhance_chip")
                            )
                        }

                        if (useExactUploadedPhoto && !exactUploadedPath.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldConsent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldConsent.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = java.io.File(exactUploadedPath.orEmpty()),
                                        contentDescription = "Exact uploaded avatar photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                    )
                                    Text(
                                        text = "Your exact uploaded image is saved locally and will appear identically on Preview, My Humans, Companion, Home, and Family Room.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StarlightWhite
                                    )
                                }
                            }
                        }

                        Text("Studio Lighting Rim", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LightingPreset.entries) { preset ->
                                FilterChip(
                                    selected = lightingPreset == preset,
                                    onClick = { lightingPreset = preset },
                                    label = { Text(preset.label) }
                                )
                            }
                        }

                        if (!useExactUploadedPhoto) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Generate 3/4 Side View", style = MaterialTheme.typography.titleMedium, color = StarlightWhite)
                                    Text("Creates a matching multi-angle portrait for preview", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                                }
                                Switch(checked = generateSideView, onCheckedChange = { generateSideView = it })
                            }

                            HologramGradientButton(
                                text = if (avatarGenState is AvatarGenState.Generating) "Generating Digital Human…" else "Generate AI Enhanced Avatar",
                                enabled = primaryBitmap != null && avatarGenState !is AvatarGenState.Generating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_avatar_button"),
                                leadingContent = {
                                    if (avatarGenState is AvatarGenState.Generating) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CosmicVoid)
                                    } else {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = CosmicVoid, modifier = Modifier.size(18.dp))
                                    }
                                },
                                onClick = {
                                    val bmp = primaryBitmap ?: return@HologramGradientButton
                                    onGenerateAvatar(context, bmp, name, gender, lightingPreset, bioNote, generateSideView)
                                }
                            )
                        }

                        if (primaryBitmap == null) {
                            Text(
                                text = "Return to Step 2 to select an authorized portrait photo before generating.",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoseRevoke
                            )
                        }

                        when (avatarGenState) {
                            is AvatarGenState.Generated -> Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldConsent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldConsent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Real AI Avatar Generated", style = MaterialTheme.typography.titleMedium, color = EmeraldConsent)
                                    Text(avatarGenState.result.analysisSummary, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        AsyncImage(
                                            model = java.io.File(avatarGenState.result.frontAvatarPath),
                                            contentDescription = "Generated front avatar",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(96.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                        )
                                        avatarGenState.result.sideAvatarPath?.let { sidePath ->
                                            AsyncImage(
                                                model = java.io.File(sidePath),
                                                contentDescription = "Generated side angle avatar",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(96.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                            )
                                        }
                                    }
                                }
                            }
                            is AvatarGenState.Error -> Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = RoseRevoke.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, RoseRevoke.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Generation blocked/failed: ${avatarGenState.message}\n\nNote: No fake avatar was substituted. You can retry after checking billing/App Check or continue saving as a Draft.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoseRevoke,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            else -> Unit
                        }
                    }
                }
            }

            3 -> item {
                val bgAccent = lightingAccentColor(lightingPreset)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    borderColor = bgAccent.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        bgAccent.copy(alpha = 0.16f),
                                        CosmicVoid.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("STEP 4 • INTERACTIVE PREVIEW STUDIO", style = MaterialTheme.typography.labelSmall, color = bgAccent)
                        DigitalHumanPortrait(
                            companion = previewCompanion,
                            showSideAngle = previewSideAngle,
                            isSpeaking = previewSpeaking,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.size(164.dp),
                            borderWidth = 3.5.dp
                        )
                        AiTransparencyBadge(
                            text = "${name.ifBlank { "Digital Human" }} • $previewExpression • $backgroundPreset"
                        )
                        AudioWaveformBar(
                            isActive = previewSpeaking,
                            color = if (previewSpeaking) PrismMagenta else bgAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !previewSideAngle,
                                onClick = { previewSideAngle = false },
                                label = { Text("Front View") }
                            )
                            FilterChip(
                                selected = previewSideAngle,
                                onClick = { previewSideAngle = true },
                                label = { Text(if (!generatedSide.isNullOrBlank()) "3/4 Side" else "Tilt View") }
                            )
                            FilterChip(
                                selected = previewSpeaking,
                                onClick = { previewSpeaking = !previewSpeaking },
                                label = { Text(if (previewSpeaking) "Stop Speak" else "Speak Preview") }
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EXPRESSIONS) { expr ->
                                FilterChip(
                                    selected = previewExpression == expr,
                                    onClick = { previewExpression = expr },
                                    label = { Text(expr) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BACKGROUND_PRESETS) { bg ->
                                FilterChip(
                                    selected = backgroundPreset == bg,
                                    onClick = { backgroundPreset = bg },
                                    label = { Text(bg) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LightingPreset.entries) { preset ->
                                FilterChip(
                                    selected = lightingPreset == preset,
                                    onClick = { lightingPreset = preset },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                        if (voiceModels.isNotEmpty()) {
                            Text("Associate Voice Model", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(voiceModels.filter { !it.revoked }, key = { it.id }) { voice ->
                                    FilterChip(
                                        selected = selectedVoiceId == voice.id,
                                        onClick = {
                                            selectedVoiceId = if (selectedVoiceId == voice.id) null else voice.id
                                        },
                                        label = { Text(voice.name) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            4 -> item {
                val chosenVoice = voiceModels.firstOrNull { it.id == selectedVoiceId }
                val finalStatus = when {
                    !useExactUploadedPhoto && !aiGeneratedFront.isNullOrBlank() -> AvatarGenerationStatus.GENERATED
                    !analysisNotes.isNullOrBlank() && avatarGenState is AvatarGenState.Analyzed -> AvatarGenerationStatus.ANALYZED
                    else -> AvatarGenerationStatus.DRAFT
                }
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("STEP 5 • SAVE & CONSENT RECORD", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Text(
                            text = "Profile: ${name.ifBlank { "Unnamed" }} • ${gender.label} • ${kind.label}\n" +
                                "Status: ${finalStatus.label}\n" +
                                "Photos: ${selectedPhotoUris.size} • Video ref: ${if (videoUri != null) "Attached" else "None"}\n" +
                                "Voice: ${chosenVoice?.name ?: "Standard device TTS"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StarlightWhite
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow avatar rendering", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                            Switch(checked = avatarPermission, onCheckedChange = { avatarPermission = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Allow voice synthesis", style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
                            Switch(checked = voicePermission, onCheckedChange = { voicePermission = it })
                        }
                        OutlinedTextField(
                            value = consentStatement,
                            onValueChange = { consentStatement = it.take(800) },
                            label = { Text("Authorization Statement") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = consentChecked,
                                onCheckedChange = { consentChecked = it },
                                modifier = Modifier.testTag("avatar_consent_checkbox")
                            )
                            Text(
                                text = "I confirm explicit authorization and understand this is an AI-generated representation, not a conscious human.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist
                            )
                        }
                        HologramGradientButton(
                            text = if (editingCompanion != null) "Save Changes" else "Save Digital Human",
                            enabled = name.isNotBlank() && consentChecked,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_digital_human_button"),
                            onClick = {
                                onSaveDigitalHuman(
                                    editingCompanion?.id,
                                    name,
                                    relationLabel,
                                    gender,
                                    kind,
                                    speakingStyle,
                                    bioNote,
                                    lightingPreset,
                                    backgroundPreset,
                                    generatedFront,
                                    generatedSide,
                                    finalStatus,
                                    analysisNotes,
                                    selectedPhotoUris.size,
                                    videoUri != null,
                                    selectedPhotoUris.firstOrNull()?.toString() ?: editingCompanion?.sampleMediaUri,
                                    chosenVoice?.id,
                                    chosenVoice?.name,
                                    consentChecked,
                                    consentStatement,
                                    voicePermission,
                                    avatarPermission
                                )
                            }
                        )
                    }
                }
            }
        }

        // Step Navigation Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = { if (step > 0) step-- },
                    enabled = step > 0,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous step", tint = SilverMist, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back", color = StarlightWhite)
                }
                if (step < CREATION_STEPS.lastIndex) {
                    OutlinedButton(
                        onClick = { step++ },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("avatar_next_step_button")
                    ) {
                        Text("Next: ${CREATION_STEPS[step + 1]}", color = ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next step", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
