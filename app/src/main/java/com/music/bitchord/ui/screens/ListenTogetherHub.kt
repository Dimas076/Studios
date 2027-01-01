package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.auvalys.music.feature.live.AuvalysListenTogetherScreen
import com.auvalys.music.feature.live.AuvalysLiveClient
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.listentogether.ServerConnectionState
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.ListenTogetherServerMode
import com.music.bitchord.ui.SpotifyModState
import com.music.bitchord.ui.trUi

private val HubEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val DotGreen = Color(0xFF4ADE80)
private val DotAmber = Color(0xFFFACC15)
private val DotRed = Color(0xFFF87171)
private val DotIdle = Color(0xFF8E8E93)

/**
 * Minimal, borderless Mochy-styled Listen Together Hub.
 * Compact server picker (Auvalys / BitChord / Custom) with a clean status dot.
 */
@Composable
fun ListenTogetherHubScreen(
    signedIn: Boolean,
    inviteCode: String? = null,
    inviteServer: String? = null,
    onInviteHandled: () -> Unit = {},
    onSignIn: () -> Unit,
    onEditServer: () -> Unit,
    contentPadding: PaddingValues,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val selectedMode by SpotifyModState.listenTogetherServerMode.collectAsStateWithLifecycle()
    var showPicker by remember(selectedMode) { mutableStateOf(selectedMode == ListenTogetherServerMode.UNSET) }

    val customServer by ListenTogether.customServerUrl.collectAsStateWithLifecycle()
    val partyConnection by ListenTogether.serverConnectionState.collectAsStateWithLifecycle()
    val lastHealthCode by ListenTogether.lastHealthStatusCode.collectAsStateWithLifecycle()
    val auvalysConn by AuvalysLiveClient.connectionState.collectAsStateWithLifecycle()
    val auvalysOnline by AuvalysLiveClient.onlineCount.collectAsStateWithLifecycle()

    LaunchedEffect(showPicker) {
        if (showPicker) {
            kotlinx.coroutines.delay(420L)
            AuvalysLiveClient.init(context)
            AuvalysLiveClient.refreshPublicRooms()
            ListenTogether.refreshServerHealth(showChecking = true)
        }
    }

    LaunchedEffect(inviteCode, inviteServer) {
        if (!inviteCode.isNullOrBlank()) {
            val target = if (!inviteServer.isNullOrBlank()) {
                ListenTogetherServerMode.CUSTOM
            } else if (selectedMode == ListenTogetherServerMode.UNSET) {
                ListenTogetherServerMode.BITCHORD
            } else {
                selectedMode
            }
            if (target != selectedMode) {
                SpotifyModState.listenTogetherServerMode.value = target
                SpotifyModPrefs.saveAll()
            }
            showPicker = false
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardColor = if (isDark) Color(0xFF171718) else Color(0xFFFFFFFF)
    val pillColor = if (isDark) Color(0xFF222225) else Color(0xFFECECF1)
    val primaryText = if (isDark) Color(0xFFF4F4F5) else Color(0xFF111113)
    val secondaryText = if (isDark) Color(0xFF98989F) else Color(0xFF6C6C73)

    val viewKey = if (showPicker || selectedMode == ListenTogetherServerMode.UNSET) {
        ListenTogetherServerMode.UNSET
    } else {
        selectedMode
    }

    AnimatedContent(
        targetState = viewKey,
        transitionSpec = {
            (slideInVertically(tween(240, easing = HubEase)) { (it * 0.035f).toInt() } +
                fadeIn(tween(180, easing = HubEase)))
                .togetherWith(
                    slideOutVertically(tween(170, easing = HubEase)) { -(it * 0.02f).toInt() } +
                        fadeOut(tween(130, easing = HubEase)),
                )
        },
        label = "listenTogetherHubSwitch",
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) { target ->
        when (target) {
            ListenTogetherServerMode.UNSET -> {
                MinimalServerPicker(
                    contentPadding = contentPadding,
                    selectedMode = selectedMode,
                    customServer = customServer,
                    partyConnection = partyConnection,
                    lastHealthCode = lastHealthCode,
                    auvalysConn = auvalysConn,
                    auvalysOnline = auvalysOnline,
                    cardColor = cardColor,
                    pillColor = pillColor,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    onSelectAuvalys = {
                        SpotifyModState.listenTogetherServerMode.value = ListenTogetherServerMode.AUVALYS
                        SpotifyModPrefs.saveAll()
                        showPicker = false
                    },
                    onSelectBitChord = {
                        SpotifyModState.listenTogetherServerMode.value = ListenTogetherServerMode.BITCHORD
                        SpotifyModPrefs.saveAll()
                        ListenTogether.refreshServerHealth(showChecking = false)
                        showPicker = false
                    },
                    onSelectCustom = {
                        SpotifyModState.listenTogetherServerMode.value = ListenTogetherServerMode.CUSTOM
                        SpotifyModPrefs.saveAll()
                        showPicker = false
                        if (customServer.isBlank()) onEditServer()
                    },
                )
            }

            ListenTogetherServerMode.AUVALYS -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    ActiveServerBar(
                        topPadding = contentPadding.calculateTopPadding(),
                        label = "Auvalys",
                        status = auvalysStatusText(auvalysConn, auvalysOnline),
                        dotColor = auvalysDotColor(auvalysConn),
                        showEditUrl = false,
                        cardColor = cardColor,
                        pillColor = pillColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onSwitch = { showPicker = true },
                        onEditUrl = onEditServer,
                    )
                    AuvalysListenTogetherScreen(
                        contentPadding = PaddingValues(
                            start = 0.dp,
                            top = 4.dp,
                            end = 0.dp,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                        inviteCode = inviteCode,
                        onInviteHandled = onInviteHandled,
                        onBack = onBack,
                    )
                }
            }

            ListenTogetherServerMode.BITCHORD,
            ListenTogetherServerMode.CUSTOM -> {
                val isCustom = target == ListenTogetherServerMode.CUSTOM
                val shortStatus = partyStatusShort(partyConnection, lastHealthCode, customServer, isCustom)
                Column(modifier = Modifier.fillMaxSize()) {
                    ActiveServerBar(
                        topPadding = contentPadding.calculateTopPadding(),
                        label = if (isCustom) trUi("Custom Server", "Server Sendiri") else "BitChord",
                        status = shortStatus,
                        dotColor = partyDotColor(partyConnection),
                        showEditUrl = isCustom,
                        cardColor = cardColor,
                        pillColor = pillColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        onSwitch = { showPicker = true },
                        onEditUrl = onEditServer,
                    )
                    if (!isCustom && lastHealthCode == 503 && partyConnection is ServerConnectionState.Offline) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DotRed.copy(alpha = 0.14f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = trUi(
                                    "BitChord server is suspended (503). Switch to Auvalys or your own server.",
                                    "Server BitChord sedang ditangguhkan (503). Gunakan Auvalys atau server sendiri.",
                                ),
                                fontSize = 12.sp,
                                color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                lineHeight = 16.sp,
                            )
                        }
                    }
                    ListenTogetherScreen(
                        signedIn = signedIn,
                        inviteCode = inviteCode,
                        inviteServer = inviteServer,
                        onInviteHandled = onInviteHandled,
                        onSignIn = onSignIn,
                        contentPadding = PaddingValues(
                            start = 0.dp,
                            top = 4.dp,
                            end = 0.dp,
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                        onEditServer = onEditServer,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveServerBar(
    topPadding: Dp,
    label: String,
    status: String,
    dotColor: Color,
    showEditUrl: Boolean,
    cardColor: Color,
    pillColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onSwitch: () -> Unit,
    onEditUrl: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding + 6.dp, start = 16.dp, end = 16.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            maxLines = 1,
        )
        Text(
            text = status,
            fontSize = 12.sp,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showEditUrl) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pillColor)
                    .clickable(onClick = onEditUrl)
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = trUi("Edit URL", "Ubah URL"),
                    tint = primaryText,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillColor)
                .clickable(onClick = onSwitch)
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = primaryText,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = trUi("Switch", "Ganti"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
            )
        }
    }
}

@Composable
private fun MinimalServerPicker(
    contentPadding: PaddingValues,
    selectedMode: ListenTogetherServerMode,
    customServer: String,
    partyConnection: ServerConnectionState,
    lastHealthCode: Int?,
    auvalysConn: String,
    auvalysOnline: Int,
    cardColor: Color,
    pillColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onSelectAuvalys: () -> Unit,
    onSelectBitChord: () -> Unit,
    onSelectCustom: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = trUi("Listening Server", "Server Dengar Bareng"),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )

        MinimalServerRow(
            title = "Auvalys",
            status = auvalysStatusText(auvalysConn, auvalysOnline),
            dotColor = auvalysDotColor(auvalysConn),
            icon = Icons.Rounded.Public,
            active = selectedMode == ListenTogetherServerMode.AUVALYS,
            cardColor = cardColor,
            pillColor = pillColor,
            primaryText = primaryText,
            secondaryText = secondaryText,
            onClick = onSelectAuvalys,
        )

        MinimalServerRow(
            title = "BitChord",
            status = partyStatusShort(partyConnection, lastHealthCode, customServer, isCustom = false),
            dotColor = partyDotColor(partyConnection),
            icon = Icons.Rounded.Groups,
            active = selectedMode == ListenTogetherServerMode.BITCHORD,
            cardColor = cardColor,
            pillColor = pillColor,
            primaryText = primaryText,
            secondaryText = secondaryText,
            onClick = onSelectBitChord,
        )

        MinimalServerRow(
            title = trUi("Custom Server", "Server Sendiri"),
            status = partyStatusShort(partyConnection, lastHealthCode, customServer, isCustom = true),
            dotColor = if (customServer.isBlank()) DotIdle else partyDotColor(partyConnection),
            icon = Icons.Rounded.Dns,
            active = selectedMode == ListenTogetherServerMode.CUSTOM,
            cardColor = cardColor,
            pillColor = pillColor,
            primaryText = primaryText,
            secondaryText = secondaryText,
            onClick = onSelectCustom,
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MinimalServerRow(
    title: String,
    status: String,
    dotColor: Color,
    icon: ImageVector,
    active: Boolean,
    cardColor: Color,
    pillColor: Color,
    primaryText: Color,
    secondaryText: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "minimalServerScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .background(cardColor)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(pillColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = primaryText,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                maxLines = 1,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (active) dotColor else if (dotColor == DotRed) DotRed else DotIdle.copy(alpha = 0.55f)),
                )
                Text(
                    text = status,
                    fontSize = 12.sp,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = secondaryText.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun cleanHost(url: String): String =
    url.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("wss://")
        .removePrefix("ws://")
        .trimEnd('/')
        .ifBlank { "—" }

private fun auvalysDotColor(state: String): Color = when (state) {
    "ONLINE" -> DotGreen
    "CONNECTING" -> DotAmber
    "ERROR" -> DotRed
    else -> DotIdle
}

@Composable
private fun auvalysStatusText(state: String, onlineCount: Int): String = when (state) {
    "ONLINE" -> if (onlineCount > 0) trUi("Online · $onlineCount live", "Online · $onlineCount aktif") else trUi("Online", "Online")
    "CONNECTING" -> trUi("Connecting…", "Menghubungkan…")
    "ERROR" -> trUi("Offline", "Offline")
    else -> trUi("Public rooms · Chat", "Ruang publik · Chat")
}

private fun partyDotColor(state: ServerConnectionState): Color = when (state) {
    is ServerConnectionState.DefaultOnline,
    is ServerConnectionState.CustomOnline -> DotGreen
    is ServerConnectionState.CustomFallback,
    ServerConnectionState.Checking -> DotAmber
    ServerConnectionState.Offline -> DotRed
}

@Composable
private fun partyStatusShort(
    state: ServerConnectionState,
    lastHealthCode: Int?,
    customServer: String,
    isCustom: Boolean,
): String {
    if (isCustom && customServer.isBlank()) {
        return trUi("Set URL", "Atur URL")
    }
    return when (state) {
        is ServerConnectionState.DefaultOnline -> "${state.latencyMs} ms"
        is ServerConnectionState.CustomOnline -> "${cleanHost(customServer)} · ${state.latencyMs} ms"
        is ServerConnectionState.CustomFallback -> trUi("Fallback · ${state.latencyMs} ms", "Fallback · ${state.latencyMs} ms")
        ServerConnectionState.Checking -> trUi("Checking…", "Memeriksa…")
        ServerConnectionState.Offline ->
            if (!isCustom && lastHealthCode == 503) {
                trUi("Suspended (503)", "Ditangguhkan (503)")
            } else {
                trUi("Offline", "Offline")
            }
    }
}
