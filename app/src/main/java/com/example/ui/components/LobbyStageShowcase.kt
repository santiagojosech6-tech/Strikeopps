package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.model.CharacterSpec
import com.example.game.model.EmoteType
import com.example.game.model.GameMode
import com.example.game.model.MapId
import com.example.game.model.WeaponSkin
import com.example.game.model.WeaponSpec
import com.example.ui.theme.CashGold
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.LobbyCreamPill
import com.example.ui.theme.LobbyGlassDark
import com.example.ui.theme.LobbyPedestalGlow
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LobbyStageShowcase(
    character: CharacterSpec,
    weapon: WeaponSpec,
    weaponSkin: WeaponSkin,
    mapId: MapId,
    gameMode: GameMode = GameMode.TEAM_DEATHMATCH,
    selectedEmote: EmoteType,
    emoteTrigger: Int,
    spokenPhrase: String?,
    squadSlots: List<CharacterSpec?>,
    onTapSquadSlot: (Int) -> Unit,
    onPrevCharacter: () -> Unit,
    onNextCharacter: () -> Unit,
    onOpenOperators: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lobby_idle")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    val emoteAnim = remember { Animatable(0f) }
    LaunchedEffect(emoteTrigger) {
        if (emoteTrigger > 0) {
            emoteAnim.snapTo(0f)
            emoteAnim.animateTo(1f, animationSpec = tween(durationMillis = 1450, easing = FastOutSlowInEasing))
            emoteAnim.snapTo(0f)
        }
    }

    var dragTurnOffset by remember { mutableFloatStateOf(0f) }
    val modeVisual = remember(gameMode) { gameMode.coverVisual() }
    val heroAccent = Color(character.accentColor[0], character.accentColor[1], character.accentColor[2])

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    dragTurnOffset = (dragTurnOffset + dragAmount * 0.16f).coerceIn(-28f, 28f)
                }
            }
    ) {
        val density = LocalDensity.current
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isWide = maxWidth >= 560.dp

        val heroCenterX = if (isWide) wPx * 0.51f else wPx * 0.50f
        val heroFloorY = if (isWide) hPx * 0.80f else hPx * 0.67f
        val heroHeight = if (isWide) hPx * 0.50f else hPx * 0.36f
        val mainPadW = heroHeight * 0.66f
        val mainPadH = mainPadW * 0.25f

        val slotAnchors = remember(wPx, hPx, isWide) {
            if (isWide) {
                listOf(
                    Triple(wPx * 0.36f, hPx * 0.72f, 0.76f),
                    Triple(wPx * 0.67f, hPx * 0.73f, 0.78f),
                    Triple(wPx * 0.79f, hPx * 0.69f, 0.68f)
                )
            } else {
                listOf(
                    Triple(wPx * 0.23f, hPx * 0.61f, 0.70f),
                    Triple(wPx * 0.77f, hPx * 0.61f, 0.70f),
                    Triple(wPx * 0.88f, hPx * 0.55f, 0.58f)
                )
            }
        }

        // 1. Real Map Backdrop Photo (crossfades smoothly whenever MapId or GameMode changes)
        Crossfade(
            targetState = mapId.lobbyBackdropResId(),
            animationSpec = tween(durationMillis = 420),
            label = "map_stage_backdrop"
        ) { backdropResId ->
            Image(
                painter = painterResource(id = backdropResId),
                contentDescription = mapId.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Atmospheric Integration Scrim + Pedestals + Aura FX Canvas
        val eProg = emoteAnim.value
        val breathVal = sin(breathPhase)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBackdropAtmosphere(
                horizonY = heroFloorY * 0.62f,
                modePrimary = modeVisual.primaryAccent,
                modeSecondary = modeVisual.secondaryAccent,
                heroAccent = heroAccent,
                heroCenterX = heroCenterX,
                heroFloorY = heroFloorY,
                heroHeight = heroHeight,
                glowPulse = glowPulse
            )

            // Flanking Squad Pedestals & Ground Contact Shadows
            slotAnchors.forEachIndexed { idx, (sx, sy, scale) ->
                val padW = heroHeight * 0.44f * scale
                val padH = padW * 0.26f
                drawPedestalPad(
                    cx = sx,
                    cy = sy,
                    width = padW,
                    height = padH,
                    isMainHero = false,
                    glowColor = LobbyCreamPill,
                    pulse = glowPulse
                )
                if (squadSlots.getOrNull(idx) != null) {
                    drawOval(
                        color = ObsidianNight.copy(alpha = 0.44f),
                        topLeft = Offset(sx - padW * 0.30f, sy - padH * 0.12f),
                        size = Size(padW * 0.60f, padH * 0.32f)
                    )
                }
            }

            // Main Hero Glowing Cyan Pedestal & Contact Shadow
            drawPedestalPad(
                cx = heroCenterX,
                cy = heroFloorY,
                width = mainPadW,
                height = mainPadH,
                isMainHero = true,
                glowColor = SpecOpsCyan,
                pulse = glowPulse
            )
            drawOval(
                color = ObsidianNight.copy(alpha = (0.50f - eProg * 0.22f).coerceIn(0.14f, 0.52f)),
                topLeft = Offset(heroCenterX - mainPadW * 0.34f, heroFloorY - mainPadH * 0.14f),
                size = Size(mainPadW * 0.68f, mainPadH * 0.34f)
            )

            // Signature Hero Aura Halo & Emote VFX Behind Sprite
            drawEmoteAuraFx(
                character = character,
                weaponSkin = weaponSkin,
                selectedEmote = selectedEmote,
                emoteProgress = eProg,
                heroCenterX = heroCenterX,
                heroFloorY = heroFloorY,
                heroHeight = heroHeight,
                mainPadW = mainPadW,
                mainPadH = mainPadH
            )
        }

        // 3. Flanking Squad Real PNG Character Cutouts
        slotAnchors.forEachIndexed { idx, (sx, sy, scale) ->
            val mate = squadSlots.getOrNull(idx)
            if (mate != null) {
                val mateHeightPx = heroHeight * 0.84f * scale
                val mateWidthPx = mateHeightPx * 0.78f
                val mateBreath = sin(breathPhase + idx * 1.4f)
                val mateBottomY = sy + mainPadH * 0.08f
                LobbyCharacterCutout(
                    spec = mate,
                    widthDp = with(density) { mateWidthPx.toDp() },
                    heightDp = with(density) { mateHeightPx.toDp() },
                    rotationY = -dragTurnOffset * 0.35f,
                    rotationZ = 0f,
                    scaleFactor = 1f + mateBreath * 0.008f,
                    translationYPx = mateBreath * 3f,
                    alpha = 0.94f,
                    modifier = Modifier.offset {
                        IntOffset(
                            (sx - mateWidthPx * 0.5f).roundToInt(),
                            (mateBottomY - mateHeightPx).roundToInt()
                        )
                    }
                )
            }
        }

        // 4. Centerpiece Hero Real Transparent PNG Cutout
        val heroBoxHeightPx = heroHeight * 1.00f
        val heroBoxWidthPx = heroBoxHeightPx * 0.86f
        val heroMotion = computeHeroEmoteTransform(
            selectedEmote = selectedEmote,
            emoteProgress = eProg,
            breath = breathVal,
            heroHeightPx = heroBoxHeightPx,
            dragTurnOffset = dragTurnOffset
        )
        val heroBottomY = heroFloorY + mainPadH * 0.14f
        LobbyCharacterCutout(
            spec = character,
            widthDp = with(density) { heroBoxWidthPx.toDp() },
            heightDp = with(density) { heroBoxHeightPx.toDp() },
            rotationY = heroMotion.rotationY,
            rotationZ = heroMotion.rotationZ,
            scaleFactor = heroMotion.scale,
            translationYPx = heroMotion.translationY,
            translationXPx = heroMotion.translationX,
            alpha = 1f,
            modifier = Modifier
                .offset {
                    IntOffset(
                        (heroCenterX - heroBoxWidthPx * 0.5f).roundToInt(),
                        (heroBottomY - heroBoxHeightPx).roundToInt()
                    )
                }
        )

        // 5. Foreground Pedestal Light Ring Mist Over Base/Feet
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SpecOpsCyan.copy(alpha = 0.24f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(heroCenterX, heroFloorY + mainPadH * 0.06f),
                    radius = mainPadW * 0.52f
                ),
                topLeft = Offset(heroCenterX - mainPadW * 0.52f, heroFloorY - mainPadH * 0.28f),
                size = Size(mainPadW * 1.04f, mainPadH * 0.68f)
            )
        }

        // 6. Floating Squad "+" / Swap Buttons above side pedestals
        slotAnchors.forEachIndexed { idx, (sx, sy, _) ->
            val mate = squadSlots.getOrNull(idx)
            val btnY = if (mate == null) sy - heroHeight * 0.44f else sy - heroHeight * 0.78f
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((sx - 24.dp.toPx()).roundToInt(), (btnY - 24.dp.toPx()).roundToInt())
                    }
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onTapSquadSlot(idx) }
                    .testTag("squad_slot_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(if (mate == null) 34.dp else 26.dp)
                        .clip(CircleShape)
                        .background(LobbyGlassDark)
                        .border(
                            1.dp,
                            if (mate == null) Color.White.copy(alpha = 0.55f) else SpecOpsCyan.copy(alpha = 0.8f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (mate == null) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Añadir escuadrón",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = mate.name.take(2).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = SpecOpsCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 7. Centered Player Nameplate + Real Photo Avatar + Direct < / > Switcher + Voice Subtitle
        val nameplateY = (heroFloorY - heroHeight * 1.15f).coerceAtLeast(hPx * 0.135f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset((heroCenterX - wPx * 0.5f).roundToInt(), nameplateY.roundToInt()) },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onPrevCharacter() }
                            .testTag("lobby_prev_char"),
                        color = LobbyGlassDark.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Personaje anterior",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenOperators() },
                        color = LobbyGlassDark.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CharacterPortrait(
                                character = character,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, SpecOpsCyan, CircleShape)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = character.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = HealthEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "${character.originTag} • ${weapon.shortName} (${weaponSkin.title})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onNextCharacter() }
                            .testTag("lobby_next_char"),
                        color = LobbyGlassDark.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Siguiente personaje",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                if (!spokenPhrase.isNullOrBlank()) {
                    Surface(
                        color = ObsidianNight.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, CashGold.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = CashGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = spokenPhrase,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class HeroEmoteMotion(
    val rotationY: Float,
    val rotationZ: Float,
    val scale: Float,
    val translationX: Float,
    val translationY: Float
)

private fun computeHeroEmoteTransform(
    selectedEmote: EmoteType,
    emoteProgress: Float,
    breath: Float,
    heroHeightPx: Float,
    dragTurnOffset: Float
): HeroEmoteMotion {
    val wave = sin(emoteProgress * PI).toFloat()
    val doubleWave = sin(emoteProgress * 2f * PI).toFloat()
    val tripleWave = sin(emoteProgress * 3f * PI).toFloat()

    val jumpLift = when {
        emoteProgress <= 0.01f -> 0f
        selectedEmote == EmoteType.GALOPE -> abs(doubleWave) * heroHeightPx * 0.14f
        selectedEmote == EmoteType.VICTORIA -> wave * heroHeightPx * 0.13f
        selectedEmote == EmoteType.DOMINIO -> wave * heroHeightPx * 0.10f
        selectedEmote == EmoteType.SUPER_SAIYAJIN -> wave * heroHeightPx * 0.10f
        selectedEmote == EmoteType.BAILE_TACTICO -> abs(tripleWave) * heroHeightPx * 0.07f
        else -> wave * heroHeightPx * 0.03f
    }

    val rotY = dragTurnOffset + when {
        emoteProgress <= 0.01f -> 0f
        selectedEmote == EmoteType.INSPECCION_ARMA -> doubleWave * 22f
        selectedEmote == EmoteType.VICTORIA -> sin(emoteProgress * 2f * PI).toFloat() * 14f
        else -> 0f
    }

    val rotZ = when {
        emoteProgress <= 0.01f -> 0f
        selectedEmote == EmoteType.GALOPE -> doubleWave * 5f
        selectedEmote == EmoteType.BAILE_TACTICO -> tripleWave * 7f
        selectedEmote == EmoteType.KAMEHAMEHA -> -wave * 4f
        else -> 0f
    }

    val tx = when {
        emoteProgress <= 0.01f -> 0f
        selectedEmote == EmoteType.GALOPE -> doubleWave * heroHeightPx * 0.04f
        selectedEmote == EmoteType.BAILE_TACTICO -> tripleWave * heroHeightPx * 0.05f
        else -> 0f
    }

    val scale = 1f + breath * 0.012f + when {
        emoteProgress <= 0.01f -> 0f
        selectedEmote == EmoteType.SUPER_SAIYAJIN -> wave * 0.07f
        selectedEmote == EmoteType.FLEX_CHAMPION -> wave * 0.06f
        else -> wave * 0.025f
    }

    val ty = breath * -heroHeightPx * 0.008f - jumpLift

    return HeroEmoteMotion(
        rotationY = rotY,
        rotationZ = rotZ,
        scale = scale,
        translationX = tx,
        translationY = ty
    )
}

@Composable
private fun LobbyCharacterCutout(
    spec: CharacterSpec,
    widthDp: Dp,
    heightDp: Dp,
    rotationY: Float,
    rotationZ: Float,
    scaleFactor: Float,
    translationYPx: Float,
    translationXPx: Float = 0f,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val isWaistUp = spec.id.isWaistUpCutout()
    Box(
        modifier = modifier
            .width(widthDp)
            .height(heightDp)
            .graphicsLayer {
                this.rotationY = rotationY
                this.rotationZ = rotationZ
                scaleX = scaleFactor
                scaleY = scaleFactor
                translationX = translationXPx
                translationY = translationYPx
                this.alpha = alpha
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Image(
            painter = painterResource(id = spec.id.lobbySpriteResId()),
            contentDescription = spec.name,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isWaistUp) {
                        Modifier
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.Black,
                                        0.86f to Color.Black,
                                        1.0f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                    } else {
                        Modifier
                    }
                )
        )
    }
}

private fun DrawScope.drawBackdropAtmosphere(
    horizonY: Float,
    modePrimary: Color,
    modeSecondary: Color,
    heroAccent: Color,
    heroCenterX: Float,
    heroFloorY: Float,
    heroHeight: Float,
    glowPulse: Float
) {
    // Subtle top edge darkening so nav icons stay sharp over bright skies
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(ObsidianNight.copy(alpha = 0.58f), Color.Transparent),
            startY = 0f,
            endY = horizonY * 0.55f
        ),
        size = Size(size.width, horizonY * 0.55f)
    )

    // Side & Mode atmosphere rim grading
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                ObsidianNight.copy(alpha = 0.42f),
                modePrimary.copy(alpha = 0.08f),
                Color.Transparent,
                modeSecondary.copy(alpha = 0.14f)
            )
        )
    )

    // Stage floor haze blending photo bottom cleanly under glowing pedestals
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                ObsidianNight.copy(alpha = 0.34f),
                ObsidianNight.copy(alpha = 0.68f)
            ),
            startY = horizonY * 0.85f,
            endY = size.height
        ),
        topLeft = Offset(0f, horizonY * 0.85f),
        size = Size(size.width, size.height - horizonY * 0.85f)
    )

    // Soft ambient rim behind hero so silhouettes pop cleanly against any map background
    val haloCenter = Offset(heroCenterX, heroFloorY - heroHeight * 0.52f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                heroAccent.copy(alpha = 0.30f * glowPulse),
                SpecOpsCyan.copy(alpha = 0.14f * glowPulse),
                Color.Transparent
            ),
            center = haloCenter,
            radius = heroHeight * 0.62f
        ),
        radius = heroHeight * 0.62f,
        center = haloCenter
    )
}

private fun DrawScope.drawEmoteAuraFx(
    character: CharacterSpec,
    weaponSkin: WeaponSkin,
    selectedEmote: EmoteType,
    emoteProgress: Float,
    heroCenterX: Float,
    heroFloorY: Float,
    heroHeight: Float,
    mainPadW: Float,
    mainPadH: Float
) {
    if (emoteProgress <= 0.01f) return
    val auraAlpha = (1f - emoteProgress) * 0.85f
    val auraCol = when (selectedEmote) {
        EmoteType.KAMEHAMEHA -> SpecOpsCyan.copy(alpha = auraAlpha)
        EmoteType.DOMINIO -> Color(0xFF9333EA).copy(alpha = auraAlpha)
        EmoteType.GALOPE -> HealthEmerald.copy(alpha = auraAlpha)
        EmoteType.SALUDO_TACTICO -> TacticalAmber.copy(alpha = auraAlpha)
        EmoteType.SUPER_SAIYAJIN -> CashGold.copy(alpha = auraAlpha)
        EmoteType.FLEX_CHAMPION -> StrikeOrange.copy(alpha = auraAlpha)
        EmoteType.INSPECCION_ARMA -> Color(
            weaponSkin.accentColor[0].coerceAtLeast(0.25f),
            weaponSkin.accentColor[1].coerceAtLeast(0.25f),
            weaponSkin.accentColor[2].coerceAtLeast(0.4f),
            auraAlpha
        )
        EmoteType.BAILE_TACTICO -> Color(0xFFEC4899).copy(alpha = auraAlpha)
        EmoteType.VICTORIA -> Color(
            character.accentColor[0],
            character.accentColor[1],
            character.accentColor[2],
            auraAlpha
        )
    }

    val burstCenter = Offset(heroCenterX, heroFloorY - heroHeight * 0.50f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(auraCol, Color.Transparent),
            center = burstCenter,
            radius = heroHeight * (0.54f + emoteProgress * 0.60f)
        ),
        radius = heroHeight * (0.54f + emoteProgress * 0.60f),
        center = burstCenter
    )
    if (selectedEmote == EmoteType.DOMINIO || selectedEmote == EmoteType.KAMEHAMEHA || selectedEmote == EmoteType.SUPER_SAIYAJIN) {
        drawCircle(
            color = auraCol,
            radius = heroHeight * (0.30f + emoteProgress * 0.44f),
            center = burstCenter,
            style = Stroke(width = 5f)
        )
        drawCircle(
            color = Color.White.copy(alpha = auraAlpha * 0.7f),
            radius = heroHeight * (0.20f + emoteProgress * 0.30f),
            center = burstCenter,
            style = Stroke(width = 2.5f)
        )
    }
    if (selectedEmote == EmoteType.BAILE_TACTICO || selectedEmote == EmoteType.GALOPE) {
        drawOval(
            color = auraCol,
            topLeft = Offset(heroCenterX - mainPadW * (0.65f + emoteProgress * 0.3f), heroFloorY - mainPadH * 0.65f),
            size = Size(mainPadW * (1.3f + emoteProgress * 0.6f), mainPadH * 1.3f),
            style = Stroke(width = 4f)
        )
    }
    if (selectedEmote == EmoteType.SUPER_SAIYAJIN) {
        for (k in 0..7) {
            val ang = k * (PI / 4f) + emoteProgress * 2f
            val r0 = heroHeight * 0.25f
            val r1 = heroHeight * (0.55f + 0.15f * sin(emoteProgress * 12f))
            drawLine(
                color = CashGold.copy(alpha = auraAlpha),
                start = Offset(burstCenter.x + cos(ang).toFloat() * r0, burstCenter.y + sin(ang).toFloat() * r0),
                end = Offset(burstCenter.x + cos(ang).toFloat() * r1, burstCenter.y + sin(ang).toFloat() * r1),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
    if (selectedEmote == EmoteType.VICTORIA || selectedEmote == EmoteType.FLEX_CHAMPION) {
        for (s in 0..5) {
            val ang = s * (PI / 3f) + emoteProgress * 3f
            val dist = heroHeight * (0.30f + emoteProgress * 0.45f)
            drawCircle(
                color = auraCol,
                radius = 5f * (1f - emoteProgress * 0.5f),
                center = Offset(burstCenter.x + cos(ang).toFloat() * dist, burstCenter.y + sin(ang).toFloat() * dist)
            )
        }
    }
}

private fun DrawScope.drawPedestalPad(
    cx: Float,
    cy: Float,
    width: Float,
    height: Float,
    isMainHero: Boolean,
    glowColor: Color,
    pulse: Float
) {
    val topLeft = Offset(cx - width * 0.5f, cy - height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = (if (isMainHero) 0.58f else 0.26f) * pulse),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = width * 0.72f
        ),
        topLeft = Offset(cx - width * 0.7f, cy - height * 0.75f),
        size = Size(width * 1.4f, height * 1.5f)
    )

    drawOval(
        color = if (isMainHero) Color(0xFF0284C7) else Color(0xFF64748B),
        topLeft = Offset(topLeft.x, topLeft.y + height * 0.22f),
        size = Size(width, height)
    )

    drawOval(
        brush = Brush.radialGradient(
            colors = if (isMainHero) {
                listOf(Color.White, LobbyPedestalGlow, glowColor)
            } else {
                listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF94A3B8))
            },
            center = Offset(cx, cy),
            radius = width * 0.52f
        ),
        topLeft = topLeft,
        size = Size(width, height)
    )

    drawOval(
        color = if (isMainHero) Color.White else Color.White.copy(alpha = 0.65f),
        topLeft = topLeft,
        size = Size(width, height),
        style = Stroke(width = if (isMainHero) 3.5f else 2f)
    )

    if (isMainHero) {
        val ay = cy + height * 0.75f
        val chev = Path().apply {
            moveTo(cx - 10f, ay)
            lineTo(cx, ay + 9f)
            lineTo(cx + 10f, ay)
        }
        drawPath(chev, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 3f))
    }
}
