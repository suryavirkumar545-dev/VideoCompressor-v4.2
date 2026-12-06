package com.nh.videocompressor.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.QualityPreset
import com.nh.videocompressor.data.ResolutionOption
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.LineBar
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.SectionLabel
import com.nh.videocompressor.ui.components.StepSlider
import com.nh.videocompressor.ui.components.TitleValueRow
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import com.nh.videocompressor.ui.theme.Orange
import com.nh.videocompressor.ui.theme.Success
import com.nh.videocompressor.ui.theme.Violet

private val DEFAULT_PRESETS = listOf(QualityPreset.HIGH, QualityPreset.BALANCED, QualityPreset.SMALL)

@Composable
fun SettingsCategoryScreen(vm: AppViewModel, category: SettingsCategory, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        PremiumTopBar(category.title, subtitle = category.subtitle, onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (category) {
                SettingsCategory.COMPRESSION -> CompressionDefaults(vm)
                SettingsCategory.OUTPUT -> OutputAndStorage(vm)
                SettingsCategory.PRIVACY -> PrivacyAndHelp()
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CompressionDefaults(vm: AppViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val presetIdx = DEFAULT_PRESETS.indexOf(s.preset).coerceAtLeast(0)
    val resList = ResolutionOption.entries
    val resIdx = resList.indexOf(s.resolution).coerceAtLeast(0)

    SectionLabel("Defaults for new videos")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TitleValueRow(Icons.Rounded.AutoAwesome, Violet, "Default quality", DEFAULT_PRESETS[presetIdx].description, DEFAULT_PRESETS[presetIdx].label)
            Spacer(Modifier.height(8.dp))
            StepSlider(DEFAULT_PRESETS.size, presetIdx, { i -> vm.updateSettings { it.copy(preset = DEFAULT_PRESETS[i]) } })

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            TitleValueRow(Icons.Rounded.Speed, Blue, "Default resolution", "Used when smaller than the video", resList[resIdx].label)
            Spacer(Modifier.height(8.dp))
            StepSlider(resList.size, resIdx, { i -> vm.updateSettings { it.copy(resolution = resList[i]) } })

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            TitleValueRow(Icons.Rounded.Tune, Orange, "Custom bitrate", "Starting value for the Custom preset", formatMbps(s.customBitrateKbps))
            Spacer(Modifier.height(8.dp))
            StepSlider(BITRATE_STEPS_KBPS.size, closestBitrateIndex(s.customBitrateKbps), { i ->
                vm.updateSettings { it.copy(customBitrateKbps = BITRATE_STEPS_KBPS[i]) }
            })

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TitleValueRow(Icons.Rounded.VolumeOff, Cyan, "Remove audio", "Default for new videos")
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = s.removeAudio, onCheckedChange = { c -> vm.updateSettings { it.copy(removeAudio = c) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = Blue)
                )
            }
        }
    }
}

@Composable
private fun OutputAndStorage(vm: AppViewModel) {
    var tempBytes by remember { mutableStateOf(vm.outputs.tempSize()) }
    val free = remember { vm.outputs.freeBytes() }

    SectionLabel("Output")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TitleValueRow(Icons.Rounded.Movie, Blue, "Format", "H.264 video + AAC audio", "MP4")
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            TitleValueRow(Icons.Rounded.Folder, Success, "Location", "Compressed videos are kept in the app's own folder. Use Save to Gallery to copy one to Movies/VideoCompressor.")
        }
    }

    SectionLabel("Storage")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TitleValueRow(Icons.Rounded.Info, Cyan, "Free space", "Where compressed videos are saved", if (free == Long.MAX_VALUE) "—" else SizeUtils.formatBytes(free))
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth().clickable {
                    vm.clearTemp()
                    tempBytes = 0L
                }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    TitleValueRow(Icons.Rounded.Delete, Color(0xFFDC2626), "Clear temporary files", "Leftovers from cancelled or failed jobs", SizeUtils.formatBytes(tempBytes))
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndHelp() {
    SectionLabel("Privacy")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TitleValueRow(Icons.Rounded.WifiOff, Blue, "100% offline", "No internet permission. No uploads, accounts, ads or analytics.")
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            TitleValueRow(Icons.Rounded.Lock, Success, "Originals stay untouched", "Your source videos are never modified or deleted.")
        }
    }

    SectionLabel("Permissions")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            TitleValueRow(Icons.Rounded.VideoLibrary, Violet, "Videos", "Read access to list videos on your device. You can also pick one with the system picker.")
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(10.dp))
            TitleValueRow(Icons.Rounded.Notifications, Orange, "Notifications", "Shows progress while compressing in the background.")
        }
    }

    SectionLabel("How to use")
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
                "Pick a video, choose quality and resolution, then tap Compress Now. Finished videos appear in My Videos, " +
                    "where you can play, share, rename or delete them. Lower bitrate or resolution gives smaller files with less detail; " +
                    "videos that are already highly compressed may not get smaller.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
