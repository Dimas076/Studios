package com.auvalys.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.auvalys.music.ui.theme.Au

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuSheet(
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = true,
    @Suppress("UNUSED_PARAMETER") fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Au.colors.surface,
        contentColor = Au.colors.text,
        content = content,
    )
}

@Composable
fun AuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val c = Au.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = c.accent,
            uncheckedThumbColor = Color(0xFFD9DCE3),
            uncheckedTrackColor = c.surfaceHigher,
        ),
    )
}

@Composable
fun AuSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
    activeColor: Color = Color.Unspecified,
    inactiveColor: Color = Color.Unspecified,
    startIcon: ImageVector? = null,
    endIcon: ImageVector? = null,
    iconTint: Color = Color.Unspecified,
) {
    val active = if (activeColor.isSpecified) activeColor else Color.White
    val inactive = if (inactiveColor.isSpecified) inactiveColor else Color.White.copy(alpha = 0.22f)
    val tint = if (iconTint.isSpecified) iconTint else Color.White.copy(alpha = 0.72f)
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (startIcon != null) {
            Icon(startIcon, null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = active,
                inactiveTrackColor = inactive,
            ),
        )
        if (endIcon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(endIcon, null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun <T> AuSegmented(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = Au.colors.dark,
    label: @Composable (T) -> String,
) {
    if (options.isEmpty()) return
    val track = if (dark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    val pill = if (dark) Color(0xFF48484D) else Color.White
    val textCol = if (dark) Color.White else Color(0xFF0E1116)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(track)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { opt ->
            val active = opt == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) pill else Color.Transparent)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 6.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(opt),
                    style = Au.type.chip.copy(fontSize = 12.5.sp),
                    color = if (active) textCol else textCol.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun <T> AuMenuButton(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    icon: (T) -> ImageVector? = { null },
    dark: Boolean = Au.colors.dark,
    enabled: Boolean = true,
    font: @Composable (T) -> FontFamily? = { null },
) {
    var open by remember { mutableStateOf(false) }
    val ink = if (dark) Color.White else Color(0xFF0E1116)
    val bg = if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
    Box(modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(0.75.dp, ink.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { open = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            icon(selected)?.let { Icon(it, null, tint = ink, modifier = Modifier.size(16.dp)) }
            Text(
                text = label(selected),
                style = Au.type.itemSmall.copy(fontFamily = font(selected) ?: FontFamily.SansSerif),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = ink.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label(opt),
                            style = Au.type.itemSmall.copy(fontFamily = font(opt) ?: FontFamily.SansSerif),
                            color = if (opt == selected) Au.colors.accent else Au.colors.text,
                        )
                    },
                    leadingIcon = icon(opt)?.let { vec -> { Icon(vec, null, modifier = Modifier.size(18.dp)) } },
                    onClick = {
                        open = false
                        onSelect(opt)
                    },
                )
            }
        }
    }
}

@Composable
fun PillButton(
    text: String,
    icon: ImageVector? = null,
    filled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = Au.colors
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .heightIn(min = 42.dp)
            .clip(shape)
            .background(if (filled) c.accent else c.surfaceHigh)
            .border(0.75.dp, if (filled) Color.Transparent else c.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (filled) c.onAccent else c.text, modifier = Modifier.size(18.dp))
        }
        Text(
            text = text,
            style = Au.type.button,
            color = if (filled) c.onAccent else c.text,
            maxLines = 1,
        )
    }
}

@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = Au.colors
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        style = Au.type.chip.copy(fontSize = 13.5.sp),
        color = if (selected) c.onAccent else c.text.copy(alpha = 0.86f),
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) c.accent else c.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}


object Toasts {
    fun show(@Suppress("UNUSED_PARAMETER") message: String) {}
}
