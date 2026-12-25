package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RenderQuality(val label: String, val subtitle: String) {
    CINEMATIC("Cinematic", "Full particle field & parallax depth"),
    BALANCED("Balanced", "Smooth 3D rings with lower GPU load"),
    POWER_SAVER("Power Saver", "Minimal shaders for mobile battery");

    companion object {
        fun fromRaw(raw: String): RenderQuality =
            entries.firstOrNull { it.name == raw } ?: CINEMATIC
    }
}

enum class MemoryCategory(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    VOICE("Voice"),
    STORY("Story");

    companion object {
        fun fromRaw(raw: String): MemoryCategory =
            entries.firstOrNull { it.name == raw } ?: STORY
    }
}

enum class CompanionKind(val label: String) {
    COMPANION("AI Companion"),
    MEMORIAL_TRIBUTE("Memorial Tribute"),
    LIVING_TWIN("Living Digital Twin");

    companion object {
        fun fromRaw(raw: String): CompanionKind =
            entries.firstOrNull { it.name == raw } ?: COMPANION
    }
}

enum class GenderPresentation(val label: String) {
    FEMALE("Female"),
    MALE("Male"),
    ANDROGYNOUS("Androgynous");

    companion object {
        fun fromRaw(raw: String): GenderPresentation =
            entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class AvatarGenerationStatus(val label: String) {
    PREBUILT("Starter Persona"),
    DRAFT("Draft"),
    ANALYZED("Photo Analyzed"),
    GENERATED("AI Generated"),
    FAILED("Generation Failed");

    companion object {
        fun fromRaw(raw: String): AvatarGenerationStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class VoiceModelStatus(val label: String) {
    DRAFT("Draft"),
    PROVIDER_REQUIRED("Needs API Key"),
    CLONED("Cloned Voice"),
    FAILED("Failed"),
    REVOKED("Revoked");

    companion object {
        fun fromRaw(raw: String): VoiceModelStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class LightingPreset(val label: String) {
    COSMIC_CYAN("Cosmic Cyan"),
    ASTRAL_VIOLET("Astral Violet"),
    WARM_STUDIO("Warm Studio"),
    NOIR_RIM("Noir Rim");

    companion object {
        fun fromRaw(raw: String): LightingPreset =
            entries.firstOrNull { it.name == raw } ?: COSMIC_CYAN
    }
}

enum class AvatarChoice(val key: String, val displayName: String, val presentation: String) {
    ARIA("aria", "Aria", "Female"),
    JULIAN("julian", "Julian", "Male"),
    NOVA("nova", "Nova", "Female • Luminous"),
    ELIAS("elias", "Elias", "Male • Calm"),
    CUSTOM("custom", "User-Created", "Custom Generated");

    companion object {
        fun fromKey(key: String): AvatarChoice =
            entries.firstOrNull { it.key == key } ?: ARIA
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Explorer",
    val reducedMotion: Boolean = false,
    val renderQuality: String = RenderQuality.CINEMATIC.name,
    val voiceOutputEnabled: Boolean = true,
    val aiDisclosureAccepted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = MemoryCategory.STORY.name,
    val yearLabel: String = "2026",
    val mediaUri: String? = null,
    val tags: List<String> = emptyList(),
    val approvedForAi: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompanionProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Aria",
    val avatarKey: String = AvatarChoice.ARIA.key,
    val genderPresentation: String = GenderPresentation.FEMALE.name,
    val relationLabel: String = "AI Companion",
    val speakingStyle: String = "Warm, reflective, articulate",
    val bioNote: String = "An empathetic AI companion shaped by your approved memories and preferences.",
    val kind: String = CompanionKind.COMPANION.name,
    val warmth: Long = 86L,
    val humor: Long = 68L,
    val analytical: Long = 74L,
    val empathy: Long = 92L,
    val expressiveness: Long = 80L,
    val adaptability: Long = 84L,
    val memoryRecall: Long = 88L,
    val relationshipDepth: Long = 78L,
    val consentVerified: Boolean = true,
    val consentStatement: String = "AI-generated experience authorized by account owner.",
    val voicePermission: Boolean = true,
    val avatarPermission: Boolean = true,
    val sampleMediaUri: String? = null,
    val generatedAvatarPath: String? = null,
    val sideAvatarPath: String? = null,
    val generationStatus: String = AvatarGenerationStatus.PREBUILT.name,
    val generationNotes: String? = null,
    val lightingPreset: String = LightingPreset.COSMIC_CYAN.name,
    val backgroundPreset: String = "Deep Cosmos",
    val linkedVoiceId: String? = null,
    val linkedVoiceName: String? = null,
    val referencePhotoCount: Long = 0L,
    val referenceVideoSelected: Boolean = false,
    val revoked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceModelRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val subjectRelation: String = "Self",
    val provider: String = "NONE",
    val providerVoiceId: String? = null,
    val status: String = VoiceModelStatus.PROVIDER_REQUIRED.name,
    val statusDetail: String = "",
    val localSamplePath: String? = null,
    val durationMs: Long = 0L,
    val sampleFormat: String = "audio/mp4",
    val accentNotes: String = "",
    val toneAnalysis: String = "",
    val emotionStyle: String = "Natural",
    val multilingualHint: String = "Auto-detect",
    val consentVerified: Boolean = false,
    val consentStatement: String = "",
    val linkedCompanionId: String? = null,
    val revoked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConsentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "DIGITAL_HUMAN",
    val targetId: String = "",
    val targetName: String = "",
    val statement: String = "",
    val status: String = "GRANTED",
    val aiDisclosureAccepted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val companionId: String = "aria",
    val role: String = "user",
    val text: String = "",
    val usedMemoriesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyRoomItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val participantNames: List<String> = emptyList(),
    val activeCompanionName: String = "Aria",
    val sharedMemoryTitle: String = "",
    val tvModeReady: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
