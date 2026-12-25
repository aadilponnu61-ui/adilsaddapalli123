package com.example.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AvatarChoice
import com.example.data.CompanionProfile
import com.example.data.LightingPreset
import com.example.data.RenderQuality
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CeruleanGlow
import com.example.ui.theme.CosmicDeep
import com.example.ui.theme.CosmicVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConsent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PrismMagenta
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun avatarDrawableRes(avatarKey: String): Int = when (AvatarChoice.fromKey(avatarKey)) {
    AvatarChoice.ARIA, AvatarChoice.NOVA, AvatarChoice.CUSTOM -> R.drawable.img_avatar_female
    AvatarChoice.JULIAN, AvatarChoice.ELIAS -> R.drawable.img_avatar_male
}

fun lightingAccentColor(preset: LightingPreset): Color = when (preset) {
    LightingPreset.COSMIC_CYAN -> ElectricCyan
    LightingPreset.ASTRAL_VIOLET -> AstralViolet
    LightingPreset.WARM_STUDIO -> Color(0xFFF6B97A)
    LightingPreset.NOIR_RIM -> StarlightWhite
}

@Composable
fun DigitalHumanPortrait(
    companion: CompanionProfile?,
    modifier: Modifier = Modifier,
    showSideAngle: Boolean = false,
    isSpeaking: Boolean = false,
    isListening: Boolean = false,
    reducedMotion: Boolean = false,
    borderWidth: Dp = 2.5.dp,
    contentDescription: String? = null
) {
    val activePath = remember(companion?.generatedAvatarPath, companion?.sideAvatarPath, showSideAngle) {
        val side = companion?.sideAvatarPath?.takeIf { it.isNotBlank() && File(it).exists() }
        val front = companion?.generatedAvatarPath?.takeIf { it.isNotBlank() && File(it).exists() }
        if (showSideAngle && side != null) side else front
    }

    val preset = LightingPreset.fromRaw(companion?.lightingPreset ?: LightingPreset.COSMIC_CYAN.name)
    val rimColor = when {
        isListening -> EmeraldConsent
        isSpeaking -> PrismMagenta
        else -> lightingAccentColor(preset)
    }

    val breatheScale = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "dh_breathe")
        val s by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = if (isSpeaking) 1.045f else 1.022f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isSpeaking) 520 else 4200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dh_scale"
        )
        s
    } else 1f

    val headYaw = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "dh_head")
        val y by transition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isSpeaking) 1800 else 6500, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dh_tilt"
        )
        y
    } else 0f

    val pulseAlpha = if (isSpeaking && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "dh_pulse")
        val a by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(380, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dh_speak_alpha"
        )
        a
    } else if (isListening) 0.65f else 0.12f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = breatheScale
                scaleY = breatheScale
                rotationZ = headYaw
                rotationY = if (showSideAngle && companion?.sideAvatarPath.isNullOrBlank()) 18f else 0f
            }
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(
                        rimColor.copy(alpha = 0.9f),
                        AstralViolet.copy(alpha = 0.7f),
                        rimColor.copy(alpha = 0.9f)
                    )
                )
            )
            .padding(borderWidth)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        ) {
            val fallbackRes = avatarDrawableRes(companion?.avatarKey ?: AvatarChoice.ARIA.key)
            val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
            AsyncImage(
                model = if (activePath != null) File(activePath) else fallbackRes,
                contentDescription = contentDescription ?: "${companion?.name ?: "Digital Human"} portrait",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle volumetric rim-light reflection synced to speaking amplitude
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                rimColor.copy(alpha = pulseAlpha * 0.28f)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun CosmicBackdrop(
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    renderQuality: RenderQuality = RenderQuality.CINEMATIC,
    content: @Composable BoxScope.() -> Unit
) {
    val animate = !reducedMotion && renderQuality != RenderQuality.POWER_SAVER
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "cosmic_field")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        value
    } else {
        0.7f
    }

    val stars = remember {
        List(44) { idx ->
            val sx = ((idx * 73 + 19) % 100) / 100f
            val sy = ((idx * 41 + 37) % 100) / 100f
            val r = 1.2f + (idx % 3) * 0.9f
            val alpha = 0.16f + (idx % 5) * 0.08f
            Triple(Offset(sx, sy), r, alpha)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CosmicVoid, CosmicDeep, Color(0xFF06091A), CosmicVoid)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Volumetric atmospheric blooms
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * (0.22f + 0.04f * sin(phase)), h * 0.12f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.22f + 0.04f * sin(phase)), h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AstralViolet.copy(alpha = 0.13f), Color.Transparent),
                    center = Offset(w * (0.85f - 0.05f * cos(phase)), h * 0.48f),
                    radius = w * 0.9f
                ),
                radius = w * 0.9f,
                center = Offset(w * (0.85f - 0.05f * cos(phase)), h * 0.48f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PrismMagenta.copy(alpha = 0.06f), Color.Transparent),
                    center = Offset(w * 0.35f, h * 0.88f),
                    radius = w * 0.7f
                ),
                radius = w * 0.7f,
                center = Offset(w * 0.35f, h * 0.88f)
            )

            if (renderQuality != RenderQuality.POWER_SAVER) {
                val starCount = if (renderQuality == RenderQuality.CINEMATIC) stars.size else 20
                for (i in 0 until starCount) {
                    val (pos, radius, baseAlpha) = stars[i]
                    val drift = if (animate) sin(phase + i * 0.9f) * 14f else 0f
                    val twinkle = if (animate) (0.65f + 0.35f * cos(phase * 2f + i)) else 0.9f
                    drawCircle(
                        color = if (i % 4 == 0) ElectricCyan.copy(alpha = baseAlpha * twinkle)
                        else StarlightWhite.copy(alpha = baseAlpha * twinkle),
                        radius = radius,
                        center = Offset(pos.x * w, (pos.y * h + drift + h) % h)
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = GlassBorder.copy(alpha = 0.75f),
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    NebulaSurface.copy(alpha = 0.78f),
                    ObsidianGlass.copy(alpha = 0.84f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GlassHighlight.copy(alpha = 0.55f),
                    borderColor,
                    Color.Transparent
                )
            ),
            shape = shape
        )
    Box(
        modifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier,
        content = content
    )
}

@Composable
fun AiTransparencyBadge(
    modifier: Modifier = Modifier,
    text: String = "AI-generated representation • Not a conscious copy"
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = ObsidianGlass.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = SilverMist
            )
        }
    }
}

@Composable
fun EternalAsyncDrawable(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun InteractiveNeuralCore(
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false
) {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val animAngle = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "neural_core")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_angle"
        )
        a
    } else {
        28f
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                tiltX = (tiltX + dragAmount.x * 0.25f).coerceIn(-40f, 40f)
                tiltY = (tiltY + dragAmount.y * 0.25f).coerceIn(-30f, 30f)
            }
        }
    ) {
        val center = Offset(size.width / 2f + tiltX * 0.6f, size.height / 2f + tiltY * 0.6f)
        val baseR = size.minDimension * 0.36f

        // Layered volumetric halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricCyan.copy(alpha = 0.22f),
                    AstralViolet.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = center,
                radius = baseR * 1.65f
            ),
            radius = baseR * 1.65f,
            center = center
        )

        // Multi-axis holographic gyroscopic rings (not a simple sphere)
        val ringColors = listOf(ElectricCyan, AstralViolet, CeruleanGlow, PrismMagenta)
        for (i in 0 until 4) {
            val angle = animAngle * (if (i % 2 == 0) 1f else -0.7f) + i * 42f + tiltX
            rotate(degrees = angle, pivot = center) {
                val rx = baseR * (1.0f + i * 0.12f)
                val ry = baseR * (0.38f + (i % 2) * 0.18f)
                drawOval(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ringColors[i].copy(alpha = 0.78f),
                            ringColors[(i + 1) % ringColors.size].copy(alpha = 0.15f),
                            ringColors[i].copy(alpha = 0.65f)
                        )
                    ),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                    style = Stroke(width = if (i == 0) 3.2f else 1.9f)
                )
            }
        }

        // Orbiting neural lattice nodes
        val nodeCount = 12
        for (n in 0 until nodeCount) {
            val theta = ((animAngle * 1.2f) + n * (360f / nodeCount)) * PI / 180.0
            val phi = (n * 1.15f + animAngle * 0.02f)
            val x = center.x + (cos(theta) * baseR * 1.12f).toFloat()
            val y = center.y + (sin(theta) * cos(phi.toDouble()) * baseR * 0.68f).toFloat()
            drawCircle(
                color = if (n % 2 == 0) ElectricCyan else AstralViolet,
                radius = if (n % 3 == 0) 5.5f else 3.5f,
                center = Offset(x, y)
            )
            if (n % 2 == 0) {
                drawLine(
                    color = ElectricCyan.copy(alpha = 0.16f),
                    start = center,
                    end = Offset(x, y),
                    strokeWidth = 1.2f
                )
            }
        }

        // Refractive diamond prism heart
        val prism = Path().apply {
            moveTo(center.x, center.y - baseR * 0.34f)
            lineTo(center.x + baseR * 0.24f, center.y)
            lineTo(center.x, center.y + baseR * 0.34f)
            lineTo(center.x - baseR * 0.24f, center.y)
            close()
        }
        drawPath(
            path = prism,
            brush = Brush.linearGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.88f), AstralViolet.copy(alpha = 0.72f))
            )
        )
        drawPath(
            path = prism,
            color = StarlightWhite.copy(alpha = 0.85f),
            style = Stroke(width = 1.8f)
        )
    }
}

@Composable
fun AudioWaveformBar(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    color: Color = ElectricCyan
) {
    val phase = if (isActive) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        p
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val barCount = 26
        val spacing = size.width / barCount
        val midY = size.height / 2f
        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount
            val envelope = sin(norm * PI).toFloat()
            val amp = if (isActive) {
                (0.24f + 0.76f * kotlin.math.abs(sin(phase * 1.8f + i * 0.55f))) * envelope
            } else {
                0.10f + 0.08f * envelope
            }
            val barH = (size.height * amp).coerceAtLeast(4f)
            val x = spacing * i + spacing / 2f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(color, AstralViolet.copy(alpha = 0.8f))
                ),
                start = Offset(x, midY - barH / 2f),
                end = Offset(x, midY + barH / 2f),
                strokeWidth = (spacing * 0.44f).coerceAtLeast(2.5f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun HologramGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(ElectricCyan, CeruleanGlow, AstralViolet))
                } else {
                    Brush.horizontalGradient(listOf(GlassBorder, GlassBorder))
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) CosmicVoid else SilverMist
            )
        }
    }
}
