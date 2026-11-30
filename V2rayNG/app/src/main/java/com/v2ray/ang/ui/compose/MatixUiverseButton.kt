package com.v2ray.ang.ui.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import kotlinx.coroutines.launch

private val SkyBlue = Color(0xFF1E9BEA)

/**
 * MatixNET: the round connect button of the status bar. Grey while disconnected, sky blue once connected, with a
 * play or stop icon that spins two turns when a connection starts, and a very thin sky-blue ring of light that
 * circles it all the time.
 */
@Composable
fun ConnectCircleButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 64.dp,
    onClickLabel: String? = null
) {
    val scope = rememberCoroutineScope()
    val iconTurn = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (!active) iconTurn.snapTo(0f)
    }
    val spin = rememberInfiniteTransition(label = "connect-ring")
    val ringAngle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring-angle"
    )
    val idle = if (LocalDarkTheme.current) colorFabInactiveDark else colorFabInactiveLight
    val container by animateColorAsState(if (active) SkyBlue else idle, tween(400), label = "connect-color")
    val outer = diameter + 12.dp

    Box(modifier = modifier.size(outer), contentAlignment = Alignment.Center) {
        // The thin ring, a comet of light that goes round and round.
        Canvas(
            Modifier
                .size(outer)
                .graphicsLayer { rotationZ = ringAngle }
        ) {
            val width = 1.5.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, SkyBlue.copy(alpha = 0.25f), SkyBlue)),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(width / 2f, width / 2f),
                size = Size(size.width - width, size.height - width),
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
        }
        Box(
            modifier = Modifier
                .size(diameter)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(container)
                .clickable(role = Role.Button, onClickLabel = onClickLabel) {
                    if (!active) {
                        scope.launch { iconTurn.animateTo(720f, tween(durationMillis = 3000)) }
                    }
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(if (active) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer { rotationZ = iconTurn.value }
            )
        }
    }
}
