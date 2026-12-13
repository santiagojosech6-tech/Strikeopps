package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.CharacterPortraitRepository
import com.example.game.model.CharacterSpec
import com.example.ui.theme.ObsidianNight

@Composable
fun CharacterPortrait(
    character: CharacterSpec,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val loader = remember(context) { CharacterPortraitRepository.imageLoader(context) }
    var resolvedUrl by remember(character.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(character.id) {
        resolvedUrl = CharacterPortraitRepository.getPortraitUrl(character.id)
    }

    val accent = Color(character.accentColor[0], character.accentColor[1], character.accentColor[2])

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.42f), ObsidianNight.copy(alpha = 0.94f))
                )
            )
    ) {
        // Immediate high-res bundled PNG portrait (offline-ready, zero stick figures)
        Image(
            painter = painterResource(id = character.id.lobbySpriteResId()),
            contentDescription = character.name,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )

        if (!resolvedUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(resolvedUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = loader,
                contentDescription = character.name,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
