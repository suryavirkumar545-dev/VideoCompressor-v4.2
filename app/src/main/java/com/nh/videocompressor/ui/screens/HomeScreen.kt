package com.nh.videocompressor.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.JobState
import com.nh.videocompressor.ui.components.AccentButton
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.AppLogo
import com.nh.videocompressor.ui.components.CircleIconButton
import com.nh.videocompressor.ui.components.LineBar
import com.nh.videocompressor.ui.components.NavRowCard
import com.nh.videocompressor.ui.components.Pill
import com.nh.videocompressor.ui.components.SectionLabel
import com.nh.videocompressor.ui.components.TitleValueRow
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import com.nh.videocompressor.ui.theme.HeroBrush
import com.nh.videocompressor.ui.theme.Orange
import com.nh.videocompressor.ui.theme.Success
import com.nh.videocompressor.ui.theme.Violet

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onSelectVideo: () -> Unit,
    onMyVideos: () -> Unit,
    onSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenResult: () -> Unit
) {
    val job by vm.job.collectAsStateWithLifecycle()
    val library by vm.compressed.collectAsStateWithLifecycle()
    var showHelp by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.refreshCompressed() }

    val (free, total) = remember {
        try {
            val st = StatFs(Environment.getDataDirectory().path)
            st.availableBytes to st.totalBytes
        } catch (e: Exception) {
            0L to 0L
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            AppLogo(34.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Video Compressor", style = MaterialTheme.typography.titleLarge)
                Text("Offline • on-device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CircleIconButton(Icons.Rounded.Settings, "Settings", onSettings)
        }

        // Slim hero
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(HeroBrush)) {
            Canvas(Modifier.matchParentSize()) {
                val c = Offset(size.width * 0.95f, size.height * 0.1f)
                for (i in 1..3) {
                    drawCircle(Color.White.copy(alpha = 0.07f), radius = size.width * 0.13f * i, center = c, style = Stroke(width = 2f))
                }
                drawCircle(Brush.radialGradient(listOf(Cyan.copy(alpha = 0.3f), Color.Transparent), center = c, radius = size.width * 0.45f), radius = size.width * 0.45f, center = c)
            }
            Column(Modifier.padding(14.dp)) {
                Pill("100% offline", icon = Icons.Rounded.WifiOff, container = Color.White.copy(alpha = 0.14f), content = Color.White)
                Spacer(Modifier.height(6.dp))
                Text("Compress Video,\nSave Space", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                AccentButton("Select Video", onSelectVideo, icon = Icons.Rounded.Add)
            }
        }

        when (val j = job) {
            is JobState.Running -> AppCard(Modifier.fillMaxWidth(), onClick = onOpenProgress) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    TitleValueRow(Icons.Rounded.Compress, Blue, "Compressing…", "Tap to view progress", "${j.progress}%")
                    Spacer(Modifier.height(12.dp))
                    LineBar(j.progress / 100f, Blue)
                }
            }
            is JobState.Success -> AppCard(Modifier.fillMaxWidth(), onClick = onOpenResult) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    TitleValueRow(Icons.Rounded.Compress, Success, "Compression complete", "Tap to view the result")
                }
            }
            else -> {}
        }

        SectionLabel("Tools", Modifier.padding(top = 4.dp))
        NavRowCard(Icons.Rounded.Compress, Blue, "Compress Video", "Pick a video and shrink it", onClick = onSelectVideo)
        NavRowCard(Icons.Rounded.VideoLibrary, Violet, "My Videos", "Play · share · rename", count = library.size, onClick = onMyVideos)
        NavRowCard(Icons.Rounded.Settings, Success, "Settings", "Theme · defaults · about", count = 3, onClick = onSettings)
        NavRowCard(Icons.Rounded.Info, Orange, "Help", "How to use", onClick = { showHelp = true })

        SectionLabel("Device", Modifier.padding(top = 4.dp))
        AppCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                if (total > 0) {
                    val used = ((total - free).toFloat() / total).coerceIn(0f, 1f)
                    val barColor = when {
                        used < 0.7f -> Success
                        used < 0.9f -> Orange
                        else -> Color(0xFFDC2626)
                    }
                    TitleValueRow(Icons.Rounded.Storage, Cyan, "Storage", "${SizeUtils.formatBytes(free)} free of ${SizeUtils.formatBytes(total)}", "${(used * 100).toInt()}%")
                    Spacer(Modifier.height(12.dp))
                    LineBar(used, barColor)
                } else {
                    TitleValueRow(Icons.Rounded.Storage, Cyan, "Storage", "Unavailable")
                }
                if (library.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    TitleValueRow(
                        Icons.Rounded.VideoLibrary, Violet, "Compressed videos",
                        "${library.size} files", SizeUtils.formatBytes(library.sumOf { it.sizeBytes })
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showHelp) {
        AlertDialog(
            onDismissRequest = { showHelp = false },
            title = { Text("How to use") },
            text = {
                Text(
                    "1. Tap Select Video and choose a video.\n" +
                        "2. Pick quality and resolution.\n" +
                        "3. Tap Compress Now and wait for it to finish.\n" +
                        "4. Play, share or save the result.\n\n" +
                        "Your original video is never changed or deleted. Actual size savings depend on the video; " +
                        "videos that are already highly compressed may not get much smaller."
                )
            },
            confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } }
        )
    }
}
