package com.termicast.app.ui.components

import android.view.LayoutInflater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.termicast.app.AppGraph
import com.termicast.app.R

@Composable
fun VideoSurface(
    modifier: Modifier = Modifier,
    mirror: Boolean = false,
    resizeMode: Int = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    keepScreenOn: Boolean = false,
    onReady: (PlayerView) -> Unit = {}
) {
    val context = LocalContext.current
    val view = remember(context) {
        LayoutInflater.from(context)
            .inflate(R.layout.view_termi_player, null, false) as PlayerView
    }
    LaunchedEffect(view) {
        onReady(view)
    }
    DisposableEffect(view) {
        onDispose {
            view.player = null
            view.keepScreenOn = false
        }
    }
    AndroidView(
        factory = { view },
        update = { playerView ->
            playerView.player = AppGraph.player.player
            playerView.resizeMode = resizeMode
            playerView.keepScreenOn = keepScreenOn
        },
        modifier = modifier.graphicsLayer {
            scaleX = if (mirror) -1f else 1f
        }
    )
}
