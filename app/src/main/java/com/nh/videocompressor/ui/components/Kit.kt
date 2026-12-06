package com.nh.videocompressor.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import kotlin.math.abs
import kotlin.math.roundToInt

/** Pastel rounded-square icon tile with a coloured glyph. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, size: Dp = 38.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun CountBadge(count: Int) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text("$count", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** One navigation row in its own slim card: coloured tile, title + subtitle, optional count badge, chevron. */
@Composable
fun NavRowCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    onClick: () -> Unit
) {
    AppCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (count != null) {
                CountBadge(count)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

/** Icon tile + title/subtitle on the left and a bold value on the right (e.g. above a slider). */
@Composable
fun TitleValueRow(icon: ImageVector, tint: Color, title: String, subtitle: String, value: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, tint, 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Slim colourful progress line. */
@Composable
fun LineBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 5.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(height)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0.02f, 1f)).clip(RoundedCornerShape(height)).background(color))
    }
}

/** Dark pill chip used for choices (selected = filled dark). */
@Composable
fun ChoiceChip(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = shape, color = bg,
        border = BorderStroke(1.dp, if (selected) bg else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clip(shape).clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = fg, style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun pickIndex(x: Float, widthPx: Float, padPx: Float, steps: Int): Int {
    val w = (widthPx - 2 * padPx).coerceAtLeast(1f)
    return (((x - padPx) / w) * (steps - 1)).roundToInt().coerceIn(0, steps - 1)
}

/**
 * Slim stepped slider: thin dark filled pill, small round thumb, light thin track with tiny dots.
 * Tap or drag to choose. [steps] must be >= 2.
 */
@Composable
fun StepSlider(steps: Int, index: Int, onIndexChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val count = steps.coerceAtLeast(2)
    val dark = MaterialTheme.colorScheme.primary
    val onDark = MaterialTheme.colorScheme.onPrimary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val ring = MaterialTheme.colorScheme.surface
    val current by rememberUpdatedState(onIndexChange)
    val anim by animateFloatAsState(index.coerceIn(0, count - 1).toFloat(), tween(180), label = "stepIndex")

    Canvas(
        modifier.fillMaxWidth().height(28.dp)
            .pointerInput(count) {
                detectTapGestures { current(pickIndex(it.x, size.width.toFloat(), 12.dp.toPx(), count)) }
            }
            .pointerInput(count) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    current(pickIndex(change.position.x, size.width.toFloat(), 12.dp.toPx(), count))
                }
            }
    ) {
        val h = size.height
        val cy = h / 2f
        val thumbR = 12.dp.toPx()
        val trackH = 14.dp.toPx()
        val trackTop = cy - trackH / 2f
        val pad = thumbR
        val w = size.width - 2 * pad
        fun xAt(i: Float) = pad + w * (i / (count - 1).toFloat())
        val corner = CornerRadius(trackH / 2f, trackH / 2f)

        drawRoundRect(track, Offset(0f, trackTop), Size(size.width, trackH), corner)

        val tx = xAt(anim)
        val fillEnd = tx - thumbR - 3.dp.toPx()
        if (fillEnd > trackH) {
            drawRoundRect(dark, Offset(0f, trackTop), Size(fillEnd, trackH), corner)
        }
        for (i in 0 until count) {
            val dx = xAt(i.toFloat())
            if (abs(dx - tx) < thumbR + 3.dp.toPx()) continue
            val inFilled = dx < fillEnd
            drawCircle(if (inFilled) onDark.copy(alpha = 0.85f) else dark, 1.6.dp.toPx(), Offset(dx, cy))
        }
        drawCircle(ring, thumbR, Offset(tx, cy))
        drawCircle(dark, thumbR - 2.dp.toPx(), Offset(tx, cy))
    }
}

/** "NH" monogram used for the developer brand. */
@Composable
fun NhMonogram(size: Int) {
    Box(
        Modifier.size(size.dp).clip(CircleShape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Blue, Cyan))),
        contentAlignment = Alignment.Center
    ) {
        Text("NH", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size * 0.36f).sp)
    }
}
