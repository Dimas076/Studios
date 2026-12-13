package com.music.bitchord.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.ui.SearchSource
import kotlinx.coroutines.delay

private val AurisSearchPillShape = RoundedCornerShape(percent = 50)
private val AurisSearchBarHeight = 48.dp
private val AurisExitEasing = CubicBezierEasing(0.4f, 0f, 0.1f, 1f)

/**
 * Bottom Liquid Glass Search Bar adapted from OreoMuncher45/Auris (`GlassFoldingNavBar.kt` -> `NavBarSearchInputBar`).
 * Lightweight, zero-overhead when hidden, with smooth spring enter and ease-out exit animations.
 */
@Composable
fun AurisBottomSearchBar(
    visible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit,
    placeholder: String,
    focusRequester: FocusRequester,
    focusRequested: Boolean,
    onFocusConsumed: () -> Unit,
    searchSource: SearchSource,
    onToggleSource: () -> Unit,
    glassActive: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
            initialOffsetY = { it / 2 },
        ) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
        ) + fadeIn(tween(200)),
        exit = slideOutVertically(
            animationSpec = tween(220, easing = AurisExitEasing),
            targetOffsetY = { it / 2 },
        ) + scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(220, easing = AurisExitEasing),
        ) + fadeOut(tween(180)),
        modifier = modifier,
    ) {
        val contentColor = if (glassActive) glassContentColor() else MaterialTheme.colorScheme.onSurface
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

        BackHandler(enabled = visible) {
            focusManager.clearFocus()
            keyboardController?.hide()
            onExit()
        }

        LaunchedEffect(visible, focusRequested) {
            if (visible && focusRequested) {
                delay(180L)
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
                onFocusConsumed()
            }
        }

        val submitAction = {
            onSubmit()
            focusManager.clearFocus()
            keyboardController?.hide()
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .then(if (imeVisible) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = if (imeVisible) 8.dp else 14.dp)
                .height(AurisSearchBarHeight)
                .clip(AurisSearchPillShape)
                .then(
                    if (glassActive) {
                        Modifier.liquidGlass(shape = AurisSearchPillShape)
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, AurisSearchPillShape)
                    },
                )
                .padding(start = 6.dp, end = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onExit()
                        },
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = contentColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(color = contentColor.copy(alpha = 0.6f), fontSize = 16.5.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = contentColor, fontSize = 16.5.sp),
                    cursorBrush = SolidColor(contentColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { submitAction() },
                        onDone = { submitAction() },
                        onGo = { submitAction() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onQueryChange("") },
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = contentColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleSource,
                    )
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (searchSource == SearchSource.LIBRARY) {
                        Icons.Rounded.LibraryMusic
                    } else {
                        Icons.Rounded.Language
                    },
                    contentDescription = "Toggle Search Source",
                    tint = contentColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun Modifier.zenithPlayerMorph(dock: com.music.bitchord.ui.player.PlayerDock?): Modifier {
    if (dock == null) return this
    val morphPath = remember { androidx.compose.ui.graphics.Path() }
    val morphRectRef = remember { arrayOfNulls<com.music.bitchord.ui.player.PlayerMorph>(1) }
    val morphShape = remember {
        object : androidx.compose.ui.graphics.Shape {
            override fun createOutline(
                size: androidx.compose.ui.geometry.Size,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density,
            ): androidx.compose.ui.graphics.Outline {
                val m = morphRectRef[0] ?: return androidx.compose.ui.graphics.Outline.Rectangle(
                    androidx.compose.ui.geometry.Rect(androidx.compose.ui.geometry.Offset.Zero, size),
                )
                morphPath.rewind()
                morphPath.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        rect = m.rect,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.corner, m.corner),
                    ),
                )
                return androidx.compose.ui.graphics.Outline.Generic(morphPath)
            }
        }
    }
    return this.then(
        Modifier.graphicsLayer {
            val m = dock.morph(size)
            if (m != null) {
                morphRectRef[0] = m
                translationY = m.translationY
                clip = true
                shape = morphShape
            } else {
                translationY = 0f
                clip = false
            }
        },
    )
}
