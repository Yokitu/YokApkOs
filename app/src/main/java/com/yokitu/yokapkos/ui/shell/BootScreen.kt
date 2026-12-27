package com.yokitu.yokapkos.ui.shell

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * 黑底、正中间一团青绿、底下一个小字。
 * 素材没到位或正在等东西的时候，把中间换成转圈（spinning = true）。
 */
@Composable
fun BootScreen(
    text: String,
    modifier: Modifier = Modifier,
    spinning: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier.fillMaxSize().background(Color.Black)) {
        Box(
            modifier = Modifier.align(Alignment.Center).size(112.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (spinning) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 5.dp,
                    modifier = Modifier.size(64.dp),
                )
            } else {
                BlobMark(color = accent)
            }
        }
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp),
        )
    }
}

/** 八个圆拼出来的圆角星，慢慢转、慢慢呼吸 */
@Composable
fun BlobMark(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF7FBFBF),
) {
    val transition = rememberInfiniteTransition(label = "blob")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "blobAngle",
    )
    val breath by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "blobBreath",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        rotate(angle) {
            for (i in 0 until 8) {
                val a = Math.toRadians((i * 45).toDouble())
                val x = center.x + (r * 0.40f * breath) * kotlin.math.cos(a).toFloat()
                val y = center.y + (r * 0.40f * breath) * kotlin.math.sin(a).toFloat()
                drawCircle(color = color, radius = r * 0.33f * breath, center = Offset(x, y))
            }
            drawCircle(color = color, radius = r * 0.50f * breath, center = center)
        }
    }
}
