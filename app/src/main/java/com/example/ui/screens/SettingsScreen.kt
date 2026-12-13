package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.GraphicsQuality
import com.example.game.model.OrientationMode
import com.example.game.model.PlayerSettings
import com.example.ui.theme.EnemyCrimson
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthEmerald
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.SpecOpsCyan
import com.example.ui.theme.StrikeOrange
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    onSensitivityChange: (Float) -> Unit,
    onAutoFireChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onFovChange: (Float) -> Unit,
    onCrosshairColorChange: (Int) -> Unit,
    onShowFpsChange: (Boolean) -> Unit,
    onGraphicsQualityChange: (GraphicsQuality) -> Unit,
    onOrientationModeChange: (OrientationMode) -> Unit,
    onBack: () -> Unit
) {
    val crosshairPalette = listOf(
        HealthEmerald to "Verde CS",
        SpecOpsCyan to "Cian Strike",
        TacticalAmber to "Ámbar",
        EnemyCrimson to "Rojo"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianNight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(GunmetalSurface)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.btn_settings),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Graphics Quality (120 FPS Turbo up to Ultra HD 4K)
            Surface(
                color = GunmetalSurface,
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rendimiento y Gráficos 3D", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "${(settings.graphicsQuality.resolutionScale * 100).toInt()}% • ${settings.graphicsQuality.textureSize}px",
                            style = MaterialTheme.typography.labelSmall,
                            color = SpecOpsCyan
                        )
                    }
                    Text(
                        text = settings.graphicsQuality.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GraphicsQuality.entries.forEach { quality ->
                            val selected = settings.graphicsQuality == quality
                            val accent = if (quality == GraphicsQuality.HD_4K) SpecOpsCyan else StrikeOrange
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onGraphicsQualityChange(quality) }
                                    .testTag("quality_${quality.name.lowercase()}"),
                                color = if (selected) accent.copy(alpha = 0.22f) else ObsidianNight,
                                border = BorderStroke(1.dp, if (selected) accent else GunmetalBorder)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = quality.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) accent else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Orientation Mode (Horizontal / Auto)
            Surface(
                color = GunmetalSurface,
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Orientación de Pantalla", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrientationMode.entries.forEach { mode ->
                            val selected = settings.orientationMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onOrientationModeChange(mode) },
                                color = if (selected) SpecOpsCyan.copy(alpha = 0.2f) else ObsidianNight,
                                border = BorderStroke(1.dp, if (selected) SpecOpsCyan else GunmetalBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) SpecOpsCyan else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingSliderCard(
                title = "Sensibilidad de Cámara",
                valueLabel = String.format("%.2fx", settings.lookSensitivity),
                value = settings.lookSensitivity,
                range = 0.3f..2.5f,
                onValueChange = onSensitivityChange
            )

            SettingSliderCard(
                title = "Campo de Visión (FOV)",
                valueLabel = "${settings.fov.toInt()}°",
                value = settings.fov,
                range = 60f..90f,
                onValueChange = onFovChange
            )

            SettingSliderCard(
                title = "Volumen de Efectos",
                valueLabel = "${(settings.soundVolume * 100).toInt()}%",
                value = settings.soundVolume,
                range = 0f..1f,
                onValueChange = onVolumeChange
            )

            SettingSwitchCard(
                title = "Disparo Automático",
                subtitle = "Dispara automáticamente al apuntar directo a un enemigo (estilo COD Mobile)",
                checked = settings.autoFire,
                onCheckedChange = onAutoFireChange,
                testTag = "settings_autofire_switch"
            )

            SettingSwitchCard(
                title = "Mostrar FPS en Pantalla",
                subtitle = "Muestra el rendimiento 3D en tiempo real en la esquina superior",
                checked = settings.showFps,
                onCheckedChange = onShowFpsChange,
                testTag = "settings_fps_switch"
            )

            Surface(
                color = GunmetalSurface,
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Color de Mira (Crosshair)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        crosshairPalette.forEachIndexed { idx, (col, label) ->
                            val selected = settings.crosshairColorIndex == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onCrosshairColorChange(idx) }
                                    .padding(vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color.White else GunmetalBorder,
                                            shape = CircleShape
                                        )
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else TextSecondary,
                                    modifier = Modifier.padding(top = 4.dp)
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
private fun SettingSliderCard(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Surface(
        color = GunmetalSurface,
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(text = valueLabel, style = MaterialTheme.typography.titleMedium, color = SpecOpsCyan)
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = StrikeOrange, activeTrackColor = StrikeOrange)
            )
        }
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        color = GunmetalSurface,
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag),
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StrikeOrange)
            )
        }
    }
}
