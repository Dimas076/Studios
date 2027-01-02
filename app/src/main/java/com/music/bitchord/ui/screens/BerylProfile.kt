package com.music.bitchord.ui.screens

import coil3.compose.AsyncImage
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BerylProfileDialog(shownName: String, accountPhoto: String?, onAccount: () -> Unit, onDismiss: () -> Unit) {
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
        }
    }

    val accent = Color(0xFF7FE3C4)
    val card = Color(0xFF1A1D21)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0E1114)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1F4A3F))
                    .clickable { picker.launch("image/*") },
                contentAlignment = Alignment.Center,
            ) {
                Text(shownName.take(1).uppercase(), color = accent, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                val image: Any? = BerylProfile.photo ?: accountPhoto
                if (image != null) {
                    AsyncImage(
                        model = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(shownName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(18.dp))
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(40) },
                    singleLine = true,
                    label = { Text(tr("Name", "Nama")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                // An empty name goes back to the account's own.
                Button(
                    onClick = { BerylProfile.rename(draft); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF0E1114)),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(tr("Save", "Simpan")) }
            } else {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(card)) {
                    BerylProfileChoice(Icons.Rounded.Edit, tr("Change name", "Ubah nama")) { editing = true }
                    BerylProfileChoice(Icons.Rounded.PhotoCamera, tr("Change photo", "Ubah foto")) {
                        picker.launch("image/*")
                    }
                    if (BerylProfile.photo != null) {
                        BerylProfileChoice(Icons.Rounded.Delete, tr("Remove photo", "Hapus foto")) {
                            BerylProfile.removePhoto(context)
                        }
                    }
                    BerylProfileChoice(Icons.Rounded.AccountCircle, tr("Account and integrations", "Akun dan integrasi")) {
                        onDismiss()
                        onAccount()
                    }
                }
            }
        }
    }
}

@Composable
private fun BerylProfileChoice(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFF7FE3C4), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("\u203A", color = Color(0xFF6B7178), fontSize = 20.sp)
    }
}
