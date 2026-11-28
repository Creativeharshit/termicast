package com.termicast.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class TermiTab(
    val label: String,
    val icon: ImageVector,
    val main: Boolean
) {
    TERMINAL("TERMINAL", Icons.Rounded.Terminal, true),
    FILES("FILES", Icons.Rounded.Folder, true),
    QUEUE("QUEUE", Icons.Rounded.QueueMusic, true),
    PLAYER("PLAYER", Icons.Rounded.PlayCircle, true),
    CAST("CAST", Icons.Rounded.Cast, false),
    AI("TERMI AI", Icons.Rounded.SmartToy, false),
    SETTINGS("CONFIG", Icons.Rounded.Settings, false)
}

val mainTabs = listOf(TermiTab.TERMINAL, TermiTab.FILES, TermiTab.QUEUE, TermiTab.PLAYER)
