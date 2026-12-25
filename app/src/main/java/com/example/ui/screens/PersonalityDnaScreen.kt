package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CompanionProfile
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.HologramGradientButton
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CeruleanGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.PrismMagenta
import com.example.ui.theme.SilverMist
import com.example.ui.theme.StarlightWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PersonalityDnaScreen(
    companions: List<CompanionProfile>,
    selectedCompanion: CompanionProfile?,
    reducedMotion: Boolean,
    onSelectCompanion: (String) -> Unit,
    onSaveDna: (
        companionId: String,
        warmth: Int,
        humor: Int,
        analytical: Int,
        empathy: Int,
        expressiveness: Int,
        adaptability: Int,
        memoryRecall: Int,
        relationshipDepth: Int
    ) -> Unit
) {
    val active = selectedCompanion ?: companions.firstOrNull()

    var warmth by remember(active?.id) { mutableFloatStateOf((active?.warmth ?: 80L).toFloat()) }
    var humor by remember(active?.id) { mutableFloatStateOf((active?.humor ?: 65L).toFloat()) }
    var analytical by remember(active?.id) { mutableFloatStateOf((active?.analytical ?: 75L).toFloat()) }
    var empathy by remember(active?.id) { mutableFloatStateOf((active?.empathy ?: 88L).toFloat()) }
    var expressiveness by remember(active?.id) { mutableFloatStateOf((active?.expressiveness ?: 76L).toFloat()) }
    var adaptability by remember(active?.id) { mutableFloatStateOf((active?.adaptability ?: 82L).toFloat()) }
    var memoryRecall by remember(active?.id) { mutableFloatStateOf((active?.memoryRecall ?: 85L).toFloat()) }
    var relationshipDepth by remember(active?.id) { mutableFloatStateOf((active?.relationshipDepth ?: 78L).toFloat()) }

    LaunchedEffect(active?.updatedAt) {
        if (active != null) {
            warmth = active.warmth.toFloat()
            humor = active.humor.toFloat()
            analytical = active.analytical.toFloat()
            empathy = active.empathy.toFloat()
            expressiveness = active.expressiveness.toFloat()
            adaptability = active.adaptability.toFloat()
            memoryRecall = active.memoryRecall.toFloat()
            relationshipDepth = active.relationshipDepth.toFloat()
        }
    }

    val traits = listOf(
        warmth, humor, analytical, empathy,
        expressiveness, adaptability, memoryRecall, relationshipDepth
    )
    val traitLabels = listOf(
        "Warmth", "Humor", "Thinking", "Empathy",
        "Expression", "Adaptability", "Memory", "Bond"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PERSONALITY DNA",
                    style = MaterialTheme.typography.labelMedium,
                    color = AstralViolet
                )
                Text(
                    text = "Expression Blueprint",
                    style = MaterialTheme.typography.headlineLarge,
                    color = StarlightWhite
                )
                AiTransparencyBadge(text = "Guides AI tone only • Not a scientific mind model")
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(companions, key = { it.id }) { comp ->
                    val selected = comp.id == active?.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCompanion(comp.id) },
                        label = { Text(comp.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AstralViolet.copy(alpha = 0.28f),
                            selectedLabelColor = StarlightWhite,
                            containerColor = ObsidianGlass,
                            labelColor = SilverMist
                        )
                    )
                }
            }
        }

        // Animated 3D Double-Helix Canvas
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = AstralViolet.copy(alpha = 0.42f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LIVE HOLOGRAPHIC HELIX • ${active?.name?.uppercase() ?: "COMPANION"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    DnaHelixCanvas(
                        values = traits,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    )
                }
            }
        }

        // 8-Axis Radar Chart
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = ElectricCyan.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HARMONIC RADAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverMist,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    RadarPolygonCanvas(
                        values = traits,
                        labels = traitLabels,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }
            }
        }

        // Interactive Sliders
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DnaSliderRow("Speaking Style & Warmth", warmth, ElectricCyan) { warmth = it }
                    DnaSliderRow("Humor & Playfulness", humor, PrismMagenta) { humor = it }
                    DnaSliderRow("Thinking Patterns", analytical, CeruleanGlow) { analytical = it }
                    DnaSliderRow("Emotional Empathy", empathy, ElectricCyan) { empathy = it }
                    DnaSliderRow("Emotional Expression", expressiveness, AstralViolet) { expressiveness = it }
                    DnaSliderRow("Adaptability", adaptability, CeruleanGlow) { adaptability = it }
                    DnaSliderRow("Memory Preferences", memoryRecall, ElectricCyan) { memoryRecall = it }
                    DnaSliderRow("Relationship Context", relationshipDepth, AstralViolet) { relationshipDepth = it }

                    HologramGradientButton(
                        text = "Sync DNA to Cloud Companion",
                        enabled = active != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("save_dna_button"),
                        onClick = {
                            if (active != null) {
                                onSaveDna(
                                    active.id,
                                    warmth.toInt(), humor.toInt(), analytical.toInt(), empathy.toInt(),
                                    expressiveness.toInt(), adaptability.toInt(), memoryRecall.toInt(),
                                    relationshipDepth.toInt()
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DnaSliderRow(
    label: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = StarlightWhite)
            Text(
                text = "${value.toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = GlassBorder
            )
        )
    }
}

@Composable
private fun DnaHelixCanvas(
    values: List<Float>,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (!reducedMotion) {
        val transition = rememberInfiniteTransition(label = "helix")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(7500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "helix_phase"
        )
        p
    } else 0.8f

    Canvas(modifier = modifier) {
        val steps = 28
        val midY = size.height / 2f
        val maxAmp = size.height * 0.36f
        val strandA = Path()
        val strandB = Path()

        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val traitMod = values[(i % values.size)] / 100f
            val amp = maxAmp * (0.55f + 0.45f * traitMod)
            val angle = t * 4f * PI.toFloat() + phase
            val yA = midY + sin(angle) * amp
            val yB = midY - sin(angle) * amp

            if (i == 0) {
                strandA.moveTo(x, yA)
                strandB.moveTo(x, yB)
            } else {
                strandA.lineTo(x, yA)
                strandB.lineTo(x, yB)
            }

            if (i % 2 == 0) {
                val depthAlpha = 0.22f + 0.35f * ((cos(angle) + 1f) / 2f)
                drawLine(
                    brush = Brush.verticalGradient(listOf(ElectricCyan.copy(alpha = depthAlpha), AstralViolet.copy(alpha = depthAlpha))),
                    start = Offset(x, yA),
                    end = Offset(x, yB),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
                drawCircle(ElectricCyan, radius = 4f, center = Offset(x, yA))
                drawCircle(PrismMagenta, radius = 4f, center = Offset(x, yB))
            }
        }

        drawPath(strandA, color = ElectricCyan.copy(alpha = 0.85f), style = Stroke(width = 3f))
        drawPath(strandB, color = AstralViolet.copy(alpha = 0.85f), style = Stroke(width = 3f))
    }
}

@Composable
private fun RadarPolygonCanvas(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.4f
        val count = values.size

        // Grid rings
        for (ring in 1..4) {
            val r = radius * (ring / 4f)
            val gridPath = Path()
            for (i in 0 until count) {
                val angle = (i * 2f * PI / count) - PI / 2.0
                val pt = Offset(
                    center.x + (cos(angle) * r).toFloat(),
                    center.y + (sin(angle) * r).toFloat()
                )
                if (i == 0) gridPath.moveTo(pt.x, pt.y) else gridPath.lineTo(pt.x, pt.y)
            }
            gridPath.close()
            drawPath(gridPath, color = GlassBorder.copy(alpha = 0.5f), style = Stroke(width = 1.2f))
        }

        // Spokes
        val dataPath = Path()
        for (i in 0 until count) {
            val angle = (i * 2f * PI / count) - PI / 2.0
            val outer = Offset(
                center.x + (cos(angle) * radius).toFloat(),
                center.y + (sin(angle) * radius).toFloat()
            )
            drawLine(GlassBorder.copy(alpha = 0.4f), center, outer, strokeWidth = 1f)

            val norm = (values[i] / 100f).coerceIn(0.05f, 1f)
            val dataPt = Offset(
                center.x + (cos(angle) * radius * norm).toFloat(),
                center.y + (sin(angle) * radius * norm).toFloat()
            )
            if (i == 0) dataPath.moveTo(dataPt.x, dataPt.y) else dataPath.lineTo(dataPt.x, dataPt.y)
        }
        dataPath.close()

        drawPath(
            path = dataPath,
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.4f), AstralViolet.copy(alpha = 0.25f)),
                center = center,
                radius = radius
            )
        )
        drawPath(dataPath, color = ElectricCyan, style = Stroke(width = 2.6f))

        for (i in 0 until count) {
            val angle = (i * 2f * PI / count) - PI / 2.0
            val norm = (values[i] / 100f).coerceIn(0.05f, 1f)
            val dataPt = Offset(
                center.x + (cos(angle) * radius * norm).toFloat(),
                center.y + (sin(angle) * radius * norm).toFloat()
            )
            drawCircle(StarlightWhite, radius = 4.5f, center = dataPt)
            drawCircle(ElectricCyan, radius = 2.8f, center = dataPt)
        }
    }
}
