package com.termicast.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.data.UpdateInfo
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiText

@Composable
fun UpdateCard(
    info: UpdateInfo,
    onDownload: () -> Unit,
    onOpenRepo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    TermiGlassCard(
        accent = TermiGreen,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = TermiGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = info.title.ifBlank { "Update available" },
                    color = TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "NEW VERSION ${info.version}",
                    color = TermiGreen,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 7.sp,
                        letterSpacing = 0.7.sp
                    )
                )
            }
            TermiPill(text = "UPDATE", color = TermiGreen, filled = true)
            Spacer(Modifier.width(6.dp))
            TermiIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Dismiss update",
                onClick = onDismiss,
                tint = TermiMuted,
                size = 26.dp,
                iconSize = 13.dp
            )
        }

        if (info.notes.isNotBlank()) {
            Spacer(Modifier.height(7.dp))
            GlowLine(accent = TermiGreen.copy(alpha = 0.3f))
            Spacer(Modifier.height(7.dp))
            Text(
                text = info.notes,
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.5.sp,
                    lineHeight = 11.sp
                ),
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(9.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TermiButton(
                text = if (info.downloadUrl != null) "Download APK" else "View release",
                onClick = onDownload,
                accent = TermiGreen,
                icon = if (info.downloadUrl != null) Icons.Rounded.Download else Icons.Rounded.OpenInNew,
                filled = true,
                modifier = Modifier.weight(1f)
            )
            TermiButton(
                text = "Repo",
                onClick = onOpenRepo,
                accent = TermiCyan,
                icon = Icons.Rounded.OpenInNew,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(5.dp))
        Text(
            text = "Real GitHub Releases check. No fake update. No auto-install.",
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, lineHeight = 9.sp)
        )
    }
}
