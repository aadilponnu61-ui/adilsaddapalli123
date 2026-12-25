package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AudioSampleInfo
import com.example.data.CompanionProfile
import com.example.data.VoiceModelRecord
import com.example.data.VoiceModelStatus
import com.example.data.playAudioFileWithCallbacks
import com.example.ui.components.AudioWaveformBar
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.example.viewmodel.VoiceActionState
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private val EMOTION_STYLES = listOf("Natural", "Warm", "Calm", "Expressive", "Storyteller")

@Composable
fun VoiceDnaScreen(
    isProviderConfigured: Boolean,
    companions: List<CompanionProfile>,
    voiceModels: List<VoiceModelRecord>,
    voiceActionState: VoiceActionState,
    onImportAudio: suspend (Context, Uri) -> Result<AudioSampleInfo>,
    onInspectRecordedFile: (File) -> AudioSampleInfo,
    onAnalyzeVoiceDna: (String, String, String, String, AudioSampleInfo) -> Unit,
    onCreateOrSaveVoice: (
        name: String,
        subjectRelation: String,
        sampleInfo: AudioSampleInfo?,
        accentNotes: String,
        toneAnalysis: String,
        emotionStyle: String,
        multilingualHint: String,
        consentVerified: Boolean,
        consentStatement: String,
        linkedCompanionId: String?
    ) -> Unit,
    onSynthesizePreview: (Context, VoiceModelRecord, String) -> Unit,
    onLinkVoiceToCompanion: (String, VoiceModelRecord?) -> Unit,
    onRevokeVoice: (VoiceModelRecord, Boolean) -> Unit,
    onDeleteVoice: (VoiceModelRecord) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var voiceName by remember { mutableStateOf("") }
    var subjectRelation by remember { mutableStateOf("Self") }
    var accentNotes by remember { mutableStateOf("") }
    var emotionStyle by remember { mutableStateOf(EMOTION_STYLES.first()) }
    var multilingualHint by remember { mutableStateOf("English (Auto-detect)") }
    var selectedCompanionId by remember { mutableStateOf(companions.firstOrNull()?.id) }
    var consentChecked by remember { mutableStateOf(false) }
    var consentStatement by remember {
        mutableStateOf("I confirm I own or hold explicit permission to process and clone this voice sample.")
    }
    var previewText by remember { mutableStateOf("Hello, this is a preview of my authorized voice inside Eternal AI.") }

    var sampleInfo by remember { mutableStateOf<AudioSampleInfo?>(null) }
    var recordingError by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeRecordFile by remember { mutableStateOf<File?>(null) }
    var activePlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var playingSamplePath by remember { mutableStateOf<String?>(null) }

    val analysisText = (voiceActionState as? VoiceActionState.AnalysisReady)?.analysis ?: ""

    val playSampleFile: (File) -> Unit = { file ->
        runCatching { activePlayer?.stop() }
        runCatching { activePlayer?.release() }
        if (playingSamplePath == file.absolutePath) {
            playingSamplePath = null
            activePlayer = null
        } else if (file.exists()) {
            activePlayer = playAudioFileWithCallbacks(
                file = file,
                onStart = { playingSamplePath = file.absolutePath },
                onComplete = { playingSamplePath = null },
                onError = { err ->
                    playingSamplePath = null
                    recordingError = err
                }
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
            runCatching { activePlayer?.stop() }
            runCatching { activePlayer?.release() }
        }
    }

    val startRecording = {
        recordingError = null
        try {
            val dir = File(context.filesDir, "voice_samples").apply { mkdirs() }
            val outFile = File(dir, "rec_${UUID.randomUUID()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(128000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activeRecordFile = outFile
            isRecording = true
        } catch (e: Exception) {
            recordingError = e.localizedMessage ?: "Could not start microphone recording."
            isRecording = false
        }
    }

    val stopRecording = {
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            isRecording = false
            activeRecordFile?.let { file ->
                if (file.exists()) {
                    sampleInfo = onInspectRecordedFile(file)
                }
            }
        } catch (e: Exception) {
            recordingError = e.localizedMessage ?: "Recording stop failed."
            recorder = null
            isRecording = false
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else recordingError = "Microphone permission denied. Upload an audio sample instead."
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onImportAudio(context, uri)
                    .onSuccess { sampleInfo = it; recordingError = null }
                    .onFailure { recordingError = it.localizedMessage ?: "Audio import failed." }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("VOICE DNA STUDIO", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                Text("Authorized Voice Engine", style = MaterialTheme.typography.headlineLarge, color = StarlightWhite)
                Text(
                    text = "Real audio capture, validation, Gemini Voice DNA profiling, and ElevenLabs Instant Voice Cloning.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist
                )
            }
        }

        // Honest Provider Status Banner
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                borderColor = if (isProviderConfigured) EmeraldConsent.copy(alpha = 0.5f) else RoseRevoke.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (isProviderConfigured) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = if (isProviderConfigured) EmeraldConsent else RoseRevoke
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isProviderConfigured) "ElevenLabs Voice Cloning: CONNECTED"
                            else "ElevenLabs Voice Cloning: API KEY REQUIRED",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isProviderConfigured) EmeraldConsent else RoseRevoke
                        )
                        Text(
                            text = if (isProviderConfigured)
                                "ELEVENLABS_API_KEY detected. Real custom voice creation & synthesis are enabled."
                            else
                                "ELEVENLABS_API_KEY is not set in AI Studio Secrets. Voice sample validation and Gemini Voice DNA analysis work now, but real voice cloning is blocked and never simulated with generic TTS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }
                }
            }
        }

        // Capture / Upload Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("1. CAPTURE AUTHORIZED VOICE SAMPLE", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    AudioWaveformBar(
                        isActive = isRecording,
                        color = if (isRecording) RoseRevoke else ElectricCyan,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                if (isRecording) {
                                    stopRecording()
                                } else {
                                    val ok = ContextCompat.checkSelfPermission(
                                        context, Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (ok) startRecording()
                                    else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isRecording) RoseRevoke else ElectricCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("voice_record_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                                contentDescription = null,
                                tint = if (isRecording) RoseRevoke else ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRecording) "Stop Recording" else "Record Mic", color = StarlightWhite)
                        }

                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("voice_upload_button")
                        ) {
                            Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = AstralViolet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Audio", color = StarlightWhite)
                        }
                    }

                    recordingError?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = RoseRevoke)
                    }

                    sampleInfo?.let { info ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (info.isValidForCloning) EmeraldConsent.copy(alpha = 0.14f) else RoseRevoke.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (info.isValidForCloning) EmeraldConsent.copy(alpha = 0.45f) else RoseRevoke.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = info.validationMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StarlightWhite
                                )
                                val isPlayingThis = playingSamplePath == info.localPath
                                OutlinedButton(
                                    onClick = { playSampleFile(File(info.localPath)) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier.testTag("play_original_sample_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlayingThis) "Stop Original Recording" else "Play Original Uploaded Voice",
                                        color = StarlightWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Metadata + DNA Analysis + Clone Action
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("2. VOICE DNA & AUTHORIZATION", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    OutlinedTextField(
                        value = voiceName,
                        onValueChange = { voiceName = it.take(80) },
                        label = { Text("Voice Profile Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = subjectRelation,
                            onValueChange = { subjectRelation = it.take(80) },
                            label = { Text("Speaker") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = multilingualHint,
                            onValueChange = { multilingualHint = it.take(80) },
                            label = { Text("Language") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = accentNotes,
                        onValueChange = { accentNotes = it.take(300) },
                        label = { Text("Accent, Pronunciation & Rhythm Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EMOTION_STYLES) { style ->
                            FilterChip(
                                selected = emotionStyle == style,
                                onClick = { emotionStyle = style },
                                label = { Text(style) }
                            )
                        }
                    }
                    if (companions.isNotEmpty()) {
                        Text("Link to Digital Human", style = MaterialTheme.typography.labelSmall, color = SilverMist)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(companions, key = { it.id }) { comp ->
                                FilterChip(
                                    selected = selectedCompanionId == comp.id,
                                    onClick = { selectedCompanionId = comp.id },
                                    label = { Text(comp.name) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            sampleInfo?.let { info ->
                                onAnalyzeVoiceDna(voiceName, accentNotes, emotionStyle, multilingualHint, info)
                            }
                        },
                        enabled = sampleInfo != null && voiceActionState !is VoiceActionState.Processing,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze Voice DNA (Gemini)", color = StarlightWhite)
                    }

                    if (analysisText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianGlass,
                            border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = analysisText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StarlightWhite,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = consentStatement,
                        onValueChange = { consentStatement = it.take(800) },
                        label = { Text("Voice Consent Statement") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = consentChecked,
                            onCheckedChange = { consentChecked = it },
                            modifier = Modifier.testTag("voice_consent_checkbox")
                        )
                        Text(
                            text = "I authorize processing of this voice recording and understand cloning requires explicit consent.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist
                        )
                    }

                    HologramGradientButton(
                        text = if (isProviderConfigured) "Create Cloned Voice (ElevenLabs)" else "Save Voice DNA Draft (API Key Required)",
                        enabled = voiceName.isNotBlank() && consentChecked && sampleInfo != null && voiceActionState !is VoiceActionState.Processing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_voice_model_button"),
                        leadingContent = {
                            if (voiceActionState is VoiceActionState.Processing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CosmicVoid)
                            }
                        },
                        onClick = {
                            onCreateOrSaveVoice(
                                voiceName,
                                subjectRelation,
                                sampleInfo,
                                accentNotes,
                                analysisText,
                                emotionStyle,
                                multilingualHint,
                                consentChecked,
                                consentStatement,
                                selectedCompanionId
                            )
                        }
                    )

                    when (voiceActionState) {
                        is VoiceActionState.Blocked -> Text(voiceActionState.reason, style = MaterialTheme.typography.bodyMedium, color = RoseRevoke)
                        is VoiceActionState.Error -> Text(voiceActionState.message, style = MaterialTheme.typography.bodyMedium, color = RoseRevoke)
                        is VoiceActionState.Success -> Text(voiceActionState.message, style = MaterialTheme.typography.bodyMedium, color = EmeraldConsent)
                        is VoiceActionState.Processing -> Text(voiceActionState.label, style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                        else -> Unit
                    }
                }
            }
        }

        // Saved Voice Library
        item {
            Text("SAVED VOICE MODELS (${voiceModels.size})", style = MaterialTheme.typography.labelMedium, color = SilverMist)
        }

        if (voiceModels.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Text(
                        text = "No authorized voice profiles saved yet. Record or upload a sample above to build your first Voice DNA profile.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(voiceModels, key = { it.id }) { voice ->
                val statusEnum = VoiceModelStatus.fromRaw(voice.status)
                val badgeColor = when (statusEnum) {
                    VoiceModelStatus.CLONED -> EmeraldConsent
                    VoiceModelStatus.PROVIDER_REQUIRED -> Color(0xFFF6B97A)
                    VoiceModelStatus.REVOKED, VoiceModelStatus.FAILED -> RoseRevoke
                    VoiceModelStatus.DRAFT -> ElectricCyan
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    borderColor = badgeColor.copy(alpha = 0.35f)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(voice.name, style = MaterialTheme.typography.titleLarge, color = StarlightWhite)
                                Text(
                                    text = "${voice.subjectRelation} • ${voice.emotionStyle} • ${voice.durationMs / 1000}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = badgeColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = statusEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (voice.statusDetail.isNotBlank()) {
                            Text(voice.statusDetail, style = MaterialTheme.typography.bodyMedium, color = SilverMist)
                        }

                        voice.localSamplePath?.takeIf { it.isNotBlank() && File(it).exists() }?.let { path ->
                            val isPlayingSaved = playingSamplePath == path
                            OutlinedButton(
                                onClick = { playSampleFile(File(path)) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = if (isPlayingSaved) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isPlayingSaved) "Stop Original Sample" else "Play Original Sample (Not Cloned TTS)",
                                    color = StarlightWhite
                                )
                            }
                        }

                        if (statusEnum == VoiceModelStatus.CLONED && !voice.revoked && isProviderConfigured) {
                            OutlinedTextField(
                                value = previewText,
                                onValueChange = { previewText = it.take(300) },
                                label = { Text("Test Speech Preview") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = { onSynthesizePreview(context, voice, previewText) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldConsent.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = EmeraldConsent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play ElevenLabs Preview", color = StarlightWhite)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                companions.firstOrNull { !it.revoked }?.let { firstComp ->
                                    TextButton(onClick = { onLinkVoiceToCompanion(firstComp.id, voice) }) {
                                        Icon(Icons.Outlined.Link, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Link to ${firstComp.name}", color = ElectricCyan)
                                    }
                                }
                                TextButton(onClick = { onRevokeVoice(voice, !voice.revoked) }) {
                                    Icon(Icons.Outlined.Block, contentDescription = null, tint = if (voice.revoked) EmeraldConsent else RoseRevoke, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (voice.revoked) "Restore" else "Revoke", color = if (voice.revoked) EmeraldConsent else RoseRevoke)
                                }
                            }
                            IconButton(onClick = { onDeleteVoice(voice) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete voice model", tint = SilverMist)
                            }
                        }
                    }
                }
            }
        }
    }
}
