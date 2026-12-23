package com.music.bitchord.ui.components

import androidx.compose.runtime.Composable
import com.music.bitchord.auth.StudiosImportProvidersSheet
import com.music.bitchord.data.model.PlaylistPrivacy
import com.music.bitchord.data.model.Song
import dev.chrisbanes.haze.HazeState

/**
 * Unified Import & Sync sheet entry point.
 * Delegates to the new STUDIOS Import & Sync system (YouTube Music account sync + Spotify playlist link import).
 */
@Composable
fun SpotifyImportAlert(
    hazeState: HazeState,
    signedIn: Boolean,
    onImported: (title: String, privacy: PlaylistPrivacy, songs: List<Song>) -> Unit,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit = {},
) {
    StudiosImportProvidersSheet(
        signedIn = signedIn,
        onSignInYouTube = onSignIn,
        onImported = onImported,
        onDismiss = onDismiss,
    )
}
