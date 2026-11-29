package com.termicast.app.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.termicast.app.ui.theme.TermiBase
import com.termicast.app.ui.theme.TermiBlue
import com.termicast.app.ui.theme.TermiCyan
import com.termicast.app.ui.theme.TermiGlass
import com.termicast.app.ui.theme.TermiGlassSoft
import com.termicast.app.ui.theme.TermiGreen
import com.termicast.app.ui.theme.TermiMuted
import com.termicast.app.ui.theme.TermiText
import kotlinx.coroutines.delay

@Composable
fun TermiGlassCard(
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val base = modifier
        .clip(shape)
        .background(Brush.linearGradient(listOf(TermiGlass, TermiGlassSoft)))
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accent.copy(alpha = 0.52f),
                    TermiBlue.copy(alpha = 0.16f),
                    Color.Transparent
                )
            ),
            shape = shape
        )
    val interactive = if (onClick != null) base.clickable { onClick() } else base
    Column(
        modifier = interactive.padding(contentPadding),
        content = content
    )
}

@Composable
fun TermiPill(
    text: String,
    color: Color = TermiCyan,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = if (filled) 1f else 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) TermiBase else color,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.8.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun TermiIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TermiText,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(TermiGlassSoft)
            .border(1.dp, tint.copy(alpha = 0.22f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun TermiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    filled: Boolean = false
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (enabled) accent.copy(alpha = if (filled) 1f else 0.52f) else TermiMuted.copy(alpha = 0.25f)
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (filled) accent else accent.copy(alpha = 0.12f),
            contentColor = if (filled) TermiBase else accent,
            disabledContainerColor = TermiGlassSoft,
            disabledContentColor = TermiMuted.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                letterSpacing = 0.9.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun SectionLabel(
    index: String,
    title: String,
    accent: Color = TermiCyan,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = index,
            color = accent,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = title.uppercase(),
            color = TermiText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                letterSpacing = 1.7.sp
            )
        )
        Spacer(Modifier.width(9.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.4f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color = TermiCyan,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TermiGlassSoft)
            .border(1.dp, accent.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontSize = 17.sp,
                letterSpacing = 0.6.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label.uppercase(),
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.7.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.08f))
                .border(1.dp, accent.copy(alpha = 0.32f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title.uppercase(),
            color = TermiText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 15.sp,
                letterSpacing = 1.4.sp,
                shadow = Shadow(accent.copy(alpha = 0.5f), Offset.Zero, 10f)
            ),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = message,
            color = TermiMuted,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.sp),
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            TermiButton(text = actionLabel, onClick = onAction, accent = accent)
        }
    }
}

@Composable
fun TermiSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    valueLabel: String = value.toInt().toString(),
    steps: Int = 0
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label.uppercase(),
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                color = accent,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = TermiMuted.copy(alpha = 0.22f)
            ),
            modifier = Modifier.height(44.dp)
        )
    }
}

@Composable
fun TermiSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TermiGlassSoft)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label.uppercase(),
                color = TermiText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    letterSpacing = 0.7.sp
                )
            )
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    color = TermiMuted,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TermiBase,
                checkedTrackColor = accent,
                uncheckedThumbColor = TermiMuted,
                uncheckedTrackColor = TermiGlass,
                uncheckedBorderColor = TermiMuted.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun TermiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    accent: Color = TermiCyan,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = label?.let { { Text(it, style = MaterialTheme.typography.labelSmall) } },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    color = TermiMuted.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TermiText),
        singleLine = singleLine,
        maxLines = maxLines,
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        leadingIcon = leadingIcon,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accent,
            unfocusedBorderColor = TermiMuted.copy(alpha = 0.28f),
            focusedLabelColor = accent,
            unfocusedLabelColor = TermiMuted,
            cursorColor = accent,
            focusedContainerColor = TermiGlassSoft,
            unfocusedContainerColor = TermiGlassSoft,
            focusedTextColor = TermiText,
            unfocusedTextColor = TermiText
        )
    )
}

@Composable
fun StatusDot(
    active: Boolean,
    modifier: Modifier = Modifier,
    color: Color = TermiGreen
) {
    val transition = rememberInfiniteTransition(label = "status-dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "status-dot-alpha"
    )
    Canvas(modifier = modifier.size(8.dp)) {
        drawCircle(
            color = if (active) color.copy(alpha = alpha) else TermiMuted.copy(alpha = 0.45f),
            radius = size.minDimension / 2f
        )
        if (active) {
            drawCircle(
                color = color.copy(alpha = 0.16f),
                radius = size.minDimension
            )
        }
    }
}

@Composable
fun TermiProgress(
    value: Float,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan
) {
    LinearProgressIndicator(
        progress = { value.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(50)),
        color = accent,
        trackColor = TermiMuted.copy(alpha = 0.16f)
    )
}

@Composable
fun TermiChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                )
            )
        },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = TermiGlassSoft,
            labelColor = TermiMuted,
            selectedContainerColor = accent.copy(alpha = 0.16f),
            selectedLabelColor = accent
        )
    )
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            color = TermiMuted,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.7.sp
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            color = accent,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlowLine(
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.55f), Color.Transparent)
                )
            )
    )
}

@Composable
fun TermiScreenTitle(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            TermiIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                size = 40.dp,
                iconSize = 19.dp,
                tint = accent
            )
            Spacer(Modifier.width(9.dp))
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.1f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title.uppercase(),
                color = TermiText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    letterSpacing = 1.6.sp,
                    shadow = Shadow(accent.copy(alpha = 0.45f), Offset.Zero, 10f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle.uppercase(),
                color = TermiMuted,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions
        )
    }
}

@Composable
fun TermiCodeBlock(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = TermiCyan,
    showCopy: Boolean = true
) {
    val clipboard = LocalClipboardManager.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TermiBase.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(
            text = text,
            color = accent,
            style = TextStyle(
                fontFamily = MaterialTheme.typography.bodySmall.fontFamily,
                fontSize = 13.sp,
                lineHeight = 16.sp
            ),
            modifier = Modifier.padding(end = if (showCopy) 26.dp else 0.dp)
        )
        if (showCopy) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy",
                tint = accent.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(15.dp)
                    .clickable {
                        clipboard.setText(AnnotatedString(text))
                    }
            )
        }
    }
}

@Composable
fun TypewriterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    speedMs: Long = 55,
    cursor: Boolean = true
) {
    var visible by remember(text) { mutableIntStateOf(0) }
    LaunchedEffect(text) {
        for (index in 0..text.length) {
            visible = index
            delay(speedMs)
        }
    }
    Text(
        text = text.take(visible) + if (cursor && visible < text.length) "▌" else "",
        style = style,
        color = color,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Clip
    )
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search real library...",
    accent: Color = TermiCyan
) {
    TermiTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        accent = accent,
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = accent.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                Text(
                    text = "CLR",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    modifier = Modifier
                        .clickable { onValueChange("") }
                        .padding(8.dp)
                )
            }
        } else null
    )
}
