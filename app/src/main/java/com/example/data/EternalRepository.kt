package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class EternalRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing Eternal AI.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId) }
        )
    }

    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val path = "users/$userId/memories"
        emitAll(
            userDoc(userId).collection("memories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeCompanions(userId: String): Flow<List<CompanionProfile>> = flow {
        val path = "users/$userId/companions"
        emitAll(
            userDoc(userId).collection("companions")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CompanionProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            userDoc(userId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeFamilyRooms(userId: String): Flow<List<FamilyRoomItem>> = flow {
        val path = "users/$userId/familyRooms"
        emitAll(
            userDoc(userId).collection("familyRooms")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyRoomItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeVoiceModels(userId: String): Flow<List<VoiceModelRecord>> = flow {
        val path = "users/$userId/voiceModels"
        emitAll(
            userDoc(userId).collection("voiceModels")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VoiceModelRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeConsentRecords(userId: String): Flow<List<ConsentRecord>> = flow {
        val path = "users/$userId/consentRecords"
        emitAll(
            userDoc(userId).collection("consentRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConsentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId) }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: (error as? Exception)
        if (root != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(root, op, path)
        }
        throw error
    }

    suspend fun ensureUserInitialized(displayName: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val profileRef = userDoc(uid)
            path = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val safeName = displayName.trim().ifBlank { "Explorer" }.take(80)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "reducedMotion" to false,
                    "renderQuality" to RenderQuality.CINEMATIC.name,
                    "voiceOutputEnabled" to true,
                    "aiDisclosureAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()
            }

            val compRef = profileRef.collection("companions")
            path = compRef.path
            val existingComps = compRef.limit(1).get().await()
            if (existingComps.isEmpty) {
                val ariaPayload = mapOf(
                    "userId" to uid,
                    "name" to "Aria",
                    "avatarKey" to AvatarChoice.ARIA.key,
                    "genderPresentation" to GenderPresentation.FEMALE.name,
                    "relationLabel" to "AI Companion",
                    "speakingStyle" to "Warm, reflective, poetic clarity",
                    "bioNote" to "A luminous AI digital companion tuned for thoughtful conversation, gentle curiosity, and approved memory recall.",
                    "kind" to CompanionKind.COMPANION.name,
                    "warmth" to 88,
                    "humor" to 64,
                    "analytical" to 76,
                    "empathy" to 92,
                    "expressiveness" to 82,
                    "adaptability" to 86,
                    "memoryRecall" to 90,
                    "relationshipDepth" to 78,
                    "consentVerified" to true,
                    "consentStatement" to "Default fictional AI companion created by Eternal AI. Not a real person or conscious copy.",
                    "voicePermission" to true,
                    "avatarPermission" to true,
                    "generationStatus" to AvatarGenerationStatus.PREBUILT.name,
                    "lightingPreset" to LightingPreset.COSMIC_CYAN.name,
                    "backgroundPreset" to "Deep Cosmos",
                    "referencePhotoCount" to 0,
                    "referenceVideoSelected" to false,
                    "revoked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val julianPayload = mapOf(
                    "userId" to uid,
                    "name" to "Julian",
                    "avatarKey" to AvatarChoice.JULIAN.key,
                    "genderPresentation" to GenderPresentation.MALE.name,
                    "relationLabel" to "AI Companion",
                    "speakingStyle" to "Calm, analytical, grounded wit",
                    "bioNote" to "A composed AI companion designed for structured reflection, storytelling, and calm strategic dialogue.",
                    "kind" to CompanionKind.COMPANION.name,
                    "warmth" to 74,
                    "humor" to 78,
                    "analytical" to 90,
                    "empathy" to 80,
                    "expressiveness" to 68,
                    "adaptability" to 82,
                    "memoryRecall" to 84,
                    "relationshipDepth" to 72,
                    "consentVerified" to true,
                    "consentStatement" to "Default fictional AI companion created by Eternal AI. Not a real person or conscious copy.",
                    "voicePermission" to true,
                    "avatarPermission" to true,
                    "generationStatus" to AvatarGenerationStatus.PREBUILT.name,
                    "lightingPreset" to LightingPreset.ASTRAL_VIOLET.name,
                    "backgroundPreset" to "Obsidian Nebula",
                    "referencePhotoCount" to 0,
                    "referenceVideoSelected" to false,
                    "revoked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                compRef.document("aria").set(ariaPayload).await()
                compRef.document("julian").set(julianPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        reducedMotion: Boolean? = null,
        renderQuality: RenderQuality? = null,
        voiceOutputEnabled: Boolean? = null,
        aiDisclosureAccepted: Boolean? = null,
        displayName: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reducedMotion?.let { updates["reducedMotion"] = it }
            renderQuality?.let { updates["renderQuality"] = it.name }
            voiceOutputEnabled?.let { updates["voiceOutputEnabled"] = it }
            aiDisclosureAccepted?.let { updates["aiDisclosureAccepted"] = it }
            displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["displayName"] = it.take(80) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        yearLabel: String,
        tags: List<String>,
        mediaUri: String?,
        approvedForAi: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Memory title is required." }
            val cleanContent = content.trim().take(2000)
            val cleanYear = yearLabel.trim().ifBlank { "2026" }.take(24)
            val cleanTags = tags.map { it.trim().take(24) }.filter { it.isNotEmpty() }.take(10)
            val cleanUri = mediaUri?.trim()?.takeIf { it.isNotEmpty() }?.take(600)

            val docRef = userDoc(uid).collection("memories").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "category" to category.name,
                "yearLabel" to cleanYear,
                "tags" to cleanTags,
                "approvedForAi" to approvedForAi,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUri != null) {
                payload["mediaUri"] = cleanUri
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryApproval(memoryId: String, approved: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID required." }
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.update(
                mapOf(
                    "approvedForAi" to approved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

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
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name is required." }
            val cleanUri = sampleMediaUri?.trim()?.takeIf { it.isNotEmpty() }?.take(600)
            val col = userDoc(uid).collection("companions")
            val docRef = if (companionId.isNullOrBlank()) col.document() else col.document(companionId)
            path = docRef.path

            val fields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "avatarKey" to avatarChoice.key,
                "genderPresentation" to genderPresentation.name,
                "relationLabel" to relationLabel.trim().take(60),
                "speakingStyle" to speakingStyle.trim().take(120),
                "bioNote" to bioNote.trim().take(1200),
                "kind" to kind.name,
                "warmth" to warmth.coerceIn(0, 100),
                "humor" to humor.coerceIn(0, 100),
                "analytical" to analytical.coerceIn(0, 100),
                "empathy" to empathy.coerceIn(0, 100),
                "expressiveness" to expressiveness.coerceIn(0, 100),
                "adaptability" to adaptability.coerceIn(0, 100),
                "memoryRecall" to memoryRecall.coerceIn(0, 100),
                "relationshipDepth" to relationshipDepth.coerceIn(0, 100),
                "consentVerified" to consentVerified,
                "consentStatement" to consentStatement.trim().take(800),
                "voicePermission" to voicePermission,
                "avatarPermission" to avatarPermission,
                "generationStatus" to generationStatus.name,
                "lightingPreset" to lightingPreset.name,
                "backgroundPreset" to backgroundPreset.trim().take(40).ifBlank { "Deep Cosmos" },
                "referencePhotoCount" to referencePhotoCount.coerceIn(0, 20),
                "referenceVideoSelected" to referenceVideoSelected,
                "revoked" to revoked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanUri != null) {
                fields["sampleMediaUri"] = cleanUri
            }
            generatedAvatarPath?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["generatedAvatarPath"] = it.take(600)
            }
            sideAvatarPath?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["sideAvatarPath"] = it.take(600)
            }
            generationNotes?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["generationNotes"] = it.take(1000)
            }
            linkedVoiceId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["linkedVoiceId"] = it.take(128)
            }
            linkedVoiceName?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["linkedVoiceName"] = it.take(80)
            }

            if (companionId.isNullOrBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompanionAppearance(
        companionId: String,
        lightingPreset: LightingPreset,
        backgroundPreset: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            ref.update(
                mapOf(
                    "lightingPreset" to lightingPreset.name,
                    "backgroundPreset" to backgroundPreset.trim().take(40).ifBlank { "Deep Cosmos" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkVoiceToCompanion(
        companionId: String,
        voiceId: String?,
        voiceName: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (voiceId.isNullOrBlank()) {
                updates["linkedVoiceId"] = FieldValue.delete()
                updates["linkedVoiceName"] = FieldValue.delete()
            } else {
                updates["linkedVoiceId"] = voiceId.take(128)
                updates["linkedVoiceName"] = voiceName.orEmpty().trim().take(80).ifBlank { "Custom Voice" }
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCompanionStatus(
        companionId: String,
        status: AvatarGenerationStatus,
        notes: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "generationStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!notes.isNullOrBlank()) {
                updates["generationNotes"] = notes.trim().take(1000)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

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
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/voiceModels"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Voice profile name is required." }
            val safeProvider = if (provider == "ELEVENLABS") "ELEVENLABS" else "NONE"
            val col = userDoc(uid).collection("voiceModels")
            val docRef = if (voiceId.isNullOrBlank()) col.document() else col.document(voiceId)
            path = docRef.path

            val fields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "subjectRelation" to subjectRelation.trim().take(80).ifBlank { "Self" },
                "provider" to safeProvider,
                "status" to status.name,
                "statusDetail" to statusDetail.trim().take(600),
                "durationMs" to durationMs.coerceIn(0L, 3_600_000L),
                "sampleFormat" to sampleFormat.trim().take(60).ifBlank { "audio/mp4" },
                "accentNotes" to accentNotes.trim().take(300),
                "toneAnalysis" to toneAnalysis.trim().take(1200),
                "emotionStyle" to emotionStyle.trim().take(80).ifBlank { "Natural" },
                "multilingualHint" to multilingualHint.trim().take(80).ifBlank { "Auto-detect" },
                "consentVerified" to consentVerified,
                "consentStatement" to consentStatement.trim().take(800),
                "revoked" to revoked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            providerVoiceId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["providerVoiceId"] = it.take(160)
            }
            localSamplePath?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["localSamplePath"] = it.take(600)
            }
            linkedCompanionId?.trim()?.takeIf { it.isNotEmpty() }?.let {
                fields["linkedCompanionId"] = it.take(128)
            }

            if (voiceId.isNullOrBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            } else {
                docRef.update(fields).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceModelLink(voiceId: String, companionId: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/voiceModels/$voiceId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("voiceModels").document(voiceId)
            path = ref.path
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (companionId.isNullOrBlank()) {
                updates["linkedCompanionId"] = FieldValue.delete()
            } else {
                updates["linkedCompanionId"] = companionId.take(128)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeVoiceModel(voiceId: String, revoked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/voiceModels/$voiceId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("voiceModels").document(voiceId)
            path = ref.path
            val statusUpdate = if (revoked) VoiceModelStatus.REVOKED.name else VoiceModelStatus.DRAFT.name
            ref.update(
                mapOf(
                    "revoked" to revoked,
                    "status" to statusUpdate,
                    "statusDetail" to if (revoked) "Authorization revoked by account owner." else "Consent restored; re-verify voice model before synthesis.",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVoiceModel(voiceId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/voiceModels/$voiceId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("voiceModels").document(voiceId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordConsent(
        targetType: String,
        targetId: String,
        targetName: String,
        statement: String,
        status: String = "GRANTED"
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consentRecords"
        return try {
            val uid = requireUserId()
            val safeType = if (targetType == "VOICE_MODEL") "VOICE_MODEL" else "DIGITAL_HUMAN"
            val safeStatus = if (status == "REVOKED") "REVOKED" else "GRANTED"
            val docRef = userDoc(uid).collection("consentRecords").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "targetType" to safeType,
                "targetId" to targetId.take(128).ifBlank { "unknown" },
                "targetName" to targetName.trim().take(80).ifBlank { "Unnamed" },
                "statement" to statement.trim().take(800),
                "status" to safeStatus,
                "aiDisclosureAccepted" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConsentStatus(consentId: String, status: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/consentRecords/$consentId"
        return try {
            val uid = requireUserId()
            val safeStatus = if (status == "REVOKED") "REVOKED" else "GRANTED"
            val ref = userDoc(uid).collection("consentRecords").document(consentId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            ref.update(
                mapOf(
                    "warmth" to warmth.coerceIn(0, 100),
                    "humor" to humor.coerceIn(0, 100),
                    "analytical" to analytical.coerceIn(0, 100),
                    "empathy" to empathy.coerceIn(0, 100),
                    "expressiveness" to expressiveness.coerceIn(0, 100),
                    "adaptability" to adaptability.coerceIn(0, 100),
                    "memoryRecall" to memoryRecall.coerceIn(0, 100),
                    "relationshipDepth" to relationshipDepth.coerceIn(0, 100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeCompanionConsent(companionId: String, revoked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            ref.update(
                mapOf(
                    "revoked" to revoked,
                    "voicePermission" to if (revoked) false else true,
                    "avatarPermission" to if (revoked) false else true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCompanion(companionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/companions/$companionId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("companions").document(companionId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        companionId: String,
        role: String,
        text: String,
        usedMemoriesCount: Int
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(8000)
            require(cleanText.isNotEmpty()) { "Message text cannot be empty." }
            val docRef = userDoc(uid).collection("messages").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "companionId" to companionId.take(128).ifBlank { "aria" },
                "role" to if (role == "model") "model" else "user",
                "text" to cleanText,
                "usedMemoriesCount" to usedMemoriesCount.coerceIn(0, 500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearConversation(companionId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("messages")
            val snap = col.whereEqualTo("companionId", companionId).get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFamilyRoom(
        roomId: String?,
        name: String,
        description: String,
        participantNames: List<String>,
        activeCompanionName: String,
        sharedMemoryTitle: String,
        tvModeReady: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/familyRooms"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Room name is required." }
            val cleanParticipants = participantNames
                .map { it.trim().take(40) }
                .filter { it.isNotEmpty() }
                .take(12)
            val col = userDoc(uid).collection("familyRooms")
            val ref = if (roomId.isNullOrBlank()) col.document() else col.document(roomId)
            path = ref.path
            val fields = mutableMapOf<String, Any>(
                "name" to cleanName,
                "description" to description.trim().take(500),
                "participantNames" to cleanParticipants,
                "activeCompanionName" to activeCompanionName.trim().take(80),
                "sharedMemoryTitle" to sharedMemoryTitle.trim().take(120),
                "tvModeReady" to tvModeReady,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (roomId.isNullOrBlank()) {
                fields["userId"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).await()
            } else {
                ref.update(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyRoom(roomId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/familyRooms/$roomId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("familyRooms").document(roomId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun exportUserDataJson(
        profile: UserProfile?,
        memories: List<MemoryItem>,
        companions: List<CompanionProfile>,
        messages: List<ChatMessage>,
        rooms: List<FamilyRoomItem>,
        voiceModels: List<VoiceModelRecord> = emptyList(),
        consentRecords: List<ConsentRecord> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("platform", "ETERNAL.AI Android")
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

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            val subCollections = listOf("memories", "companions", "messages", "familyRooms", "voiceModels", "consentRecords")
            for (sub in subCollections) {
                val snap = ref.collection(sub).get().await()
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
