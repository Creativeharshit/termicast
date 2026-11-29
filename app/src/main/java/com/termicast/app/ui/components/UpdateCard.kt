package com.termicast.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.data.UpdateInfo
import com.termicast.app.data.UpdateResult
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun UpdateCard(
    result: UpdateResult,
    onOpenUrl: (String) -> Unit,
    onOpenRepo: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (result) {
        is UpdateResult.Newer -> TermiGreen
        is UpdateResult.Current -> TermiCyan
        is UpdateResult.NoRelease -> TermiAmber
        is UpdateResult.Error -> TermiRed
    }
    val icon = when (result) {
        is UpdateResult.Newer -> Icons.Rounded.SystemUpdate
        is UpdateResult.Current -> Icons.Rounded.CheckCircle
        is UpdateResult.NoRelease -> Icons.Rounded.CloudOff
        is UpdateResult.Error -> Icons.Rounded.ErrorOutline
    }
    val headline = when (result) {
        is UpdateResult.Newer -> "UPDATE AVAILABLE"
        is UpdateResult.Current -> "UP TO DATE"
        is UpdateResult.NoRelease -> "NO RELEASE YET"
        is UpdateResult.Error -> "UPDATE CHECK FAILED"
    }
    val info: UpdateInfo? = when (result) {
        is UpdateResult.Newer -> result.info
        is UpdateResult.Current -> result.info
        else -> null
    }
    val message = when (result) {
        is UpdateResult.NoRelease -> result.message
        is UpdateResult.Error -> result.message
        else -> null
    }

    TermiGlassCard(
        accent = accent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = headline,
                    color = accent,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp
                    )
                )
                Text(
                    text = info?.title ?: "GitHub Releases // Creativeharshit/termicast",
                    color = TermiText,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (info != null) {
                TermiPill(
                    text = if (result is UpdateResult.Newer) "NEW" else "LATEST",
                    color = accent,
                    filled = result is UpdateResult.Newer
                )
                Spacer(Modifier.width(5.dp))
            }
            TermiIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Dismiss update card",
                onClick = onDismiss,
                tint = TermiMuted,
                size = 34.dp,
                iconSize = 17.dp
            )
        }

        if (info != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TermiGlassSoft, RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "v${info.version}",
                    color = accent,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp)
                )
                val published = formatPublished(info.publishedAt)
                if (published != null) {
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = published,
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
                val size = formatBytes(info.assetSizeBytes)
                if (size != null) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "APK $size",
                        color = TermiMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                    )
                }
            }
        }

        if (info?.notes?.isNotBlank() == true) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = info.notes,
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                color = TermiMuted,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (result) {
                is UpdateResult.Newer -> {
                    TermiButton(
                        text = if (info?.downloadUrl != null) "Download APK" else "View release",
                        onClick = {
                            onOpenUrl(info?.downloadUrl ?: info?.htmlUrl.orEmpty())
                        },
                        accent = accent,
                        icon = if (info?.downloadUrl != null) Icons.Rounded.Download else Icons.Rounded.OpenInNew,
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Release notes",
                        onClick = { onOpenUrl(info?.htmlUrl.orEmpty()) },
                        accent = TermiCyan,
                        icon = Icons.Rounded.OpenInNew,
                        modifier = Modifier.weight(1f)
                    )
                }
                is UpdateResult.Current -> {
                    TermiButton(
                        text = "View release",
                        onClick = { onOpenUrl(info?.htmlUrl.orEmpty()) },
                        accent = accent,
                        icon = Icons.Rounded.OpenInNew,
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
                is UpdateResult.NoRelease -> {
                    TermiButton(
                        text = "Open repo",
                        onClick = onOpenRepo,
                        accent = accent,
                        icon = Icons.Rounded.OpenInNew,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Retry",
                        onClick = onRetry,
                        accent = TermiCyan,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f)
                    )
                }
                is UpdateResult.Error -> {
                    TermiButton(
                        text = "Retry",
                        onClick = onRetry,
                        accent = accent,
                        icon = Icons.Rounded.Refresh,
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                    TermiButton(
                        text = "Releases",
                        onClick = onOpenRepo,
                        accent = TermiCyan,
                        icon = Icons.Rounded.OpenInNew,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Real GitHub Releases API. No fake update, no auto-install.",
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
        )
    }
}

@Composable
fun UpdateCheckingCard(modifier: Modifier = Modifier) {
    TermiGlassCard(accent = TermiCyan, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = TermiCyan,
                strokeWidth = 1.8.dp
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "CHECKING GITHUB RELEASES",
                    color = TermiText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    )
                )
                Text(
                    text = "api.github.com/repos/Creativeharshit/termicast/releases/latest",
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatPublished(value: String?): String? {
    if (value.isNullOrBlank()) return null
    return runCatching {
        val date = Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate()
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US).format(date)
    }.getOrNull()
}

private fun formatBytes(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
