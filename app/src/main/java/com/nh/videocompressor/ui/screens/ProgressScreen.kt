package com.nh.videocompressor.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.data.JobState
import com.nh.videocompressor.ui.components.BlackButton
import com.nh.videocompressor.ui.components.ForcedDarkSystemBars
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.Cyan
import com.nh.videocompressor.ui.theme.DarkScreenBrush
import com.nh.videocompressor.ui.theme.Ink

@Composable
fun ProgressScreen(vm: AppViewModel, onFinished: () -> Unit, onLeave: () -> Unit) {
    ForcedDarkSystemBars()
    val job by vm.job.collectAsStateWithLifecycle()

    LaunchedEffect(job) {
        when (job) {
            is JobState.Success -> onFinished()
            is JobState.Idle -> onLeave()
            else -> {}
        }
    }

    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.15f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse), label = "g"
    )

    Box(Modifier.fillMaxSize().background(DarkScreenBrush)) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.3f)
            drawCircle(Brush.radialGradient(listOf(Blue.copy(alpha = glow), Color.Transparent), center = c, radius = size.width), radius = size.width, center = c)
        }
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            when (val j = job) {
                is JobState.Running -> {
                    val animated by animateFloatAsState(j.progress / 100f, tween(350), label = "progress")
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(210.dp)) {
                            val stroke = 14.dp.toPx()
                            val inset = stroke / 2 + 6.dp.toPx()
                            val arc = Size(size.width - inset * 2, size.height - inset * 2)
                            drawArc(Color(0xFF1B2433), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                            if (animated > 0.001f) {
                                rotate(-90f) {
                                    drawArc(
                                        Brush.sweepGradient(listOf(Blue, Cyan, Blue)),
                                        0f, 360f * animated, false, Offset(inset, inset), arc,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${j.progress}%", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                            Text("complete", color = Color(0xFF9CA3AF), fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("Compressing Video", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(j.status, color = Color(0xFF9CA3AF), fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    GlassRow("Source", j.source)
                    Spacer(Modifier.height(10.dp))
                    GlassRow("Output", j.destination)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Runs on your device. Keeps going if you leave the app. Your original is not changed.",
                        color = Color(0xFF6B7280), fontSize = 12.sp, textAlign = TextAlign.Center
                    )
                }
                is JobState.Failed -> {
                    Text("Compression failed", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(j.message, color = Color(0xFFFCA5A5), fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    BlackButton("Back", onClick = { vm.resetJob() }, color = Color.White, contentColor = Ink)
                }
                else -> CircularProgressIndicator(color = Blue)
            }
            Spacer(Modifier.weight(1f))
            if (job is JobState.Running) {
                val shape = RoundedCornerShape(20.dp)
                Box(
                    Modifier.fillMaxWidth().height(46.dp).clip(shape)
                        .border(1.dp, Color(0xFF3F3F46), shape)
                        .clickable { vm.cancelCompression() },
                    contentAlignment = Alignment.Center
                ) { Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
            }
        }
    }
}

@Composable
private fun GlassRow(label: String, value: String) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color(0x14FFFFFF)).border(1.dp, Color(0x1FFFFFFF), shape).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFF9CA3AF), fontSize = 12.sp, modifier = Modifier.size(width = 52.dp, height = 18.dp))
        Text(value, color = Color(0xFFE5E7EB), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
