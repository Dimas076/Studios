package com.auvalys.music.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.ui.graphics.vector.ImageVector
import com.auvalys.music.feature.appearance.IconStyle

object IconFamily {
    var style: IconStyle = IconStyle.IOS
}

object AuIcons {
    val Add: ImageVector get() = Icons.Rounded.Add
    val Back: ImageVector get() = Icons.AutoMirrored.Rounded.ArrowBack
    val Check: ImageVector get() = Icons.Rounded.Check
    val Copy: ImageVector get() = Icons.Rounded.ContentCopy
    val Download: ImageVector get() = Icons.Rounded.Download
    val Hand: ImageVector get() = Icons.Rounded.PanTool
    val Image: ImageVector get() = Icons.Rounded.Image
    val Pause: ImageVector get() = Icons.Rounded.Pause
    val Play: ImageVector get() = Icons.Rounded.PlayArrow
    val Replay: ImageVector get() = Icons.Rounded.Replay
    val Shuffle: ImageVector get() = Icons.Rounded.Shuffle
    val Sparkles: ImageVector get() = Icons.Rounded.AutoAwesome
    val Trash: ImageVector get() = Icons.Rounded.DeleteOutline
    val User: ImageVector get() = Icons.Rounded.Person
}
