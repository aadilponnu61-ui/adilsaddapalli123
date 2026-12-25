package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.auth.formatE164PhoneNumber
import com.example.auth.friendlyPhoneAuthError
import com.example.data.AvatarChoice
import com.example.data.AvatarGenerationEngine
import com.example.data.AvatarGenerationStatus
import com.example.data.CompanionKind
import com.example.data.CompanionProfile
import com.example.data.ConsentRecord
import com.example.data.GenderPresentation
import com.example.data.LightingPreset
import com.example.data.LocalEternalStore
import com.example.data.MemoryItem
import com.example.data.UserProfile
import com.example.data.VoiceCloningProvider
import com.example.data.VoiceModelRecord
import com.example.data.VoiceModelStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EternalLogicTest {

    @Test
    fun `placeholder elevenlabs key is treated as unconfigured`() {
        val provider = VoiceCloningProvider()
        assertFalse(
            "Placeholder ELEVENLABS_API_KEY must not be treated as a real API key",
            provider.isProviderConfigured()
        )
    }

    @Test
    fun `photo quality validation accepts balanced portrait and rejects low res or dark`() = runTest {
        val engine = AvatarGenerationEngine()

        val good = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
        good.eraseColor(Color.rgb(128, 130, 140))
        val goodReport = engine.validatePhotoQuality(good)
        assertTrue("Expected balanced 640x640 image to pass", goodReport.isAcceptable)

        val tiny = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        tiny.eraseColor(Color.rgb(128, 128, 128))
        val tinyReport = engine.validatePhotoQuality(tiny)
        assertFalse("Expected 160x160 image to fail resolution check", tinyReport.isAcceptable)

        val dark = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        dark.eraseColor(Color.rgb(10, 10, 10))
        val darkReport = engine.validatePhotoQuality(dark)
        assertFalse("Expected dark image to fail lighting check", darkReport.isAcceptable)
    }

    @Test
    fun `audio inspection rejects empty file honestly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val emptyFile = File(context.cacheDir, "empty_sample.m4a").apply { writeBytes(ByteArray(12)) }
        val info = VoiceCloningProvider().inspectAudioFile(emptyFile, "audio/mp4")
        assertFalse("Empty audio sample must not pass validation", info.isValidForCloning)
        emptyFile.delete()
    }

    @Test
    fun `enum parsing supports custom avatar and defaults safely`() {
        assertEquals(AvatarChoice.CUSTOM, AvatarChoice.fromKey("custom"))
        assertEquals(GenderPresentation.FEMALE, GenderPresentation.fromRaw("UNKNOWN"))
        assertEquals(AvatarGenerationStatus.GENERATED, AvatarGenerationStatus.fromRaw("GENERATED"))
        assertEquals(VoiceModelStatus.PROVIDER_REQUIRED, VoiceModelStatus.fromRaw("PROVIDER_REQUIRED"))
        assertEquals(LightingPreset.WARM_STUDIO, LightingPreset.fromRaw("WARM_STUDIO"))
    }

    @Test
    fun `app metadata and firestore database resource are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Eternal AI", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `model defaults remain backward compatible for firestore deserialization`() {
        val profile = UserProfile()
        val memory = MemoryItem()
        val companion = CompanionProfile()
        val voice = VoiceModelRecord()
        val consent = ConsentRecord()

        assertEquals("Explorer", profile.displayName)
        assertEquals(false, memory.approvedForAi)
        assertEquals(AvatarGenerationStatus.PREBUILT.name, companion.generationStatus)
        assertEquals(VoiceModelStatus.PROVIDER_REQUIRED.name, voice.status)
        assertEquals("GRANTED", consent.status)
    }

    @Test
    fun `exact uploaded photo persists locally in avatars folder`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(64, 140, 220))
        }
        val savedPath = AvatarGenerationEngine().saveUploadedPhotoAsAvatar(context, bitmap)
        val savedFile = File(savedPath)
        assertTrue("Expected saved uploaded avatar file to exist", savedFile.exists())
        assertTrue("Expected non-empty PNG bytes", savedFile.length() > 100L)
        assertTrue("Expected file inside avatars folder", savedFile.parentFile?.name == "avatars")
        savedFile.delete()
    }

    @Test
    fun `phone number formatter produces strict E164 or rejects invalid input`() {
        assertEquals("+919876543210", formatE164PhoneNumber("+91", "98765 43210"))
        assertEquals("+919876543210", formatE164PhoneNumber("91", "9876543210"))
        assertEquals("+14155550199", formatE164PhoneNumber("+91", "+1 415-555-0199"))
        assertNull(formatE164PhoneNumber("+91", "123"))
        assertNull(formatE164PhoneNumber("", "9876543210"))
    }

    @Test
    fun `friendly phone auth error maps disabled provider, billing, region, and play integrity accurately`() {
        val disabledMsg = friendlyPhoneAuthError(IllegalStateException("This operation is not allowed"))
        assertTrue(disabledMsg.contains("Sign-in method", ignoreCase = true))
        assertTrue(disabledMsg.contains("Phone", ignoreCase = true))

        val billingMsg = friendlyPhoneAuthError(IllegalStateException("BILLING_NOT_ENABLED"))
        assertTrue(billingMsg.contains("Blaze billing", ignoreCase = true))

        val billingProseMsg = friendlyPhoneAuthError(IllegalStateException("Billing is not enabled for this project"))
        assertTrue(billingProseMsg.contains("Blaze billing", ignoreCase = true))
        assertFalse(billingProseMsg.contains("enable Phone", ignoreCase = true))

        val regionMsg = friendlyPhoneAuthError(
            IllegalStateException("SMS unable to be sent until this region enabled by the app developer")
        )
        assertTrue(regionMsg.contains("SMS region policy", ignoreCase = true))

        val integrityMsg = friendlyPhoneAuthError(IllegalStateException("Play Integrity API is not enabled"))
        assertTrue(integrityMsg.contains("SHA-256", ignoreCase = true))
        assertFalse(integrityMsg.contains("Phone is Enabled", ignoreCase = true))
    }

    @Test
    fun `local eternal store seeds starter companions, persists custom human and voice, and resets cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempFile = File(context.cacheDir, "test_eternal_store_${System.nanoTime()}.json")
        try {
            val store1 = LocalEternalStore(tempFile)
            assertTrue(store1.ensureUserInitialized("Aadil").isSuccess)
            assertEquals("Aadil", store1.observeProfile(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first()?.displayName)
            assertEquals(2, store1.observeCompanions(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first().size)

            val savedId = store1.saveCompanion(
                companionId = null,
                name = "Kiran",
                avatarChoice = AvatarChoice.CUSTOM,
                relationLabel = "Friend",
                speakingStyle = "Warm and witty",
                bioNote = "Custom digital human",
                kind = CompanionKind.COMPANION,
                warmth = 85, humor = 70, analytical = 75, empathy = 88,
                expressiveness = 80, adaptability = 82, memoryRecall = 90, relationshipDepth = 77,
                consentVerified = true,
                consentStatement = "Authorized locally",
                voicePermission = true,
                avatarPermission = true,
                sampleMediaUri = null,
                generatedAvatarPath = "/tmp/kiran.png",
                generationStatus = AvatarGenerationStatus.GENERATED
            ).getOrThrow()

            val voiceId = store1.saveVoiceModel(
                voiceId = null,
                name = "Kiran Voice",
                subjectRelation = "Self",
                provider = "NONE",
                providerVoiceId = null,
                status = VoiceModelStatus.PROVIDER_REQUIRED,
                statusDetail = "Saved locally",
                localSamplePath = "/tmp/kiran.m4a",
                durationMs = 4500L,
                sampleFormat = "audio/mp4",
                accentNotes = "Telugu-English",
                toneAnalysis = "Warm",
                emotionStyle = "Natural",
                multilingualHint = "Telugu",
                consentVerified = true,
                consentStatement = "Authorized",
                linkedCompanionId = savedId
            ).getOrThrow()

            assertTrue(store1.linkVoiceToCompanion(savedId, voiceId, "Kiran Voice").isSuccess)

            // Reload from disk in a brand-new instance
            val store2 = LocalEternalStore(tempFile)
            assertTrue(store2.ensureUserInitialized("Ignored").isSuccess)
            val companions = store2.observeCompanions(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first()
            assertEquals(3, companions.size)
            val kiran = companions.first { it.id == savedId }
            assertEquals("Kiran Voice", kiran.linkedVoiceName)
            assertEquals("/tmp/kiran.png", kiran.generatedAvatarPath)
            assertEquals(1, store2.observeVoiceModels(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first().size)

            // Erase & reset
            assertTrue(store2.deleteAllUserData().isSuccess)
            assertEquals(2, store2.observeCompanions(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first().size)
            assertEquals(0, store2.observeVoiceModels(LocalEternalStore.DEFAULT_LOCAL_USER_ID).first().size)
        } finally {
            tempFile.delete()
        }
    }
}
