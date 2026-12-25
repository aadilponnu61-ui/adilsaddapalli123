package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChatMessage
import com.example.data.CompanionProfile
import com.example.data.MemoryItem
import com.example.data.VoiceModelRecord
import com.example.data.VoiceModelStatus
import com.example.data.playAudioFileWithCallbacks
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.AudioWaveformBar
import com.example.ui.components.DigitalHumanPortrait
import com.example.ui.components.GlassCard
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
import com.example.viewmodel.AiResponseState
import com.example.viewmodel.CustomSpeechPayload
import java.util.Locale

@Composable
fun CompanionScreen(
    companions: List<CompanionProfile>,
    selectedCompanion: CompanionProfile?,
    memories: List<MemoryItem>,
    messages: List<ChatMessage>,
    voiceModels: List<VoiceModelRecord>,
    aiState: AiResponseState,
    memoryRecallEnabled: Boolean,
    voiceOutputEnabled: Boolean,
    reducedMotion: Boolean,
    lastSpokenText: String?,
    customSpeechAudio: CustomSpeechPayload?,
    isCustomVoiceProviderConfigured: Boolean,
    onSelectCompanion: (String) -> Unit,
    onToggleMemoryRecall: (Boolean) -> Unit,
    onToggleVoiceOutput: (Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearConversation: (String) -> Unit,
    onConsumedSpokenText: () -> Unit,
    onConsumedCustomSpeech: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isCustomAudioPlaying by remember { mutableStateOf(false) }
    var activeAudioLabel by remember { mutableStateOf<String?>(null) }
    var speechNotice by remember { mutableStateOf<String?>(null) }

    val companion = selectedCompanion ?: companions.firstOrNull()
    val linkedAnyVoice = remember(voiceModels, companion?.linkedVoiceId) {
        voiceModels.firstOrNull { it.id == companion?.linkedVoiceId && !it.revoked }
    }
    val linkedVoice = remember(linkedAnyVoice) {
        linkedAnyVoice?.takeIf { it.status == VoiceModelStatus.CLONED.name }
    }
    val linkedOriginalSampleFile = remember(linkedAnyVoice?.localSamplePath) {
        linkedAnyVoice?.localSamplePath?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() }
    }
    val companionMessages = remember(messages, companion?.id) {
        messages.filter { it.companionId == (companion?.id ?: "aria") }
    }
    val approvedCount = remember(memories) { memories.count { it.approvedForAi } }

    val listState = rememberLazyListState()

    // Android TextToSpeech lifecycle (standard device fallback)
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
            }
        }
        instance
    }

    var activeMediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
            runCatching { activeMediaPlayer?.release() }
        }
    }

    LaunchedEffect(lastSpokenText, voiceOutputEnabled) {
        if (!lastSpokenText.isNullOrBlank() && voiceOutputEnabled) {
            activeAudioLabel = "Device TTS • Standard Voice"
            tts.speak(lastSpokenText, TextToSpeech.QUEUE_FLUSH, null, "eternal_reply")
            onConsumedSpokenText()
        } else if (lastSpokenText != null) {
            onConsumedSpokenText()
        }
    }

    LaunchedEffect(customSpeechAudio, voiceOutputEnabled) {
        val payload = customSpeechAudio
        if (payload != null && voiceOutputEnabled) {
            tts.stop()
            runCatching { activeMediaPlayer?.release() }
            activeAudioLabel = payload.label
            activeMediaPlayer = playAudioFileWithCallbacks(
                file = payload.file,
                onStart = { isCustomAudioPlaying = true },
                onComplete = { isCustomAudioPlaying = false },
                onError = { err ->
                    isCustomAudioPlaying = false
                    speechNotice = err
                }
            )
            onConsumedCustomSpeech()
        } else if (payload != null) {
            onConsumedCustomSpeech()
        }
    }

    // Android SpeechRecognizer lifecycle
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true; speechNotice = null }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                speechNotice = "Voice capture ended. Tap the mic to try again."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    draft = if (draft.isBlank()) spoken else "$draft $spoken"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) draft = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val startListening = {
        if (speechRecognizer == null) {
            speechNotice = "Speech recognition is unavailable on this device."
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            speechRecognizer.startListening(intent)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else speechNotice = "Microphone permission denied. Type your message instead."
    }

    LaunchedEffect(companionMessages.size, aiState) {
        val total = companionMessages.size + if (aiState is AiResponseState.Streaming || aiState is AiResponseState.Thinking) 1 else 0
        if (total > 0) listState.animateScrollToItem((total - 1).coerceAtLeast(0))
    }

    // Subtle organic breathing & head-drift animation for the photorealistic avatar
    val breatheScale = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "avatar_breathe")
        val s by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.028f,
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
        s
    } else 1f

    val headTilt = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "avatar_tilt")
        val t by transition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(6800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tilt"
        )
        t
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(bottom = 92.dp)
    ) {
        // Top Header + Avatar Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI COMPANION",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = companion?.name ?: "Select Companion",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarlightWhite
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = {
                            if (voiceOutputEnabled) {
                                tts.stop()
                                runCatching { activeMediaPlayer?.stop() }
                                isCustomAudioPlaying = false
                            }
                            onToggleVoiceOutput(!voiceOutputEnabled)
                        },
                        modifier = Modifier.testTag("toggle_tts_button")
                    ) {
                        Icon(
                            imageVector = if (voiceOutputEnabled) Icons.AutoMirrored.Outlined.VolumeUp else Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = if (voiceOutputEnabled) "Mute voice output" else "Enable voice output",
                            tint = if (voiceOutputEnabled) ElectricCyan else SilverMist
                        )
                    }
                    IconButton(
                        onClick = { companion?.id?.let(onClearConversation) },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Clear conversation history",
                            tint = SilverMist
                        )
                    }
                }
            }

            // Companion Choice Chips (male/female avatars & custom twins)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(companions, key = { it.id }) { comp ->
                    val selected = comp.id == companion?.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCompanion(comp.id) },
                        label = {
                            Text(
                                text = if (comp.revoked) "${comp.name} (Paused)" else comp.name,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = {
                            DigitalHumanPortrait(
                                companion = comp,
                                reducedMotion = true,
                                borderWidth = 1.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = StarlightWhite,
                            containerColor = ObsidianGlass.copy(alpha = 0.7f),
                            labelColor = SilverMist
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassBorder,
                            selectedBorderColor = ElectricCyan
                        )
                    )
                }
            }
        }

        // Photorealistic Digital Human Stage
        val isSpeakingNow = isCustomAudioPlaying || aiState is AiResponseState.Streaming
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            cornerRadius = 26.dp,
            borderColor = if (isSpeakingNow || isListening)
                ElectricCyan.copy(alpha = 0.7f) else AstralViolet.copy(alpha = 0.3f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DigitalHumanPortrait(
                    companion = companion,
                    isSpeaking = isSpeakingNow,
                    isListening = isListening,
                    reducedMotion = reducedMotion,
                    borderWidth = 2.5.dp,
                    modifier = Modifier.size(92.dp),
                    contentDescription = "${companion?.name ?: "Companion"} photorealistic portrait"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiTransparencyBadge(
                        text = when {
                            isListening -> "Listening to your voice…"
                            isCustomAudioPlaying -> activeAudioLabel ?: "Playing cloned voice…"
                            aiState is AiResponseState.Thinking -> "Reflecting…"
                            aiState is AiResponseState.Streaming -> "Speaking via Gemini…"
                            linkedVoice != null && isCustomVoiceProviderConfigured -> "Voice: ${linkedVoice.name} (ElevenLabs)"
                            else -> "Voice: Device TTS • AI identity"
                        }
                    )
                    AudioWaveformBar(
                        isActive = isListening || isSpeakingNow || aiState is AiResponseState.Thinking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                        color = if (isListening) EmeraldConsent else ElectricCyan
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleMemoryRecall(!memoryRecallEnabled) }
                                .padding(vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = if (memoryRecallEnabled) EmeraldConsent else SilverMist,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (memoryRecallEnabled) "Memory ON ($approvedCount)"
                                else "Memory paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (memoryRecallEnabled) EmeraldConsent else SilverMist
                            )
                        }
                        if (linkedOriginalSampleFile != null) {
                            Surface(
                                onClick = {
                                    tts.stop()
                                    runCatching { activeMediaPlayer?.release() }
                                    activeAudioLabel = "Original Recording • ${linkedAnyVoice?.name.orEmpty()}"
                                    activeMediaPlayer = playAudioFileWithCallbacks(
                                        file = linkedOriginalSampleFile,
                                        onStart = { isCustomAudioPlaying = true },
                                        onComplete = { isCustomAudioPlaying = false },
                                        onError = { err ->
                                            isCustomAudioPlaying = false
                                            speechNotice = err
                                        }
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = ElectricCyan.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("companion_play_original_voice")
                            ) {
                                Text(
                                    text = "Play Uploaded Voice",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Conversation Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (companionMessages.isEmpty() && aiState is AiResponseState.Idle) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Begin a conversation with ${companion?.name ?: "your companion"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite
                            )
                            Text(
                                text = "Responses are generated live using Gemini via Firebase AI Logic and only reference memories you explicitly approve in Memory Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist
                            )
                        }
                    }
                }
            }

            items(companionMessages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (isUser) 20.dp else 6.dp,
                            bottomEnd = if (isUser) 6.dp else 20.dp
                        ),
                        color = if (isUser) ElectricCyan.copy(alpha = 0.2f) else NebulaSurface.copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            if (isUser) ElectricCyan.copy(alpha = 0.45f) else GlassBorder
                        ),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = StarlightWhite
                            )
                            if (!isUser && msg.usedMemoriesCount > 0) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Grounded with ${msg.usedMemoriesCount} approved memories",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            if (aiState is AiResponseState.Streaming) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                        color = NebulaSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, AstralViolet.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = StarlightWhite,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else if (aiState is AiResponseState.Thinking) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = NebulaSurface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Text(
                            text = "Composing response…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverMist,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            } else if (aiState is AiResponseState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RoseRevoke.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RoseRevoke.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RoseRevoke,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (speechNotice != null) {
            Text(
                text = speechNotice.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = SilverMist,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp)
            )
        }

        // Message Composer + Mic Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (isListening) {
                        speechRecognizer?.stopListening()
                        isListening = false
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) startListening()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isListening) EmeraldConsent.copy(alpha = 0.25f) else ObsidianGlass)
                    .testTag("companion_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                    contentDescription = if (isListening) "Stop voice input" else "Start voice input",
                    tint = if (isListening) EmeraldConsent else ElectricCyan
                )
            }

            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        text = "Speak or write to ${companion?.name ?: "Companion"}…",
                        color = SilverMist.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = ObsidianGlass.copy(alpha = 0.9f),
                    unfocusedContainerColor = ObsidianGlass.copy(alpha = 0.85f),
                    focusedTextColor = StarlightWhite,
                    unfocusedTextColor = StarlightWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("companion_message_input")
            )

            IconButton(
                onClick = {
                    val toSend = draft.trim()
                    if (toSend.isNotEmpty()) {
                        draft = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = draft.isNotBlank() && aiState !is AiResponseState.Thinking && aiState !is AiResponseState.Streaming,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (draft.isNotBlank()) ElectricCyan else GlassBorder.copy(alpha = 0.5f)
                    )
                    .testTag("companion_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = CosmicVoid
                )
            }
        }
    }
}
