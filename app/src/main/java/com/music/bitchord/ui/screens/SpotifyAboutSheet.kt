package com.music.bitchord.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.ui.tr
import kotlinx.coroutines.launch

private val BerylPage = Color(0xFF0E1114)
private val BerylCard = Color(0xFF1A1D21)
private val BerylMuted = Color(0xFF969BA2)
private val BerylAccent = Color(0xFF7FE3C4)

/** Halaman Tentang Beryl: info aplikasi, pengembang, dan kredit proyek asal. */
@Composable
fun SpotifyAboutOverlay(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }

    fun dismissSmooth() {
        scope.launch {
            enter.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
            onDismiss()
        }
    }

    fun open(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    BackHandler { dismissSmooth() }

    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = (1f - enter.value) * size.width * 0.22f
                alpha = enter.value
            }
            .background(BerylPage)
            // Menahan sentuhan agar tidak tembus ke layar di belakang.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(BerylCard)
                        .clickable { dismissSmooth() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = tr("Back", "Kembali"),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = tr("About", "Tentang"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(Modifier.height(16.dp))

            var tapCount by remember { mutableIntStateOf(0) }
            var lastTapMs by remember { mutableLongStateOf(0L) }
            // Kartu profil: foto di atas, teks di latar terpisah.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(BerylCard)
                    .padding(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.about_beryl_banner),
                    contentDescription = "Zyferon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val now = android.os.SystemClock.elapsedRealtime()
                            tapCount = if (now - lastTapMs > 900L) 1 else tapCount + 1
                            lastTapMs = now
                            if (tapCount >= 4) {
                                tapCount = 0
                                com.music.bitchord.ui.SpotifyModState.showInternalPreview.value = true
                            }
                        },
                )
                Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
                    Text("Zyferon", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        tr(
                            "Beryl developer. A music app to enjoy together.",
                            "Pengembang Beryl. Aplikasi musik untuk dinikmati bersama.",
                        ),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = BerylMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        BerylStat(BuildConfig.VERSION_NAME, tr("Version", "Versi"), Modifier.weight(1f))
                        BerylStat("5", tr("Player styles", "Gaya pemutar"), Modifier.weight(1f))
                        BerylStat(tr("Free", "Gratis"), tr("Price", "Harga"), Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { open("https://t.me/Disabari") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tr("Get in touch", "Hubungi saya"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BerylPage)
                    }
                }
            }

            BerylSectionTitle(tr("Find me", "Temui saya"))
            BerylLinkRow("Telegram", "@Disabari", { open("https://t.me/Disabari") }) {
                Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        val plane = Path().apply {
                            moveTo(w * 0.92f, h * 0.14f)
                            lineTo(w * 0.08f, h * 0.48f)
                            lineTo(w * 0.34f, h * 0.58f)
                            lineTo(w * 0.78f, h * 0.28f)
                            lineTo(w * 0.44f, h * 0.64f)
                            lineTo(w * 0.74f, h * 0.86f)
                            close()
                        }
                        drawPath(plane, color = BerylAccent)
                    }
            }
            BerylLinkRow("Instagram", "@zyferon01", { open("https://www.instagram.com/zyferon01") }) {
                Canvas(modifier = Modifier.size(20.dp)) {
                        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = size.width * 0.11f)
                        val pad = size.width * 0.08f
                        drawRoundRect(
                            color = BerylAccent,
                            topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                            size = androidx.compose.ui.geometry.Size(size.width - pad * 2f, size.height - pad * 2f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.28f, size.width * 0.28f),
                            style = stroke,
                        )
                        drawCircle(
                            color = BerylAccent,
                            radius = size.width * 0.22f,
                            center = center,
                            style = stroke,
                        )
                        drawCircle(
                            color = BerylAccent,
                            radius = size.width * 0.065f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.74f, size.height * 0.26f),
                        )
                    }
            }
            BerylLinkRow("GitHub", "Dimas076", { open("https://github.com/Dimas076") }) {
                Canvas(modifier = Modifier.size(20.dp)) {
                        val w = size.width
                        val h = size.height
                        // Minimalist GitHub / Code Repo icon
                        val cat = Path().apply {
                            moveTo(w * 0.50f, h * 0.08f)
                            cubicTo(w * 0.25f, h * 0.08f, w * 0.08f, h * 0.26f, w * 0.08f, h * 0.51f)
                            cubicTo(w * 0.08f, h * 0.71f, w * 0.21f, h * 0.87f, w * 0.38f, h * 0.92f)
                            lineTo(w * 0.38f, h * 0.78f)
                            cubicTo(w * 0.27f, h * 0.80f, w * 0.24f, h * 0.72f, w * 0.24f, h * 0.72f)
                            cubicTo(w * 0.22f, h * 0.67f, w * 0.19f, h * 0.65f, w * 0.19f, h * 0.65f)
                            cubicTo(w * 0.25f, h * 0.64f, w * 0.28f, h * 0.70f, w * 0.28f, h * 0.70f)
                            cubicTo(w * 0.33f, h * 0.77f, w * 0.39f, h * 0.74f, w * 0.41f, h * 0.72f)
                            cubicTo(w * 0.32f, h * 0.70f, w * 0.24f, h * 0.64f, w * 0.24f, h * 0.49f)
                            cubicTo(w * 0.24f, h * 0.42f, w * 0.27f, h * 0.36f, w * 0.30f, h * 0.32f)
                            cubicTo(w * 0.29f, h * 0.29f, w * 0.29f, h * 0.22f, w * 0.31f, h * 0.19f)
                            cubicTo(w * 0.31f, h * 0.19f, w * 0.37f, h * 0.19f, w * 0.43f, h * 0.24f)
                            cubicTo(w * 0.47f, h * 0.23f, w * 0.53f, h * 0.23f, w * 0.57f, h * 0.24f)
                            cubicTo(w * 0.63f, h * 0.19f, w * 0.69f, h * 0.19f, w * 0.69f, h * 0.19f)
                            cubicTo(w * 0.71f, h * 0.22f, w * 0.71f, h * 0.29f, w * 0.70f, h * 0.32f)
                            cubicTo(w * 0.73f, h * 0.36f, w * 0.76f, h * 0.42f, w * 0.76f, h * 0.49f)
                            cubicTo(w * 0.76f, h * 0.64f, w * 0.68f, h * 0.70f, w * 0.59f, h * 0.72f)
                            cubicTo(w * 0.61f, h * 0.75f, w * 0.62f, h * 0.79f, w * 0.62f, h * 0.84f)
                            lineTo(w * 0.62f, h * 0.92f)
                            cubicTo(w * 0.79f, h * 0.87f, w * 0.92f, h * 0.71f, w * 0.92f, h * 0.51f)
                            cubicTo(w * 0.92f, h * 0.26f, w * 0.75f, h * 0.08f, w * 0.50f, h * 0.08f)
                            close()
                        }
                        drawPath(cat, color = BerylAccent)
                    }
            }

            BerylSectionTitle(tr("Credits", "Kredit"))
            BerylLinkRow(
                tr("Studios by Fadiba · BitChord", "Studios oleh Fadiba · BitChord"),
                tr("Original project", "Proyek asal"),
                { open("https://github.com/Fadiba21/Studios") },
            ) { Text("\u266A", color = BerylAccent, fontSize = 17.sp) }
            BerylLinkRow(
                tr("Source code", "Kode sumber"),
                "GPL-3.0 · Dimas076/Studios",
                { open("https://github.com/Dimas076/Studios/tree/beryl") },
            ) { Text("</>", color = BerylAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }

            Spacer(Modifier.height(22.dp))
            Text(
                text = tr("Music for every moment.", "Temani setiap momen dengan musik."),
                fontSize = 12.sp,
                color = BerylMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BerylStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, fontSize = 11.sp, color = BerylMuted)
    }
}

@Composable
private fun BerylSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = BerylMuted,
        modifier = Modifier.padding(start = 6.dp, top = 22.dp, bottom = 4.dp),
    )
}

@Composable
private fun BerylLinkRow(title: String, subtitle: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(BerylCard),
                contentAlignment = Alignment.Center,
            ) { icon() }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(subtitle, fontSize = 12.sp, color = BerylMuted)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = BerylMuted,
                modifier = Modifier.size(20.dp),
            )
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF222A31)))
    }
}
