package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Unified storage contract for ETERNAL.AI.
 * Implemented by [LocalEternalStore] for direct zero-login on-device access
 * and by [EternalRepository] for authenticated Cloud Firestore sync.
 */
interface EternalDataSource {
    fun observeProfile(userId: String): Flow<UserProfile?>
    fun observeMemories(userId: String): Flow<List<MemoryItem>>
    fun observeCompanions(userId: String): Flow<List<CompanionProfile>>
    fun observeMessages(userId: String): Flow<List<ChatMessage>>
    fun observeFamilyRooms(userId: String): Flow<List<FamilyRoomItem>>
    fun observeVoiceModels(userId: String): Flow<List<VoiceModelRecord>>
    fun observeConsentRecords(userId: String): Flow<List<ConsentRecord>>

    suspend fun ensureUserInitialized(displayName: String): Result<Unit>

    suspend fun updateProfilePreferences(
        reducedMotion: Boolean? = null,
        renderQuality: RenderQuality? = null,
        voiceOutputEnabled: Boolean? = null,
        aiDisclosureAccepted: Boolean? = null,
        displayName: String? = null
    ): Result<Unit>

    suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        yearLabel: String,
        tags: List<String>,
        mediaUri: String?,
        approvedForAi: Boolean
    ): Result<Unit>

    suspend fun toggleMemoryApproval(memoryId: String, approved: Boolean): Result<Unit>
    suspend fun deleteMemory(memoryId: String): Result<Unit>

    suspend fun saveCompanion(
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
        revoked: Boolean = false,
        genderPresentation: GenderPresentation = GenderPresentation.FEMALE,
        generatedAvatarPath: String? = null,
        sideAvatarPath: String? = null,
        generationStatus: AvatarGenerationStatus = AvatarGenerationStatus.DRAFT,
        generationNotes: String? = null,
        lightingPreset: LightingPreset = LightingPreset.COSMIC_CYAN,
        backgroundPreset: String = "Deep Cosmos",
        linkedVoiceId: String? = null,
        linkedVoiceName: String? = null,
        referencePhotoCount: Int = 0,
        referenceVideoSelected: Boolean = false
    ): Result<String>

    suspend fun updateCompanionAppearance(
        companionId: String,
        lightingPreset: LightingPreset,
        backgroundPreset: String
    ): Result<Unit>

    suspend fun linkVoiceToCompanion(
        companionId: String,
        voiceId: String?,
        voiceName: String?
    ): Result<Unit>

    suspend fun updateCompanionStatus(
        companionId: String,
        status: AvatarGenerationStatus,
        notes: String?
    ): Result<Unit>

    suspend fun saveVoiceModel(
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
        revoked: Boolean = false
    ): Result<String>

    suspend fun updateVoiceModelLink(voiceId: String, companionId: String?): Result<Unit>
    suspend fun revokeVoiceModel(voiceId: String, revoked: Boolean): Result<Unit>
    suspend fun deleteVoiceModel(voiceId: String): Result<Unit>

    suspend fun recordConsent(
        targetType: String,
        targetId: String,
        targetName: String,
        statement: String,
        status: String = "GRANTED"
    ): Result<String>

    suspend fun updateConsentStatus(consentId: String, status: String): Result<Unit>

    suspend fun updateCompanionDna(
        companionId: String,
        warmth: Int,
        humor: Int,
        analytical: Int,
        empathy: Int,
        expressiveness: Int,
        adaptability: Int,
        memoryRecall: Int,
        relationshipDepth: Int
    ): Result<Unit>

    suspend fun revokeCompanionConsent(companionId: String, revoked: Boolean): Result<Unit>
    suspend fun deleteCompanion(companionId: String): Result<Unit>

    suspend fun addMessage(
        companionId: String,
        role: String,
        text: String,
        usedMemoriesCount: Int
    ): Result<Unit>

    suspend fun clearConversation(companionId: String): Result<Unit>

    suspend fun saveFamilyRoom(
        roomId: String?,
        name: String,
        description: String,
        participantNames: List<String>,
        activeCompanionName: String,
        sharedMemoryTitle: String,
        tvModeReady: Boolean
    ): Result<Unit>

    suspend fun deleteFamilyRoom(roomId: String): Result<Unit>

    suspend fun exportUserDataJson(
        profile: UserProfile?,
        memories: List<MemoryItem>,
        companions: List<CompanionProfile>,
        messages: List<ChatMessage>,
        rooms: List<FamilyRoomItem>,
        voiceModels: List<VoiceModelRecord> = emptyList(),
        consentRecords: List<ConsentRecord> = emptyList()
    ): String

    suspend fun deleteAllUserData(): Result<Unit>
}
