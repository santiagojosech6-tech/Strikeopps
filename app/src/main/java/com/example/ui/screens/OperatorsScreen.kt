package com.example.ui.screens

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.AnimePower
import com.example.game.model.CharacterCategory
import com.example.game.model.CharacterId
import com.example.game.model.CharacterRoster
import com.example.game.model.CharacterSpec
import com.example.game.model.HeadgearStyle
import com.example.game.model.PlayerSettings
import com.example.ui.components.CharacterPortrait
import com.example.ui.components.isWaistUpCutout
import com.example.ui.components.lobbySpriteResId
import com.example.ui.theme.CashGold
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun OperatorsScreen(
    settings: PlayerSettings,
    onSelectCharacter: (CharacterId) -> Unit,
    onPreviewVoice: (CharacterId) -> Unit = onSelectCharacter,
    onBack: () -> Unit
) {
    var filterCategory by remember { mutableStateOf<CharacterCategory?>(null) }
    val filtered = remember(filterCategory) {
        if (filterCategory == null) CharacterRoster.all
        else CharacterRoster.all.filter { it.category == filterCategory }
    }
    val activeCharacter = remember(settings.selectedCharacter) {
        CharacterRoster.byId(settings.selectedCharacter)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F1A), ObsidianNight)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 1120.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(GunmetalSurface)
                        .border(1.dp, GunmetalBorder, MaterialTheme.shapes.medium)
                        .testTag("operators_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.btn_characters),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${CharacterRoster.all.size} Personajes • Voces reales y Poderes Anime",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Active character pill in header
                Surface(
                    color = SpecOpsCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SpecOpsCyan.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.RecordVoiceOver,
                            contentDescription = null,
                            tint = SpecOpsCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = activeCharacter.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = SpecOpsCyan,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left: Hero Stage
                        OperatorHeroStage(
                            character = activeCharacter,
                            onPreviewVoice = { onPreviewVoice(activeCharacter.id) },
                            onSelectConfirm = { onSelectCharacter(activeCharacter.id) },
                            modifier = Modifier
                                .weight(0.41f)
                                .fillMaxHeight()
                        )
                        // Right: Category Filters + Character Roster Grid
                        Column(
                            modifier = Modifier
                                .weight(0.59f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryFilterRow(
                                activeCategory = filterCategory,
                                onSelectCategory = { filterCategory = it }
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 188.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("operators_grid"),
                                contentPadding = PaddingValues(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filtered, key = { it.id.name }) { charSpec ->
                                    val selected = settings.selectedCharacter == charSpec.id
                                    CharacterCard(
                                        character = charSpec,
                                        selected = selected,
                                        onSelect = { onSelectCharacter(charSpec.id) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OperatorCompactHeroBanner(
                            character = activeCharacter,
                            onPreviewVoice = { onPreviewVoice(activeCharacter.id) }
                        )
                        CategoryFilterRow(
                            activeCategory = filterCategory,
                            onSelectCategory = { filterCategory = it }
                        )
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 230.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("operators_grid"),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filtered, key = { it.id.name }) { charSpec ->
                                val selected = settings.selectedCharacter == charSpec.id
                                CharacterCard(
                                    character = charSpec,
                                    selected = selected,
                                    onSelect = { onSelectCharacter(charSpec.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterRow(
    activeCategory: CharacterCategory?,
    onSelectCategory: (CharacterCategory?) -> Unit
) {
    val tabs = listOf(
        null to "TODOS",
        CharacterCategory.VENEZUELA to "VENEZUELA",
        CharacterCategory.ANIME to "ANIME",
        CharacterCategory.LEYENDAS to "LEYENDAS",
        CharacterCategory.TACTICO to "TÁCTICO"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        tabs.forEach { (cat, label) ->
            val active = activeCategory == cat
            val tabColor = when (cat) {
                CharacterCategory.VENEZUELA -> CashGold
                CharacterCategory.ANIME -> Color(0xFFEC4899)
                CharacterCategory.LEYENDAS -> Color(0xFF10B981)
                CharacterCategory.TACTICO -> SpecOpsCyan
                null -> StrikeOrange
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectCategory(cat) },
                color = if (active) tabColor.copy(alpha = 0.22f) else GunmetalSurface,
                border = BorderStroke(1.dp, if (active) tabColor else GunmetalBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (active) tabColor else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun OperatorHeroStage(
    character: CharacterSpec,
    onPreviewVoice: () -> Unit,
    onSelectConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = categoryAccent(character.category)
    val power = character.recommendedPower()
    val pulseTransition = rememberInfiniteTransition(label = "hero_aura")
    val auraAlpha by pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "aura_alpha"
    )

    Surface(
        modifier = modifier,
        color = GunmetalSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.4.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.24f * auraAlpha),
                            Color(0xFF0A101B)
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Badges Top
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, accent),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = character.originTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        color = Color(power.colorR, power.colorG, power.colorB).copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color(power.colorR, power.colorG, power.colorB).copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color(power.colorR, power.colorG, power.colorB),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = power.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Full-body Character PNG Cutout + Glowing Pedestal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(26.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accent.copy(alpha = auraAlpha),
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(0f, size.height * 0.2f),
                            size = Size(size.width, size.height * 0.8f)
                        )
                    }
                    Image(
                        painter = painterResource(id = character.id.lobbySpriteResId()),
                        contentDescription = character.name,
                        contentScale = ContentScale.Fit,
                        alignment = if (character.id.isWaistUpCutout()) Alignment.BottomCenter else Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp)
                    )
                }

                // Name, Voice Quote & Action Buttons
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column {
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = character.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = SpecOpsCyan,
                            maxLines = 1
                        )
                    }

                    Surface(
                        color = ObsidianNight.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, GunmetalBorder),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "“${character.voiceLine}”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPreviewVoice() }
                                .testTag("operators_preview_voice_button"),
                            color = accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Probar voz real",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "PROBAR VOZ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = onSelectConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SpecOpsCyan,
                                contentColor = ObsidianNight
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "ACTIVO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OperatorCompactHeroBanner(
    character: CharacterSpec,
    onPreviewVoice: () -> Unit
) {
    val accent = categoryAccent(character.category)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = GunmetalSurface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = character.id.lobbySpriteResId()),
                    contentDescription = character.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(2.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "${character.originTag} • ${character.name}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "“${character.voiceLine}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onPreviewVoice,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, CircleShape)
                    .testTag("operators_preview_voice_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Probar voz real",
                    tint = accent
                )
            }
        }
    }
}

@Composable
private fun CharacterCard(
    character: CharacterSpec,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val accent = categoryAccent(character.category)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelect() }
            .testTag("character_card_${character.id.name.lowercase()}"),
        color = if (selected) GunmetalElevated else GunmetalSurface,
        border = BorderStroke(
            width = if (selected) 1.7.dp else 1.dp,
            color = if (selected) SpecOpsCyan else GunmetalBorder
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), ObsidianNight)
                        )
                    )
                    .border(1.dp, if (selected) SpecOpsCyan else accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            ) {
                CharacterPortrait(
                    character = character,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = character.originTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Seleccionado",
                            tint = SpecOpsCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = character.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = SpecOpsCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = character.quote,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun categoryAccent(cat: CharacterCategory): Color = when (cat) {
    CharacterCategory.VENEZUELA -> CashGold
    CharacterCategory.ANIME -> Color(0xFFEC4899)
    CharacterCategory.LEYENDAS -> Color(0xFF10B981)
    CharacterCategory.TACTICO -> SpecOpsCyan
}

private fun CharacterSpec.recommendedPower(): AnimePower = when (id) {
    CharacterId.GOJO, CharacterId.BOLIVAR -> AnimePower.VACIO_PURPURA
    CharacterId.SUKUNA, CharacterId.CHAVEZ, CharacterId.ETHAN_ZERO -> AnimePower.SANTUARIO_MALDITO
    CharacterId.GOKU, CharacterId.MADURO, CharacterId.NARUTO -> AnimePower.KAMEHAMEHA
    CharacterId.VEGETA, CharacterId.GHOST_OPS, CharacterId.LUFFY -> AnimePower.SUPER_SAIYAJIN
    CharacterId.GOLD_SHIP, CharacterId.TOKAI_TEIO, CharacterId.MAMBO_UMA,
    CharacterId.YULIMAR, CharacterId.VIPER_OPS, CharacterId.RONALDO, CharacterId.MESSI -> AnimePower.TURBO_UMAMUSUME
}

@Composable
fun CharacterAvatarPreview(character: CharacterSpec, modifier: Modifier = Modifier) {
    val skin = Color(character.skinColor[0], character.skinColor[1], character.skinColor[2])
    val outfit = Color(character.outfitColor[0], character.outfitColor[1], character.outfitColor[2])
    val accent = Color(character.accentColor[0], character.accentColor[1], character.accentColor[2])
    val hairHat = Color(character.hairOrHatColor[0], character.hairOrHatColor[1], character.hairOrHatColor[2])
    val visor = Color(character.visorColor[0], character.visorColor[1], character.visorColor[2])

    Canvas(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianNight.copy(alpha = 0.85f))
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        drawRoundRect(
            color = outfit,
            topLeft = Offset(cx - w * 0.34f, h * 0.56f),
            size = Size(w * 0.68f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        drawRoundRect(
            color = accent,
            topLeft = Offset(cx - w * 0.32f, h * 0.66f),
            size = Size(w * 0.64f, h * 0.11f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(
            color = skin,
            radius = w * 0.19f,
            center = Offset(cx, h * 0.40f)
        )

        when (character.headgear) {
            HeadgearStyle.BERET -> {
                drawRoundRect(
                    color = hairHat,
                    topLeft = Offset(cx - w * 0.21f, h * 0.17f),
                    size = Size(w * 0.46f, h * 0.16f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawCircle(color = accent, radius = w * 0.035f, center = Offset(cx - w * 0.05f, h * 0.24f))
            }
            HeadgearStyle.MUSTACHE_CAP -> {
                drawCircle(color = hairHat, radius = w * 0.19f, center = Offset(cx, h * 0.28f))
                drawRoundRect(
                    color = hairHat,
                    topLeft = Offset(cx - w * 0.16f, h * 0.25f),
                    size = Size(w * 0.38f, h * 0.07f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFF1A1A1D),
                    topLeft = Offset(cx - w * 0.12f, h * 0.44f),
                    size = Size(w * 0.24f, h * 0.06f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            HeadgearStyle.BICORNE -> {
                val bicorne = Path().apply {
                    moveTo(cx - w * 0.34f, h * 0.30f)
                    quadraticTo(cx, h * 0.05f, cx + w * 0.34f, h * 0.30f)
                    close()
                }
                drawPath(bicorne, color = hairHat)
                drawCircle(color = accent, radius = w * 0.05f, center = Offset(cx, h * 0.20f))
                drawCircle(color = accent, radius = w * 0.08f, center = Offset(cx - w * 0.28f, h * 0.58f))
                drawCircle(color = accent, radius = w * 0.08f, center = Offset(cx + w * 0.28f, h * 0.58f))
            }
            HeadgearStyle.VISOR_SPORT, HeadgearStyle.HELMET_SPECOPS -> {
                drawCircle(color = hairHat, radius = w * 0.21f, center = Offset(cx, h * 0.30f))
                drawRoundRect(
                    color = visor,
                    topLeft = Offset(cx - w * 0.16f, h * 0.35f),
                    size = Size(w * 0.32f, h * 0.10f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
            HeadgearStyle.BLINDFOLD_WHITE_HAIR -> {
                val crown = Path().apply {
                    moveTo(cx - w * 0.22f, h * 0.32f)
                    lineTo(cx - w * 0.16f, h * 0.10f)
                    lineTo(cx - w * 0.04f, h * 0.19f)
                    lineTo(cx + w * 0.02f, h * 0.06f)
                    lineTo(cx + w * 0.12f, h * 0.18f)
                    lineTo(cx + w * 0.22f, h * 0.12f)
                    lineTo(cx + w * 0.22f, h * 0.32f)
                    close()
                }
                drawPath(crown, color = hairHat)
                drawRoundRect(
                    color = Color(0xFF0C0E14),
                    topLeft = Offset(cx - w * 0.20f, h * 0.33f),
                    size = Size(w * 0.40f, h * 0.12f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            HeadgearStyle.SPIKY_MARKINGS -> {
                val hair = Path().apply {
                    moveTo(cx - w * 0.20f, h * 0.32f)
                    lineTo(cx - w * 0.14f, h * 0.13f)
                    lineTo(cx, h * 0.18f)
                    lineTo(cx + w * 0.14f, h * 0.11f)
                    lineTo(cx + w * 0.20f, h * 0.32f)
                    close()
                }
                drawPath(hair, color = hairHat)
                drawRoundRect(color = Color(0xFF141418), topLeft = Offset(cx - w * 0.11f, h * 0.38f), size = Size(3.5f, 9f), cornerRadius = CornerRadius(2f, 2f))
                drawRoundRect(color = Color(0xFF141418), topLeft = Offset(cx + w * 0.08f, h * 0.38f), size = Size(3.5f, 9f), cornerRadius = CornerRadius(2f, 2f))
            }
            HeadgearStyle.HORSE_EARS_CAP, HeadgearStyle.HORSE_EARS_RIBBON -> {
                drawCircle(color = hairHat, radius = w * 0.19f, center = Offset(cx, h * 0.30f))
                val earL = Path().apply {
                    moveTo(cx - w * 0.15f, h * 0.25f)
                    lineTo(cx - w * 0.12f, h * 0.05f)
                    lineTo(cx - w * 0.04f, h * 0.22f)
                    close()
                }
                val earR = Path().apply {
                    moveTo(cx + w * 0.04f, h * 0.22f)
                    lineTo(cx + w * 0.12f, h * 0.05f)
                    lineTo(cx + w * 0.15f, h * 0.25f)
                    close()
                }
                drawPath(earL, color = hairHat)
                drawPath(earR, color = hairHat)
                drawCircle(color = accent, radius = w * 0.05f, center = Offset(cx + w * 0.12f, h * 0.18f))
            }
            HeadgearStyle.SPIKY_HAIR_GI, HeadgearStyle.SPIKY_SAIYAN_ARMOR -> {
                val saiyanHair = Path().apply {
                    moveTo(cx - w * 0.22f, h * 0.33f)
                    lineTo(cx - w * 0.28f, h * 0.15f)
                    lineTo(cx - w * 0.11f, h * 0.19f)
                    lineTo(cx, h * 0.04f)
                    lineTo(cx + w * 0.11f, h * 0.19f)
                    lineTo(cx + w * 0.28f, h * 0.15f)
                    lineTo(cx + w * 0.22f, h * 0.33f)
                    close()
                }
                drawPath(saiyanHair, color = hairHat)
                if (character.headgear == HeadgearStyle.SPIKY_SAIYAN_ARMOR) {
                    drawRoundRect(color = Color.White, topLeft = Offset(cx - w * 0.39f, h * 0.54f), size = Size(w * 0.18f, h * 0.12f), cornerRadius = CornerRadius(6f, 6f))
                    drawRoundRect(color = Color.White, topLeft = Offset(cx + w * 0.21f, h * 0.54f), size = Size(w * 0.18f, h * 0.12f), cornerRadius = CornerRadius(6f, 6f))
                }
            }
            HeadgearStyle.NINJA_HEADBAND -> {
                val hair = Path().apply {
                    moveTo(cx - w * 0.22f, h * 0.30f)
                    lineTo(cx - w * 0.18f, h * 0.09f)
                    lineTo(cx, h * 0.05f)
                    lineTo(cx + w * 0.18f, h * 0.09f)
                    lineTo(cx + w * 0.22f, h * 0.30f)
                    close()
                }
                drawPath(hair, color = hairHat)
                drawRoundRect(color = Color(0xFF1E293B), topLeft = Offset(cx - w * 0.20f, h * 0.27f), size = Size(w * 0.40f, h * 0.09f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFFCBD5E1), topLeft = Offset(cx - w * 0.11f, h * 0.28f), size = Size(w * 0.22f, h * 0.07f), cornerRadius = CornerRadius(3f, 3f))
            }
            HeadgearStyle.STRAW_HAT -> {
                drawRoundRect(color = hairHat, topLeft = Offset(cx - w * 0.35f, h * 0.24f), size = Size(w * 0.70f, h * 0.08f), cornerRadius = CornerRadius(12f, 12f))
                drawCircle(color = hairHat, radius = w * 0.19f, center = Offset(cx, h * 0.21f))
                drawRoundRect(color = Color(0xFFDC2626), topLeft = Offset(cx - w * 0.19f, h * 0.21f), size = Size(w * 0.38f, h * 0.05f), cornerRadius = CornerRadius(3f, 3f))
            }
            HeadgearStyle.SOCCER_JERSEY -> {
                drawCircle(color = hairHat, radius = w * 0.19f, center = Offset(cx, h * 0.28f))
                drawCircle(color = accent, radius = w * 0.05f, center = Offset(cx - w * 0.14f, h * 0.68f))
            }
            HeadgearStyle.CYBER_HOOD -> {
                drawCircle(color = hairHat, radius = w * 0.23f, center = Offset(cx, h * 0.30f))
                drawRoundRect(color = visor, topLeft = Offset(cx - w * 0.16f, h * 0.35f), size = Size(w * 0.32f, h * 0.10f), cornerRadius = CornerRadius(8f, 8f))
            }
        }
    }
}
