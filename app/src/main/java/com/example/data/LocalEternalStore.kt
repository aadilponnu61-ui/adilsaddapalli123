package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

/**
 * Direct on-device persistent store (zero login, zero OTP, zero unauthenticated Firestore access).
 * Stores all user-created digital humans, voice model records, memories, chat history,
 * consent logs, family rooms, and preferences as JSON in internal app storage.
 */
class LocalEternalStore(
    private val storeFile: File,
    private val localUserId: String = DEFAULT_LOCAL_USER_ID
) : EternalDataSource {

    constructor(context: Context) : this(
        storeFile = File(context.applicationContext.filesDir, STORE_FILE_NAME)
    )

    private val mutex = Mutex()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    private val _memories = MutableStateFlow<List<MemoryItem>>(emptyList())
    private val _companions = MutableStateFlow<List<CompanionProfile>>(emptyList())
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _familyRooms = MutableStateFlow<List<FamilyRoomItem>>(emptyList())
    private val _voiceModels = MutableStateFlow<List<VoiceModelRecord>>(emptyList())
    private val _consentRecords = MutableStateFlow<List<ConsentRecord>>(emptyList())

    private var loadedFromDisk = false

    override fun observeProfile(userId: String): Flow<UserProfile?> = _profile.asStateFlow()
    override fun observeMemories(userId: String): Flow<List<MemoryItem>> = _memories.asStateFlow()
    override fun observeCompanions(userId: String): Flow<List<CompanionProfile>> = _companions.asStateFlow()
    override fun observeMessages(userId: String): Flow<List<ChatMessage>> = _messages.asStateFlow()
    override fun observeFamilyRooms(userId: String): Flow<List<FamilyRoomItem>> = _familyRooms.asStateFlow()
    override fun observeVoiceModels(userId: String): Flow<List<VoiceModelRecord>> = _voiceModels.asStateFlow()
    override fun observeConsentRecords(userId: String): Flow<List<ConsentRecord>> = _consentRecords.asStateFlow()

    override suspend fun ensureUserInitialized(displayName: String): Result<Unit> =
        mutate {
            ensureLoadedLocked()
            val now = Timestamp.now()
            if (_profile.value == null) {
                _profile.value = UserProfile(
                    id = localUserId,
                    userId = localUserId,
                    displayName = displayName.trim().ifBlank { "Explorer" }.take(80),
                    reducedMotion = false,
                    renderQuality = RenderQuality.CINEMATIC.name,
                    voiceOutputEnabled = true,
                    aiDisclosureAccepted = true,
                    createdAt = now,
                    updatedAt = now
                )
            }
            if (_companions.value.isEmpty()) {
                _companions.value = defaultCompanions(localUserId, now)
            }
        }

    override suspend fun updateProfilePreferences(
        reducedMotion: Boolean?,
        renderQuality: RenderQuality?,
        voiceOutputEnabled: Boolean?,
        aiDisclosureAccepted: Boolean?,
        displayName: String?
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        val base = _profile.value ?: UserProfile(
            id = localUserId,
            userId = localUserId,
            displayName = "Explorer",
            createdAt = now,
            updatedAt = now
        )
        _profile.value = base.copy(
            reducedMotion = reducedMotion ?: base.reducedMotion,
            renderQuality = renderQuality?.name ?: base.renderQuality,
            voiceOutputEnabled = voiceOutputEnabled ?: base.voiceOutputEnabled,
            aiDisclosureAccepted = aiDisclosureAccepted ?: base.aiDisclosureAccepted,
            displayName = displayName?.trim()?.takeIf { it.isNotEmpty() }?.take(80) ?: base.displayName,
            updatedAt = now
        )
    }

    override suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        yearLabel: String,
        tags: List<String>,
        mediaUri: String?,
        approvedForAi: Boolean
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Memory title is required." }
        val now = Timestamp.now()
        val item = MemoryItem(
            id = newId("mem"),
            userId = localUserId,
            title = cleanTitle,
            content = content.trim().take(2000),
            category = category.name,
            yearLabel = yearLabel.trim().ifBlank { "2026" }.take(24),
            mediaUri = mediaUri?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            tags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(10),
            approvedForAi = approvedForAi,
            createdAt = now,
            updatedAt = now
        )
        _memories.value = listOf(item) + _memories.value
    }

    override suspend fun toggleMemoryApproval(memoryId: String, approved: Boolean): Result<Unit> =
        mutate {
            ensureLoadedLocked()
            val now = Timestamp.now()
            _memories.value = _memories.value.map {
                if (it.id == memoryId) it.copy(approvedForAi = approved, updatedAt = now) else it
            }
        }

    override suspend fun deleteMemory(memoryId: String): Result<Unit> = mutate {
        ensureLoadedLocked()
        _memories.value = _memories.value.filterNot { it.id == memoryId }
    }

    override suspend fun saveCompanion(
        companionId: String?,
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
        expressiveness: Int,
        adaptability: Int,
        memoryRecall: Int,
        relationshipDepth: Int,
        consentVerified: Boolean,
        consentStatement: String,
        voicePermission: Boolean,
        avatarPermission: Boolean,
        sampleMediaUri: String?,
        revoked: Boolean,
        genderPresentation: GenderPresentation,
        generatedAvatarPath: String?,
        sideAvatarPath: String?,
        generationStatus: AvatarGenerationStatus,
        generationNotes: String?,
        lightingPreset: LightingPreset,
        backgroundPreset: String,
        linkedVoiceId: String?,
        linkedVoiceName: String?,
        referencePhotoCount: Int,
        referenceVideoSelected: Boolean
    ): Result<String> = mutateWithValue {
        ensureLoadedLocked()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Name is required." }
        val now = Timestamp.now()
        val existing = companionId?.takeIf { it.isNotBlank() }?.let { id ->
            _companions.value.firstOrNull { it.id == id }
        }
        val targetId = existing?.id ?: companionId?.takeIf { it.isNotBlank() } ?: newId("human")
        val updated = CompanionProfile(
            id = targetId,
            userId = localUserId,
            name = cleanName,
            avatarKey = avatarChoice.key,
            genderPresentation = genderPresentation.name,
            relationLabel = relationLabel.trim().take(60),
            speakingStyle = speakingStyle.trim().take(120),
            bioNote = bioNote.trim().take(1200),
            kind = kind.name,
            warmth = warmth.coerceIn(0, 100).toLong(),
            humor = humor.coerceIn(0, 100).toLong(),
            analytical = analytical.coerceIn(0, 100).toLong(),
            empathy = empathy.coerceIn(0, 100).toLong(),
            expressiveness = expressiveness.coerceIn(0, 100).toLong(),
            adaptability = adaptability.coerceIn(0, 100).toLong(),
            memoryRecall = memoryRecall.coerceIn(0, 100).toLong(),
            relationshipDepth = relationshipDepth.coerceIn(0, 100).toLong(),
            consentVerified = consentVerified,
            consentStatement = consentStatement.trim().take(800),
            voicePermission = voicePermission,
            avatarPermission = avatarPermission,
            sampleMediaUri = sampleMediaUri?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            generatedAvatarPath = generatedAvatarPath?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            sideAvatarPath = sideAvatarPath?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            generationStatus = generationStatus.name,
            generationNotes = generationNotes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            lightingPreset = lightingPreset.name,
            backgroundPreset = backgroundPreset.trim().take(40).ifBlank { "Deep Cosmos" },
            linkedVoiceId = linkedVoiceId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
            linkedVoiceName = linkedVoiceName?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            referencePhotoCount = referencePhotoCount.coerceIn(0, 20).toLong(),
            referenceVideoSelected = referenceVideoSelected,
            revoked = revoked,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        _companions.value = if (existing != null) {
            _companions.value.map { if (it.id == targetId) updated else it }
        } else {
            _companions.value + updated
        }
        targetId
    }

    override suspend fun updateCompanionAppearance(
        companionId: String,
        lightingPreset: LightingPreset,
        backgroundPreset: String
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        _companions.value = _companions.value.map {
            if (it.id == companionId) it.copy(
                lightingPreset = lightingPreset.name,
                backgroundPreset = backgroundPreset.trim().take(40).ifBlank { "Deep Cosmos" },
                updatedAt = now
            ) else it
        }
    }

    override suspend fun linkVoiceToCompanion(
        companionId: String,
        voiceId: String?,
        voiceName: String?
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        val cleanId = voiceId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
        val cleanName = if (cleanId == null) null else voiceName.orEmpty().trim().take(80).ifBlank { "Custom Voice" }
        _companions.value = _companions.value.map {
            if (it.id == companionId) it.copy(
                linkedVoiceId = cleanId,
                linkedVoiceName = cleanName,
                updatedAt = now
            ) else it
        }
    }

    override suspend fun updateCompanionStatus(
        companionId: String,
        status: AvatarGenerationStatus,
        notes: String?
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        _companions.value = _companions.value.map {
            if (it.id == companionId) it.copy(
                generationStatus = status.name,
                generationNotes = notes?.trim()?.takeIf { n -> n.isNotEmpty() }?.take(1000) ?: it.generationNotes,
                updatedAt = now
            ) else it
        }
    }

    override suspend fun saveVoiceModel(
        voiceId: String?,
        name: String,
        subjectRelation: String,
        provider: String,
        providerVoiceId: String?,
        status: VoiceModelStatus,
        statusDetail: String,
        localSamplePath: String?,
        durationMs: Long,
        sampleFormat: String,
        accentNotes: String,
        toneAnalysis: String,
        emotionStyle: String,
        multilingualHint: String,
        consentVerified: Boolean,
        consentStatement: String,
        linkedCompanionId: String?,
        revoked: Boolean
    ): Result<String> = mutateWithValue {
        ensureLoadedLocked()
        val cleanName = name.trim().take(80)
        require(cleanName.isNotEmpty()) { "Voice profile name is required." }
        val now = Timestamp.now()
        val existing = voiceId?.takeIf { it.isNotBlank() }?.let { id ->
            _voiceModels.value.firstOrNull { it.id == id }
        }
        val targetId = existing?.id ?: voiceId?.takeIf { it.isNotBlank() } ?: newId("voice")
        val updated = VoiceModelRecord(
            id = targetId,
            userId = localUserId,
            name = cleanName,
            subjectRelation = subjectRelation.trim().take(80).ifBlank { "Self" },
            provider = if (provider == "ELEVENLABS") "ELEVENLABS" else "NONE",
            providerVoiceId = providerVoiceId?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
            status = status.name,
            statusDetail = statusDetail.trim().take(600),
            localSamplePath = localSamplePath?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            durationMs = durationMs.coerceIn(0L, 3_600_000L),
            sampleFormat = sampleFormat.trim().take(60).ifBlank { "audio/mp4" },
            accentNotes = accentNotes.trim().take(300),
            toneAnalysis = toneAnalysis.trim().take(1200),
            emotionStyle = emotionStyle.trim().take(80).ifBlank { "Natural" },
            multilingualHint = multilingualHint.trim().take(80).ifBlank { "Auto-detect" },
            consentVerified = consentVerified,
            consentStatement = consentStatement.trim().take(800),
            linkedCompanionId = linkedCompanionId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
            revoked = revoked,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        _voiceModels.value = if (existing != null) {
            _voiceModels.value.map { if (it.id == targetId) updated else it }
        } else {
            listOf(updated) + _voiceModels.value
        }
        targetId
    }

    override suspend fun updateVoiceModelLink(voiceId: String, companionId: String?): Result<Unit> =
        mutate {
            ensureLoadedLocked()
            val now = Timestamp.now()
            val clean = companionId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)
            _voiceModels.value = _voiceModels.value.map {
                if (it.id == voiceId) it.copy(linkedCompanionId = clean, updatedAt = now) else it
            }
        }

    override suspend fun revokeVoiceModel(voiceId: String, revoked: Boolean): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        _voiceModels.value = _voiceModels.value.map {
            if (it.id == voiceId) it.copy(
                revoked = revoked,
                status = if (revoked) VoiceModelStatus.REVOKED.name else VoiceModelStatus.DRAFT.name,
                statusDetail = if (revoked) "Authorization revoked by device owner."
                else "Consent restored; re-verify voice model before synthesis.",
                updatedAt = now
            ) else it
        }
    }

    override suspend fun deleteVoiceModel(voiceId: String): Result<Unit> = mutate {
        ensureLoadedLocked()
        _voiceModels.value = _voiceModels.value.filterNot { it.id == voiceId }
    }

    override suspend fun recordConsent(
        targetType: String,
        targetId: String,
        targetName: String,
        statement: String,
        status: String
    ): Result<String> = mutateWithValue {
        ensureLoadedLocked()
        val now = Timestamp.now()
        val id = newId("consent")
        val rec = ConsentRecord(
            id = id,
            userId = localUserId,
            targetType = if (targetType == "VOICE_MODEL") "VOICE_MODEL" else "DIGITAL_HUMAN",
            targetId = targetId.take(128).ifBlank { "unknown" },
            targetName = targetName.trim().take(80).ifBlank { "Unnamed" },
            statement = statement.trim().take(800),
            status = if (status == "REVOKED") "REVOKED" else "GRANTED",
            aiDisclosureAccepted = true,
            createdAt = now,
            updatedAt = now
        )
        _consentRecords.value = listOf(rec) + _consentRecords.value
        id
    }

    override suspend fun updateConsentStatus(consentId: String, status: String): Result<Unit> =
        mutate {
            ensureLoadedLocked()
            val now = Timestamp.now()
            val safeStatus = if (status == "REVOKED") "REVOKED" else "GRANTED"
            _consentRecords.value = _consentRecords.value.map {
                if (it.id == consentId) it.copy(status = safeStatus, updatedAt = now) else it
            }
        }

    override suspend fun updateCompanionDna(
        companionId: String,
        warmth: Int,
        humor: Int,
        analytical: Int,
        empathy: Int,
        expressiveness: Int,
        adaptability: Int,
        memoryRecall: Int,
        relationshipDepth: Int
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val now = Timestamp.now()
        _companions.value = _companions.value.map {
            if (it.id == companionId) it.copy(
                warmth = warmth.coerceIn(0, 100).toLong(),
                humor = humor.coerceIn(0, 100).toLong(),
                analytical = analytical.coerceIn(0, 100).toLong(),
                empathy = empathy.coerceIn(0, 100).toLong(),
                expressiveness = expressiveness.coerceIn(0, 100).toLong(),
                adaptability = adaptability.coerceIn(0, 100).toLong(),
                memoryRecall = memoryRecall.coerceIn(0, 100).toLong(),
                relationshipDepth = relationshipDepth.coerceIn(0, 100).toLong(),
                updatedAt = now
            ) else it
        }
    }

    override suspend fun revokeCompanionConsent(companionId: String, revoked: Boolean): Result<Unit> =
        mutate {
            ensureLoadedLocked()
            val now = Timestamp.now()
            _companions.value = _companions.value.map {
                if (it.id == companionId) it.copy(
                    revoked = revoked,
                    voicePermission = !revoked,
                    avatarPermission = !revoked,
                    updatedAt = now
                ) else it
            }
        }

    override suspend fun deleteCompanion(companionId: String): Result<Unit> = mutate {
        ensureLoadedLocked()
        _companions.value = _companions.value.filterNot { it.id == companionId }
        _messages.value = _messages.value.filterNot { it.companionId == companionId }
    }

    override suspend fun addMessage(
        companionId: String,
        role: String,
        text: String,
        usedMemoriesCount: Int
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val cleanText = text.trim().take(8000)
        require(cleanText.isNotEmpty()) { "Message text cannot be empty." }
        val now = Timestamp.now()
        val msg = ChatMessage(
            id = newId("msg"),
            userId = localUserId,
            companionId = companionId.take(128).ifBlank { "aria" },
            role = if (role == "model") "model" else "user",
            text = cleanText,
            usedMemoriesCount = usedMemoriesCount.coerceIn(0, 500).toLong(),
            createdAt = now,
            updatedAt = now
        )
        _messages.value = _messages.value + msg
    }

    override suspend fun clearConversation(companionId: String): Result<Unit> = mutate {
        ensureLoadedLocked()
        _messages.value = _messages.value.filterNot { it.companionId == companionId }
    }

    override suspend fun saveFamilyRoom(
        roomId: String?,
        name: String,
        description: String,
        participantNames: List<String>,
        activeCompanionName: String,
        sharedMemoryTitle: String,
        tvModeReady: Boolean
    ): Result<Unit> = mutate {
        ensureLoadedLocked()
        val cleanName = name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Room name is required." }
        val now = Timestamp.now()
        val existing = roomId?.takeIf { it.isNotBlank() }?.let { id ->
            _familyRooms.value.firstOrNull { it.id == id }
        }
        val targetId = existing?.id ?: roomId?.takeIf { it.isNotBlank() } ?: newId("room")
        val updated = FamilyRoomItem(
            id = targetId,
            userId = localUserId,
            name = cleanName,
            description = description.trim().take(500),
            participantNames = participantNames.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(12),
            activeCompanionName = activeCompanionName.trim().take(80),
            sharedMemoryTitle = sharedMemoryTitle.trim().take(120),
            tvModeReady = tvModeReady,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        _familyRooms.value = if (existing != null) {
            _familyRooms.value.map { if (it.id == targetId) updated else it }
        } else {
            listOf(updated) + _familyRooms.value
        }
    }

    override suspend fun deleteFamilyRoom(roomId: String): Result<Unit> = mutate {
        ensureLoadedLocked()
        _familyRooms.value = _familyRooms.value.filterNot { it.id == roomId }
    }

    override suspend fun exportUserDataJson(
        profile: UserProfile?,
        memories: List<MemoryItem>,
        companions: List<CompanionProfile>,
        messages: List<ChatMessage>,
        rooms: List<FamilyRoomItem>,
        voiceModels: List<VoiceModelRecord>,
        consentRecords: List<ConsentRecord>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("platform", "ETERNAL.AI Android (Direct On-Device Vault)")
        root.put("transparencyNotice", "AI representations are generated experiences, not conscious copies.")

        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName ?: "")
            put("renderQuality", profile?.renderQuality ?: RenderQuality.CINEMATIC.name)
            put("reducedMotion", profile?.reducedMotion ?: false)
            put("voiceOutputEnabled", profile?.voiceOutputEnabled ?: true)
        })
        root.put("memories", JSONArray().apply {
            memories.forEach { m ->
                put(JSONObject().apply {
                    put("title", m.title)
                    put("category", m.category)
                    put("yearLabel", m.yearLabel)
                    put("content", m.content)
                    put("approvedForAi", m.approvedForAi)
                })
            }
        })
        root.put("companions", JSONArray().apply {
            companions.forEach { c ->
                put(JSONObject().apply {
                    put("name", c.name)
                    put("kind", c.kind)
                    put("genderPresentation", c.genderPresentation)
                    put("generationStatus", c.generationStatus)
                    put("relationLabel", c.relationLabel)
                    put("speakingStyle", c.speakingStyle)
                    put("linkedVoiceName", c.linkedVoiceName ?: "")
                    put("consentVerified", c.consentVerified)
                    put("revoked", c.revoked)
                })
            }
        })
        root.put("voiceModels", JSONArray().apply {
            voiceModels.forEach { v ->
                put(JSONObject().apply {
                    put("name", v.name)
                    put("provider", v.provider)
                    put("status", v.status)
                    put("emotionStyle", v.emotionStyle)
                    put("consentVerified", v.consentVerified)
                    put("revoked", v.revoked)
                })
            }
        })
        root.put("consentRecords", JSONArray().apply {
            consentRecords.forEach { r ->
                put(JSONObject().apply {
                    put("targetType", r.targetType)
                    put("targetName", r.targetName)
                    put("status", r.status)
                    put("statement", r.statement)
                })
            }
        })
        root.put("messagesCount", messages.size)
        root.put("familyRooms", JSONArray().apply {
            rooms.forEach { r ->
                put(JSONObject().apply {
                    put("name", r.name)
                    put("participants", JSONArray(r.participantNames))
                    put("sharedMemoryTitle", r.sharedMemoryTitle)
                })
            }
        })
        return root.toString(2)
    }

    override suspend fun deleteAllUserData(): Result<Unit> = mutate {
        val now = Timestamp.now()
        _memories.value = emptyList()
        _messages.value = emptyList()
        _familyRooms.value = emptyList()
        _voiceModels.value = emptyList()
        _consentRecords.value = emptyList()
        _profile.value = UserProfile(
            id = localUserId,
            userId = localUserId,
            displayName = "Explorer",
            reducedMotion = false,
            renderQuality = RenderQuality.CINEMATIC.name,
            voiceOutputEnabled = true,
            aiDisclosureAccepted = true,
            createdAt = now,
            updatedAt = now
        )
        _companions.value = defaultCompanions(localUserId, now)
        loadedFromDisk = true
    }

    private suspend fun mutate(block: () -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                block()
                persistLocked()
            }
        }
    }

    private suspend fun <T> mutateWithValue(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        mutex.withLock {
            runCatching {
                val value = block()
                persistLocked()
                value
            }
        }
    }

    private fun ensureLoadedLocked() {
        if (loadedFromDisk) return
        loadedFromDisk = true
        if (!storeFile.exists()) return
        try {
            val root = JSONObject(storeFile.readText())
            root.optJSONObject("profile")?.let { _profile.value = it.toUserProfile() }
            root.optJSONArray("memories")?.let { arr ->
                _memories.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toMemoryItem() }
            }
            root.optJSONArray("companions")?.let { arr ->
                _companions.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toCompanionProfile() }
            }
            root.optJSONArray("messages")?.let { arr ->
                _messages.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toChatMessage() }
            }
            root.optJSONArray("familyRooms")?.let { arr ->
                _familyRooms.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toFamilyRoomItem() }
            }
            root.optJSONArray("voiceModels")?.let { arr ->
                _voiceModels.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toVoiceModelRecord() }
            }
            root.optJSONArray("consentRecords")?.let { arr ->
                _consentRecords.value = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.toConsentRecord() }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read local store; starting clean", e)
        }
    }

    private fun persistLocked() {
        storeFile.parentFile?.mkdirs()
        val root = JSONObject().apply {
            _profile.value?.let { put("profile", it.toJson()) }
            put("memories", JSONArray().apply { _memories.value.forEach { put(it.toJson()) } })
            put("companions", JSONArray().apply { _companions.value.forEach { put(it.toJson()) } })
            put("messages", JSONArray().apply { _messages.value.forEach { put(it.toJson()) } })
            put("familyRooms", JSONArray().apply { _familyRooms.value.forEach { put(it.toJson()) } })
            put("voiceModels", JSONArray().apply { _voiceModels.value.forEach { put(it.toJson()) } })
            put("consentRecords", JSONArray().apply { _consentRecords.value.forEach { put(it.toJson()) } })
        }
        val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(storeFile)) {
            storeFile.writeText(root.toString())
            tmp.delete()
        }
    }

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private fun Timestamp?.toMillis(): Long = this?.toDate()?.time ?: System.currentTimeMillis()
    private fun Long.toTimestamp(): Timestamp = Timestamp(Date(this))
    private fun JSONObject.optNullableString(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotEmpty() } else null

    private fun JSONObject.toStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotEmpty() } }
    }

    private fun UserProfile.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("displayName", displayName)
        put("reducedMotion", reducedMotion); put("renderQuality", renderQuality)
        put("voiceOutputEnabled", voiceOutputEnabled); put("aiDisclosureAccepted", aiDisclosureAccepted)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toUserProfile() = UserProfile(
        id = optString("id", localUserId),
        userId = optString("userId", localUserId),
        displayName = optString("displayName", "Explorer"),
        reducedMotion = optBoolean("reducedMotion", false),
        renderQuality = optString("renderQuality", RenderQuality.CINEMATIC.name),
        voiceOutputEnabled = optBoolean("voiceOutputEnabled", true),
        aiDisclosureAccepted = optBoolean("aiDisclosureAccepted", true),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun MemoryItem.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("title", title); put("content", content)
        put("category", category); put("yearLabel", yearLabel); put("mediaUri", mediaUri)
        put("tags", JSONArray(tags)); put("approvedForAi", approvedForAi)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toMemoryItem() = MemoryItem(
        id = optString("id"), userId = optString("userId", localUserId),
        title = optString("title"), content = optString("content"),
        category = optString("category", MemoryCategory.STORY.name),
        yearLabel = optString("yearLabel", "2026"),
        mediaUri = optNullableString("mediaUri"),
        tags = toStringList("tags"),
        approvedForAi = optBoolean("approvedForAi", false),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun CompanionProfile.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("name", name); put("avatarKey", avatarKey)
        put("genderPresentation", genderPresentation); put("relationLabel", relationLabel)
        put("speakingStyle", speakingStyle); put("bioNote", bioNote); put("kind", kind)
        put("warmth", warmth); put("humor", humor); put("analytical", analytical)
        put("empathy", empathy); put("expressiveness", expressiveness); put("adaptability", adaptability)
        put("memoryRecall", memoryRecall); put("relationshipDepth", relationshipDepth)
        put("consentVerified", consentVerified); put("consentStatement", consentStatement)
        put("voicePermission", voicePermission); put("avatarPermission", avatarPermission)
        put("sampleMediaUri", sampleMediaUri); put("generatedAvatarPath", generatedAvatarPath)
        put("sideAvatarPath", sideAvatarPath); put("generationStatus", generationStatus)
        put("generationNotes", generationNotes); put("lightingPreset", lightingPreset)
        put("backgroundPreset", backgroundPreset); put("linkedVoiceId", linkedVoiceId)
        put("linkedVoiceName", linkedVoiceName); put("referencePhotoCount", referencePhotoCount)
        put("referenceVideoSelected", referenceVideoSelected); put("revoked", revoked)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toCompanionProfile() = CompanionProfile(
        id = optString("id"), userId = optString("userId", localUserId),
        name = optString("name", "Aria"), avatarKey = optString("avatarKey", AvatarChoice.ARIA.key),
        genderPresentation = optString("genderPresentation", GenderPresentation.FEMALE.name),
        relationLabel = optString("relationLabel", "AI Companion"),
        speakingStyle = optString("speakingStyle"), bioNote = optString("bioNote"),
        kind = optString("kind", CompanionKind.COMPANION.name),
        warmth = optLong("warmth", 86L), humor = optLong("humor", 68L),
        analytical = optLong("analytical", 74L), empathy = optLong("empathy", 92L),
        expressiveness = optLong("expressiveness", 80L), adaptability = optLong("adaptability", 84L),
        memoryRecall = optLong("memoryRecall", 88L), relationshipDepth = optLong("relationshipDepth", 78L),
        consentVerified = optBoolean("consentVerified", true),
        consentStatement = optString("consentStatement"),
        voicePermission = optBoolean("voicePermission", true),
        avatarPermission = optBoolean("avatarPermission", true),
        sampleMediaUri = optNullableString("sampleMediaUri"),
        generatedAvatarPath = optNullableString("generatedAvatarPath"),
        sideAvatarPath = optNullableString("sideAvatarPath"),
        generationStatus = optString("generationStatus", AvatarGenerationStatus.DRAFT.name),
        generationNotes = optNullableString("generationNotes"),
        lightingPreset = optString("lightingPreset", LightingPreset.COSMIC_CYAN.name),
        backgroundPreset = optString("backgroundPreset", "Deep Cosmos"),
        linkedVoiceId = optNullableString("linkedVoiceId"),
        linkedVoiceName = optNullableString("linkedVoiceName"),
        referencePhotoCount = optLong("referencePhotoCount", 0L),
        referenceVideoSelected = optBoolean("referenceVideoSelected", false),
        revoked = optBoolean("revoked", false),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun VoiceModelRecord.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("name", name)
        put("subjectRelation", subjectRelation); put("provider", provider)
        put("providerVoiceId", providerVoiceId); put("status", status)
        put("statusDetail", statusDetail); put("localSamplePath", localSamplePath)
        put("durationMs", durationMs); put("sampleFormat", sampleFormat)
        put("accentNotes", accentNotes); put("toneAnalysis", toneAnalysis)
        put("emotionStyle", emotionStyle); put("multilingualHint", multilingualHint)
        put("consentVerified", consentVerified); put("consentStatement", consentStatement)
        put("linkedCompanionId", linkedCompanionId); put("revoked", revoked)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toVoiceModelRecord() = VoiceModelRecord(
        id = optString("id"), userId = optString("userId", localUserId),
        name = optString("name"), subjectRelation = optString("subjectRelation", "Self"),
        provider = optString("provider", "NONE"), providerVoiceId = optNullableString("providerVoiceId"),
        status = optString("status", VoiceModelStatus.PROVIDER_REQUIRED.name),
        statusDetail = optString("statusDetail"),
        localSamplePath = optNullableString("localSamplePath"),
        durationMs = optLong("durationMs", 0L),
        sampleFormat = optString("sampleFormat", "audio/mp4"),
        accentNotes = optString("accentNotes"), toneAnalysis = optString("toneAnalysis"),
        emotionStyle = optString("emotionStyle", "Natural"),
        multilingualHint = optString("multilingualHint", "Auto-detect"),
        consentVerified = optBoolean("consentVerified", false),
        consentStatement = optString("consentStatement"),
        linkedCompanionId = optNullableString("linkedCompanionId"),
        revoked = optBoolean("revoked", false),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun ConsentRecord.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("targetType", targetType)
        put("targetId", targetId); put("targetName", targetName)
        put("statement", statement); put("status", status)
        put("aiDisclosureAccepted", aiDisclosureAccepted)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toConsentRecord() = ConsentRecord(
        id = optString("id"), userId = optString("userId", localUserId),
        targetType = optString("targetType", "DIGITAL_HUMAN"),
        targetId = optString("targetId"), targetName = optString("targetName"),
        statement = optString("statement"), status = optString("status", "GRANTED"),
        aiDisclosureAccepted = optBoolean("aiDisclosureAccepted", true),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun ChatMessage.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("companionId", companionId)
        put("role", role); put("text", text); put("usedMemoriesCount", usedMemoriesCount)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toChatMessage() = ChatMessage(
        id = optString("id"), userId = optString("userId", localUserId),
        companionId = optString("companionId", "aria"), role = optString("role", "user"),
        text = optString("text"), usedMemoriesCount = optLong("usedMemoriesCount", 0L),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    private fun FamilyRoomItem.toJson() = JSONObject().apply {
        put("id", id); put("userId", userId); put("name", name)
        put("description", description); put("participantNames", JSONArray(participantNames))
        put("activeCompanionName", activeCompanionName)
        put("sharedMemoryTitle", sharedMemoryTitle); put("tvModeReady", tvModeReady)
        put("createdAtMs", createdAt.toMillis()); put("updatedAtMs", updatedAt.toMillis())
    }

    private fun JSONObject.toFamilyRoomItem() = FamilyRoomItem(
        id = optString("id"), userId = optString("userId", localUserId),
        name = optString("name"), description = optString("description"),
        participantNames = toStringList("participantNames"),
        activeCompanionName = optString("activeCompanionName", "Aria"),
        sharedMemoryTitle = optString("sharedMemoryTitle"),
        tvModeReady = optBoolean("tvModeReady", true),
        createdAt = optLong("createdAtMs", System.currentTimeMillis()).toTimestamp(),
        updatedAt = optLong("updatedAtMs", System.currentTimeMillis()).toTimestamp()
    )

    companion object {
        const val DEFAULT_LOCAL_USER_ID = "local_device_owner"
        private const val STORE_FILE_NAME = "eternal_local_store.json"
        private const val TAG = "LocalEternalStore"

        private fun defaultCompanions(userId: String, now: Timestamp): List<CompanionProfile> = listOf(
            CompanionProfile(
                id = "aria",
                userId = userId,
                name = "Aria",
                avatarKey = AvatarChoice.ARIA.key,
                genderPresentation = GenderPresentation.FEMALE.name,
                relationLabel = "AI Companion",
                speakingStyle = "Warm, reflective, poetic clarity",
                bioNote = "A luminous AI digital companion tuned for thoughtful conversation, gentle curiosity, and approved memory recall.",
                kind = CompanionKind.COMPANION.name,
                warmth = 88L, humor = 64L, analytical = 76L, empathy = 92L,
                expressiveness = 82L, adaptability = 86L, memoryRecall = 90L, relationshipDepth = 78L,
                consentVerified = true,
                consentStatement = "Default fictional AI companion created by Eternal AI. Not a real person or conscious copy.",
                voicePermission = true, avatarPermission = true,
                generationStatus = AvatarGenerationStatus.PREBUILT.name,
                lightingPreset = LightingPreset.COSMIC_CYAN.name,
                backgroundPreset = "Deep Cosmos",
                createdAt = now, updatedAt = now
            ),
            CompanionProfile(
                id = "julian",
                userId = userId,
                name = "Julian",
                avatarKey = AvatarChoice.JULIAN.key,
                genderPresentation = GenderPresentation.MALE.name,
                relationLabel = "AI Companion",
                speakingStyle = "Calm, analytical, grounded wit",
                bioNote = "A composed AI companion designed for structured reflection, storytelling, and calm strategic dialogue.",
                kind = CompanionKind.COMPANION.name,
                warmth = 74L, humor = 78L, analytical = 90L, empathy = 80L,
                expressiveness = 68L, adaptability = 82L, memoryRecall = 84L, relationshipDepth = 72L,
                consentVerified = true,
                consentStatement = "Default fictional AI companion created by Eternal AI. Not a real person or conscious copy.",
                voicePermission = true, avatarPermission = true,
                generationStatus = AvatarGenerationStatus.PREBUILT.name,
                lightingPreset = LightingPreset.ASTRAL_VIOLET.name,
                backgroundPreset = "Obsidian Nebula",
                createdAt = now, updatedAt = now
            )
        )
    }
}
