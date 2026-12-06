package com.nh.videocompressor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.CompressedVideo
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.EmptyState
import com.nh.videocompressor.ui.components.Pill
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.VideoPlayer
import com.nh.videocompressor.ui.components.VideoThumb

private enum class SortMode(val label: String) {
    NEWEST("Newest"), OLDEST("Oldest"), SIZE("Largest"), NAME("Name")
}

@Composable
fun MyVideosScreen(vm: AppViewModel) {
    val videos by vm.compressed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sort by remember { mutableStateOf(SortMode.NEWEST) }
    var playing by remember { mutableStateOf<CompressedVideo?>(null) }
    var renaming by remember { mutableStateOf<CompressedVideo?>(null) }
    var deleting by remember { mutableStateOf<CompressedVideo?>(null) }

    LaunchedEffect(Unit) { vm.refreshCompressed() }

    val sorted = when (sort) {
        SortMode.NEWEST -> videos.sortedByDescending { it.modified }
        SortMode.OLDEST -> videos.sortedBy { it.modified }
        SortMode.SIZE -> videos.sortedByDescending { it.sizeBytes }
        SortMode.NAME -> videos.sortedBy { it.name.lowercase() }
    }

    Column(Modifier.fillMaxSize()) {
        PremiumTopBar(
            "My Videos",
            subtitle = if (videos.isEmpty()) "Compressed videos appear here"
            else "${videos.size} videos • ${SizeUtils.formatBytes(videos.sumOf { it.sizeBytes })}"
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SortMode.entries.forEach { m ->
                val sel = sort == m
                Box(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .clickable { sort = m }.padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(
                        m.label, style = MaterialTheme.typography.labelLarge,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (sorted.isEmpty()) {
            EmptyState(Icons.Rounded.VideoLibrary, "No compressed videos yet", "Videos you compress will appear here.", Modifier.weight(1f))
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sorted, key = { it.file.absolutePath }) { v ->
                    var menu by remember { mutableStateOf(false) }
                    AppCard(onClick = { playing = v }) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            VideoThumb(v.file, Modifier.size(width = 80.dp, height = 56.dp), corner = 12.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(v.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.size(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Pill(SizeUtils.formatBytes(v.sizeBytes), container = MaterialTheme.colorScheme.primaryContainer, content = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Pill(SizeUtils.formatDuration(v.durationMs))
                                }
                                Spacer(Modifier.size(4.dp))
                                Text("${v.width}×${v.height}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "More options") }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Play") }, onClick = { menu = false; playing = v })
                                    DropdownMenuItem(text = { Text("Share") }, onClick = {
                                        menu = false
                                        context.startActivity(vm.outputs.shareIntent(v.file))
                                    })
                                    DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; renaming = v })
                                    DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = v })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    playing?.let { v ->
        Dialog(onDismissRequest = { playing = null }) {
            Column {
                VideoPlayer(v.file.toUri(), Modifier.fillMaxWidth().size(width = 360.dp, height = 240.dp))
                TextButton(onClick = { playing = null }) { Text("Close") }
            }
        }
    }

    renaming?.let { v ->
        var text by remember(v) { mutableStateOf(v.name.removeSuffix(".mp4")) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename video") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.renameVideo(v, text); renaming = null }) { Text("Rename") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }

    deleting?.let { v ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete video?") },
            text = { Text("\"${v.name}\" will be permanently deleted from this app. Your original video is not affected.") },
            confirmButton = { TextButton(onClick = { vm.deleteVideo(v); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}
