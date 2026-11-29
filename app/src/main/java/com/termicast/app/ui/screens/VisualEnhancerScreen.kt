package com.termicast.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.ui.AspectRatioFrameLayout
import com.termicast.app.AppGraph
import com.termicast.app.player.PlayerUiState
import com.termicast.app.ui.components.TermiButton
import com.termicast.app.ui.components.TermiChip
import com.termicast.app.ui.components.TermiPill
import com.termicast.app.ui.components.TermiScreenTitle
import com.termicast.app.ui.components.VideoSurface
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiBlue
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiText

private data class VisualPreset(
    val id: String,
    val name: String,
    val tag: String,
    val description: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val tint: Float,
    val accent: Color
)

private val visualPresets = listOf(
    VisualPreset("original", "ORIGINAL", "REF", "Neutral source", 100f, 100f, 100f, 0f, TermiMuted),
    VisualPreset("hdr", "HDR", "POP", "Bright highlights, deep contrast", 114f, 118f, 112f, 0f, TermiCyan),
    VisualPreset("clear", "CLEAR", "DETAIL", "Crisp edges, balanced colour", 108f, 112f, 104f, 0f, TermiGreen),
    VisualPreset("ultra", "ULTRA CLEAR", "MAX", "Maximum local contrast", 118f, 126f, 110f, 0f, TermiBlue),
    VisualPreset("arctic", "ARCTIC BLUE", "COOL", "Cool highlights, icy shadow", 104f, 110f, 108f, -26f, TermiCyan),
    VisualPreset("warm", "WARM GLOW", "WARM", "Sunset warmth, soft contrast", 112f, 104f, 108f, 18f, TermiAmber),
    VisualPreset("cinematic", "CINEMATIC", "FILM", "Teal shadows, film contrast", 94f, 118f, 92f, -8f, TermiPurple)
)

@Composable
fun VisualEnhancerScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasVideo = state.current?.isVideo == true
    var demo by remember { mutableStateOf(!hasVideo) }
    var selectedId by remember { mutableStateOf("original") }
    var comparing by remember { mutableStateOf(false) }
    val selected = visualPresets.firstOrNull { it.id == selectedId } ?: visualPresets.first()
    val original = visualPresets.first()

    fun applyPreset(preset: VisualPreset) {
        if (demo) return
        AppGraph.player.setBrightness(preset.brightness)
        AppGraph.player.setContrast(preset.contrast)
        AppGraph.player.setSaturation(preset.saturation)
        AppGraph.player.setNightTint(preset.tint)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        TermiScreenTitle(
            title = "Visual Enhancer",
            subtitle = "LIVE PREVIEW // 7 PRESETS",
            icon = Icons.Rounded.AutoAwesome,
            accent = TermiPurple,
            onBack = onBack,
            actions = {
                TermiChip(
                    text = "LIVE",
                    selected = !demo,
                    onClick = {
                        if (hasVideo) {
                            demo = false
                            applyPreset(selected)
                        } else {
                            onSnackbar("No video loaded. Procedural DEMO frame active.")
                        }
                    },
                    accent = TermiCyan
                )
                TermiChip(
                    text = "DEMO",
                    selected = demo,
                    onClick = { demo = true },
                    accent = TermiAmber
                )
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(15.dp))
                .background(Color.Black)
                .border(1.dp, selected.accent.copy(alpha = 0.45f), RoundedCornerShape(15.dp))
                .pointerInput(selected.id, demo) {
                    detectTapGestures(
                        onPress = {
                            comparing = true
                            if (!demo) applyPreset(original)
                            tryAwaitRelease()
                            comparing = false
                            if (!demo) applyPreset(selected)
                        }
                    )
                }
        ) {
            if (demo) {
                DemoFrame(preset = if (comparing) original else selected, modifier = Modifier.fillMaxSize())
            } else {
                VideoSurface(
                    modifier = Modifier.fillMaxSize(),
                    mirror = state.mirror,
                    resizeMode = when (state.aspectRatio) {
                        "Fill" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        "Stretch" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TermiPill(
                    text = if (demo) "DEMO FRAME" else "LIVE VIDEO",
                    color = if (demo) TermiAmber else TermiGreen,
                    filled = true
                )
                Spacer(Modifier.width(5.dp))
                TermiPill(
                    text = if (comparing) "ORIGINAL" else selected.name,
                    color = selected.accent
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(9.dp)
            ) {
                Text(
                    text = if (demo) "PROCEDURAL // NOT MEDIA" else "CURRENT VIDEO // REAL EFFECTS",
                    color = if (demo) TermiAmber else TermiGreen,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    )
                )
                Text(
                    text = "HOLD PREVIEW TO COMPARE ORIGINAL",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (demo) "DEMO MODE // effects are not applied to player" else "LIVE MODE // effects apply immediately",
                color = if (demo) TermiAmber else TermiGreen,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.6.sp
                ),
                modifier = Modifier.weight(1f)
            )
            TermiButton(
                text = "Reset",
                onClick = {
                    selectedId = "original"
                    if (!demo) applyPreset(original)
                },
                accent = TermiMuted,
                icon = Icons.Rounded.Replay
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visualPresets, key = { it.id }) { preset ->
                val active = preset.id == selectedId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    preset.accent.copy(alpha = if (active) 0.22f else 0.08f),
                                    TermiGlassSoft
                                )
                            )
                        )
                        .border(
                            1.dp,
                            if (active) preset.accent.copy(alpha = 0.65f) else TermiMuted.copy(alpha = 0.14f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            selectedId = preset.id
                            if (!demo) applyPreset(preset)
                        }
                        .padding(9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = preset.name,
                            color = if (active) preset.accent else TermiText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = preset.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Text(
                        text = preset.tag,
                        color = preset.accent.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 1.sp
                        )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = preset.description,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        TermiButton(
            text = if (demo) "Close demo" else "Apply & close",
            onClick = {
                if (!demo) applyPreset(selected)
                onBack()
            },
            accent = selected.accent,
            filled = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun DemoFrame(
    preset: VisualPreset,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(TermiBaseDeep)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF01040A),
                        preset.accent.copy(alpha = 0.16f),
                        Color(0xFF07101E),
                        Color(0xFF01040A)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(preset.accent.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(w * 0.72f, h * 0.27f),
                    radius = w * 0.34f
                ),
                radius = w * 0.34f,
                center = Offset(w * 0.72f, h * 0.27f)
            )
            drawCircle(
                color = preset.accent.copy(alpha = 0.8f),
                radius = h * 0.075f,
                center = Offset(w * 0.72f, h * 0.29f)
            )
            val far = Path().apply {
                moveTo(0f, h * 0.68f)
                lineTo(w * 0.18f, h * 0.47f)
                lineTo(w * 0.33f, h * 0.63f)
                lineTo(w * 0.48f, h * 0.39f)
                lineTo(w * 0.66f, h * 0.64f)
                lineTo(w * 0.82f, h * 0.49f)
                lineTo(w, h * 0.67f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(far, Color(0xFF071426).copy(alpha = 0.9f))
            val near = Path().apply {
                moveTo(0f, h * 0.79f)
                lineTo(w * 0.22f, h * 0.61f)
                lineTo(w * 0.39f, h * 0.77f)
                lineTo(w * 0.59f, h * 0.56f)
                lineTo(w * 0.79f, h * 0.78f)
                lineTo(w, h * 0.62f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(near, Color(0xFF030A14))
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, preset.accent.copy(alpha = 0.12f), Color.Transparent)
                ),
                topLeft = Offset(0f, h * 0.58f),
                size = androidx.compose.ui.geometry.Size(w, h * 0.42f)
            )
            var y = h * 0.66f
            var gap = h * 0.03f
            while (y < h) {
                drawLine(
                    color = preset.accent.copy(alpha = 0.10f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += gap
                gap *= 1.18f
            }
            var x = -w
            while (x < w * 2f) {
                drawLine(
                    color = preset.accent.copy(alpha = 0.07f),
                    start = Offset(w * 0.5f, h * 0.62f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += w * 0.16f
            }
            var scan = 0f
            while (scan < h) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(0f, scan),
                    end = Offset(w, scan),
                    strokeWidth = 1f
                )
                scan += 3f
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DEMO FRAME",
                color = TermiText.copy(alpha = 0.9f),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 22.sp,
                    letterSpacing = 4.sp
                )
            )
            Text(
                text = "PROCEDURAL // NOT MEDIA",
                color = TermiAmber,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp
                )
            )
        }
        Text(
            text = preset.tag,
            color = preset.accent,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                letterSpacing = 1.2.sp
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(9.dp)
        )
    }
}
