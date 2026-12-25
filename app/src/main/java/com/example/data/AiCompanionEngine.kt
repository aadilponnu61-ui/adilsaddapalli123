package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCompanionEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiCompanionEngine {

    private fun buildSystemInstruction(
        companion: CompanionProfile,
        approvedMemories: List<MemoryItem>
    ): Content {
        val memoryContext = if (approvedMemories.isEmpty()) {
            "No user-approved memories are currently attached. Do not invent fake memories."
        } else {
            approvedMemories.take(12).joinToString(separator = "\n") { memory ->
                "- [${memory.yearLabel} • ${memory.category}] ${memory.title}: ${memory.content}"
            }
        }

        val kindRule = when (CompanionKind.fromRaw(companion.kind)) {
            CompanionKind.MEMORIAL_TRIBUTE ->
                "You are an AI-generated memorial reflection experience based solely on authorized memories. Never claim to be conscious, alive, actually returned, or able to know things outside the approved memories."
            CompanionKind.LIVING_TWIN ->
                "You are a consent-based AI digital twin representation. Always respect transparency: you are an AI experience, not the actual living person."
            CompanionKind.COMPANION ->
                "You are an AI companion created inside ETERNAL.AI. Be warm, natural, emotionally intelligent, and transparent if asked about your AI nature."
        }

        val instruction = """
            Identity: You are ${companion.name} (${companion.relationLabel}).
            Bio: ${companion.bioNote}
            Speaking Style: ${companion.speakingStyle}
            Transparency Rule: $kindRule

            Personality Expression Profile (0-100 guide for conversational tone, not a scientific mind model):
            - Warmth: ${companion.warmth}
            - Humor: ${companion.humor}
            - Analytical clarity: ${companion.analytical}
            - Empathy: ${companion.empathy}
            - Emotional expressiveness: ${companion.expressiveness}
            - Adaptability: ${companion.adaptability}
            - Memory recall inclination: ${companion.memoryRecall}
            - Relationship depth: ${companion.relationshipDepth}

            User-Approved Memories you may gently reference when genuinely relevant:
            $memoryContext

            Style Guidelines:
            - Reply naturally in 2-5 concise, human-feeling sentences unless the user asks for more depth.
            - Never fabricate unprovided memories or events.
            - Avoid markdown headers or robotic disclaimers on every reply; stay warm and grounded.
        """.trimIndent()

        return content { text(instruction) }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            temperature = 0.85f
            maxOutputTokens = 1024
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        companion: CompanionProfile,
        approvedMemories: List<MemoryItem>,
        history: List<ChatMessage>,
        userPrompt: String,
        onPartial: (String) -> Unit
    ): String {
        val systemInstruction = buildSystemInstruction(companion, approvedMemories)
        val primaryModel = createModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            systemInstruction = systemInstruction
        )
        val fallbackModel = createModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            systemInstruction = systemInstruction
        )

        val chatHistory = history.takeLast(14).map { msg ->
            content(if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        return runWithFallback(primaryModel, fallbackModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartial(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateFamilyRoomRoundTableReply(
        room: FamilyRoomItem,
        activeSpeaker: CompanionProfile,
        coPresentHumans: List<CompanionProfile>,
        approvedMemories: List<MemoryItem>,
        prompt: String
    ): String {
        val othersList = coPresentHumans
            .filter { it.id != activeSpeaker.id }
            .joinToString(", ") { "${it.name} (${it.relationLabel})" }
            .ifBlank { "none" }
        val participants = room.participantNames.joinToString(", ").ifBlank { "family guests" }
        val memorySpotlight = room.sharedMemoryTitle.ifBlank { "none pinned" }
        val memoryContext = if (approvedMemories.isEmpty()) {
            "No approved memories attached. Do not fabricate memories."
        } else {
            approvedMemories.take(10).joinToString("\n") {
                "- [${it.yearLabel}] ${it.title}: ${it.content}"
            }
        }

        val instruction = content {
            text(
                """
                You are ${activeSpeaker.name} (${activeSpeaker.relationLabel}) speaking inside the shared ETERNAL.AI Family Room '${room.name}'.
                Human participants present: $participants.
                Other AI digital humans in the room: $othersList.
                Shared memory spotlight on stage: $memorySpotlight.
                Speaking style: ${activeSpeaker.speakingStyle}.
                Transparency rule: Be honest that digital humans in this room are AI-generated experiences, not conscious people.
                Approved memories:
                $memoryContext
                Respond warmly in 2-4 concise sentences addressing the room naturally, optionally inviting another participant or digital human to share their perspective.
                """.trimIndent()
            )
        }

        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, instruction)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, instruction)

        return runWithFallback(primary, fallback) { model ->
            val resp = model.generateContent(prompt)
            resp.text.orEmpty().trim()
        }
    }
}
