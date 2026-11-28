package com.termicast.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBlue
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiPurple
import com.termicast.app.ui.theme.TermiText

@Composable
fun CodeEditorBackground(modifier: Modifier = Modifier) {
    val lines = remember {
        listOf(
            " 1  package com.termicast.app" to TermiPurple,
            " 2  import androidx.compose.runtime.*" to TermiCyan,
            " 3  import androidx.media3.exoplayer.ExoPlayer" to TermiBlue,
            " 4" to TermiMuted,
            " 5  object TermiCast {" to TermiPurple,
            " 6      val server = CastServer(port = 8765)" to TermiText,
            " 7      val terminal = ProotShell(\"alpine\")" to TermiText,
            " 8      val player = ExoPlayer.Builder(ctx).build()" to TermiText,
            " 9      fun cast(media: Media) = server.push(media)" to TermiCyan,
            "10      fun ai(prompt: String) = TermiAi.reply(prompt)" to TermiBlue,
            "11  }" to TermiPurple,
            "12" to TermiMuted,
            "13  // blur-blue glass / cutive mono / native only" to TermiMuted,
            "14  // no webview. no demo data." to TermiMuted,
            "15  fun boot() = sequence {" to TermiPurple,
            "16      yield(\"SYSTEM_READY\")" to TermiCyan,
            "17  }" to TermiPurple
        )
    }
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF02050C),
                        Color(0xFF061426),
                        Color(0xFF030712),
                        Color(0xFF01040A)
                    )
                )
            )
            val grid = 44.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color(0x0A22D3EE), Offset(x, 0f), Offset(x, size.height), 1f)
                x += grid
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0x083B82F6), Offset(0f, y), Offset(size.width, y), 1f)
                y += grid
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x2222D3EE), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.12f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.82f, size.height * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x1AA855F7), Color.Transparent),
                    center = Offset(size.width * 0.08f, size.height * 0.78f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.08f, size.height * 0.78f)
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 96.dp, start = 16.dp, end = 16.dp)
                .alpha(0.24f)
        ) {
            lines.forEach { (line, color) ->
                Text(
                    text = line,
                    color = color,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            TermiBase.copy(alpha = 0.20f),
                            TermiBase.copy(alpha = 0.72f),
                            TermiBase.copy(alpha = 0.96f)
                        )
                    )
                )
        )
    }
}
