package com.music.bitchord.ui.components

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Switch
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.SparkStreakStore
import com.music.bitchord.ui.tr

/** Kartu kecil streak di Beranda; mengikuti sakelar "Streak di Beranda". */
@Composable
fun BerylStreakCard() {
    val show by SparkStreakStore.showStreakOnHome.collectAsStateWithLifecycle()
    val days by SparkStreakStore.streakDays.collectAsStateWithLifecycle()
    var detail by remember { mutableStateOf(false) }
    // Before the return: switching the card off here must not take the panel with it.
    if (detail) BerylStreakSheet(onDismiss = { detail = false })
    if (!show) return
    val accent = Color(0xFF8FD9B6)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(accent.copy(alpha = 0.14f))
            .clickable { detail = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("\uD83D\uDD25", fontSize = 24.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr(if (days == 1) "1 day streak" else "$days day streak", "$days hari berturut-turut"),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = tr("Open Beryl daily to keep it going", "Buka Beryl setiap hari agar terus bertambah"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        Text("\u203A", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 20.sp)
    }
}

/** Rincian streak: dibuka dengan mengetuk kartunya. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BerylStreakSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val days by SparkStreakStore.streakDays.collectAsStateWithLifecycle()
    val longest by SparkStreakStore.longestStreak.collectAsStateWithLifecycle()
    val total by SparkStreakStore.totalDays.collectAsStateWithLifecycle()
    val show by SparkStreakStore.showStreakOnHome.collectAsStateWithLifecycle()
    val accent = Color(0xFF7FE3C4)
    val card = Color(0xFF1A1D21)
    // The next round number worth aiming for.
    val goal = listOf(3, 7, 14, 30, 60, 100, 180, 365).firstOrNull { it > days } ?: (days / 365 + 1) * 365

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0E1114)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("\uD83D\uDD25", fontSize = 56.sp)
            Text("$days", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
            Text(tr("day streak", "hari berturut-turut"), color = Color(0xFF969BA2), fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = tr("${goal - days} more to reach $goal days", "${goal - days} hari lagi menuju $goal hari"),
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(card)) {
                Box(Modifier.fillMaxWidth((days.toFloat() / goal).coerceIn(0.02f, 1f)).height(8.dp).background(accent))
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BerylStreakNumber(longest, tr("Longest", "Terpanjang"), card, Modifier.weight(1f))
                BerylStreakNumber(total, tr("Active days", "Hari aktif"), card, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(card)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("Show on Home", "Tampilkan di Beranda"),
                    color = Color.White,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = show, onCheckedChange = { SparkStreakStore.setShowStreakOnHome(context, it) })
            }
        }
    }
}

@Composable
private fun BerylStreakNumber(value: Int, label: String, card: Color, modifier: Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(card).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$value", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Color(0xFF969BA2), fontSize = 12.sp)
    }
}

