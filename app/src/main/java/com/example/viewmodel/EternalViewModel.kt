package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCompanionEngine
import com.example.data.AudioSampleInfo
import com.example.data.AvatarChoice
import com.example.data.AvatarGenerationEngine
import com.example.data.AvatarGenerationStatus
import com.example.data.ChatMessage
import com.example.data.CompanionKind
import com.example.data.CompanionProfile
import com.example.data.ConsentRecord
import com.example.data.EternalDataSource
import com.example.data.FamilyRoomItem
import com.example.data.GenderPresentation
import com.example.data.GeneratedAvatarResult
import com.example.data.LightingPreset
import com.example.data.MemoryCategory
import com.example.data.MemoryItem
import com.example.data.PhotoQualityReport
import com.example.data.RenderQuality
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceCloningProvider
import com.example.data.VoiceModelRecord
import com.example.data.VoiceModelStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class EternalDestination(val route: String, val label: String) {
    HOME("home", "Sanctuary"),
    HUMANS("humans", "Humans"),
    CREATE_AVATAR("create_avatar", "Create"),
    VOICE_STUDIO("voice_studio", "Voice"),
    COMPANION("companion", "Talk"),
    MEMORIES("memories", "Memories"),
    DNA("dna", "DNA"),
    ROOMS("rooms", "Family"),
    TWIN("twin", "Twin"),
    SETTINGS("settings", "Privacy")
}

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Thinking : AiResponseState
    data class Streaming(val text: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

sealed interface AvatarGenState {
    data object Idle : AvatarGenState
    data object Analyzing : AvatarGenState
    data class Analyzed(val notes: String) : AvatarGenState
    data object Generating : AvatarGenState
    data class Generated(val result: GeneratedAvatarResult) : AvatarGenState
    data class Error(val message: String) : AvatarGenState
}

sealed interface VoiceActionState {
    data object Idle : VoiceActionState
    data class Processing(val label: String) : VoiceActionState
    data class AnalysisReady(val analysis: String) : VoiceActionState
    data class Blocked(val reason: String) : VoiceActionState
    data class Success(val message: String) : VoiceActionState
    data class Error(val message: String) : VoiceActionState
}

sealed interface FamilyReplyState {
    data object Idle : FamilyReplyState
    data object Thinking : FamilyReplyState
    data class Ready(val speakerName: String, val reply: String) : FamilyReplyState
    data class Error(val message: String) : FamilyReplyState
}

data class CustomSpeechPayload(
    val file: File,
    val label: String
)

class EternalViewModel(
    private val repository: EternalDataSource,
    private val aiEngine: AiCompanionEngine,
    private val avatarEngine: AvatarGenerationEngine,
    private val voiceProvider: VoiceCloningProvider,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _selectedDestination = MutableStateFlow(EternalDestination.HOME)
    val selectedDestination: StateFlow<EternalDestination> = _selectedDestination.asStateFlow()

    private val _selectedCompanionId = MutableStateFlow("aria")
    val selectedCompanionId: StateFlow<String> = _selectedCompanionId.asStateFlow()

    private val _aiState = MutableStateFlow<AiResponseState>(AiResponseState.Idle)
    val aiState: StateFlow<AiResponseState> = _aiState.asStateFlow()

    private val _avatarGenState = MutableStateFlow<AvatarGenState>(AvatarGenState.Idle)
    val avatarGenState: StateFlow<AvatarGenState> = _avatarGenState.asStateFlow()

    private val _voiceActionState = MutableStateFlow<VoiceActionState>(VoiceActionState.Idle)
    val voiceActionState: StateFlow<VoiceActionState> = _voiceActionState.asStateFlow()

    private val _familyReplyState = MutableStateFlow<FamilyReplyState>(FamilyReplyState.Idle)
    val familyReplyState: StateFlow<FamilyReplyState> = _familyReplyState.asStateFlow()

    private val _memoryRecallEnabled = MutableStateFlow(true)
    val memoryRecallEnabled: StateFlow<Boolean> = _memoryRecallEnabled.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _lastSpokenText = MutableStateFlow<String?>(null)
    val lastSpokenText: StateFlow<String?> = _lastSpokenText.asStateFlow()

    private val _customSpeechAudio = MutableStateFlow<CustomSpeechPayload?>(null)
    val customSpeechAudio: StateFlow<CustomSpeechPayload?> = _customSpeechAudio.asStateFlow()

    val isCustomVoiceProviderConfigured: Boolean
        get() = voiceProvider.isProviderConfigured()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val memoriesState: StateFlow<UiState<List<MemoryItem>>> =
        repository.observeMemories(currentUserId).toUiState("memories")

    val companionsState: StateFlow<UiState<List<CompanionProfile>>> =
        repository.observeCompanions(currentUserId).toUiState("companions")

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(currentUserId).toUiState("messages")

    val familyRoomsState: StateFlow<UiState<List<FamilyRoomItem>>> =
        repository.observeFamilyRooms(currentUserId).toUiState("familyRooms")

    val voiceModelsState: StateFlow<UiState<List<VoiceModelRecord>>> =
        repository.observeVoiceModels(currentUserId).toUiState("voiceModels")

    val consentRecordsState: StateFlow<UiState<List<ConsentRecord>>> =
        repository.observeConsentRecords(currentUserId).toUiState("consentRecords")

    init {
        viewModelScope.launch {
            val result = repository.ensureUserInitialized(initialDisplayName)
            result.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to initialize profile."
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Unable to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun navigateTo(destination: EternalDestination) {
        _selectedDestination.value = destination
    }

    fun selectCompanion(companionId: String) {
        _selectedCompanionId.value = companionId
        _aiState.value = AiResponseState.Idle
    }

    fun toggleMemoryRecall(enabled: Boolean) {
        _memoryRecallEnabled.value = enabled
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun consumeSpokenText() {
        _lastSpokenText.value = null
    }

    fun consumeCustomSpeechAudio() {
        _customSpeechAudio.value = null
    }

    fun resetAvatarGenState() {
        _avatarGenState.value = AvatarGenState.Idle
    }

    fun resetVoiceActionState() {
        _voiceActionState.value = VoiceActionState.Idle
    }

    // --- Avatar Creation Studio ---

    suspend fun loadAndValidatePhoto(context: Context, uri: Uri): Pair<Bitmap, PhotoQualityReport>? {
        val bitmap = avatarEngine.loadScaledBitmap(context, uri) ?: return null
        val report = avatarEngine.validatePhotoQuality(bitmap)
        return bitmap to report
    }

    suspend fun saveExactUploadedAvatar(context: Context, bitmap: Bitmap): String =
        avatarEngine.saveUploadedPhotoAsAvatar(context, bitmap)

    fun analyzeReferencePhoto(
        bitmap: Bitmap,
        name: String,
        genderPresentation: GenderPresentation
    ) {
        viewModelScope.launch {
            _avatarGenState.value = AvatarGenState.Analyzing
            avatarEngine.analyzeReferencePhoto(bitmap, name.ifBlank { "Digital Human" }, genderPresentation)
                .onSuccess { notes ->
                    _avatarGenState.value = AvatarGenState.Analyzed(notes)
                }
                .onFailure { err ->
                    _avatarGenState.value = AvatarGenState.Error(
                        err.localizedMessage ?: "Photo analysis failed. Check Firebase AI Logic / App Check."
                    )
                }
        }
    }

    fun generateCustomAvatar(
        context: Context,
        referenceBitmap: Bitmap,
        name: String,
        genderPresentation: GenderPresentation,
        lightingPreset: LightingPreset,
        bioNote: String,
        generateSideView: Boolean
    ) {
        viewModelScope.launch {
            _avatarGenState.value = AvatarGenState.Generating
            avatarEngine.generateDigitalHumanAvatar(
                context = context,
                referenceBitmap = referenceBitmap,
                name = name.ifBlank { "Digital Human" },
                genderPresentation = genderPresentation,
                lightingPreset = lightingPreset,
                bioNote = bioNote,
                generateSideView = generateSideView
            ).onSuccess { result ->
                _avatarGenState.value = AvatarGenState.Generated(result)
            }.onFailure { err ->
                _avatarGenState.value = AvatarGenState.Error(
                    err.localizedMessage ?: "Avatar generation failed."
                )
            }
        }
    }

    fun saveCustomDigitalHuman(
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
        avatarPermission: Boolean,
        onSaved: (String) -> Unit
    ) {
        if (!consentVerified) {
            _bannerMessage.value = "Explicit authorization & AI transparency consent is required."
            return
        }
        viewModelScope.launch {
            repository.saveCompanion(
                companionId = editingId,
                name = name,
                avatarChoice = if (!generatedAvatarPath.isNullOrBlank()) AvatarChoice.CUSTOM
                else if (genderPresentation == GenderPresentation.MALE) AvatarChoice.JULIAN
                else AvatarChoice.ARIA,
                relationLabel = relationLabel.ifBlank { kind.label },
                speakingStyle = speakingStyle.ifBlank { "Natural and warm" },
                bioNote = bioNote,
                kind = kind,
                warmth = 82,
                humor = 66,
                analytical = 74,
                empathy = 86,
                expressiveness = 78,
                adaptability = 82,
                memoryRecall = 86,
                relationshipDepth = 80,
                consentVerified = true,
                consentStatement = consentStatement.ifBlank {
                    "Authorized digital human representation created with explicit consent and AI transparency disclosure."
                },
                voicePermission = voicePermission,
                avatarPermission = avatarPermission,
                sampleMediaUri = sampleMediaUri,
                revoked = false,
                genderPresentation = genderPresentation,
                generatedAvatarPath = generatedAvatarPath,
                sideAvatarPath = sideAvatarPath,
                generationStatus = generationStatus,
                generationNotes = generationNotes,
                lightingPreset = lightingPreset,
                backgroundPreset = backgroundPreset,
                linkedVoiceId = linkedVoiceId,
                linkedVoiceName = linkedVoiceName,
                referencePhotoCount = referencePhotoCount,
                referenceVideoSelected = referenceVideoSelected
            ).onSuccess { newId ->
                repository.recordConsent(
                    targetType = "DIGITAL_HUMAN",
                    targetId = newId,
                    targetName = name,
                    statement = consentStatement.ifBlank {
                        "Owner verified authorization for digital human likeness and AI transparency disclosure."
                    },
                    status = "GRANTED"
                )
                _selectedCompanionId.value = newId
                _bannerMessage.value = "$name saved to My Digital Humans."
                onSaved(newId)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save digital human."
            }
        }
    }

    fun updateCompanionAppearance(
        companionId: String,
        lightingPreset: LightingPreset,
        backgroundPreset: String
    ) {
        viewModelScope.launch {
            repository.updateCompanionAppearance(companionId, lightingPreset, backgroundPreset)
                .onSuccess { _bannerMessage.value = "Appearance lighting updated." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Appearance update failed." }
        }
    }

    fun linkVoiceToCompanion(companionId: String, voice: VoiceModelRecord?) {
        viewModelScope.launch {
            repository.linkVoiceToCompanion(companionId, voice?.id, voice?.name)
                .onSuccess {
                    if (voice != null) {
                        repository.updateVoiceModelLink(voice.id, companionId)
                        _bannerMessage.value = "Linked voice '${voice.name}' to digital human."
                    } else {
                        _bannerMessage.value = "Voice unlinked."
                    }
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not link voice." }
        }
    }

    // --- Voice DNA & Authorized Voice Cloning ---

    suspend fun importAudioSample(context: Context, uri: Uri): Result<AudioSampleInfo> =
        voiceProvider.copyAudioUriToLocalFile(context, uri)

    fun inspectRecordedAudioFile(file: File, mimeType: String = "audio/mp4"): AudioSampleInfo =
        voiceProvider.inspectAudioFile(file, mimeType)

    fun analyzeVoiceDna(
        voiceName: String,
        accentNotes: String,
        emotionStyle: String,
        multilingualHint: String,
        sampleInfo: AudioSampleInfo
    ) {
        viewModelScope.launch {
            _voiceActionState.value = VoiceActionState.Processing("Analyzing Voice DNA with Gemini…")
            voiceProvider.analyzeVoiceCharacteristics(
                voiceName = voiceName.ifBlank { "Authorized Voice" },
                accentNotes = accentNotes,
                emotionStyle = emotionStyle,
                multilingualHint = multilingualHint,
                durationMs = sampleInfo.durationMs,
                mimeType = sampleInfo.mimeType
            ).onSuccess { analysis ->
                _voiceActionState.value = VoiceActionState.AnalysisReady(analysis)
            }.onFailure { err ->
                _voiceActionState.value = VoiceActionState.Error(err.localizedMessage ?: "Voice analysis failed.")
            }
        }
    }

    fun createOrSaveVoiceModel(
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
    ) {
        if (!consentVerified) {
            _voiceActionState.value = VoiceActionState.Error("Explicit voice authorization consent is required.")
            return
        }
        if (sampleInfo == null) {
            _voiceActionState.value = VoiceActionState.Error("Record or upload a valid authorized voice sample first.")
            return
        }
        viewModelScope.launch {
            val cleanStatement = consentStatement.ifBlank {
                "I confirm I have explicit legal permission to process and clone this voice sample for transparent AI speech."
            }
            if (!voiceProvider.isProviderConfigured()) {
                val detail = "Sample validated locally and Voice DNA saved, but real acoustic cloning is blocked until ELEVENLABS_API_KEY is configured in AI Studio Secrets."
                repository.saveVoiceModel(
                    voiceId = null,
                    name = name,
                    subjectRelation = subjectRelation,
                    provider = "NONE",
                    providerVoiceId = null,
                    status = VoiceModelStatus.PROVIDER_REQUIRED,
                    statusDetail = detail,
                    localSamplePath = sampleInfo.localPath,
                    durationMs = sampleInfo.durationMs,
                    sampleFormat = sampleInfo.mimeType,
                    accentNotes = accentNotes,
                    toneAnalysis = toneAnalysis,
                    emotionStyle = emotionStyle,
                    multilingualHint = multilingualHint,
                    consentVerified = true,
                    consentStatement = cleanStatement,
                    linkedCompanionId = linkedCompanionId,
                    revoked = false
                ).onSuccess { newId ->
                    repository.recordConsent("VOICE_MODEL", newId, name, cleanStatement, "GRANTED")
                    if (!linkedCompanionId.isNullOrBlank()) {
                        repository.linkVoiceToCompanion(linkedCompanionId, newId, name)
                    }
                    _voiceActionState.value = VoiceActionState.Blocked(detail)
                }.onFailure { err ->
                    _voiceActionState.value = VoiceActionState.Error(err.localizedMessage ?: "Failed to save Voice DNA draft.")
                }
                return@launch
            }

            _voiceActionState.value = VoiceActionState.Processing("Creating authorized custom voice with ElevenLabs…")
            val cloneRes = voiceProvider.createClonedVoice(
                name = name,
                description = "Eternal AI authorized voice • $subjectRelation • $emotionStyle",
                sampleFile = File(sampleInfo.localPath),
                mimeType = sampleInfo.mimeType
            )

            cloneRes.onSuccess { result ->
                val detail = "Authorized custom voice cloned via ElevenLabs (ID: ${result.providerVoiceId.take(8)}…)."
                repository.saveVoiceModel(
                    voiceId = null,
                    name = name,
                    subjectRelation = subjectRelation,
                    provider = result.providerName,
                    providerVoiceId = result.providerVoiceId,
                    status = VoiceModelStatus.CLONED,
                    statusDetail = detail,
                    localSamplePath = sampleInfo.localPath,
                    durationMs = sampleInfo.durationMs,
                    sampleFormat = sampleInfo.mimeType,
                    accentNotes = accentNotes,
                    toneAnalysis = toneAnalysis,
                    emotionStyle = emotionStyle,
                    multilingualHint = multilingualHint,
                    consentVerified = true,
                    consentStatement = cleanStatement,
                    linkedCompanionId = linkedCompanionId,
                    revoked = false
                ).onSuccess { newId ->
                    repository.recordConsent("VOICE_MODEL", newId, name, cleanStatement, "GRANTED")
                    if (!linkedCompanionId.isNullOrBlank()) {
                        repository.linkVoiceToCompanion(linkedCompanionId, newId, name)
                    }
                    _voiceActionState.value = VoiceActionState.Success("Custom voice '$name' is ready for live speech.")
                }.onFailure { err ->
                    _voiceActionState.value = VoiceActionState.Error(err.localizedMessage ?: "Voice cloned remotely, but Firestore save failed.")
                }
            }.onFailure { err ->
                _voiceActionState.value = VoiceActionState.Error(err.localizedMessage ?: "Voice cloning API call failed.")
            }
        }
    }

    fun synthesizeCustomVoicePreview(context: Context, voice: VoiceModelRecord, text: String) {
        if (voice.revoked) {
            _voiceActionState.value = VoiceActionState.Error("Voice consent is revoked.")
            return
        }
        val remoteId = voice.providerVoiceId
        if (voice.status != VoiceModelStatus.CLONED.name || remoteId.isNullOrBlank() || !voiceProvider.isProviderConfigured()) {
            _voiceActionState.value = VoiceActionState.Blocked(
                "Custom voice preview requires a cloned ElevenLabs voice model and active ELEVENLABS_API_KEY."
            )
            return
        }
        viewModelScope.launch {
            _voiceActionState.value = VoiceActionState.Processing("Synthesizing preview with ${voice.name}…")
            voiceProvider.synthesizeSpeechToFile(context, remoteId, text)
                .onSuccess { audioFile ->
                    _customSpeechAudio.value = CustomSpeechPayload(audioFile, "Cloned Voice • ${voice.name}")
                    _voiceActionState.value = VoiceActionState.Success("Playing real ElevenLabs preview.")
                }
                .onFailure { err ->
                    _voiceActionState.value = VoiceActionState.Error(err.localizedMessage ?: "Speech synthesis failed.")
                }
        }
    }

    fun revokeVoiceConsent(voice: VoiceModelRecord, revoke: Boolean) {
        viewModelScope.launch {
            repository.revokeVoiceModel(voice.id, revoke)
                .onSuccess {
                    repository.recordConsent(
                        targetType = "VOICE_MODEL",
                        targetId = voice.id,
                        targetName = voice.name,
                        statement = if (revoke) "Voice authorization revoked by owner." else "Voice authorization restored by owner.",
                        status = if (revoke) "REVOKED" else "GRANTED"
                    )
                    _bannerMessage.value = if (revoke) "Voice consent revoked." else "Voice consent restored."
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update voice consent." }
        }
    }

    fun deleteVoiceModel(voice: VoiceModelRecord) {
        viewModelScope.launch {
            voice.providerVoiceId?.takeIf { it.isNotBlank() }?.let {
                voiceProvider.deleteClonedVoice(it)
            }
            voice.localSamplePath?.takeIf { it.isNotBlank() }?.let {
                runCatching { File(it).delete() }
            }
            repository.deleteVoiceModel(voice.id)
                .onSuccess { _bannerMessage.value = "Voice model deleted." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to delete voice model." }
        }
    }

    // --- Live Conversation (with real ElevenLabs voice playback when linked) ---

    fun sendMessageToCompanion(
        context: Context,
        prompt: String,
        companion: CompanionProfile,
        allMemories: List<MemoryItem>,
        history: List<ChatMessage>,
        voiceModels: List<VoiceModelRecord>,
        speakReply: Boolean
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _aiState.value is AiResponseState.Thinking || _aiState.value is AiResponseState.Streaming) {
            return
        }
        if (companion.revoked) {
            _aiState.value = AiResponseState.Error("Consent for ${companion.name} has been revoked. Restore consent or choose another companion.")
            return
        }

        val approved = if (_memoryRecallEnabled.value) {
            allMemories.filter { it.approvedForAi }
        } else {
            emptyList()
        }
        val companionHistory = history.filter { it.companionId == companion.id }

        viewModelScope.launch {
            _aiState.value = AiResponseState.Thinking
            val userSave = repository.addMessage(
                companionId = companion.id,
                role = "user",
                text = cleanPrompt,
                usedMemoriesCount = approved.size
            )
            userSave.onFailure {
                _bannerMessage.value = "Could not sync message: ${it.localizedMessage ?: "error"}"
            }

            try {
                val reply = aiEngine.streamReply(
                    companion = companion,
                    approvedMemories = approved,
                    history = companionHistory,
                    userPrompt = cleanPrompt,
                    onPartial = { partial ->
                        _aiState.value = AiResponseState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    _aiState.value = AiResponseState.Idle
                    if (speakReply) {
                        val linkedVoice = voiceModels.firstOrNull {
                            it.id == companion.linkedVoiceId &&
                                !it.revoked &&
                                it.status == VoiceModelStatus.CLONED.name &&
                                !it.providerVoiceId.isNullOrBlank()
                        }
                        if (linkedVoice != null && voiceProvider.isProviderConfigured()) {
                            voiceProvider.synthesizeSpeechToFile(
                                context = context,
                                providerVoiceId = linkedVoice.providerVoiceId.orEmpty(),
                                text = reply
                            ).onSuccess { file ->
                                _customSpeechAudio.value = CustomSpeechPayload(file, "Cloned Voice • ${linkedVoice.name}")
                            }.onFailure {
                                _bannerMessage.value = "Custom voice failed; falling back to device TTS."
                                _lastSpokenText.value = reply
                            }
                        } else {
                            _lastSpokenText.value = reply
                        }
                    }
                    val modelSave = repository.addMessage(
                        companionId = companion.id,
                        role = "model",
                        text = reply,
                        usedMemoriesCount = approved.size
                    )
                    modelSave.onFailure {
                        _bannerMessage.value = "Reply received, but history sync failed."
                    }
                } else {
                    _aiState.value = AiResponseState.Error("The AI companion returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Companion streaming timed out", e)
                _aiState.value = AiResponseState.Error("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Companion AI call failed", e)
                _aiState.value = AiResponseState.Error(
                    e.localizedMessage ?: "Unable to reach AI Companion right now."
                )
            }
        }
    }

    fun clearConversation(companionId: String) {
        viewModelScope.launch {
            repository.clearConversation(companionId)
                .onSuccess { _bannerMessage.value = "Conversation history cleared." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to clear conversation." }
        }
    }

    // --- Family Room Round-Table AI ---

    fun askFamilyRoomCompanion(
        room: FamilyRoomItem,
        activeSpeaker: CompanionProfile,
        allCompanions: List<CompanionProfile>,
        allMemories: List<MemoryItem>,
        prompt: String
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        if (activeSpeaker.revoked) {
            _familyReplyState.value = FamilyReplyState.Error("${activeSpeaker.name}'s consent is revoked.")
            return
        }
        viewModelScope.launch {
            _familyReplyState.value = FamilyReplyState.Thinking
            try {
                val reply = aiEngine.generateFamilyRoomRoundTableReply(
                    room = room,
                    activeSpeaker = activeSpeaker,
                    coPresentHumans = allCompanions.filter { !it.revoked },
                    approvedMemories = allMemories.filter { it.approvedForAi },
                    prompt = clean
                )
                if (reply.isNotBlank()) {
                    _familyReplyState.value = FamilyReplyState.Ready(activeSpeaker.name, reply)
                } else {
                    _familyReplyState.value = FamilyReplyState.Error("Empty round-table response.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _familyReplyState.value = FamilyReplyState.Error(e.localizedMessage ?: "Could not reach Family Room AI.")
            }
        }
    }

    // --- Memories, DNA, Twins, Rooms, Settings ---

    fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        yearLabel: String,
        tagsRaw: String,
        mediaUri: String?,
        approvedForAi: Boolean
    ) {
        val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        viewModelScope.launch {
            repository.addMemory(title, content, category, yearLabel, tags, mediaUri, approvedForAi)
                .onSuccess { _bannerMessage.value = "Memory preserved to your encrypted vault." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not preserve memory." }
        }
    }

    fun toggleMemoryApproval(memoryId: String, approved: Boolean) {
        viewModelScope.launch {
            repository.toggleMemoryApproval(memoryId, approved)
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Update failed." }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onSuccess { _bannerMessage.value = "Memory removed." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun updateCompanionDna(
        companionId: String,
        warmth: Int,
        humor: Int,
        analytical: Int,
        empathy: Int,
        expressiveness: Int,
        adaptability: Int,
        memoryRecall: Int,
        relationshipDepth: Int
    ) {
        viewModelScope.launch {
            repository.updateCompanionDna(
                companionId, warmth, humor, analytical, empathy,
                expressiveness, adaptability, memoryRecall, relationshipDepth
            )
                .onSuccess { _bannerMessage.value = "Personality DNA updated." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update DNA." }
        }
    }

    fun saveDigitalTwin(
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
    ) {
        if (!consentVerified) {
            _bannerMessage.value = "Explicit consent verification is required before creating a representation."
            return
        }
        viewModelScope.launch {
            repository.saveCompanion(
                companionId = null,
                name = name,
                avatarChoice = avatarChoice,
                relationLabel = relationLabel.ifBlank { kind.label },
                speakingStyle = speakingStyle.ifBlank { "Warm and authentic" },
                bioNote = bioNote,
                kind = kind,
                warmth = warmth,
                humor = humor,
                analytical = analytical,
                empathy = empathy,
                expressiveness = 76,
                adaptability = 80,
                memoryRecall = 85,
                relationshipDepth = 84,
                consentVerified = true,
                consentStatement = consentStatement.ifBlank {
                    "Explicitly authorized by the account owner with transparent AI disclosure."
                },
                voicePermission = voicePermission,
                avatarPermission = avatarPermission,
                sampleMediaUri = sampleMediaUri,
                revoked = false
            )
                .onSuccess { newId ->
                    repository.recordConsent(
                        targetType = "DIGITAL_HUMAN",
                        targetId = newId,
                        targetName = name,
                        statement = consentStatement.ifBlank {
                            "Explicitly authorized digital representation."
                        },
                        status = "GRANTED"
                    )
                    _selectedCompanionId.value = newId
                    _bannerMessage.value = "$name created with verified consent controls."
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to save digital twin." }
        }
    }

    fun revokeConsent(companionId: String, revoke: Boolean) {
        viewModelScope.launch {
            val compName = (companionsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == companionId }?.name ?: "Digital Human"
            repository.revokeCompanionConsent(companionId, revoke)
                .onSuccess {
                    repository.recordConsent(
                        targetType = "DIGITAL_HUMAN",
                        targetId = companionId,
                        targetName = compName,
                        statement = if (revoke) "Owner revoked digital human consent." else "Owner restored digital human consent.",
                        status = if (revoke) "REVOKED" else "GRANTED"
                    )
                    _bannerMessage.value = if (revoke) "Consent revoked. AI use paused immediately."
                    else "Consent restored."
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update consent." }
        }
    }

    fun deleteCompanion(companion: CompanionProfile) {
        viewModelScope.launch {
            companion.generatedAvatarPath?.takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
            companion.sideAvatarPath?.takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
            repository.deleteCompanion(companion.id)
                .onSuccess {
                    if (_selectedCompanionId.value == companion.id) {
                        _selectedCompanionId.value = "aria"
                    }
                    _bannerMessage.value = "Digital representation permanently deleted."
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun deleteCompanionById(companionId: String) {
        val found = (companionsState.value as? UiState.Success)?.data?.firstOrNull { it.id == companionId }
        if (found != null) {
            deleteCompanion(found)
        } else {
            viewModelScope.launch {
                repository.deleteCompanion(companionId)
                    .onSuccess { _bannerMessage.value = "Digital representation permanently deleted." }
                    .onFailure { _bannerMessage.value = it.localizedMessage ?: "Delete failed." }
            }
        }
    }

    fun saveFamilyRoom(
        roomId: String?,
        name: String,
        description: String,
        participantsRaw: String,
        activeCompanionName: String,
        sharedMemoryTitle: String,
        tvModeReady: Boolean
    ) {
        val participants = participantsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(12)
        viewModelScope.launch {
            repository.saveFamilyRoom(
                roomId = roomId,
                name = name,
                description = description,
                participantNames = participants,
                activeCompanionName = activeCompanionName,
                sharedMemoryTitle = sharedMemoryTitle,
                tvModeReady = tvModeReady
            )
                .onSuccess { _bannerMessage.value = "Family Room saved." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not save room." }
        }
    }

    fun deleteFamilyRoom(roomId: String) {
        viewModelScope.launch {
            repository.deleteFamilyRoom(roomId)
                .onSuccess { _bannerMessage.value = "Family Room deleted." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not delete room." }
        }
    }

    fun updatePreferences(
        reducedMotion: Boolean? = null,
        renderQuality: RenderQuality? = null,
        voiceOutputEnabled: Boolean? = null,
        displayName: String? = null
    ) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                reducedMotion = reducedMotion,
                renderQuality = renderQuality,
                voiceOutputEnabled = voiceOutputEnabled,
                displayName = displayName
            )
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Preference update failed." }
        }
    }

    fun exportData(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val profile = (profileState.value as? UiState.Success)?.data
            val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
            val companions = (companionsState.value as? UiState.Success)?.data.orEmpty()
            val messages = (messagesState.value as? UiState.Success)?.data.orEmpty()
            val rooms = (familyRoomsState.value as? UiState.Success)?.data.orEmpty()
            val voices = (voiceModelsState.value as? UiState.Success)?.data.orEmpty()
            val consents = (consentRecordsState.value as? UiState.Success)?.data.orEmpty()
            val json = repository.exportUserDataJson(profile, memories, companions, messages, rooms, voices, consents)
            onReady(json)
        }
    }

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData()
                .onSuccess {
                    _bannerMessage.value = "All local data erased and reset."
                    onComplete()
                }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to erase data." }
        }
    }

    private companion object {
        const val TAG = "EternalViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
