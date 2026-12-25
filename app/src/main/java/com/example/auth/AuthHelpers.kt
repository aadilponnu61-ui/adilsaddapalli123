package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val TAG = "PhoneAuth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Formats a user-entered country code and mobile number into strict E.164 format.
 * Returns null if the resulting number is invalid.
 */
fun formatE164PhoneNumber(countryCodeInput: String, localNumberInput: String): String? {
    val cleanCodeDigits = countryCodeInput.filter { it.isDigit() }
    val cleanLocalDigits = localNumberInput.filter { it.isDigit() }
    if (localNumberInput.trim().startsWith("+")) {
        val fullDigits = localNumberInput.filter { it.isDigit() }
        return if (fullDigits.length in 8..15) "+$fullDigits" else null
    }
    if (cleanCodeDigits.isEmpty() || cleanLocalDigits.isEmpty()) return null
    val combined = "+$cleanCodeDigits$cleanLocalDigits"
    val totalDigits = cleanCodeDigits.length + cleanLocalDigits.length
    return if (totalDigits in 8..15) combined else null
}

fun friendlyPhoneAuthError(error: Exception): String {
    val authError = error as? FirebaseAuthException
    val code = authError?.errorCode.orEmpty()
    val raw = error.localizedMessage.orEmpty().trim()
    val detailSuffix = when {
        code.isNotBlank() && raw.isNotBlank() -> "\n($code: $raw)"
        code.isNotBlank() -> "\n($code)"
        raw.isNotBlank() -> "\n($raw)"
        else -> ""
    }
    return when {
        raw.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
            raw.contains("billing", ignoreCase = true) ->
            "Firebase SMS OTP requires Blaze billing for real SMS, OR add a test phone number in Firebase Console → Authentication → Sign-in method → Phone → Phone numbers for testing.$detailSuffix"
        raw.contains("region", ignoreCase = true) && raw.contains("sms", ignoreCase = true) ->
            "SMS sending to this country code is blocked. Open Firebase Console → Authentication → Settings → SMS region policy and allow your country (e.g., +91 India).$detailSuffix"
        code == "ERROR_APP_NOT_AUTHORIZED" ||
            code == "ERROR_MISSING_CLIENT_IDENTIFIER" ||
            raw.contains("not authorized", ignoreCase = true) ||
            raw.contains("Play Integrity", ignoreCase = true) ||
            raw.contains("reCAPTCHA", ignoreCase = true) ->
            "Firebase could not verify this app build for Phone OTP. Check SHA-256 fingerprint & app verification settings in Firebase Console.$detailSuffix"
        code == "ERROR_OPERATION_NOT_ALLOWED" ||
            raw.contains("operation is not allowed", ignoreCase = true) ->
            "Firebase rejected this login method. Double-check Phone is Enabled & Saved under Authentication → Sign-in method in project gen-lang-client-0593552524 (and verify SMS region policy).$detailSuffix"
        code == "ERROR_INVALID_PHONE_NUMBER" ->
            "Invalid mobile number. Include the correct country code (e.g., +91)."
        code == "ERROR_INVALID_VERIFICATION_CODE" ->
            "Incorrect 6-digit OTP code. Please check the SMS and try again."
        code == "ERROR_SESSION_EXPIRED" ->
            "OTP expired. Please request a new code."
        code == "ERROR_TOO_MANY_REQUESTS" || code == "ERROR_QUOTA_EXCEEDED" ->
            "SMS limit reached for this number/project. Please wait or configure Firebase test numbers.$detailSuffix"
        else -> raw.ifBlank { "Unable to verify mobile number right now. Please try again." }
    }
}

fun sendPhoneOtp(
    context: Context,
    phoneNumberE164: String,
    resendToken: PhoneAuthProvider.ForceResendingToken?,
    scope: CoroutineScope,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to start OTP verification without an Activity context.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Auto phone sign-in failed", e)
                    onError(friendlyPhoneAuthError(e))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e(TAG, "Phone OTP verification failed", e)
            onError(friendlyPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e(TAG, "Failed to invoke verifyPhoneNumber", e)
        onError(friendlyPhoneAuthError(e))
    }
}

fun verifyPhoneOtp(
    verificationId: String,
    otpCode: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanOtp = otpCode.filter { it.isDigit() }
    if (cleanOtp.length != 6) {
        onError("Please enter the 6-digit OTP code.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanOtp)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "OTP sign-in failed", e)
            onError(friendlyPhoneAuthError(e))
        }
    }
}

fun signOutEternal(
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Sign-out warning: ${e.message}")
            } finally {
                onComplete()
            }
        }
    }
}
