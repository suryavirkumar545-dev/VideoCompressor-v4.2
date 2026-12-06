package com.nh.videocompressor.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.compress.PresetMapper
import com.nh.videocompressor.compress.SizeUtils
import com.nh.videocompressor.data.QualityPreset
import com.nh.videocompressor.data.ResolutionOption
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.BlackButton
import com.nh.videocompressor.ui.components.LineBar
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.SectionLabel
import com.nh.videocompressor.ui.components.StepSlider
import com.nh.videocompressor.ui.components.TitleValueRow
import com.nh.videocompressor.ui.components.VideoThumb
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import com.nh.videocompressor.ui.theme.Orange
import com.nh.videocompressor.ui.theme.Success
import com.nh.videocompressor.ui.theme.Violet

/** Selectable video bitrates (kbps) for the Custom preset. */
val BITRATE_STEPS_KBPS = listOf(500, 1000, 2000, 3000, 4000, 6000, 8000, 10000, 12000, 16000, 20000)

fun closestBitrateIndex(kbps: Int): Int =
    BITRATE_STEPS_KBPS.indices.minByOrNull { kotlin.math.abs(BITRATE_STEPS_KBPS[it] - kbps) } ?: 0

fun formatMbps(kbps: Int): String = "${kbps / 1000.0} Mbps"

private val PRESET_ORDER = listOf(QualityPreset.HIGH, QualityPreset.BALANCED, QualityPreset.SMALL, QualityPreset.CUSTOM)

@Composable
fun OptionsScreen(vm: AppViewModel, onBack: () -> Unit, onStarted: () -> Unit) {
    val video by vm.selected.collectAsStateWithLifecycle()
    val opts by vm.options.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val v = video
    if (v == null) {
        // Process was recreated without a selection; nothing to configure.
        LaunchedEffect(Unit) { onBack() }
        return
    }

    fun go() {
        vm.startCompression()
        onStarted()
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { go() }

    val spec = v.spec
    val shortSide = minOf(v.width, v.height)
    val estimate = PresetMapper.estimateBytes(spec, opts)
    val (outW, outH) = PresetMapper.outputSize(spec, opts.resolution)
    val saved = SizeUtils.savedPercent(v.sizeBytes, estimate)
    val resolutions = ResolutionOption.entries.filter { it.shortSide == null || it.shortSide < shortSide }

    Column(Modifier.fillMaxSize()) {
        PremiumTopBar("Compression", subtitle = "Choose how to shrink your video", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Selected video (slim)
            AppCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    VideoThumb(v.uri, Modifier.size(width = 72.dp, height = 50.dp), corner = 12.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(v.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${SizeUtils.formatDuration(v.durationMs)} • ${SizeUtils.formatBytes(v.sizeBytes)} • ${v.width}×${v.height}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            SectionLabel("Quality & size")
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    TitleValueRow(Icons.Rounded.AutoAwesome, Violet, "Quality preset", opts.preset.description, opts.preset.label)
                    Spacer(Modifier.height(8.dp))
                    StepSlider(PRESET_ORDER.size, PRESET_ORDER.indexOf(opts.preset), { vm.setPreset(PRESET_ORDER[it]) })
                    Text(
                        "High Quality  ·  Balanced  ·  Smaller Size  ·  Custom",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (opts.preset == QualityPreset.CUSTOM) {
                        Spacer(Modifier.height(12.dp))
                        TitleValueRow(Icons.Rounded.Tune, Orange, "Video bitrate", "Higher = better quality, larger file", formatMbps(opts.customBitrateKbps))
                        Spacer(Modifier.height(8.dp))
                        StepSlider(BITRATE_STEPS_KBPS.size, closestBitrateIndex(opts.customBitrateKbps), { vm.setCustomBitrate(BITRATE_STEPS_KBPS[it]) })
                    }

                    Spacer(Modifier.height(12.dp))
                    val resIndex = resolutions.indexOf(opts.resolution).coerceAtLeast(0)
                    TitleValueRow(Icons.Rounded.Speed, Blue, "Resolution", "Never increased above the original", resolutions[resIndex].label)
                    if (resolutions.size >= 2) {
                        Spacer(Modifier.height(8.dp))
                        StepSlider(resolutions.size, resIndex, { vm.setResolution(resolutions[it]) })
                    }
                }
            }

            SectionLabel("Format & audio")
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    TitleValueRow(Icons.Rounded.Check, Success, "MP4 • H.264 + AAC", "Most compatible. Other formats are not implemented.")
                    if (v.hasAudio) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                TitleValueRow(Icons.Rounded.VolumeOff, Orange, "Remove audio", "Off keeps the original audio (as AAC)")
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = opts.removeAudio, onCheckedChange = { vm.setRemoveAudio(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = Blue)
                            )
                        }
                    }
                }
            }

            SectionLabel("Estimated result")
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Original", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(SizeUtils.formatBytes(v.sizeBytes), style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    LineBar(1f, MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Estimated", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("≈ ${SizeUtils.formatBytes(estimate)}", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    val frac = if (v.sizeBytes > 0) (estimate.toFloat() / v.sizeBytes).coerceIn(0.03f, 1f) else 1f
                    LineBar(frac, Cyan)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (saved != null && saved > 0) "About ${saved.toInt()}% smaller • ${outW}×${outH}"
                        else "This video may not get smaller with these settings. Try Smaller Size or a lower resolution.",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Estimate only. Actual size depends on video content, bitrate, duration and encoding settings. " +
                            "Re-encoding is lossy: High Quality keeps more detail but is not pixel-identical.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(12.dp)) {
            BlackButton("Compress Now", icon = Icons.Rounded.Compress, onClick = {
                val needsNotif = Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (needsNotif) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else go()
            })
        }
    }
}
