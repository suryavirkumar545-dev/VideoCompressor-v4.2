package com.nh.videocompressor.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.VideoInfo
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.BlackButton
import com.nh.videocompressor.ui.components.CircleIconButton
import com.nh.videocompressor.ui.components.EmptyState
import com.nh.videocompressor.ui.components.IconBadge
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.SegmentedControl
import com.nh.videocompressor.ui.components.VideoThumb
import com.nh.videocompressor.ui.theme.Blue

@Composable
fun PickerScreen(vm: AppViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val permission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED)
    }
    var videos by remember { mutableStateOf<List<VideoInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<VideoInfo?>(null) }
    var tab by remember { mutableStateOf("All Videos") }
    var folder by remember { mutableStateOf<String?>(null) }
    var probing by remember { mutableStateOf(false) }

    suspend fun load() {
        loading = true
        videos = vm.media.queryDeviceVideos()
        loading = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val systemPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            probing = true
            vm.selectVideo(uri, null) { ok -> probing = false; if (ok) onContinue() }
        }
    }

    LaunchedEffect(granted) { if (granted) load() else permissionLauncher.launch(permission) }

    Column(Modifier.fillMaxSize()) {
        PremiumTopBar(
            "Select Video",
            subtitle = if (videos.isNotEmpty()) "${videos.size} videos on this device" else null,
            onBack = onBack,
            actions = { CircleIconButton(Icons.Rounded.FolderOpen, "Browse files") { systemPicker.launch(arrayOf("video/*")) } }
        )
        SegmentedControl(
            listOf("All Videos", "Folders"), tab, { it }, { tab = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !granted -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(Icons.Rounded.Movie, "Permission needed", "Allow access to your videos, or browse for a file with the system picker.")
                    TextButton(onClick = { permissionLauncher.launch(permission) }) { Text("Grant permission") }
                    TextButton(onClick = { systemPicker.launch(arrayOf("video/*")) }) { Text("Browse files") }
                }
                loading || probing -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Blue)
                videos.isEmpty() -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(Icons.Rounded.Movie, "No videos found", "There are no videos on this device yet. You can also browse for a file.")
                    TextButton(onClick = { systemPicker.launch(arrayOf("video/*")) }) { Text("Browse files") }
                }
                tab == "Folders" && folder == null -> {
                    val groups = videos.groupBy { it.bucket ?: "Other" }.toList().sortedBy { it.first.lowercase() }
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(groups, key = { it.first }) { (name, list) ->
                            AppCard(onClick = { folder = name; tab = "All Videos" }) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(Icons.Rounded.Folder, Blue)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${list.size} videos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                else -> {
                    val shown = if (folder != null) videos.filter { (it.bucket ?: "Other") == folder } else videos
                    Column(Modifier.fillMaxSize()) {
                        if (folder != null) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .clickable { folder = null }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(folder ?: "", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Close, contentDescription = "Clear folder filter", tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                            }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(shown, key = { it.uri.toString() }) { v ->
                                VideoRowCard(v, selected?.uri == v.uri) { selected = if (selected?.uri == v.uri) null else v }
                            }
                        }
                    }
                }
            }
        }

        // Selection bar
        AppCard(Modifier.fillMaxWidth().padding(12.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(12.dp)) {
                val sel = selected
                if (sel != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VideoThumb(sel.uri, Modifier.size(44.dp), corner = 12.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sel.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${SizeUtils.formatDuration(sel.durationMs)} • ${SizeUtils.formatBytes(sel.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                BlackButton(
                    text = if (sel != null) "Continue" else "Select a video",
                    enabled = sel != null && !probing,
                    onClick = {
                        val v = selected ?: return@BlackButton
                        probing = true
                        vm.selectVideo(v.uri, v.bucket) { ok -> probing = false; if (ok) onContinue() }
                    }
                )
            }
        }
    }
}

@Composable
private fun VideoRowCard(v: VideoInfo, selected: Boolean, onClick: () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Box {
            if (selected) Box(Modifier.matchParentSize().background(Blue.copy(alpha = 0.08f)))
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 72.dp, height = 50.dp)) {
                    VideoThumb(v.uri, Modifier.fillMaxSize(), corner = 12.dp)
                    Text(
                        SizeUtils.formatDuration(v.durationMs),
                        color = Color.White, style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                            .clip(RoundedCornerShape(6.dp)).background(Color(0xAA000000)).padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(v.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        SizeUtils.formatBytes(v.sizeBytes) + if (v.width > 0 && v.height > 0) " • ${v.width}×${v.height}" else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                    )
                }
                if (selected) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(Blue), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Box(Modifier.size(26.dp).border(2.dp, MaterialTheme.colorScheme.outline, CircleShape))
                }
            }
        }
    }
}
