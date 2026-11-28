package com.termicast.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.ui.TermiTab
import com.termicast.app.ui.mainTabs
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiMuted

@Composable
fun TermiBottomNav(
    current: TermiTab?,
    onSelect: (TermiTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(TermiGlassSoft.copy(alpha = 0.96f), TermiBase.copy(alpha = 0.98f))
                )
            )
            .navigationBarsPadding()
    ) {
        GlowLine(accent = TermiCyan.copy(alpha = 0.38f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            mainTabs.forEach { tab ->
                val selected = current == tab
                val tint by animateColorAsState(
                    targetValue = if (selected) TermiCyan else TermiMuted,
                    animationSpec = tween(180),
                    label = "nav-tint-${tab.name}"
                )
                val indicator by animateDpAsState(
                    targetValue = if (selected) 20.dp else 0.dp,
                    animationSpec = tween(220),
                    label = "nav-indicator-${tab.name}"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier
                            .width(indicator)
                            .height(2.dp)
                            .clip(RoundedCornerShape(50))
                            .background(TermiCyan)
                    )
                    Spacer(Modifier.height(5.dp))
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
