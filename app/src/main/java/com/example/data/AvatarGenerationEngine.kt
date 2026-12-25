package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "AvatarGenEngine"
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val ANALYSIS_TIMEOUT_MS = 25_000L

data class PhotoQualityReport(
    val width: Int,
    val height: Int,
    val brightnessScore: Int,
    val isAcceptable: Boolean,
    val summary: String
)

data class GeneratedAvatarResult(
    val frontAvatarPath: String,
    val sideAvatarPath: String?,
    val analysisSummary: String
)

class AvatarGenerationEngine {

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val analysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
                maxOutputTokens = 512
            }
        )
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode reference photo", e)
                null
            }
        }

    suspend fun validatePhotoQuality(bitmap: Bitmap): PhotoQualityReport =
        withContext(Dispatchers.Default) {
            val w = bitmap.width
            val h = bitmap.height
            var totalLum = 0.0
            val stepX = (w / 24).coerceAtLeast(1)
            val stepY = (h / 24).coerceAtLeast(1)
            var count = 0
            var y = 0
            while (y < h) {
                var x = 0
                while (x < w) {
                    val p = bitmap.getPixel(x, y)
                    totalLum += 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
                    count++
                    x += stepX
                }
                y += stepY
            }
            val avgLum = if (count > 0) (totalLum / count) else 0.0
            val brightnessScore = ((avgLum / 255.0) * 100).toInt().coerceIn(0, 100)
            val minResOk = w >= 320 && h >= 320
            val lightingOk = avgLum in 35.0..235.0
            val acceptable = minResOk && lightingOk
            val summary = when {
                !minResOk -> "Resolution ${w}×${h} is too low (recommend ≥ 512px)."
                avgLum < 35.0 -> "Image looks too dark for clean facial reconstruction."
                avgLum > 235.0 -> "Image looks overexposed; try softer front lighting."
                else -> "Good quality • ${w}×${h} • Balanced lighting ($brightnessScore%)."
            }
            PhotoQualityReport(w, h, brightnessScore, acceptable, summary)
        }

    suspend fun analyzeReferencePhoto(
        bitmap: Bitmap,
        subjectName: String,
        genderPresentation: GenderPresentation
    ): Result<String> {
        return try {
            val text = withTimeout(ANALYSIS_TIMEOUT_MS) {
                val response = analysisModel.generateContent(
                    content {
                        image(bitmap)
                        text(
                            "Analyze this portrait photo for creating a photorealistic AI digital human named '$subjectName' (${genderPresentation.label} presentation). " +
                                "In 2-3 concise sentences describe: (1) facial lighting & angle suitability, (2) distinguishing visual traits (hair, eyes, skin tone, expression) to preserve, and (3) one tip to improve realism."
                        )
                    }
                )
                response.text.orEmpty().trim()
            }
            if (text.isBlank()) Result.failure(IllegalStateException("Model returned empty photo analysis."))
            else Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Multimodal photo analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateDigitalHumanAvatar(
        context: Context,
        referenceBitmap: Bitmap,
        name: String,
        genderPresentation: GenderPresentation,
        lightingPreset: LightingPreset,
        bioNote: String,
        generateSideView: Boolean
    ): Result<GeneratedAvatarResult> {
        return try {
            val lightingPrompt = when (lightingPreset) {
                LightingPreset.COSMIC_CYAN -> "subtle electric cyan rim light and cool sapphire studio fill on a deep cosmic #060914 background"
                LightingPreset.ASTRAL_VIOLET -> "soft astral violet and magenta volumetric studio rim lighting on a deep obsidian dark background"
                LightingPreset.WARM_STUDIO -> "warm golden-key cinematic portrait lighting with subtle dark slate depth background"
                LightingPreset.NOIR_RIM -> "sculpted monochrome-leaning high-contrast studio rim light on deep midnight black background"
            }

            val frontPrompt = """
                Transform this authorized reference photograph of $name into a photorealistic luxury studio digital human avatar portrait (${genderPresentation.label} presentation).
                Preserve the person's authentic likeness, facial proportions, eye shape, skin tone, and hair from the reference photo.
                Render ultra-realistic skin texture, detailed expressive eyes with natural catchlights, natural relaxed mouth poised for speaking, centered head-and-shoulders framing, minimalist dark matte attire, crisp shallow depth of field, and $lightingPrompt.
                Context: ${bioNote.take(180)}.
                Do not add text, labels, watermarks, visors, or cartoon stylization.
            """.trimIndent()

            val frontBitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = imageModel.generateContent(
                    content {
                        image(referenceBitmap)
                        text(frontPrompt)
                    }
                )
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            } ?: return Result.failure(
                IllegalStateException("Gemini image generation did not return an avatar bitmap. Check Firebase Blaze plan / App Check status.")
            )

            val frontPath = saveBitmapToAppStorage(context, frontBitmap, "avatar_front_${UUID.randomUUID()}.png")

            var sidePath: String? = null
            if (generateSideView) {
                val sidePrompt = """
                    Create a matching three-quarter side profile portrait of the exact same digital human person shown in this image.
                    Maintain identical facial likeness, hair, attire, realistic skin texture, detailed eyes, and $lightingPrompt.
                    Face turned approximately 35 degrees to the side for an interactive multi-angle avatar preview. No text or watermark.
                """.trimIndent()
                val sideBitmap = runCatching {
                    withTimeout(IMAGE_TIMEOUT_MS) {
                        val resp = imageModel.generateContent(
                            content {
                                image(frontBitmap)
                                text(sidePrompt)
                            }
                        )
                        resp.candidates.firstOrNull()
                            ?.content?.parts?.filterIsInstance<ImagePart>()
                            ?.firstOrNull()?.image
                    }
                }.getOrNull()
                if (sideBitmap != null) {
                    sidePath = saveBitmapToAppStorage(context, sideBitmap, "avatar_side_${UUID.randomUUID()}.png")
                }
            }

            Result.success(
                GeneratedAvatarResult(
                    frontAvatarPath = frontPath,
                    sideAvatarPath = sidePath,
                    analysisSummary = "Synthesized studio front avatar${if (sidePath != null) " and three-quarter angle" else ""} with ${lightingPreset.label} lighting."
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Avatar generation timed out", e)
            Result.failure(IllegalStateException("Avatar generation timed out after 60 seconds. Please try again."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Avatar generation quota exceeded", e)
            Result.failure(IllegalStateException("Image generation quota exceeded. Ensure Firebase Blaze billing plan and quota are active."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Avatar generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun saveUploadedPhotoAsAvatar(context: Context, bitmap: Bitmap): String =
        saveBitmapToAppStorage(context, bitmap, "avatar_exact_${UUID.randomUUID()}.png")

    private suspend fun saveBitmapToAppStorage(context: Context, bitmap: Bitmap, filename: String): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val file = File(dir, filename)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }
}
