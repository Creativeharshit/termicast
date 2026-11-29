package com.termicast.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.BuildConfig
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBaseDeep
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boot = remember {
        listOf(
            "INIT  AppGraph / DataStore",
            "LOAD  Cutive Mono / Compose theme",
            "BIND  Media3 ExoPlayer + effects",
            "ARM   cast server / SSDP discovery",
            "MOUNT /system/bin/sh session",
            "READY native UI // no webview"
        )
    }
    var visible by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        boot.indices.forEach { index ->
            delay(190)
            visible = index + 1
        }
    }
    val transition = rememberInfiniteTransition(label = "splash")
    val scan by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash-scan"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(TermiBaseDeep, Color(0xFF07182B), TermiBase, TermiBaseDeep)
                )
            )
            .clickable(onClick = onSkip)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val grid = 42.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color(0x0D22D3EE), Offset(x, 0f), Offset(x, size.height), 1f)
                x += grid
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0x0A3B82F6), Offset(0f, y), Offset(size.width, y), 1f)
                y += grid
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x3322D3EE), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.36f),
                    radius = size.width * 0.85f
                ),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.5f, size.height * 0.36f)
            )
            val scanY = size.height * scan
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, TermiCyan.copy(alpha = 0.35f), Color.Transparent)
                ),
                start = Offset(0f, scanY),
                end = Offset(size.width, scanY),
                strokeWidth = 1.5f
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TermiLogo(size = 98.dp, variant = "blue", animated = true)
            Spacer(Modifier.height(22.dp))
            TypewriterText(
                text = "TERMICAST",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    letterSpacing = 6.sp,
                    shadow = Shadow(TermiCyan.copy(alpha = 0.8f), Offset.Zero, 24f)
                ),
                color = TermiText,
                speedMs = 42
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "NATIVE CAST // MEDIA // SHELL",
                color = TermiCyan,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    letterSpacing = 2.4.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            TermiProgress(value = visible.toFloat() / boot.size.toFloat(), accent = TermiGreen)
            Spacer(Modifier.height(20.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                boot.take(visible).forEachIndexed { index, line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "[${(index + 1).toString().padStart(2, '0')}]",
                            color = TermiGreen.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = line,
                            color = TermiMuted,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.4.sp
                            )
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(active = true, color = TermiGreen)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "OFFLINE-FIRST // GPLv3 // v${BuildConfig.VERSION_NAME}",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp
                    )
                )
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = "TAP TO SKIP",
                color = TermiCyan.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )
            )
        }
    }
}
