package com.auvalys.music.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

data class AuColors(
    val dark: Boolean = true,
    val background: Color = Color(0xFF0A0A0D),
    val surface: Color = Color(0xFF16161B),
    val surfaceHigh: Color = Color(0xFF222229),
    val surfaceHigher: Color = Color(0xFF2E2E37),
    val text: Color = Color(0xFFF5F6FA),
    val muted: Color = Color(0xFFA0A4B0),
    val tertiary: Color = Color(0xFF707584),
    val accent: Color = Color(0xFF1DB954),
    val onAccent: Color = Color.Black,
    val coverTint: Color = Color(0xFF1DB954),
    val neutral: Boolean = false,
    val border: Color = Color.White.copy(alpha = 0.14f),
)

data class AuLook(
    val glass: Boolean = true,
    val iosMotion: Boolean = true,
)

data class AuType(
    val title: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 20.sp, fontWeight = FontWeight.Bold),
    val body: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, fontWeight = FontWeight.Normal),
    val item: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, fontWeight = FontWeight.Medium),
    val itemSmall: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, fontWeight = FontWeight.Medium),
    val small: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, fontWeight = FontWeight.Normal),
    val caption: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp, fontWeight = FontWeight.Medium),
    val chip: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    val button: TextStyle = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
)

val LocalAuColors = staticCompositionLocalOf { AuColors() }
val LocalAuLook = staticCompositionLocalOf { AuLook() }
val LocalAuType = staticCompositionLocalOf { AuType() }

object Au {
    val colors: AuColors
        @Composable get() = LocalAuColors.current
    val look: AuLook
        @Composable get() = LocalAuLook.current
    val type: AuType
        @Composable get() = LocalAuType.current
}

@Composable
fun AuvalysTheme(content: @Composable () -> Unit) {
    val colors = AuColors()
    val scheme = darkColorScheme(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        background = colors.background,
        surface = colors.surface,
        onBackground = colors.text,
        onSurface = colors.text,
    )
    CompositionLocalProvider(
        LocalAuColors provides colors,
        LocalAuLook provides AuLook(),
        LocalAuType provides AuType(),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

fun Modifier.controlGlass(shape: Shape, colors: AuColors, glass: Boolean = true): Modifier =
    this
        .clip(shape)
        .background(if (glass) colors.surfaceHigh.copy(alpha = 0.72f) else colors.surfaceHigh)
        .border(0.75.dp, Color.White.copy(alpha = if (glass) 0.16f else 0.08f), shape)

fun Modifier.pressScale(interactions: InteractionSource, target: Float = 0.96f): Modifier = composed {
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) target else 1f, spring(dampingRatio = 0.7f, stiffness = 700f), label = "auPress")
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

fun Modifier.iconSquash(interactions: InteractionSource): Modifier = pressScale(interactions, 0.90f)

data class DialogButton(
    val label: String,
    val main: Boolean = false,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun AuDialog(
    title: String?,
    message: String? = null,
    buttons: List<DialogButton>,
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    @Suppress("UNUSED_PARAMETER") compact: Boolean = false,
    dismissible: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = Au.colors
    Dialog(onDismissRequest = { if (dismissible) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = c.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, c.border, RoundedCornerShape(24.dp)),
        ) {
            Column(Modifier.fillMaxWidth().padding(vertical = 18.dp)) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = Au.type.title.copy(fontSize = 18.sp),
                        color = c.text,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = Au.type.body,
                        color = c.muted,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                content?.invoke(this)
                if (buttons.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        buttons.forEach { btn ->
                            val bg = when {
                                btn.destructive -> Color(0xFFE5484D)
                                btn.main -> c.accent
                                else -> c.surfaceHigh
                            }
                            val fg = when {
                                btn.destructive -> Color.White
                                btn.main -> c.onAccent
                                else -> c.text
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        btn.onClick()
                                        onDismiss()
                                    },
                            ) {
                                Text(
                                    text = btn.label,
                                    style = Au.type.button,
                                    color = fg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


object IosPop {
    fun controlFill(dark: Boolean): Color =
        if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
}

data class PopAction(
    val label: String,
    val cancel: Boolean = false,
    val preferred: Boolean = false,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val closes: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun IosAlert(
    title: String?,
    message: String? = null,
    actions: List<PopAction>,
    onDismiss: () -> Unit,
    body: (@Composable ColumnScope.() -> Unit)? = null,
) {
    AuDialog(
        title = title,
        message = message,
        buttons = actions.map { act ->
            DialogButton(
                label = act.label,
                main = act.preferred,
                destructive = act.destructive,
                onClick = { if (act.enabled) act.onClick() },
            )
        },
        onDismiss = onDismiss,
        content = body,
    )
}
