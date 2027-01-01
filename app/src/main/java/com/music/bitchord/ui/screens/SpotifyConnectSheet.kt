package com.music.bitchord.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.SpotifyModPrefs
import com.music.bitchord.ui.SpotifyModState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class SpotifyImportedTrack(val title: String, val artist: String)

/**
 * Auralys-inspired Spotify Connect & Playlist/Track URL Importer.
 * Supports sp_dc session linking + direct Spotify playlist/track URL parsing
 * via open.spotify.com/embed without requiring developer API keys.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyConnectSheet(
    onSearchAndPlay: (query: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val connected by SpotifyModState.spotifyConnected.collectAsStateWithLifecycle()
    val displayName by SpotifyModState.spotifyDisplayName.collectAsStateWithLifecycle()

    var spDcInput by remember { mutableStateOf(SpotifyModState.spotifySpDcCookie.value) }
    var profileNameInput by remember { mutableStateOf(displayName.ifEmpty { "Spotify User" }) }
    var spotifyUrl by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var importedTitle by remember { mutableStateOf("") }
    var importedTracks by remember { mutableStateOf<List<SpotifyImportedTrack>>(emptyList()) }

    val isDark = MaterialTheme.colorScheme.background.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }
    val sheetBg = if (isDark) Color(0xFF121214) else MaterialTheme.colorScheme.background
    val cardBg = if (isDark) Color(0xFF1C1C20) else MaterialTheme.colorScheme.surfaceVariant
    val fg = MaterialTheme.colorScheme.onSurface
    val mutedFg = MaterialTheme.colorScheme.onSurfaceVariant

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = fg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (connected) Color(0xFF1ED760) else mutedFg),
                )
                Text(
                    text = "Spotify Connect",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = if (connected) "Terhubung sebagai $displayName" else "Hubungkan akun Spotify (sp_dc) atau impor playlist/lagu langsung dari link open.spotify.com",
                fontSize = 13.sp,
                color = mutedFg,
            )

            Spacer(Modifier.height(14.dp))

            // Account session connection card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(14.dp),
            ) {
                Text("Koneksi Akun Spotify", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = fg)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = { profileNameInput = it },
                    label = { Text("Nama Profil Spotify") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = spDcInput,
                    onValueChange = { spDcInput = it.trim() },
                    label = { Text("Cookie sp_dc (opsional untuk Canvas & Sync)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            SpotifyModState.spotifySpDcCookie.value = spDcInput
                            SpotifyModState.spotifyDisplayName.value = profileNameInput.ifBlank { "Spotify User" }
                            SpotifyModState.spotifyConnected.value = true
                            SpotifyModPrefs.saveAll()
                            Toast.makeText(context, "Spotify terhubung!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1ED760), contentColor = Color.Black),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (connected) "Perbarui Koneksi" else "Hubungkan Spotify", fontWeight = FontWeight.Bold)
                    }
                    if (connected) {
                        Button(
                            onClick = {
                                SpotifyModState.spotifyConnected.value = false
                                SpotifyModState.spotifySpDcCookie.value = ""
                                SpotifyModPrefs.saveAll()
                                Toast.makeText(context, "Koneksi Spotify diputus", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF2D2D33) else Color(0xFFDADAE0),
                                contentColor = fg,
                            ),
                        ) {
                            Text("Putus")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Direct Spotify Link Importer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .padding(14.dp),
            ) {
                Text("Impor Playlist / Lagu dari Link Spotify", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = fg)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = spotifyUrl,
                    onValueChange = { spotifyUrl = it.trim() },
                    label = { Text("https://open.spotify.com/playlist/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    enabled = spotifyUrl.contains("spotify.com") && !loading,
                    onClick = {
                        scope.launch {
                            loading = true
                            val result = withContext(Dispatchers.IO) { fetchSpotifyEmbedTracks(spotifyUrl) }
                            loading = false
                            if (result != null) {
                                importedTitle = result.first
                                importedTracks = result.second
                                Toast.makeText(context, "Ditemukan ${result.second.size} lagu dari ${result.first}", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Gagal membaca link Spotify, pastikan link publik", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1ED760), contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.Black)
                    } else {
                        Text("Ambil Daftar Lagu Spotify", fontWeight = FontWeight.Bold)
                    }
                }

                if (importedTracks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "$importedTitle (${importedTracks.size} lagu)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF1ED760),
                    )
                    Spacer(Modifier.height(8.dp))
                    importedTracks.take(15).forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
                                Text(track.artist, fontSize = 11.sp, color = mutedFg, maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    onSearchAndPlay("${track.title} ${track.artist}")
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF2B2B32) else Color(0xFFE5E5EA),
                                    contentColor = fg,
                                ),
                            ) {
                                Text("Cari", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun fetchSpotifyEmbedTracks(url: String): Pair<String, List<SpotifyImportedTrack>>? = runCatching {
    val match = Regex("open\\.spotify\\.com/(?:intl-[a-z]+/)?(playlist|album|track)/([a-zA-Z0-9]+)").find(url)
        ?: return null
    val type = match.groupValues[1]
    val id = match.groupValues[2]
    val embedUrl = "https://open.spotify.com/embed/$type/$id"
    val conn = (URL(embedUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 8000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0 Mobile Safari/537.36")
    }
    val html = conn.inputStream.bufferedReader().use { it.readText() }
    val titleMatch = Regex("\"name\":\"([^\"]+)\"").find(html)
    val collectionTitle = titleMatch?.groupValues?.getOrNull(1) ?: "Spotify $type"
    val tracks = mutableListOf<SpotifyImportedTrack>()
    val trackRegex = Regex("\"title\":\"([^\"]+)\",\"subtitle\":\"([^\"]+)\"")
    for (m in trackRegex.findAll(html)) {
        val t = unescapeJson(m.groupValues[1])
        val a = unescapeJson(m.groupValues[2])
        if (t.isNotBlank()) tracks.add(SpotifyImportedTrack(t, a))
    }
    if (tracks.isEmpty()) {
        tracks.add(SpotifyImportedTrack(unescapeJson(collectionTitle), "Spotify"))
    }
    unescapeJson(collectionTitle) to tracks.distinctBy { "${it.title}|${it.artist}" }
}.getOrNull()

private fun unescapeJson(s: String): String =
    s.replace("\\u0026", "&").replace("\\\"", "\"").replace("\\/", "/")
