package com.music.bitchord.ui.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.ui.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The name and photo shown on Beryl's profile card. Both stay on this device:
 * the Google account is never touched. The name is the Listen Together
 * nickname, so a jam shows the same one.
 */
object BerylProfile {
    private const val PREFIX = "beryl_profile_"

    var name by mutableStateOf(runCatching { ListenTogether.nickname() }.getOrDefault(""))
        private set
    var photo by mutableStateOf<File?>(null)
        private set

    fun load(context: Context) {
        name = ListenTogether.nickname()
        photo = stored(context).firstOrNull()
    }

    fun rename(value: String) {
        ListenTogether.setNickname(value)
        name = ListenTogether.nickname()
    }

    fun removePhoto(context: Context) {
        stored(context).forEach { it.delete() }
        photo = null
    }

    /** Copies the picked image in, under a new file name so the old one isn't served from cache. */
    suspend fun setPhoto(context: Context, uri: Uri): Boolean {
        val saved = withContext(Dispatchers.IO) {
            runCatching {
                val target = File(context.filesDir, "$PREFIX${System.currentTimeMillis()}")
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    target.outputStream().use { input.copyTo(it) }
                }
                stored(context).filter { it != target }.forEach { it.delete() }
                target
            }.getOrNull()
        }
        if (saved != null) photo = saved
        return saved != null
    }

    private fun stored(context: Context): List<File> =
        context.filesDir.listFiles { file -> file.name.startsWith(PREFIX) }
            ?.sortedByDescending { it.name }
            .orEmpty()
}

/** What tapping the profile card offers. */
@Composable
internal fun BerylProfileDialog(shownName: String, onAccount: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(shownName) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            if (!BerylProfile.setPhoto(context, uri)) {
                Toast.makeText(context, tr("Couldn't read that photo", "Foto tidak bisa dibaca"), Toast.LENGTH_SHORT).show()
            }
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing) tr("Change name", "Ubah nama") else tr("Profile", "Profil")) },
        text = {
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(40) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Column {
                    BerylProfileChoice(tr("Change name", "Ubah nama")) { editing = true }
                    BerylProfileChoice(tr("Change photo", "Ubah foto")) { picker.launch("image/*") }
                    if (BerylProfile.photo != null) {
                        BerylProfileChoice(tr("Remove photo", "Hapus foto")) {
                            BerylProfile.removePhoto(context)
                            onDismiss()
                        }
                    }
                    BerylProfileChoice(tr("Account and integrations", "Akun dan integrasi")) {
                        onDismiss()
                        onAccount()
                    }
                }
            }
        },
        confirmButton = {
            if (editing) {
                // An empty name goes back to the account's own.
                TextButton(onClick = { BerylProfile.rename(draft); onDismiss() }) {
                    Text(tr("Save", "Simpan"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Close", "Tutup")) }
        },
    )
}

@Composable
private fun BerylProfileChoice(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    )
}
