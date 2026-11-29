package com.termicast.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.ui.theme.TermiAmber
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiRed
import com.termicast.app.ui.theme.TermiText

/**
 * Shown inside the Terminal after a real five-second, lifecycle-aware delay.
 * The statuses are read from Android, not hardcoded.
 */
@Composable
fun TerminalPermissionCard(
    mediaGranted: Boolean,
    notificationsGranted: Boolean,
    multicastGranted: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    TermiGlassCard(
        accent = if (mediaGranted) TermiGreen else TermiAmber,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (mediaGranted) TermiGreen else TermiAmber,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = if (mediaGranted) "PERMISSIONS // NOTIFICATIONS" else "PERMISSIONS // MEDIA ACCESS",
                color = TermiText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp
                )
            )
            Spacer(Modifier.weight(1f))
            TermiPill(
                text = if (mediaGranted) "PARTIAL" else "REQUIRED",
                color = if (mediaGranted) TermiAmber else TermiRed,
                filled = !mediaGranted
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = "TermiCast apni MediaStore library, real thumbnails aur safe background playback ke liye permission maangta hai. " +
                "Koi media upload nahi hota; sab kuch device par rehta hai.",
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 15.sp)
        )
        Spacer(Modifier.height(7.dp))
        PermissionRow("media library", mediaGranted, Icons.Rounded.Folder)
        PermissionRow("notifications", notificationsGranted, Icons.Rounded.Notifications)
        PermissionRow("multicast discovery", multicastGranted, Icons.Rounded.Wifi)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TermiButton(
                text = if (mediaGranted) "Allow notifications" else "Allow access",
                onClick = onRequest,
                accent = TermiGreen,
                filled = true,
                modifier = Modifier.weight(1f)
            )
            TermiButton(
                text = "App settings",
                onClick = onOpenSettings,
                accent = TermiCyan,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(5.dp))
        TermiButton(
            text = "Not now",
            onClick = onDismiss,
            accent = TermiMuted,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Files tab kabhi bhi permission dobara maang sakta hai. Denied hone par app demo files nahi dikhata.",
            color = TermiMuted.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 13.sp)
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) TermiGreen else TermiRed,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (granted) "GRANTED" else "DENIED",
            color = if (granted) TermiGreen else TermiRed,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.5.sp)
        )
    }
}
