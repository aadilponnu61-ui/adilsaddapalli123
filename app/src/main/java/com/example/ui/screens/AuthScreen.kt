package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.formatE164PhoneNumber
import com.example.auth.sendPhoneOtp
import com.example.auth.verifyPhoneOtp
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.CosmicBackdrop
import com.example.ui.components.EternalAsyncDrawable
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.components.InteractiveNeuralCore
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.RoseRevoke
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private data class LandingFeature(
    val icon: ImageVector,
    val title: String,
    val caption: String
)

private val landingFeatures = listOf(
    LandingFeature(Icons.Outlined.AutoAwesome, "AI Companion", "Photorealistic voice & Gemini dialogue"),
    LandingFeature(Icons.Outlined.Memory, "Memory Studio", "Photos, videos, voice & timeline vault"),
    LandingFeature(Icons.Outlined.Fingerprint, "Personality DNA", "Interactive 8-axis expression helix"),
    LandingFeature(Icons.Outlined.Groups, "Family Room", "Spatial lounge with TV-ready view"),
    LandingFeature(Icons.Outlined.VerifiedUser, "Living Twin", "Consent-verified creation & revocation")
)

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var countryCode by remember { mutableStateOf("+91") }
    var mobileNumber by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSecondsLeft by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resendSecondsLeft) {
        if (resendSecondsLeft > 0) {
            delay(1000L)
            resendSecondsLeft -= 1
        }
    }

    CosmicBackdrop {
        EternalAsyncDrawable(
            drawableRes = R.drawable.img_hero_core,
            contentDescription = "Eternal AI holographic digital human core",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.56f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CosmicVoid.copy(alpha = 0.55f),
                            CosmicVoid.copy(alpha = 0.25f),
                            CosmicVoid.copy(alpha = 0.85f),
                            CosmicVoid.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ElectricCyan, AstralViolet)))
                    )
                    Text(
                        text = "ETERNAL.AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = StarlightWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CosmicVoid.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "MOBILE OTP",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Centerpiece Interactive 3D Neural Core
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                InteractiveNeuralCore(
                    modifier = Modifier.size(190.dp)
                )
            }

            // Hero Copy + Mobile OTP Login Form
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AiTransparencyBadge()

                Text(
                    text = "Memories Never\nFade Away.",
                    style = MaterialTheme.typography.displayLarge,
                    color = StarlightWhite
                )

                Text(
                    text = "Sign in directly with your mobile number OTP — no Google login required.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = SilverMist
                )

                LazyRow(
                    contentPadding = PaddingValues(end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(landingFeatures) { feat ->
                        GlassCard(
                            modifier = Modifier.width(164.dp),
                            cornerRadius = 16.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = feat.icon,
                                    contentDescription = feat.title,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = feat.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite
                                )
                                Text(
                                    text = feat.caption,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverMist,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 24.dp,
                    borderColor = ElectricCyan.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val isOtpStage = verificationId != null
                        Text(
                            text = if (isOtpStage) "ENTER 6-DIGIT OTP" else "SIGN IN WITH MOBILE NUMBER",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )

                        if (!isOtpStage) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = countryCode,
                                    onValueChange = { input ->
                                        val cleaned = input.filter { it.isDigit() || it == '+' }.take(5)
                                        countryCode = cleaned
                                    },
                                    label = { Text("Code") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedContainerColor = ObsidianGlass,
                                        unfocusedContainerColor = ObsidianGlass,
                                        focusedTextColor = StarlightWhite,
                                        unfocusedTextColor = StarlightWhite
                                    ),
                                    modifier = Modifier
                                        .width(92.dp)
                                        .testTag("country_code_input")
                                )
                                OutlinedTextField(
                                    value = mobileNumber,
                                    onValueChange = { input ->
                                        mobileNumber = input.filter { it.isDigit() || it == ' ' || it == '+' }.take(15)
                                    },
                                    label = { Text("Mobile Number") },
                                    placeholder = { Text("9876543210") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedContainerColor = ObsidianGlass,
                                        unfocusedContainerColor = ObsidianGlass,
                                        focusedTextColor = StarlightWhite,
                                        unfocusedTextColor = StarlightWhite
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mobile_number_input")
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { input ->
                                    otpCode = input.filter { it.isDigit() }.take(6)
                                },
                                label = { Text("6-Digit OTP Code") },
                                placeholder = { Text("Enter SMS code") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedContainerColor = ObsidianGlass,
                                    unfocusedContainerColor = ObsidianGlass,
                                    focusedTextColor = StarlightWhite,
                                    unfocusedTextColor = StarlightWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpCode = ""
                                        authError = null
                                        statusMessage = null
                                    }
                                ) {
                                    Text("Change number", color = SilverMist)
                                }
                                TextButton(
                                    enabled = resendSecondsLeft == 0 && !isLoading,
                                    onClick = {
                                        val formatted = formatE164PhoneNumber(countryCode, mobileNumber)
                                            ?: return@TextButton
                                        authError = null
                                        isLoading = true
                                        sendPhoneOtp(
                                            context = context,
                                            phoneNumberE164 = formatted,
                                            resendToken = resendToken,
                                            scope = scope,
                                            onCodeSent = { newId, newToken ->
                                                isLoading = false
                                                verificationId = newId
                                                resendToken = newToken
                                                resendSecondsLeft = 60
                                                statusMessage = "New OTP sent to $formatted"
                                            },
                                            onAutoVerified = {
                                                isLoading = false
                                                onAuthSuccess()
                                            },
                                            onError = { msg ->
                                                isLoading = false
                                                authError = msg
                                            }
                                        )
                                    }
                                ) {
                                    Text(
                                        text = if (resendSecondsLeft > 0) "Resend in ${resendSecondsLeft}s" else "Resend OTP",
                                        color = if (resendSecondsLeft == 0) ElectricCyan else SilverMist
                                    )
                                }
                            }
                        }

                        if (statusMessage != null) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldConsent
                            )
                        }

                        if (authError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RoseRevoke.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, RoseRevoke.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoseRevoke,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        HologramGradientButton(
                            text = when {
                                isLoading && isOtpStage -> "Verifying OTP…"
                                isLoading -> "Sending OTP…"
                                isOtpStage -> "Verify OTP & Enter"
                                else -> "Send OTP"
                            },
                            enabled = !isLoading && (if (isOtpStage) otpCode.length == 6 else mobileNumber.isNotBlank()),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (isOtpStage) "verify_otp_button" else "send_otp_button"),
                            leadingContent = {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = CosmicVoid,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isOtpStage) Icons.Outlined.Sms else Icons.Outlined.PhoneAndroid,
                                        contentDescription = null,
                                        tint = CosmicVoid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            onClick = {
                                authError = null
                                statusMessage = null
                                if (!isOtpStage) {
                                    val formatted = formatE164PhoneNumber(countryCode, mobileNumber)
                                    if (formatted == null) {
                                        authError = "Please enter a valid mobile number with country code."
                                        return@HologramGradientButton
                                    }
                                    isLoading = true
                                    sendPhoneOtp(
                                        context = context,
                                        phoneNumberE164 = formatted,
                                        resendToken = null,
                                        scope = scope,
                                        onCodeSent = { newId, newToken ->
                                            isLoading = false
                                            verificationId = newId
                                            resendToken = newToken
                                            resendSecondsLeft = 60
                                            statusMessage = "OTP sent to $formatted"
                                        },
                                        onAutoVerified = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            authError = msg
                                        }
                                    )
                                } else {
                                    val vid = verificationId ?: return@HologramGradientButton
                                    isLoading = true
                                    verifyPhoneOtp(
                                        verificationId = vid,
                                        otpCode = otpCode,
                                        scope = scope,
                                        onSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onError = { msg ->
                                            isLoading = false
                                            authError = msg
                                        }
                                    )
                                }
                            }
                        )
                    }
                }

                Text(
                    text = "Uses real Firebase Phone Auth SMS OTP (no fake codes). Digital representations are AI-generated experiences, not conscious copies.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMist.copy(alpha = 0.72f)
                )
            }
        }
    }
}
