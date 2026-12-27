package com.yokitu.yokapkos.ui.shell

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.yokitu.yokapkos.R

/**
 * 黑底、正中间一个线稿标记、底下一个小字。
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
                BootMark(color = accent)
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

/** 线稿标记：外框、双角、拱门、一道波浪，慢慢呼吸 */
@Composable
fun BootMark(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF7FBFBF),
) {
    val transition = rememberInfiniteTransition(label = "bootMark")
    val breath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "bootMarkBreath",
    )
    Image(
        painter = painterResource(id = R.drawable.ic_boot_mark),
        contentDescription = null,
        colorFilter = ColorFilter.tint(color),
        modifier = modifier
            .size(104.dp)
            .graphicsLayer {
                scaleX = breath
                scaleY = breath
            },
    )
}
