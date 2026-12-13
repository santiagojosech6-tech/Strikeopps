package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.audio.SoundEngine
import com.example.ui.theme.CashGold
import com.example.ui.theme.LobbyGlassDark
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IntroSplashScreen(
    soundVolume: Float,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val soundEngine = remember { SoundEngine(context).apply { volume = soundVolume } }
    DisposableEffect(Unit) {
        onDispose { soundEngine.release() }
    }

    val logoScale = remember { Animatable(0.65f) }
    val contentAlpha = remember { Animatable(0f) }
    val sweepProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1.0f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        }
        launch {
            sweepProgress.animateTo(1f, animationSpec = tween(1550, easing = LinearEasing))
        }
        delay(220L)
        soundEngine.playIntroSting()
        delay(1480L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .clickable { onFinished() }
    ) {
        // Atmospheric tactical hangar art background
        Image(
            painter = painterResource(id = R.drawable.img_lobby_hero_1796434304459),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.28f * contentAlpha.value)
        )

        // Cinematic radial gradient + sweeping radar ring
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.45f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SpecOpsCyan.copy(alpha = 0.22f * contentAlpha.value),
                        ObsidianNight.copy(alpha = 0.78f),
                        ObsidianNight.copy(alpha = 0.96f)
                    ),
                    center = center,
                    radius = size.maxDimension * 0.62f
                )
            )
            val ringRadius = (size.minDimension * 0.24f) + sweepProgress.value * (size.minDimension * 0.28f)
            drawCircle(
                color = StrikeOrange.copy(alpha = (1f - sweepProgress.value) * 0.65f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 4f)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(116.dp)
                    .scale(logoScale.value),
                shape = CircleShape,
                color = ObsidianNight,
                border = BorderStroke(2.5.dp, Brush.linearGradient(listOf(SpecOpsCyan, StrikeOrange))),
                shadowElevation = 12.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art_1796434303799),
                    contentDescription = "Strike Ops",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "STRIKE OPS",
                    style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                    color = Color.White,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "GARRY'S MOD ENGINE • ANIME & VNZL • 120 FPS",
                    style = MaterialTheme.typography.labelLarge,
                    color = SpecOpsCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { sweepProgress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = StrikeOrange,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CARGANDO TEXTURAS Y VOCES...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "${(sweepProgress.value * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = CashGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onFinished() }
                .testTag("skip_intro_button"),
            color = LobbyGlassDark,
            border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(10.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SALTAR INTRO →",
                    style = MaterialTheme.typography.labelLarge,
                    color = SpecOpsCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
