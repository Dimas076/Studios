package com.music.bitchord.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.SearchSource
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.components.floatingtabbar.FloatingTabBarScrollConnection
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.player.PlayerDock
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

private val AurisSearchBarHeight = 48.dp
private val AurisExitEasing = CubicBezierEasing(0.4f, 0f, 0.1f, 1f)

/**
 * Bottom Liquid Glass Search Bar with docked MiniPlayer directly BELOW it,
 * sharing the exact GlassNavBar material, scale, spring animations, scroll-inline
 * collapse system, and IME-safe transition logic.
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
    scrollConnection: FloatingTabBarScrollConnection? = null,
    song: Song? = null,
    isPlaying: Boolean = false,
    isLoading: Boolean = false,
    animationsActive: Boolean = true,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onExpandPlayer: () -> Unit = {},
    controlsLocked: Boolean = false,
    onBlockedControl: () -> Unit = {},
    dock: PlayerDock? = null,
    pull: MiniPlayerPull? = null,
    hazeState: HazeState? = null,
    autoMixArtwork: (@Composable (String?, Modifier) -> Unit)? = null,
    onBarsHeightChanged: (Int) -> Unit = {},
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
        val navScale by SpotifyModState.navbarScale.collectAsStateWithLifecycle()
        val navPadH by SpotifyModState.navbarHorizontalPaddingDp.collectAsStateWithLifecycle()
        val navBottom by SpotifyModState.navbarBottomOffsetDp.collectAsStateWithLifecycle()
        val navCorner by SpotifyModState.navbarCornerPercent.collectAsStateWithLifecycle()
        val pillShape = remember(navCorner) { RoundedCornerShape(percent = navCorner.coerceIn(12, 50)) }

        val contentColor = if (glassActive) glassContentColor() else MaterialTheme.colorScheme.onSurface
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val haptics = rememberHaptics()
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

        // Never stay collapsed inline while the user is typing with the keyboard open
        LaunchedEffect(imeVisible) {
            if (imeVisible) scrollConnection?.expand()
        }

        BackHandler(enabled = visible) {
            focusManager.clearFocus()
            keyboardController?.hide()
            scrollConnection?.expand()
            onExit()
        }

        LaunchedEffect(visible, focusRequested) {
            if (visible && focusRequested) {
                scrollConnection?.expand()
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

        val isInline = !imeVisible && (scrollConnection?.isInline == true) && song != null

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { onBarsHeightChanged(it.height) }
                .imePadding()
                .then(if (imeVisible) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = navPadH.dp)
                .padding(top = 6.dp, bottom = if (imeVisible) 8.dp else navBottom.coerceAtLeast(10f).dp)
                .graphicsLayer {
                    scaleX = navScale
                    scaleY = navScale
                },
        ) {
            AnimatedContent(
                targetState = isInline,
                modifier = Modifier.animateContentSize(
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                ),
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = spring(0.74f, 360f)) +
                        slideInVertically(spring(0.78f, 360f)) { it / 5 }) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.90f, animationSpec = tween(150)))
                },
                label = "aurisSearchBarInlineMorph",
            ) { collapsed ->
                if (collapsed && song != null) {
                    // Collapsed Inline Row (mirrors GlassNavBar inline collapse on scroll down)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(AurisSearchBarHeight)
                                .clip(CircleShape)
                                .then(
                                    if (glassActive) {
                                        Modifier.liquidGlass(shape = CircleShape)
                                    } else {
                                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                                    },
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptics.play(Haptic.Select)
                                        scrollConnection?.expand()
                                    },
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Expand Search",
                                tint = contentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        if (glassActive) {
                            GlassNowPlaying(
                                song = song,
                                isInline = true,
                                isPlaying = isPlaying,
                                isLoading = isLoading,
                                animationsActive = animationsActive,
                                contentColor = contentColor,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                onPrevious = onPrevious,
                                onExpand = onExpandPlayer,
                                controlsLocked = controlsLocked,
                                onBlockedControl = onBlockedControl,
                                dock = dock,
                                pull = pull,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(AurisSearchBarHeight)
                                    .liquidGlass(shape = pillShape),
                                autoMixArtwork = autoMixArtwork,
                            )
                        } else if (hazeState != null) {
                            MiniPlayer(
                                song = song,
                                isPlaying = isPlaying,
                                isLoading = isLoading,
                                animationsActive = animationsActive,
                                hazeState = hazeState,
                                onPlayPause = onPlayPause,
                                onNext = onNext,
                                onPrevious = onPrevious,
                                onExpand = onExpandPlayer,
                                controlsLocked = controlsLocked,
                                onBlockedControl = onBlockedControl,
                                dock = dock,
                                pull = pull,
                                modifier = Modifier.weight(1f),
                                autoMixArtwork = autoMixArtwork,
                            )
                        }
                    }
                } else {
                    // Expanded Stack: Search Bar on TOP, MiniPlayer directly BELOW it
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(AurisSearchBarHeight)
                                .clip(pillShape)
                                .then(
                                    if (glassActive) {
                                        Modifier.liquidGlass(shape = pillShape)
                                    } else {
                                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, pillShape)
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
                                            scrollConnection?.expand()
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

                        // MiniPlayer docked directly BELOW Search Bar (smoothly hides while keyboard IME is up)
                        AnimatedVisibility(
                            visible = song != null && !imeVisible,
                            enter = expandVertically(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                            ) + fadeIn(tween(200)),
                            exit = shrinkVertically(
                                animationSpec = tween(180, easing = AurisExitEasing),
                            ) + fadeOut(tween(140)),
                        ) {
                            song?.let { current ->
                                if (glassActive) {
                                    GlassNowPlaying(
                                        song = current,
                                        isInline = false,
                                        isPlaying = isPlaying,
                                        isLoading = isLoading,
                                        animationsActive = animationsActive,
                                        contentColor = contentColor,
                                        onPlayPause = onPlayPause,
                                        onNext = onNext,
                                        onPrevious = onPrevious,
                                        onExpand = onExpandPlayer,
                                        controlsLocked = controlsLocked,
                                        onBlockedControl = onBlockedControl,
                                        dock = dock,
                                        pull = pull,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .liquidGlass(shape = pillShape),
                                        autoMixArtwork = autoMixArtwork,
                                    )
                                } else if (hazeState != null) {
                                    MiniPlayer(
                                        song = current,
                                        isPlaying = isPlaying,
                                        isLoading = isLoading,
                                        animationsActive = animationsActive,
                                        hazeState = hazeState,
                                        onPlayPause = onPlayPause,
                                        onNext = onNext,
                                        onPrevious = onPrevious,
                                        onExpand = onExpandPlayer,
                                        controlsLocked = controlsLocked,
                                        onBlockedControl = onBlockedControl,
                                        dock = dock,
                                        pull = pull,
                                        modifier = Modifier.fillMaxWidth(),
                                        autoMixArtwork = autoMixArtwork,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Modifier.zenithPlayerMorph(
    dock: com.music.bitchord.ui.player.PlayerDock?,
    fadeTail: Boolean = false,
): Modifier {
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
                alpha = if (fadeTail) ((m.progress - 0.04f) / 0.24f).coerceIn(0f, 1f) else 1f
                clip = true
                shape = morphShape
            } else {
                translationY = 0f
                alpha = 1f
                clip = false
            }
        },
    )
}
