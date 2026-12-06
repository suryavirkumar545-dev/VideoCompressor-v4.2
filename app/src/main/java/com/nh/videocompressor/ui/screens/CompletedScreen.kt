package com.nh.videocompressor.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.CompressionResult
import com.nh.videocompressor.data.JobState
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.BlackButton
import com.nh.videocompressor.ui.components.OutlineButton
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.VideoPlayer
import com.nh.videocompressor.ui.components.VideoThumb
import com.nh.videocompressor.ui.theme.AccentBrush
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Success
import kotlin.math.abs

@Composable
fun CompletedScreen(vm: AppViewModel, onAnother: () -> Unit, onLeave: () -> Unit) {
    val job by vm.job.collectAsStateWithLifecycle()
    val result: CompressionResult? = (job as? JobState.Success)?.result
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    val badgeScale by animateFloatAsState(if (shown) 1f else 0.3f, spring(Spring.DampingRatioMediumBouncy), label = "badge")
    LaunchedEffect(Unit) { shown = true }

    if (result == null) {
        LaunchedEffect(Unit) { onLeave() }
        return
    }

    val storageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.saveToGallery(result.file) else vm.toast("Storage permission is needed to save on this Android version")
    }

    val saved = SizeUtils.savedPercent(result.originalBytes, result.compressedBytes)
    val frac = if (result.originalBytes > 0) (result.compressedBytes.toFloat() / result.originalBytes).coerceIn(0.03f, 1f) else 1f
    val barFrac by animateFloatAsState(if (shown) frac else 1f, tween(900), label = "bar")

    Column(Modifier.fillMaxSize()) {
        PremiumTopBar("Done")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.scale(badgeScale).size(84.dp).background(Success.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(60.dp).background(Success, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = "Success", tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
            Text("Compression Completed", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)

            // Result card
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val (label, color) = when {
                        saved == null -> "Size comparison unavailable" to MaterialTheme.colorScheme.onSurfaceVariant
                        saved > 0.05 -> "${"%.0f".format(saved)}% saved" to Success
                        saved < -0.05 -> "${"%.0f".format(abs(saved))}% larger than original" to MaterialTheme.colorScheme.error
                        else -> "Same size as the original" to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(label, style = MaterialTheme.typography.headlineMedium, color = color, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    BarRow("Original", SizeUtils.formatBytes(result.originalBytes), 1f, false)
                    Spacer(Modifier.height(10.dp))
                    BarRow("Compressed", SizeUtils.formatBytes(result.compressedBytes), barFrac, true)
                    if (saved != null && saved < -0.05) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "This video was already highly compressed, so re-encoding made it bigger. You can keep your original instead.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Preview
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp)).background(Color.Black)) {
                if (playing) {
                    VideoPlayer(result.file.toUri(), Modifier.fillMaxSize())
                } else {
                    VideoThumb(result.file, Modifier.fillMaxSize(), corner = 0.dp)
                    Box(
                        Modifier.align(Alignment.Center).size(60.dp).clip(CircleShape).background(Color(0x99000000)).clickable { playing = true },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(36.dp)) }
                }
            }
            Text(
                "${result.name} • ${SizeUtils.formatDuration(result.durationMs)} • ${result.width}×${result.height}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
        }

        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BlackButton("Play", icon = Icons.Rounded.PlayArrow, onClick = { playing = true })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineButton("Share", modifier = Modifier.weight(1f), icon = Icons.Rounded.Share, onClick = {
                    context.startActivity(vm.outputs.shareIntent(result.file))
                })
                OutlineButton("Save to Gallery", modifier = Modifier.weight(1f), icon = Icons.Rounded.SaveAlt, accent = Blue, onClick = {
                    val legacy = Build.VERSION.SDK_INT < 29 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    if (legacy) storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else vm.saveToGallery(result.file)
                })
            }
            TextButton(onClick = onAnother, modifier = Modifier.fillMaxWidth()) { Text("Compress Another") }
        }
    }
}

@Composable
private fun BarRow(label: String, value: String, fraction: Float, accent: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(RoundedCornerShape(6.dp))
                    .background(if (accent) AccentBrush else androidx.compose.ui.graphics.Brush.linearGradient(listOf(MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.outline)))
            )
        }
    }
}
