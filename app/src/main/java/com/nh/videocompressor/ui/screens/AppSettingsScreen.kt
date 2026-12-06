package com.nh.videocompressor.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.BuildConfig
import com.nh.videocompressor.data.ThemeMode
import com.nh.videocompressor.ui.components.AppCard
import com.nh.videocompressor.ui.components.ChoiceChip
import com.nh.videocompressor.ui.components.NavRowCard
import com.nh.videocompressor.ui.components.PremiumTopBar
import com.nh.videocompressor.ui.components.SectionLabel
import com.nh.videocompressor.ui.components.TitleValueRow
import com.nh.videocompressor.ui.components.NhMonogram
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import com.nh.videocompressor.ui.theme.Orange
import com.nh.videocompressor.ui.theme.Success
import com.nh.videocompressor.ui.theme.Violet
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.nh.videocompressor.ui.theme.HeroBrush

enum class SettingsCategory(
    val id: String, val title: String, val subtitle: String, val icon: ImageVector, val tint: Color, val count: Int
) {
    COMPRESSION("compression", "Compression", "Quality · resolution · audio", Icons.Rounded.Tune, Blue, 4),
    OUTPUT("output", "Output & Storage", "Format · location · cleanup", Icons.Rounded.Folder, Success, 3),
    PRIVACY("privacy", "Privacy & Help", "Offline · permissions · guide", Icons.Rounded.Lock, Violet, 3);

    companion object {
        fun fromId(id: String?): SettingsCategory = entries.firstOrNull { it.id == id } ?: COMPRESSION
    }
}

@Composable
fun AppSettingsScreen(vm: AppViewModel, onCategory: (SettingsCategory) -> Unit, onAbout: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PremiumTopBar("Settings", subtitle = "Version ${BuildConfig.VERSION_NAME}")
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {

            // Theme card with chips
            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    TitleValueRow(Icons.Rounded.Palette, Orange, "App Theme", "${s.theme.label} mode")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Dark", Icons.Rounded.DarkMode, s.theme == ThemeMode.DARK, Modifier.weight(1f)) {
                            vm.updateSettings { it.copy(theme = ThemeMode.DARK) }
                        }
                        ChoiceChip("Light", Icons.Rounded.LightMode, s.theme == ThemeMode.LIGHT, Modifier.weight(1f)) {
                            vm.updateSettings { it.copy(theme = ThemeMode.LIGHT) }
                        }
                        ChoiceChip("Auto", Icons.Rounded.SettingsBrightness, s.theme == ThemeMode.SYSTEM, Modifier.weight(1f)) {
                            vm.updateSettings { it.copy(theme = ThemeMode.SYSTEM) }
                        }
                    }
                }
            }

            SectionLabel("Preferences", Modifier.padding(top = 4.dp))
            SettingsCategory.entries.forEach { c ->
                NavRowCard(c.icon, c.tint, c.title, c.subtitle, count = c.count, onClick = { onCategory(c) })
            }

            SectionLabel("Developer", Modifier.padding(top = 4.dp))
            AppCard(Modifier.fillMaxWidth(), onClick = onAbout) {
                Row(
                    Modifier.fillMaxWidth().background(HeroBrush).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NhMonogram(40)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("NH Developer", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("About the developer & app", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
