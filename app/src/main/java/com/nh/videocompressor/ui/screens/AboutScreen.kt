package com.nh.videocompressor.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.BuildConfig
import com.nh.videocompressor.ui.components.AccentButton
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.IconBadge
import com.nh.videocompressor.ui.components.NhMonogram
import com.nh.videocompressor.ui.components.Pill
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.SectionLabel
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.HeroBrush
import com.nh.videocompressor.ui.theme.Success
import com.nh.videocompressor.ui.theme.Violet

private const val TELEGRAM_URL = "https://t.me/htmlmovievg"

@Composable
fun AboutScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        PremiumTopBar("About", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Developer hero
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(HeroBrush)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    NhMonogram(64)
                    Spacer(Modifier.height(10.dp))
                    Text("NH Developer", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("Independent Android Developer", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
                    Spacer(Modifier.height(8.dp))
                    Pill("NH Series", container = Color.White.copy(alpha = 0.16f), content = Color.White)
                    Spacer(Modifier.height(12.dp))
                    AccentButton("Join on Telegram", onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, TELEGRAM_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (e: Exception) {
                            vm.toast("No app found to open the link")
                        }
                    }, icon = Icons.Rounded.Send)
                }
            }

            SectionLabel("About this app")
            AppCard {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Video Compressor", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Video Compressor is part of the NH Series of Android apps by NH Developer. " +
                            "It shrinks videos right on your phone using real on-device encoding, so your files never leave your device.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SectionLabel("Highlights")
            AppCard {
                Column(Modifier.fillMaxWidth()) {
                    Highlight(Icons.Rounded.WifiOff, Blue, "100% offline", "No internet permission required.")
                    HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Highlight(Icons.Rounded.Lock, Success, "Private by design", "No uploads, accounts, ads or analytics.")
                    HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Highlight(Icons.Rounded.Compress, Violet, "Honest results", "Real before/after sizes, never fake savings.")
                }
            }

            SectionLabel("App info")
            AppCard {
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    InfoRow("Version", BuildConfig.VERSION_NAME)
                    InfoRow("Engine", "AndroidX Media3 Transformer")
                    InfoRow("Output", "MP4 • H.264 + AAC")
                    InfoRow("Requires", "Android 7.0 (API 24) or newer")
                }
            }

            Text(
                "Made with care by NH Developer",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun Highlight(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, tint, 40.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
