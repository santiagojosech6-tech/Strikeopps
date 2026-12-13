package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.AnimePower
import com.example.game.model.CharacterRoster
import com.example.game.model.PowerCinematicState
import com.example.ui.theme.AllyBlue
import com.example.ui.theme.CashGold
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SpeedRay(
    val angleRad: Float,
    val startRatio: Float,
    val endRatio: Float,
    val strokePx: Float,
    val isHighlight: Boolean
)

/**
 * Reusable Compose UI overlay that renders stylized anime-style cut-in cinematics
 * and pre-computed radial visual effects when any character activates a special ability.
 */
@Composable
fun PowerCinematicOverlay(
    cinematic: PowerCinematicState?,
    modifier: Modifier = Modifier
) {
    val active = cinematic != null
    val progress = cinematic?.progress ?: 0f
    val smoothProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
        label = "cinematic_progress"
    )

    // Pre-computed deterministic speed-line geometry (zero allocations per frame)
    val speedRays = remember {
        List(30) { idx ->
            val angle = (idx * (360f / 30f) + (idx % 3) * 4f) * (PI.toFloat() / 180f)
            val inner = 0.22f + (idx % 4) * 0.07f
            val outer = 0.72f + (idx % 5) * 0.08f
            val stroke = 2.5f + (idx % 3) * 2.4f
            SpeedRay(angle, inner, outer, stroke, idx % 3 == 0)
        }
    }

    AnimatedVisibility(
        visible = active,
        enter = fadeIn(tween(130)) + slideInHorizontally(tween(200)) { -it / 4 },
        exit = fadeOut(tween(180)) + slideOutHorizontally(tween(160)) { it / 5 },
        modifier = modifier
            .fillMaxSize()
            .testTag("power_cinematic_overlay")
    ) {
        val state = cinematic ?: return@AnimatedVisibility
        val powerColor = Color(state.power.colorR, state.power.colorG, state.power.colorB)
        val casterSpec = remember(state.casterCharacterId) {
            CharacterRoster.byId(state.casterCharacterId)
        }
        val teamColor = if (state.isAlly) AllyBlue else EnemyCrimson
        val envelopeAlpha = when {
            smoothProgress < 0.14f -> (smoothProgress / 0.14f).coerceIn(0.25f, 1f)
            smoothProgress > 0.82f -> ((1f - smoothProgress) / 0.18f).coerceIn(0f, 1f)
            else -> 1f
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .alpha(envelopeAlpha)
        ) {
            val isCompactLandscape = maxHeight < 460.dp
            val letterboxHeight = if (isCompactLandscape) 26.dp else 44.dp

            // 1. Dynamic Canvas FX Layer (shockwave + speed lines + ability signature visual)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w * 0.5f, h * 0.48f)
                val maxR = size.maxDimension * 0.65f

                // Atmospheric tint flash
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            powerColor.copy(alpha = 0.18f),
                            ObsidianNight.copy(alpha = 0.56f)
                        ),
                        center = center,
                        radius = maxR
                    )
                )

                // Expanding shockwave rings
                val waveRadius = (0.14f + smoothProgress * 0.88f) * maxR
                drawCircle(
                    color = powerColor.copy(alpha = (1f - smoothProgress) * 0.72f),
                    radius = waveRadius,
                    center = center,
                    style = Stroke(width = 8f * (1f - smoothProgress * 0.5f))
                )
                drawCircle(
                    color = Color.White.copy(alpha = (1f - smoothProgress) * 0.55f),
                    radius = waveRadius * 0.74f,
                    center = center,
                    style = Stroke(width = 3.5f)
                )

                // Pre-computed anime speed lines
                val rayShift = smoothProgress * 0.16f
                for (ray in speedRays) {
                    val dirX = cos(ray.angleRad)
                    val dirY = sin(ray.angleRad)
                    val rStart = (ray.startRatio + rayShift) * maxR
                    val rEnd = (ray.endRatio + rayShift) * maxR
                    val col = if (ray.isHighlight) Color.White.copy(alpha = 0.45f) else powerColor.copy(alpha = 0.42f)
                    drawLine(
                        color = col,
                        start = Offset(center.x + dirX * rStart, center.y + dirY * rStart),
                        end = Offset(center.x + dirX * rEnd, center.y + dirY * rEnd),
                        strokeWidth = ray.strokePx,
                        cap = StrokeCap.Round
                    )
                }

                // Ability-specific pre-designed VFX signature
                drawAbilitySignatureFx(
                    power = state.power,
                    powerColor = powerColor,
                    progress = smoothProgress,
                    center = center,
                    canvasWidth = w,
                    canvasHeight = h
                )
            }

            // 2. Cinema Black Letterbox Bars
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(letterboxHeight)
                    .align(Alignment.TopCenter)
                    .background(ObsidianNight.copy(alpha = 0.94f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(letterboxHeight)
                    .align(Alignment.BottomCenter)
                    .background(ObsidianNight.copy(alpha = 0.94f))
            )

            // 3. Diagonal Anime Cut-In Banner with Character Portrait + Power Name + Voice Callout
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = if (isCompactLandscape) 20.dp else 16.dp, end = 20.dp)
                    .fillMaxWidth(if (isCompactLandscape) 0.72f else 0.92f),
                color = ObsidianNight.copy(alpha = 0.88f),
                shape = RoundedCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp),
                border = BorderStroke(2.dp, powerColor),
                shadowElevation = 12.dp
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                powerColor.copy(alpha = 0.34f),
                                ObsidianNight.copy(alpha = 0.92f),
                                teamColor.copy(alpha = 0.16f)
                            )
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Caster Avatar Cut-In
                        Box(
                            modifier = Modifier
                                .size(if (isCompactLandscape) 64.dp else 72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(2.dp, powerColor, RoundedCornerShape(12.dp))
                        ) {
                            CharacterPortrait(
                                character = casterSpec,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianNight.copy(alpha = 0.85f))
                                    .border(1.dp, CashGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = CashGold,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        // Ability Typography & Subtitles
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = powerColor.copy(alpha = 0.28f),
                                    border = BorderStroke(1.dp, powerColor),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = state.power.animeOrigin.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = if (state.isAlly) "ALIADO • PODER ACTIVO" else "RIVAL • ALERTA DE PODER",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (state.isAlly) SpecOpsCyan else EnemyCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "¡${state.power.title.uppercase()}!",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = if (isCompactLandscape) 20.sp else 23.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = state.casterName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CashGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "• \"${state.casterPhrase}\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(4.dp))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAbilitySignatureFx(
    power: AnimePower,
    powerColor: Color,
    progress: Float,
    center: Offset,
    canvasWidth: Float,
    canvasHeight: Float
) {
    val minDim = size.minDimension
    when (power) {
        AnimePower.VACIO_PURPURA -> {
            // Hollow Purple converging red + blue singularity
            val converge = (1f - progress * 1.4f).coerceIn(0f, 1f) * minDim * 0.22f
            drawCircle(
                color = Color(0xFF2563EB).copy(alpha = 0.55f),
                radius = minDim * 0.10f,
                center = Offset(center.x + canvasWidth * 0.18f - converge, center.y)
            )
            drawCircle(
                color = Color(0xFFEF4444).copy(alpha = 0.55f),
                radius = minDim * 0.10f,
                center = Offset(center.x + canvasWidth * 0.18f + converge, center.y)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, powerColor, Color.Transparent),
                    center = Offset(center.x + canvasWidth * 0.18f, center.y),
                    radius = minDim * (0.14f + progress * 0.14f)
                ),
                radius = minDim * (0.14f + progress * 0.14f),
                center = Offset(center.x + canvasWidth * 0.18f, center.y)
            )
        }
        AnimePower.SANTUARIO_MALDITO -> {
            // Malevolent Shrine diagonal crimson dismantle slashes
            val slashOffsets = listOf(-0.22f, -0.08f, 0.07f, 0.21f, 0.34f)
            for ((idx, off) in slashOffsets.withIndex()) {
                val sx = canvasWidth * (0.48f + off)
                val sy = canvasHeight * (0.20f + (idx % 2) * 0.14f)
                val ex = sx + canvasWidth * 0.14f * if (idx % 2 == 0) 1f else -1f
                val ey = sy + canvasHeight * 0.44f
                drawLine(
                    color = powerColor.copy(alpha = 0.72f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
        AnimePower.KAMEHAMEHA -> {
            // Horizontal surging Ki cannon beam + bright inner core
            val beamY = center.y
            val beamH = minDim * (0.09f + sin(progress * PI.toFloat()) * 0.08f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, powerColor.copy(alpha = 0.65f), Color.White, powerColor.copy(alpha = 0.65f), Color.Transparent),
                    startY = beamY - beamH,
                    endY = beamY + beamH
                ),
                topLeft = Offset(canvasWidth * 0.30f, beamY - beamH),
                size = Size(canvasWidth * 0.70f, beamH * 2f)
            )
        }
        AnimePower.SUPER_SAIYAJIN -> {
            // Golden lightning bolts cracking upwards around the screen right side
            val bolts = listOf(0.64f, 0.78f, 0.89f)
            for ((i, bxRatio) in bolts.withIndex()) {
                val bx = canvasWidth * bxRatio
                val zig = Path().apply {
                    moveTo(bx, canvasHeight * 0.82f)
                    lineTo(bx - 18f, canvasHeight * 0.62f)
                    lineTo(bx + 14f, canvasHeight * 0.46f)
                    lineTo(bx - 12f, canvasHeight * (0.22f + i * 0.05f))
                }
                drawPath(zig, color = Color(0xFFFACC15).copy(alpha = 0.85f), style = Stroke(width = 5f, cap = StrokeCap.Round))
                drawPath(zig, color = Color.White.copy(alpha = 0.9f), style = Stroke(width = 2f, cap = StrokeCap.Round))
            }
        }
        AnimePower.TURBO_UMAMUSUME -> {
            // High-speed Emerald/Cyan turf aero streaks sweeping horizontally
            for (i in 0..4) {
                val y = canvasHeight * (0.26f + i * 0.12f)
                val xStart = canvasWidth * (0.15f + progress * 0.35f + i * 0.04f)
                drawLine(
                    color = powerColor.copy(alpha = 0.68f),
                    start = Offset(xStart, y),
                    end = Offset((xStart + canvasWidth * 0.36f).coerceAtMost(canvasWidth), y),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
