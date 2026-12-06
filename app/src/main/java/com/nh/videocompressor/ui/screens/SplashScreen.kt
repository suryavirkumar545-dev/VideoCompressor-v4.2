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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nh.videocompressor.AppViewModel
import com.nh.videocompressor.ui.components.AppLogo
import com.nh.videocompressor.ui.components.ForcedDarkSystemBars
import com.nh.videocompressor.ui.theme.AccentBrush
import com.nh.videocompressor.ui.theme.Blue
import com.nh.videocompressor.ui.theme.DarkScreenBrush
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(vm: AppViewModel, onDone: () -> Unit) {
    ForcedDarkSystemBars()
    var started by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Starting…") }
    val scale by animateFloatAsState(if (started) 1f else 0.8f, tween(800), label = "scale")
    val alpha by animateFloatAsState(if (started) 1f else 0f, tween(800), label = "alpha")
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.15f, targetValue = 0.4f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse), label = "p"
    )
    val sweep by rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "s"
    )

    LaunchedEffect(Unit) {
        started = true
        val ok = vm.runStartupChecks()
        status = if (ok) "Small Size • Great Quality" else "Warning: no H.264 encoder found on this device"
        delay(if (ok) 1400 else 2800)
        onDone()
    }

    Box(Modifier.fillMaxSize().background(DarkScreenBrush)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Blue.copy(alpha = pulse), Color.Transparent),
                    center = Offset(size.width / 2, size.height * 0.4f), radius = size.width * 0.8f
                ),
                radius = size.width * 0.8f, center = Offset(size.width / 2, size.height * 0.4f)
            )
        }
        Column(
            Modifier.align(Alignment.Center).alpha(alpha).scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppLogo(112.dp)
            Spacer(Modifier.height(24.dp))
            Text("Video Compressor", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp)
            Spacer(Modifier.height(8.dp))
            Text(status, color = Color(0xFF9CA3AF), fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            Box(Modifier.width(120.dp).height(4.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(Color(0xFF1F2937))) {
                Box(
                    Modifier.fillMaxHeight().padding(start = (sweep * 80f).dp).width(40.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(AccentBrush)
                )
            }
        }
        Text(
            "by NH Developer", color = Color(0xFF6B7280), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp)
        )
    }
}
