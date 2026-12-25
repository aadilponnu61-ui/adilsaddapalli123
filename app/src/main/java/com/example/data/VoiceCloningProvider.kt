package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "VoiceCloningProvider"
private const val ELEVENLABS_BASE = "https://api.elevenlabs.io/v1"

data class AudioSampleInfo(
    val localPath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val bitrateBps: Int,
    val isValidForCloning: Boolean,
    val validationMessage: String
)

data class VoiceCloneResult(
    val providerVoiceId: String,
    val providerName: String = "ELEVENLABS"
)

class VoiceCloningProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val voiceAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                maxOutputTokens = 512
            }
        )
    }

    fun apiKey(): String = try {
        val raw = BuildConfig.ELEVENLABS_API_KEY.trim()
        if (raw.isBlank() ||
            raw == "MY_ELEVENLABS_API_KEY" ||
            raw.startsWith("REPLACE_") ||
            raw.startsWith("YOUR_")
        ) {
            ""
        } else {
            raw
        }
    } catch (_: Exception) {
        ""
    }

    fun isProviderConfigured(): Boolean = apiKey().isNotBlank()

    suspend fun copyAudioUriToLocalFile(context: Context, uri: Uri): Result<AudioSampleInfo> =
        withContext(Dispatchers.IO) {
            try {
                val mime = context.contentResolver.getType(uri) ?: "audio/mp4"
                val ext = when {
                    mime.contains("wav", true) -> "wav"
                    mime.contains("mpeg", true) || mime.contains("mp3", true) -> "mp3"
                    mime.contains("ogg", true) -> "ogg"
                    else -> "m4a"
                }
                val dir = File(context.filesDir, "voice_samples").apply { mkdirs() }
                val dest = File(dir, "sample_${UUID.randomUUID()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("Could not read selected audio file."))

                Result.success(inspectAudioFile(dest, mime))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to copy audio URI", e)
                Result.failure(e)
            }
        }

    fun inspectAudioFile(file: File, mimeType: String = "audio/mp4"): AudioSampleInfo {
        var durationMs = 0L
        var bitrate = 0
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            retriever.release()
        } catch (e: Exception) {
            Log.w(TAG, "Metadata inspection warning: ${e.message}")
        }
        val size = file.length()
        val ok = size in 4096..(25L * 1024L * 1024L) && durationMs >= 3_000L
        val msg = when {
            size < 4096 -> "Audio file is empty or corrupted."
            size > 25L * 1024L * 1024L -> "Sample exceeds 25 MB limit."
            durationMs in 1..2999 -> "Sample is ${durationMs / 1000}s — recommend 15–60s of clean speech."
            durationMs == 0L -> "Audio format unreadable for duration check."
            else -> "Validated • ${durationMs / 1000}s • ${size / 1024} KB • ${if (bitrate > 0) "${bitrate / 1000} kbps" else mimeType}"
        }
        return AudioSampleInfo(
            localPath = file.absolutePath,
            durationMs = durationMs,
            sizeBytes = size,
            mimeType = mimeType,
            bitrateBps = bitrate,
            isValidForCloning = ok,
            validationMessage = msg
        )
    }

    suspend fun analyzeVoiceCharacteristics(
        voiceName: String,
        accentNotes: String,
        emotionStyle: String,
        multilingualHint: String,
        durationMs: Long,
        mimeType: String
    ): Result<String> {
        return try {
            val reply = withTimeout(25_000L) {
                voiceAnalysisModel.generateContent(
                    """
                    Summarize a practical Voice DNA profile for an authorized AI voice named '$voiceName'.
                    Metadata: sample duration=${durationMs / 1000}s, format=$mimeType, accent/pronunciation notes='$accentNotes', emotion style='$emotionStyle', language='$multilingualHint'.
                    In 2-3 concise sentences describe recommended speaking rhythm, pause cadence, stability/similarity guidance, and one recording quality tip. Be strictly transparent that acoustic cloning requires the connected voice provider.
                    """.trimIndent()
                ).text.orEmpty().trim()
            }
            if (reply.isBlank()) Result.failure(IllegalStateException("Empty voice analysis."))
            else Result.success(reply)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun createClonedVoice(
        name: String,
        description: String,
        sampleFile: File,
        mimeType: String
    ): Result<VoiceCloneResult> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (key.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("ELEVENLABS_API_KEY is not configured in AI Studio Secrets. Cannot perform real voice cloning.")
            )
        }
        if (!sampleFile.exists() || sampleFile.length() < 4096) {
            return@withContext Result.failure(IllegalStateException("Authorized voice sample file is missing or too small."))
        }
        try {
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("name", name.take(80))
                .addFormDataPart("description", description.take(400))
                .addFormDataPart(
                    "files",
                    sampleFile.name,
                    sampleFile.asRequestBody(mimeType.toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("$ELEVENLABS_BASE/voices/add")
                .addHeader("xi-api-key", key)
                .post(body)
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs error (${resp.code}): ${raw.take(240)}")
                    )
                }
                val json = JSONObject(raw)
                val voiceId = json.optString("voice_id")
                if (voiceId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Provider did not return a voice_id."))
                }
                Result.success(VoiceCloneResult(providerVoiceId = voiceId))
            }
        } catch (e: Exception) {
            Log.e(TAG, "ElevenLabs voice clone creation failed", e)
            Result.failure(e)
        }
    }

    suspend fun synthesizeSpeechToFile(
        context: Context,
        providerVoiceId: String,
        text: String,
        stability: Float = 0.52f,
        similarityBoost: Float = 0.80f
    ): Result<File> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (key.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("ELEVENLABS_API_KEY is not configured. Add it in AI Studio Secrets for cloned voice synthesis.")
            )
        }
        try {
            val payload = JSONObject().apply {
                put("text", text.take(1500))
                put("model_id", "eleven_multilingual_v2")
                put("voice_settings", JSONObject().apply {
                    put("stability", stability.coerceIn(0f, 1f))
                    put("similarity_boost", similarityBoost.coerceIn(0f, 1f))
                })
            }
            val request = Request.Builder()
                .url("$ELEVENLABS_BASE/text-to-speech/$providerVoiceId")
                .addHeader("xi-api-key", key)
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errText = resp.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs synthesis error (${resp.code}): ${errText.take(200)}")
                    )
                }
                val bytes = resp.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty audio response."))
                val outFile = File(context.cacheDir, "tts_${UUID.randomUUID()}.mp3")
                FileOutputStream(outFile).use { it.write(bytes) }
                Result.success(outFile)
            }
        } catch (e: Exception) {
            Log.e(TAG, "ElevenLabs TTS failed", e)
            Result.failure(e)
        }
    }

    suspend fun deleteClonedVoice(providerVoiceId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (key.isBlank() || providerVoiceId.isBlank()) return@withContext Result.success(Unit)
        try {
            val request = Request.Builder()
                .url("$ELEVENLABS_BASE/voices/$providerVoiceId")
                .addHeader("xi-api-key", key)
                .delete()
                .build()
            client.newCall(request).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 404) Result.success(Unit)
                else Result.failure(IllegalStateException("Failed to delete remote voice (${resp.code})."))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Remote voice delete failed", e)
            Result.failure(e)
        }
    }
}

fun playAudioFileWithCallbacks(
    file: File,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onError: (String) -> Unit
): MediaPlayer? {
    return try {
        MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnPreparedListener {
                onStart()
                start()
            }
            setOnCompletionListener {
                onComplete()
                release()
            }
            setOnErrorListener { _, what, extra ->
                onError("Audio playback error ($what/$extra)")
                release()
                true
            }
            prepareAsync()
        }
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Playback failed.")
        null
    }
}
