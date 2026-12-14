package com.auvalys.music.feature.live

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class AuvalysAccount(
    val id: String,
    val name: String,
    val username: String?,
    val token: String,
    val avatar: String? = null,
    val role: String = "user",
    val isGuest: Boolean = false,
)

data class AuvalysLiveSong(
    val id: String,
    val title: String,
    val artists: List<String>,
    val thumb: String?,
    val durSec: Int?,
)

data class AuvalysSuggestedSong(
    val id: String,
    val song: AuvalysLiveSong,
    val byName: String,
    val byId: String = "",
)

data class AuvalysLiveMember(
    val id: String,
    val username: String?,
    val name: String,
    val joinedAt: Long = 0L,
    val avatar: String? = null,
)

data class AuvalysLivePlay(
    val song: AuvalysLiveSong?,
    val posMs: Long,
    val playing: Boolean,
    val serverAtMs: Long,
    val by: String?,
    val queue: List<AuvalysLiveSong> = emptyList(),
)

data class AuvalysLiveRoom(
    val id: String,
    val code: String,
    val name: String,
    val hostId: String,
    val isPublic: Boolean,
    val controlAll: Boolean,
    val suggestEnabled: Boolean,
    val members: List<AuvalysLiveMember>,
    val play: AuvalysLivePlay?,
)

data class AuvalysPublicRoom(
    val id: String,
    val code: String,
    val name: String,
    val hostName: String,
    val members: Int,
    val songTitle: String?,
    val songArtist: String?,
    val songThumb: String? = null,
)

data class AuvalysLiveInvite(
    val code: String,
    val name: String,
    val hostName: String,
    val members: Int,
    val songTitle: String?,
    val songArtist: String?,
    val songThumb: String?,
)

data class AuvalysChatReply(
    val id: String,
    val senderName: String,
    val text: String,
)

data class AuvalysChatMessage(
    val id: String,
    val senderName: String,
    val senderUsername: String?,
    val text: String,
    val atMs: Long,
    val isMine: Boolean,
    val senderAvatar: String? = null,
    val invite: AuvalysLiveInvite? = null,
    val reply: AuvalysChatReply? = null,
)

/**
 * Authentic cross-app client for Auvalys's "Dengar Bersama" (Listen Together) live server
 * (`https://srv.auvalys.id` / `wss://srv.auvalys.id/v1/live`).
 * Rooms created in Studios are joinable in Auvalys and vice versa in real time.
 */
object AuvalysLiveClient {
    private const val TAG = "AuvalysLive"
    private const val BASE_HTTP = "https://srv.auvalys.id"
    private const val BASE_WS = "wss://srv.auvalys.id/v1/live"
    private const val USER_AGENT = "Auvalys/5.0.0 Android"
    private const val PREFS = "auvalys_live_account"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // Required for WebSockets
        .writeTimeout(20, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val restHttp = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val nonceCounter = AtomicLong(1L)

    @Volatile private var ws: WebSocket? = null
    @Volatile private var clockOffsetMs: Long = 0L
    @Volatile private var bestRttMs: Long = Long.MAX_VALUE
    @Volatile private var currentChatChannel: String? = null
    @Volatile private var lastBroadcastKey: String = ""
    @Volatile private var lastBroadcastAtMs: Long = 0L
    @Volatile private var suppressBroadcastUntilMs: Long = 0L
    @Volatile private var suppressRoomSyncUntilMs: Long = 0L
    @Volatile private var lastLeftRoomId: String? = null
    @Volatile var syncedGoogleEmail: String? = null
    @Volatile var syncedGoogleAvatar: String? = null
    private var reconnectJob: Job? = null

    val showSheet = MutableStateFlow(false)

    private val _account = MutableStateFlow<AuvalysAccount?>(null)
    val account: StateFlow<AuvalysAccount?> = _account

    private val _connectionState = MutableStateFlow("OFF") // OFF, CONNECTING, ONLINE, ERROR
    val connectionState: StateFlow<String> = _connectionState

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner

    private val _publicRooms = MutableStateFlow<List<AuvalysPublicRoom>>(emptyList())
    val publicRooms: StateFlow<List<AuvalysPublicRoom>> = _publicRooms

    private val _roomsLoading = MutableStateFlow(false)
    val roomsLoading: StateFlow<Boolean> = _roomsLoading

    private val _activeRoom = MutableStateFlow<AuvalysLiveRoom?>(null)
    val activeRoom: StateFlow<AuvalysLiveRoom?> = _activeRoom

    private val _chatMessages = MutableStateFlow<List<AuvalysChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AuvalysChatMessage>> = _chatMessages

    private val _globalMessages = MutableStateFlow<List<AuvalysChatMessage>>(emptyList())
    val globalMessages: StateFlow<List<AuvalysChatMessage>> = _globalMessages

    private val _onlineCount = MutableStateFlow(0)
    val onlineCount: StateFlow<Int> = _onlineCount

    private val _incomingPlay = MutableSharedFlow<AuvalysLivePlay>(extraBufferCapacity = 8)
    val incomingPlay: SharedFlow<AuvalysLivePlay> = _incomingPlay

    val isFreeTimeline = MutableStateFlow(false)
    val lastSyncedPlay = MutableStateFlow<AuvalysLivePlay?>(null)
    val userSeekRequests = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val resyncRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val roomQueue = MutableStateFlow<List<AuvalysLiveSong>>(emptyList())
    val roomSuggestions = MutableStateFlow<List<AuvalysSuggestedSong>>(emptyList())
    val hostForceBroadcastRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val localAddSongRequests = MutableSharedFlow<Pair<AuvalysLiveSong, Boolean>>(extraBufferCapacity = 4)
    @Volatile private var lastHostBroadcastSongId: String? = null
    @Volatile private var lastHostBroadcastAtMonoMs: Long = 0L
    val localQueueActionRequests = MutableSharedFlow<Pair<String, Int>>(extraBufferCapacity = 4)
    val listeningPillShownRoomId = MutableStateFlow<String?>(null)
    val showGlobalChatModal = MutableStateFlow(false)

    fun isHost(): Boolean {
        val room = _activeRoom.value ?: return false
        val me = _account.value?.id ?: return false
        return room.hostId == me
    }

    fun userSeekTo(posMs: Long) {
        if (!isHost()) {
            isFreeTimeline.value = true
        }
        userSeekRequests.tryEmit(posMs.coerceAtLeast(0L))
    }

    fun requestResync() {
        isFreeTimeline.value = false
        resyncRequests.tryEmit(Unit)
    }

    fun requestHostBroadcast() {
        hostForceBroadcastRequests.tryEmit(Unit)
    }

    val pendingJoinCode = MutableStateFlow<String?>(null)

    fun init(context: Context) {
        if (_account.value != null) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val token = prefs.getString("token", null)?.takeIf { it.isNotBlank() } ?: return
        val id = prefs.getString("id", null)?.takeIf { it.isNotBlank() } ?: return
        _account.value = AuvalysAccount(
            id = id,
            name = prefs.getString("name", "Listener").orEmpty(),
            username = prefs.getString("username", null)?.takeIf { it.isNotBlank() },
            token = token,
            avatar = prefs.getString("avatar", null)?.takeIf { it.isNotBlank() },
            role = prefs.getString("role", "user").orEmpty(),
            isGuest = prefs.getBoolean("is_guest", false),
        )
    }

    private fun saveAccount(context: Context, acc: AuvalysAccount?) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (acc == null) {
            prefs.edit().remove("id").remove("name").remove("username").remove("token").remove("avatar").remove("role").remove("is_guest").apply()
        } else {
            prefs.edit()
                .putString("id", acc.id)
                .putString("name", acc.name)
                .putString("username", acc.username ?: "")
                .putString("token", acc.token)
                .putString("avatar", acc.avatar ?: "")
                .putString("role", acc.role)
                .putBoolean("is_guest", acc.isGuest)
                .apply()
        }
        _account.value = acc
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun serverNowMs(): Long = SystemClock.elapsedRealtime() + clockOffsetMs

    fun computeSyncedPositionMs(play: AuvalysLivePlay): Long {
        if (!play.playing || play.serverAtMs <= 0L) return play.posMs.coerceAtLeast(0L)
        val elapsed = (serverNowMs() - play.serverAtMs).coerceIn(0L, 600_000L)
        return (play.posMs + elapsed).coerceAtLeast(0L)
    }

    fun markRemoteSyncApplied() {
        suppressBroadcastUntilMs = SystemClock.elapsedRealtime() + 2_200L
    }

    fun canControlPlayback(): Boolean {
        val room = _activeRoom.value ?: return false
        val me = _account.value?.id ?: return false
        return room.hostId == me || room.controlAll
    }

    // ---- PKCE Google Sign-In (Akun Auvalys) ----

    private fun randomBase64Url(bytes: Int): String {
        val buf = ByteArray(bytes)
        SecureRandom().nextBytes(buf)
        return Base64.encodeToString(buf, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun pkceChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun startGoogleSignIn(context: Context) {
        val state = randomBase64Url(16)
        val verifier = randomBase64Url(32)
        val challenge = pkceChallenge(verifier)
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("pending_state", state)
            .putString("pending_verifier", verifier)
            .putLong("pending_at", System.currentTimeMillis())
            .apply()
        _errorBanner.value = null
        val hintParam = syncedGoogleEmail?.takeIf { it.contains("@") }?.let { "&login_hint=${URLEncoder.encode(it, "UTF-8")}" }.orEmpty()
        val url = "$BASE_HTTP/v1/auth/google/start?state=${URLEncoder.encode(state, "UTF-8")}&challenge=${URLEncoder.encode(challenge, "UTF-8")}$hintParam"
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            if (context !is android.app.Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            _errorBanner.value = "No browser available for Google sign-in."
        }
    }


    /** Returns the best avatar for the current user (custom picked photo > Auvalys avatar > synced Google avatar). */
    fun effectiveMyAvatar(context: Context): String? {
        val local = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("local_avatar_path", null)
            ?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
        if (local != null) return local
        return _account.value?.avatar?.takeIf { it.isNotBlank() } ?: syncedGoogleAvatar
    }

    /** Saves a cropped 256x256 profile photo locally and attempts to sync with Auvalys API if supported. */
    fun updateProfileAvatar(context: Context, imageUri: Uri, onDone: (Boolean) -> Unit = {}) {
        val appCtx = context.applicationContext
        scope.launch {
            var ok = false
            try {
                val bmp = appCtx.contentResolver.openInputStream(imageUri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it)
                }
                if (bmp != null) {
                    val side = minOf(bmp.width, bmp.height).coerceAtLeast(1)
                    val x = (bmp.width - side) / 2
                    val y = (bmp.height - side) / 2
                    val square = android.graphics.Bitmap.createBitmap(bmp, x, y, side, side)
                    val scaled = android.graphics.Bitmap.createScaledBitmap(square, 256, 256, true)
                    val outFile = java.io.File(appCtx.filesDir, "auvalys_my_avatar.jpg")
                    java.io.FileOutputStream(outFile).use { fos ->
                        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    if (square != bmp) square.recycle()
                    if (scaled != square) scaled.recycle()
                    bmp.recycle()

                    val localPath = outFile.absolutePath
                    appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putString("local_avatar_path", localPath).apply()
                    _account.value?.let { cur ->
                        saveAccount(appCtx, cur.copy(avatar = localPath))
                    }

                    val token = _account.value?.token
                    if (!token.isNullOrBlank()) {
                        uploadAvatarJpegBytes(appCtx, token, outFile.readBytes())
                    }
                    ok = true
                }
            } catch (e: Throwable) {
                Log.w(TAG, "updateProfileAvatar error: ${e.message}")
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onDone(ok) }
        }
    }


    private fun uploadAvatarJpegBytes(appCtx: Context, token: String, jpegBytes: ByteArray): String? {
        return runCatching {
            val req = Request.Builder()
                .url("$BASE_HTTP/v1/users/me/avatar")
                .header("Authorization", "Bearer $token")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .put(jpegBytes.toRequestBody("image/jpeg".toMediaType()))
                .build()
            restHttp.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    val root = runCatching { JSONObject(body) }.getOrNull()
                    val serverUrl = cleanPhotoUrl(root?.optString("avatar", ""))
                        ?: cleanPhotoUrl(root?.optJSONObject("user")?.optString("avatar", ""))
                    if (serverUrl != null) {
                        _account.value?.let { cur ->
                            saveAccount(appCtx, cur.copy(avatar = serverUrl))
                        }
                        _activeRoom.value?.let { room ->
                            val meId = _account.value?.id
                            if (meId != null) {
                                _activeRoom.value = room.copy(
                                    members = room.members.map { m -> if (m.id == meId) m.copy(avatar = serverUrl) else m },
                                )
                            }
                        }
                    }
                    serverUrl
                } else null
            }
        }.getOrNull()
    }

    /** Downloads the user's Google profile photo and uploads it as raw JPEG to Auvalys so everyone in rooms & chat sees it. */
    fun syncGoogleAvatarToServer(context: Context, photoUrl: String) {
        val appCtx = context.applicationContext
        val token = _account.value?.token?.takeIf { it.isNotBlank() } ?: return
        val cleanUrl = photoUrl.trim().takeIf { it.startsWith("https://") } ?: return
        scope.launch {
            runCatching {
                val req = Request.Builder().url(cleanUrl).header("User-Agent", USER_AGENT).get().build()
                restHttp.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val raw = resp.body?.bytes() ?: return@use
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@use
                    val side = minOf(bmp.width, bmp.height).coerceAtLeast(1)
                    val square = android.graphics.Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
                    val scaled = android.graphics.Bitmap.createScaledBitmap(square, 256, 256, true)
                    val baos = java.io.ByteArrayOutputStream(32 * 1024)
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, baos)
                    if (square != bmp) square.recycle()
                    if (scaled != square) scaled.recycle()
                    bmp.recycle()
                    uploadAvatarJpegBytes(appCtx, token, baos.toByteArray())
                }
            }
        }
    }

    /**
     * Real Guest Mode connected directly to `srv.auvalys.id`:
     * Registers a live guest user via `POST /v1/users` with the user's chosen name,
     * auto-assigns a clean `@username` so they can join/create rooms & chat immediately!
     */
    fun signInAsGuest(context: Context, rawDisplayName: String, onDone: (Boolean) -> Unit = {}) {
        val appCtx = context.applicationContext
        val cleanName = rawDisplayName.trim().filter { !it.isISOControl() }.take(30).ifBlank { "Guest" }
        _authBusy.value = true
        _errorBanner.value = null
        scope.launch {
            var ok = false
            try {
                val payload = JSONObject().put("name", cleanName).toString()
                val req = Request.Builder()
                    .url("$BASE_HTTP/v1/users")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .build()
                restHttp.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        _errorBanner.value = "Guest sign-in failed (HTTP ${resp.code})."
                        return@use
                    }
                    val root = JSONObject(body)
                    val id = root.optString("id", "")
                    val token = root.optString("token", "")
                    val name = root.optString("name", cleanName).ifBlank { cleanName }
                    if (id.isBlank() || token.isBlank()) {
                        _errorBanner.value = "Invalid guest response from server."
                        return@use
                    }
                    // Assign a clean guest @username immediately (Auvalys restricts PUT /username to Google accounts -> HTTP 403)
                    val baseSlug = cleanName.lowercase().replace(Regex("[^a-z0-9]"), "").take(11).ifBlank { "guest" }
                    val suffix = (1000 + SecureRandom().nextInt(9000)).toString()
                    val guestHandle = "${baseSlug}_$suffix".take(20)
                    val acc = AuvalysAccount(
                        id = id,
                        name = name,
                        username = guestHandle,
                        token = token,
                        avatar = null,
                        role = "guest",
                        isGuest = true,
                    )
                    saveAccount(appCtx, acc)
                    connectIfNeeded(appCtx)
                    refreshPublicRooms()
                    ok = true
                }
            } catch (e: Throwable) {
                Log.w(TAG, "signInAsGuest error: ${e.message}")
                _errorBanner.value = "Could not reach Auvalys server."
            } finally {
                _authBusy.value = false
                withContext(Dispatchers.Main) { onDone(ok) }
            }
        }
    }

    /** Changes the user's display name directly on `srv.auvalys.id` (`PATCH /v1/users/me`) and locally. */
    fun renameDisplayName(context: Context, rawName: String, onDone: (Boolean) -> Unit = {}) {
        val appCtx = context.applicationContext
        val clean = rawName.trim().filter { !it.isISOControl() }.take(30)
        if (clean.isBlank()) {
            _errorBanner.value = "Name cannot be empty."
            onDone(false)
            return
        }
        val acc = _account.value ?: return
        _authBusy.value = true
        _errorBanner.value = null
        scope.launch {
            var ok = false
            try {
                val payload = JSONObject().put("name", clean).toString()
                val req = Request.Builder()
                    .url("$BASE_HTTP/v1/users/me")
                    .header("User-Agent", USER_AGENT)
                    .header("Authorization", "Bearer ${acc.token}")
                    .header("Accept", "application/json")
                    .patch(payload.toRequestBody(JSON_MEDIA))
                    .build()
                restHttp.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val serverName = runCatching {
                            JSONObject(body).optString("name", "").takeIf { it.isNotBlank() }
                        }.getOrNull() ?: clean
                        saveAccount(appCtx, acc.copy(name = serverName))
                        _activeRoom.value?.let { room ->
                            _activeRoom.value = room.copy(
                                members = room.members.map { m -> if (m.id == acc.id) m.copy(name = serverName) else m },
                            )
                        }
                        ok = true
                    } else {
                        _errorBanner.value = "Could not rename profile (HTTP ${resp.code})."
                    }
                }
            } catch (_: Throwable) {
                _errorBanner.value = "Could not reach Auvalys server."
            } finally {
                _authBusy.value = false
                withContext(Dispatchers.Main) { onDone(ok) }
            }
        }
    }

    fun onAuthRedirect(context: Context, uriString: String?) {
        if (uriString.isNullOrBlank()) return
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return
        val err = uri.getQueryParameter("error")
        if (!err.isNullOrBlank()) {
            _errorBanner.value = "Sign-in cancelled ($err)."
            return
        }
        val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() } ?: return
        val state = uri.getQueryParameter("state")?.takeIf { it.isNotBlank() } ?: return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val expectedState = prefs.getString("pending_state", null)
        val verifier = prefs.getString("pending_verifier", null)
        if (expectedState != state || verifier.isNullOrBlank()) {
            _errorBanner.value = "Sign-in session expired. Please try again."
            return
        }
        prefs.edit().remove("pending_state").remove("pending_verifier").remove("pending_at").apply()
        _authBusy.value = true
        _errorBanner.value = null
        scope.launch {
            try {
                val payload = JSONObject().apply {
                    put("code", code)
                    put("verifier", verifier)
                    put("label", (Build.MODEL ?: "Android").take(40))
                }.toString()
                val existingGuestToken = _account.value?.takeIf { it.isGuest }?.token
                val reqBuilder = Request.Builder()
                    .url("$BASE_HTTP/v1/auth/handoff")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .post(payload.toRequestBody(JSON_MEDIA))
                if (!existingGuestToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $existingGuestToken")
                }
                val req = reqBuilder.build()
                restHttp.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        _errorBanner.value = "Sign-in failed (HTTP ${resp.code})."
                        return@use
                    }
                    val root = JSONObject(body)
                    val token = root.optString("token", "")
                    val user = root.optJSONObject("user")
                    val id = user?.optString("id", "").orEmpty()
                    if (token.isBlank() || id.isBlank()) {
                        _errorBanner.value = "Invalid sign-in response from Auvalys server."
                        return@use
                    }
                    val acc = AuvalysAccount(
                        id = id,
                        name = user?.optString("name", "Listener").orEmpty().ifBlank { "Listener" },
                        username = user?.optString("username", "")?.takeIf { it.isNotBlank() && it != "null" },
                        token = token,
                        avatar = user?.optString("avatar", "")?.takeIf { it.isNotBlank() && it != "null" },
                        role = user?.optString("role", "user").orEmpty().ifBlank { "user" },
                    )
                    saveAccount(context, acc.copy(isGuest = false))
                    showSheet.value = true
                    connectIfNeeded(context)
                    refreshPublicRooms()
                    // Automatically sync Google profile photo to Auvalys server so other listeners see it!
                    if (acc.avatar.isNullOrBlank() && !syncedGoogleAvatar.isNullOrBlank()) {
                        syncGoogleAvatarToServer(context, syncedGoogleAvatar!!)
                    }
                }
            } catch (e: Throwable) {
                Log.w(TAG, "handoff error: ${e.message}")
                _errorBanner.value = "Could not reach Auvalys server."
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun setUsername(context: Context, rawUsername: String, onDone: (Boolean) -> Unit = {}) {
        val clean = rawUsername.trim().lowercase().removePrefix("@")
        if (!clean.matches(Regex("^[a-z0-9._]{3,20}$"))) {
            _errorBanner.value = "Username must be 3–20 lowercase letters, numbers, dots, or underscores."
            onDone(false)
            return
        }
        val acc = _account.value ?: return
        _authBusy.value = true
        _errorBanner.value = null
        scope.launch {
            var ok = false
            try {
                val payload = JSONObject().put("username", clean).toString()
                val req = Request.Builder()
                    .url("$BASE_HTTP/v1/users/me/username")
                    .header("User-Agent", USER_AGENT)
                    .header("Authorization", "Bearer ${acc.token}")
                    .header("Accept", "application/json")
                    .put(payload.toRequestBody(JSON_MEDIA))
                    .build()
                restHttp.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val errCode = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    if (resp.isSuccessful || acc.isGuest || resp.code == 403 || errCode == "need_account") {
                        // Guest accounts cannot claim global Auvalys @handles (HTTP 403), so persist handle locally & sync display name via PATCH /v1/users/me
                        if (!resp.isSuccessful && (acc.isGuest || resp.code == 403)) {
                            runCatching {
                                val patchReq = Request.Builder()
                                    .url("$BASE_HTTP/v1/users/me")
                                    .header("User-Agent", USER_AGENT)
                                    .header("Authorization", "Bearer ${acc.token}")
                                    .header("Accept", "application/json")
                                    .patch(JSONObject().put("name", clean).toString().toRequestBody(JSON_MEDIA))
                                    .build()
                                restHttp.newCall(patchReq).execute().close()
                            }
                        }
                        saveAccount(context, acc.copy(username = clean))
                        _errorBanner.value = null
                        ok = true
                        connectIfNeeded(context)
                    } else {
                        _errorBanner.value = when (errCode) {
                            "taken" -> "That username is already taken."
                            "reserved" -> "That username is reserved."
                            "too_soon" -> "Username can only be changed every 30 days."
                            else -> "Could not save username (HTTP ${resp.code})."
                        }
                    }
                }
            } catch (_: Throwable) {
                _errorBanner.value = "Could not reach Auvalys server."
            } finally {
                _authBusy.value = false
                withContext(Dispatchers.Main) { onDone(ok) }
            }
        }
    }

    fun signOut(context: Context) {
        leaveRoom()
        disconnect()
        saveAccount(context, null)
        _errorBanner.value = null
    }

    // ---- Public Rooms (GET /v1/rooms) ----

    fun refreshPublicRooms() {
        val token = _account.value?.token
        _roomsLoading.value = true
        scope.launch {
            try {
                val reqBuilder = Request.Builder()
                    .url("$BASE_HTTP/v1/rooms")
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                if (!token.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }
                restHttp.newCall(reqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return@use
                    val arr = JSONObject(body).optJSONArray("rooms") ?: JSONArray()
                    val list = mutableListOf<AuvalysPublicRoom>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id", "")
                        if (id.isBlank()) continue
                        val hostObj = o.optJSONObject("host")
                        val hostName = hostObj?.optString("username", "")?.takeIf { it.isNotBlank() && it != "null" }?.let { "@$it" }
                            ?: hostObj?.optString("name", "Host").orEmpty()
                        val songObj = o.optJSONObject("song")
                        val artistsArr = songObj?.optJSONArray("artists")
                        val artistStr = if (artistsArr != null && artistsArr.length() > 0) {
                            (0 until artistsArr.length()).mapNotNull { artistsArr.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
                        } else null
                        list.add(
                            AuvalysPublicRoom(
                                id = id,
                                code = o.optString("code", ""),
                                name = o.optString("name", "Listening Room"),
                                hostName = hostName,
                                members = o.optInt("members", 1),
                                songTitle = songObj?.optString("title", "")?.takeIf { it.isNotBlank() },
                                songArtist = artistStr,
                                songThumb = songObj?.optString("thumb", "")?.takeIf { it.isNotBlank() && it != "null" },
                            ),
                        )
                    }
                    _publicRooms.value = list
                }
            } catch (e: Throwable) {
                Log.w(TAG, "refreshPublicRooms failed: ${e.message}")
            } finally {
                _roomsLoading.value = false
            }
        }
    }

    // ---- WebSocket Connection (`wss://srv.auvalys.id/v1/live`) ----

    fun connectIfNeeded(context: Context) {
        init(context)
        val acc = _account.value ?: return
        if (ws != null && (_connectionState.value == "ONLINE" || _connectionState.value == "CONNECTING")) return
        _connectionState.value = "CONNECTING"
        val req = Request.Builder()
            .url(BASE_WS)
            .header("User-Agent", USER_AGENT)
            .header("Authorization", "Bearer ${acc.token}")
            .build()
        ws = http.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connectionState.value = "ONLINE"
                _errorBanner.value = null
                bestRttMs = Long.MAX_VALUE
                sendPing(webSocket)
                // Rejoin room if reconnecting
                val existing = _activeRoom.value
                val pending = pendingJoinCode.value
                if (existing != null) {
                    sendFrame(JSONObject().put("t", "room.join").put("id", existing.id).put("n", nextNonce()))
                } else if (!pending.isNullOrBlank()) {
                    pendingJoinCode.value = null
                    joinRoom(pending)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingFrame(context, text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (ws === webSocket) ws = null
                if (response?.code == 401) {
                    _connectionState.value = "ERROR"
                    _errorBanner.value = "Session expired. Please sign in with Google again."
                    saveAccount(context, null)
                    return
                }
                _connectionState.value = "OFF"
                scheduleReconnect(context)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (ws === webSocket) ws = null
                _connectionState.value = "OFF"
                if (_activeRoom.value != null && code != 1000) {
                    scheduleReconnect(context)
                }
            }
        })
    }

    private fun scheduleReconnect(context: Context) {
        if (_activeRoom.value == null && !showSheet.value) return
        if (_account.value == null) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3_000L)
            if (_account.value != null && (_activeRoom.value != null || showSheet.value)) {
                connectIfNeeded(context)
            }
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        currentChatChannel = null
        ws?.close(1000, "closed")
        ws = null
        _connectionState.value = "OFF"
    }

    private fun nextNonce(): String = nonceCounter.getAndIncrement().toString()

    private fun sendPing(webSocket: WebSocket) {
        val now = SystemClock.elapsedRealtime()
        webSocket.send(JSONObject().put("t", "ping").put("c", now).toString())
    }

    private fun sendFrame(obj: JSONObject): Boolean {
        val sock = ws ?: return false
        return sock.send(obj.toString())
    }

    fun extractRoomCode(raw: String): String {
        val trimmed = raw.trim()
        val match = Regex("(?:https?://)?srv\\.auvalys\\.id/r/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(trimmed)
        return (match?.groupValues?.getOrNull(1) ?: trimmed).trim().uppercase()
    }

    private fun clearLeaveSuppression() { suppressRoomSyncUntilMs = 0L; lastLeftRoomId = null }

    fun createRoom(context: Context, name: String, isPublic: Boolean, controlAll: Boolean, allowSuggest: Boolean = true) {
        connectIfNeeded(context)
        val cleanName = name.trim().ifBlank { "Studios Room" }.take(40)
        scope.launch {
            waitUntilOnline()
            val sent = sendFrame(
                JSONObject()
                    .put("t", "room.create")
                    .put("name", cleanName)
                    .put("public", isPublic)
                    .put("control", if (controlAll) "all" else "host")
                    .put("suggest", allowSuggest)
                    .put("n", nextNonce()),
            )
            if (!sent) _errorBanner.value = "Not connected to Auvalys server yet."
        }
    }

    fun joinRoom(rawCodeOrLink: String) {
        val code = extractRoomCode(rawCodeOrLink)
        if (code.isBlank()) {
            _errorBanner.value = "Enter a valid room code or invite link."
            return
        }
        scope.launch {
            waitUntilOnline()
            val sent = sendFrame(
                JSONObject()
                    .put("t", "room.join")
                    .put("code", code)
                    .put("n", nextNonce()),
            )
            if (!sent) _errorBanner.value = "Not connected to Auvalys server yet."
        }
    }

    fun leaveRoom() {
        lastLeftRoomId = _activeRoom.value?.id
        suppressRoomSyncUntilMs = System.currentTimeMillis() + 6_500L
        val ch = currentChatChannel
        if (ch != null) {
            sendFrame(JSONObject().put("t", "chat.unsub").put("ch", ch))
            currentChatChannel = null
        }
        sendFrame(JSONObject().put("t", "room.leave").put("n", nextNonce()))
        _activeRoom.value = null
        isFreeTimeline.value = false
        lastSyncedPlay.value = null
        roomQueue.value = emptyList()
        roomSuggestions.value = emptyList()
        lastHostBroadcastSongId = null
        lastHostBroadcastAtMonoMs = 0L
        listeningPillShownRoomId.value = null
        _chatMessages.value = emptyList()
        lastBroadcastKey = ""
    }

    fun endRoom() {
        lastLeftRoomId = _activeRoom.value?.id
        suppressRoomSyncUntilMs = System.currentTimeMillis() + 6_500L
        val ch = currentChatChannel
        if (ch != null) {
            sendFrame(JSONObject().put("t", "chat.unsub").put("ch", ch))
            currentChatChannel = null
        }
        sendFrame(JSONObject().put("t", "room.end").put("n", nextNonce()))
        _activeRoom.value = null
        isFreeTimeline.value = false
        lastSyncedPlay.value = null
        roomQueue.value = emptyList()
        roomSuggestions.value = emptyList()
        lastHostBroadcastSongId = null
        lastHostBroadcastAtMonoMs = 0L
        listeningPillShownRoomId.value = null
        _chatMessages.value = emptyList()
        lastBroadcastKey = ""
    }

    fun subscribeGlobalChat(context: Context) {
        connectIfNeeded(context)
        scope.launch {
            waitUntilOnline()
            sendFrame(JSONObject().put("t", "chat.sub").put("ch", "global"))
        }
    }

    fun sendGlobalChat(text: String, replyToId: String? = null) {
        val clean = text.trim().take(300)
        if (clean.isBlank()) return
        val frame = JSONObject()
            .put("t", "chat.send")
            .put("ch", "global")
            .put("text", clean)
            .put("n", nextNonce())
        if (!replyToId.isNullOrBlank()) frame.put("replyTo", replyToId)
        sendFrame(frame)
    }

    fun sendGlobalRoomInvite(): Boolean {
        if (_activeRoom.value == null) {
            _errorBanner.value = "Join or create a room first to share an invite."
            return false
        }
        return sendFrame(
            JSONObject()
                .put("t", "chat.send")
                .put("ch", "global")
                .put("invite", true)
                .put("n", nextNonce()),
        )
    }

    fun suggestSong(song: AuvalysLiveSong): Boolean {
        return sendFrame(
            JSONObject()
                .put("t", "suggest.add")
                .put("song", encodeSong(song))
                .put("n", nextNonce()),
        )
    }

    fun updateRoomSettings(isPublic: Boolean, controlAll: Boolean, allowSuggest: Boolean): Boolean {
        val cur = _activeRoom.value ?: return false
        if (!isHost()) return false
        _activeRoom.value = cur.copy(
            isPublic = isPublic,
            controlAll = controlAll,
            suggestEnabled = allowSuggest,
        )
        return sendFrame(
            JSONObject()
                .put("t", "room.update")
                .put("public", isPublic)
                .put("control", if (controlAll) "all" else "host")
                .put("suggest", allowSuggest)
                .put("n", nextNonce()),
        )
    }

    fun kickMember(memberId: String): Boolean {
        val cur = _activeRoom.value ?: return false
        if (!isHost() || memberId == cur.hostId) return false
        _activeRoom.value = cur.copy(members = cur.members.filterNot { it.id == memberId })
        return sendFrame(
            JSONObject()
                .put("t", "room.kick")
                .put("userId", memberId)
                .put("memberId", memberId)
                .put("n", nextNonce()),
        )
    }

    fun transferHost(memberId: String): Boolean {
        val cur = _activeRoom.value ?: return false
        if (!isHost() || memberId == cur.hostId) return false
        _activeRoom.value = cur.copy(hostId = memberId)
        return sendFrame(
            JSONObject()
                .put("t", "room.transfer")
                .put("userId", memberId)
                .put("hostId", memberId)
                .put("n", nextNonce()),
        )
    }

    fun dismissSuggestion(suggestionId: String) {
        roomSuggestions.value = roomSuggestions.value.filterNot { it.id == suggestionId }
        sendFrame(
            JSONObject()
                .put("t", "suggest.remove")
                .put("id", suggestionId)
                .put("n", nextNonce()),
        )
    }

    fun sendChat(text: String, replyToId: String? = null) {
        val room = _activeRoom.value ?: return
        val clean = text.trim().take(300)
        if (clean.isBlank()) return
        val ch = "room:${room.id}"
        val frame = JSONObject()
            .put("t", "chat.send")
            .put("ch", ch)
            .put("text", clean)
            .put("n", nextNonce())
        if (!replyToId.isNullOrBlank()) frame.put("replyTo", replyToId)
        sendFrame(frame)
    }

    fun broadcastPlayState(
        songId: String?,
        title: String,
        artist: String,
        thumb: String?,
        durSec: Int?,
        posMs: Long,
        playing: Boolean,
        queue: List<AuvalysLiveSong> = emptyList(),
        force: Boolean = false,
    ) {
        if (!canControlPlayback()) return
        val validId = songId?.takeIf { it.isNotBlank() && !it.startsWith("content://") && !it.startsWith("file://") && it.matches(Regex("^[A-Za-z0-9_.:|-]{2,96}$")) }
        val songChanged = validId != lastHostBroadcastSongId
        val now = SystemClock.elapsedRealtime()
        if (!force && !songChanged && now < suppressBroadcastUntilMs) return
        val qKey = queue.take(20).joinToString(",") { it.id }
        val key = "$validId|$playing|${posMs / 2500L}|$qKey"
        if (!force && !songChanged && key == lastBroadcastKey && now - lastBroadcastAtMs < 4_000L) return
        lastBroadcastKey = key
        lastBroadcastAtMs = now
        lastHostBroadcastSongId = validId
        lastHostBroadcastAtMonoMs = now

        // Optimistically update activeRoom & lastSyncedPlay immediately so host UI never lags on previous track
        val curRoom = _activeRoom.value
        val localSong = if (validId != null) {
            AuvalysLiveSong(validId, title, listOf(artist), thumb, durSec)
        } else null
        val localPlay = AuvalysLivePlay(
            song = localSong,
            posMs = posMs.coerceAtLeast(0L),
            playing = playing && validId != null,
            serverAtMs = serverNowMs(),
            by = _account.value?.id,
            queue = queue.take(20),
        )
        if (curRoom != null) {
            _activeRoom.value = curRoom.copy(play = localPlay)
            lastSyncedPlay.value = localPlay
            roomQueue.value = queue.take(20)
        }

        val frame = JSONObject().apply {
            put("t", "play.state")
            if (validId != null) {
                put("song", encodeSong(AuvalysLiveSong(validId, title, listOf(artist), thumb, durSec)))
            } else {
                put("song", JSONObject.NULL)
            }
            put("pos", posMs.coerceAtLeast(0L))
            put("playing", playing && validId != null)
            val qArr = JSONArray()
            queue.take(20).forEach { q ->
                if (q.id.isNotBlank() && !q.id.startsWith("content://") && !q.id.startsWith("file://") && q.id.matches(Regex("^[A-Za-z0-9_.:|-]{2,96}$"))) qArr.put(encodeSong(q))
            }
            put("queue", qArr)
        }
        sendFrame(frame)
    }

    private fun encodeSong(s: AuvalysLiveSong): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("title", s.title.take(120))
        val a = JSONArray()
        s.artists.filter { it.isNotBlank() }.take(4).forEach { a.put(it.take(60)) }
        put("artists", a)
        if (!s.thumb.isNullOrBlank()) put("thumb", s.thumb.take(300))
        if (s.durSec != null && s.durSec > 0) put("dur", s.durSec)
    }

    private suspend fun waitUntilOnline() {
        repeat(20) {
            if (_connectionState.value == "ONLINE" && ws != null) return
            delay(150L)
        }
    }

    private fun handleIncomingFrame(context: Context, text: String) {
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return
        when (o.optString("t")) {
            "welcome" -> {
                val me = o.optJSONObject("me")
                val cur = _account.value
                if (me != null && cur != null && me.optString("id") == cur.id) {
                    val uname = me.optString("username", "").takeIf { it.isNotBlank() && it != "null" }
                    val name = me.optString("name", cur.name).ifBlank { cur.name }
                    val av = cleanPhotoUrl(me.optString("avatar", "")) ?: cur.avatar
                    if (uname != cur.username || name != cur.name || av != cur.avatar) {
                        saveAccount(context, cur.copy(name = name, username = uname, avatar = av))
                    }
                }
            }
            "pong" -> {
                val c = o.optLong("c", 0L)
                val s = o.optLong("s", 0L)
                if (c > 0L && s > 0L) {
                    val now = SystemClock.elapsedRealtime()
                    val rtt = (now - c).coerceAtLeast(0L)
                    if (rtt < bestRttMs) {
                        bestRttMs = rtt
                        clockOffsetMs = s - (c + rtt / 2L)
                    }
                }
            }
            "error" -> {
                val code = o.optString("code", "server")
                val msg = o.optString("message", "").takeIf { it.isNotBlank() }
                _errorBanner.value = msg ?: when (code) {
                    "need_username" -> "Set a @username first to join or create a room."
                    "need_account" -> "Guest Mode active · Sign in with Google for Auvalys Global Rooms."
                    "not_found" -> "Room not found or already ended."
                    "full" -> "This room is full."
                    "forbidden" -> "You don't have permission for that action."
                    "slow_mode" -> "Slow down — sending messages too fast."
                    else -> "Server error: $code"
                }
            }
            "room.state" -> {
                val r = o.optJSONObject("room") ?: return
                val room = parseRoom(r) ?: return
                if (System.currentTimeMillis() < suppressRoomSyncUntilMs && (lastLeftRoomId == null || room.id == lastLeftRoomId)) {
                    sendFrame(JSONObject().put("t", "room.leave").put("n", nextNonce()))
                    return
                }
                val meId = _account.value?.id
                val amHost = meId != null && room.hostId == meId
                val nowMono = SystemClock.elapsedRealtime()
                val keepHostPlay = amHost &&
                    lastHostBroadcastSongId != null &&
                    (nowMono - lastHostBroadcastAtMonoMs) < 8_000L &&
                    room.play?.song?.id != lastHostBroadcastSongId &&
                    (!room.controlAll || room.play?.by == null || room.play.by == meId)
                val mergedRoom = if (keepHostPlay) {
                    room.copy(play = _activeRoom.value?.play ?: room.play)
                } else room
                _activeRoom.value = mergedRoom
                _errorBanner.value = null
                val ch = "room:${mergedRoom.id}"
                if (currentChatChannel != ch) {
                    currentChatChannel = ch
                    _chatMessages.value = emptyList()
                    sendFrame(JSONObject().put("t", "chat.sub").put("ch", ch))
                }
                if (!keepHostPlay) {
                    roomQueue.value = mergedRoom.play?.queue.orEmpty()
                }
                // Never yank host's local player on room.state echo when host is controlling playback
                if (!amHost || (mergedRoom.controlAll && mergedRoom.play?.by != null && mergedRoom.play.by != meId)) {
                    mergedRoom.play?.let { p ->
                        if (p.song != null) _incomingPlay.tryEmit(p)
                    }
                } else if (amHost && mergedRoom.play?.song == null) {
                    // Newly created empty room: seed immediately with host's active track & queue
                    requestHostBroadcast()
                }
            }
            "room.member" -> {
                val cur = _activeRoom.value ?: return
                val list = cur.members.toMutableList()
                o.optJSONObject("joined")?.let { j ->
                    val m = parseMember(j)
                    if (m != null && list.none { it.id == m.id }) list.add(m)
                }
                o.optJSONObject("left")?.let { l ->
                    val lid = l.optString("id", "")
                    list.removeAll { it.id == lid }
                }
                _activeRoom.value = cur.copy(members = list)
            }
            "play.state" -> {
                val curRoom = _activeRoom.value ?: return
                if (System.currentTimeMillis() < suppressRoomSyncUntilMs) return
                val play = parsePlay(o)
                val meId = _account.value?.id
                val amHost = meId != null && curRoom.hostId == meId
                val nowMono = SystemClock.elapsedRealtime()
                // Host is authoritative when controlAll is off, or when receiving our own delayed server echo
                val isSelfOrHostAuth = (amHost && !curRoom.controlAll) || (amHost && (play.by == null || play.by == meId))
                if (isSelfOrHostAuth) {
                    val staleEcho = lastHostBroadcastSongId != null &&
                        play.song?.id != lastHostBroadcastSongId &&
                        (nowMono - lastHostBroadcastAtMonoMs) < 8_000L
                    if (!staleEcho) {
                        _activeRoom.value = curRoom.copy(play = play)
                        roomQueue.value = play.queue
                    }
                    return
                }
                roomQueue.value = play.queue
                _activeRoom.value = curRoom.copy(play = play)
                if (play.by != null && play.by != meId) {
                    _incomingPlay.tryEmit(play)
                } else if (!amHost && play.by == null) {
                    _incomingPlay.tryEmit(play)
                }
            }
            "suggest.added", "suggest.new" -> {
                val sObj = o.optJSONObject("song") ?: o.optJSONObject("suggestion")?.optJSONObject("song") ?: return
                val sId = sObj.optString("id", "")
                if (sId.isBlank()) return
                val artistsArr = sObj.optJSONArray("artists")
                val artists = mutableListOf<String>()
                if (artistsArr != null) {
                    for (i in 0 until artistsArr.length()) {
                        val a = artistsArr.optString(i, "")
                        if (a.isNotBlank()) artists.add(a)
                    }
                }
                val liveSong = AuvalysLiveSong(
                    id = sId,
                    title = sObj.optString("title", "Suggested Track"),
                    artists = artists,
                    thumb = cleanPhotoUrl(sObj.optString("thumb", "")),
                    durSec = sObj.optInt("dur", 0).takeIf { it > 0 },
                )
                val sugId = o.optString("id", "").ifBlank { "${sId}_${System.currentTimeMillis()}" }
                val byName = o.optJSONObject("by")?.optString("name", "")
                    ?: o.optString("byName", "Listener").ifBlank { "Listener" }
                val byId = o.optJSONObject("by")?.optString("id", "") ?: o.optString("byId", "")
                val curList = roomSuggestions.value.toMutableList()
                if (curList.none { it.song.id == liveSong.id }) {
                    curList.add(AuvalysSuggestedSong(sugId, liveSong, byName, byId))
                    roomSuggestions.value = curList.takeLast(30)
                }
            }
            "suggest.removed" -> {
                val sid = o.optString("id", "")
                if (sid.isNotBlank()) {
                    roomSuggestions.value = roomSuggestions.value.filterNot { it.id == sid || it.song.id == sid }
                }
            }
            "room.ended", "room.kicked" -> {
                val wasKicked = o.optString("t") == "room.kicked"
                currentChatChannel = null
                _activeRoom.value = null
        isFreeTimeline.value = false
        lastSyncedPlay.value = null
        roomQueue.value = emptyList()
        roomSuggestions.value = emptyList()
        lastHostBroadcastSongId = null
        lastHostBroadcastAtMonoMs = 0L
        listeningPillShownRoomId.value = null
                _chatMessages.value = emptyList()
                _errorBanner.value = if (wasKicked) "You were removed from the room." else "The host ended the room."
            }
            "chat.history" -> {
                val ch = o.optString("ch", "")
                val arr = o.optJSONArray("msgs") ?: return
                val meId = _account.value?.id
                val parsed = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { parseMsg(it, meId) }
                }
                if (ch == "global") _globalMessages.value = parsed else _chatMessages.value = parsed
            }
            "chat.msg" -> {
                val ch = o.optString("ch", "")
                val msgObj = o.optJSONObject("msg") ?: return
                val parsed = parseMsg(msgObj, _account.value?.id) ?: return
                val target = if (ch == "global") _globalMessages else _chatMessages
                val list = target.value.toMutableList()
                if (list.none { it.id == parsed.id }) {
                    list.add(parsed)
                    target.value = list.takeLast(120)
                }
            }
            "presence" -> {
                _onlineCount.value = o.optInt("online", 0).coerceAtLeast(0)
            }
        }
    }

    private fun parseRoom(o: JSONObject): AuvalysLiveRoom? {
        val id = o.optString("id", "")
        if (id.isBlank()) return null
        val membersArr = o.optJSONArray("members") ?: JSONArray()
        val members = (0 until membersArr.length()).mapNotNull { i ->
            membersArr.optJSONObject(i)?.let { parseMember(it) }
        }
        val play = o.optJSONObject("play")?.let { parsePlay(it) }
        return AuvalysLiveRoom(
            id = id,
            code = o.optString("code", ""),
            name = o.optString("name", "Listening Room"),
            hostId = o.optString("host", ""),
            isPublic = o.optBoolean("public", false),
            controlAll = o.optString("control", "host") == "all",
            suggestEnabled = o.optBoolean("suggest", true),
            members = members,
            play = play,
        )
    }

    private fun cleanPhotoUrl(raw: String?): String? =
        raw?.trim()?.takeIf { it.startsWith("https://") && it.length <= 500 && it != "null" }

    private fun parseMember(o: JSONObject): AuvalysLiveMember? {
        val id = o.optString("id", "")
        if (id.isBlank()) return null
        return AuvalysLiveMember(
            id = id,
            username = o.optString("username", "").takeIf { it.isNotBlank() && it != "null" },
            name = o.optString("name", "Listener").ifBlank { "Listener" },
            joinedAt = o.optLong("joinedAt", 0L),
            avatar = cleanPhotoUrl(o.optString("avatar", "")),
        )
    }

    private fun parsePlay(o: JSONObject): AuvalysLivePlay {
        val songObj = o.optJSONObject("song")
        val song = if (songObj != null && songObj.optString("id", "").isNotBlank()) {
            val aArr = songObj.optJSONArray("artists")
            val artists = if (aArr != null) {
                (0 until aArr.length()).mapNotNull { aArr.optString(it).takeIf(String::isNotBlank) }
            } else emptyList()
            AuvalysLiveSong(
                id = songObj.optString("id"),
                title = songObj.optString("title", "Unknown Track"),
                artists = artists,
                thumb = songObj.optString("thumb", "").takeIf { it.isNotBlank() && it != "null" },
                durSec = songObj.optInt("dur", 0).takeIf { it > 0 },
            )
        } else null
        val qArr = o.optJSONArray("queue")
        val queueList = if (qArr != null) {
            (0 until qArr.length()).mapNotNull { i ->
                val qo = qArr.optJSONObject(i) ?: return@mapNotNull null
                val qid = qo.optString("id", "")
                if (qid.isBlank()) return@mapNotNull null
                val qa = qo.optJSONArray("artists")
                val qArtists = if (qa != null) {
                    (0 until qa.length()).mapNotNull { qa.optString(it).takeIf(String::isNotBlank) }
                } else emptyList()
                AuvalysLiveSong(
                    id = qid,
                    title = qo.optString("title", "Unknown Track"),
                    artists = qArtists,
                    thumb = qo.optString("thumb", "").takeIf { it.isNotBlank() && it != "null" },
                    durSec = qo.optInt("dur", 0).takeIf { it > 0 },
                )
            }
        } else emptyList()
        return AuvalysLivePlay(
            song = song,
            posMs = o.optLong("pos", 0L).coerceAtLeast(0L),
            playing = o.optBoolean("playing", false),
            serverAtMs = o.optLong("at", 0L),
            by = o.optString("by", "").takeIf { it.isNotBlank() && it != "null" },
            queue = queueList,
        )
    }

    private fun parseMsg(o: JSONObject, meId: String?): AuvalysChatMessage? {
        val id = o.optString("id", "")
        if (id.isBlank()) return null
        val user = o.optJSONObject("user")
        val uid = user?.optString("id", "").orEmpty()
        val invObj = o.optJSONObject("invite")
        val invite = if (invObj != null) {
            val code = invObj.optString("code", "").trim()
            if (code.isNotBlank()) {
                val hostObj = invObj.optJSONObject("host")
                val hostName = hostObj?.optString("username", "")?.takeIf { it.isNotBlank() && it != "null" }?.let { "@$it" }
                    ?: hostObj?.optString("name", "Host").orEmpty().ifBlank { "Host" }
                val songObj = invObj.optJSONObject("song")
                val aArr = songObj?.optJSONArray("artists")
                val artistStr = if (aArr != null && aArr.length() > 0) {
                    (0 until aArr.length()).mapNotNull { aArr.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
                } else null
                AuvalysLiveInvite(
                    code = code,
                    name = invObj.optString("name", "Listening Room").ifBlank { "Listening Room" },
                    hostName = hostName,
                    members = invObj.optInt("members", 1).coerceIn(0, 999),
                    songTitle = songObj?.optString("title", "")?.takeIf { it.isNotBlank() },
                    songArtist = artistStr,
                    songThumb = cleanPhotoUrl(songObj?.optString("thumb", "")),
                )
            } else null
        } else null
        val repObj = o.optJSONObject("reply") ?: o.optJSONObject("replyTo")
        val reply = if (repObj != null) {
            val rId = repObj.optString("id", "").ifBlank { repObj.optString("msgId", "") }
            val rUser = repObj.optJSONObject("user")
            val rName = rUser?.optString("name", "")?.takeIf { it.isNotBlank() }
                ?: repObj.optString("senderName", "").takeIf { it.isNotBlank() }
                ?: repObj.optString("name", "Listener")
            val rText = repObj.optString("text", "")
            if (rText.isNotBlank() || rId.isNotBlank()) AuvalysChatReply(rId, rName, rText) else null
        } else null
        return AuvalysChatMessage(
            id = id,
            senderName = user?.optString("name", "Listener").orEmpty().ifBlank { "Listener" },
            senderUsername = user?.optString("username", "")?.takeIf { it.isNotBlank() && it != "null" },
            text = o.optString("text", ""),
            atMs = o.optLong("at", 0L),
            isMine = meId != null && uid == meId,
            senderAvatar = cleanPhotoUrl(user?.optString("avatar", "")),
            invite = invite,
            reply = reply,
        )
    }
}
