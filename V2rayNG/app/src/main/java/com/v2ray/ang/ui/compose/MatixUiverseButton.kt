// From Uiverse.io by nathAd17 - https://uiverse.io/nathAd17/heavy-warthog-57
// MIT License, Copyright (c) nathAd17 (nathan ady)
package com.v2ray.ang.ui.compose

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val FillBlue = Color(0xFF1A7DF2)

/**
 * MatixNET: the round connect button, a port of the Uiverse "heavy warthog" button. It is grey while disconnected and
 * blue once connected. Where the web button reacts to the pointer hovering, this one reacts to a press and to the
 * connected state ([active]): a blue disc grows over the grey one from its left edge and the arrow turns a quarter
 * turn. A very thin blue ring of light circles it all the time.
 */
@Composable
fun ConnectCircleButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 68.dp,
    onClickLabel: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val on = active || pressed
    val fill by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "circle-fill")
    val turn by animateFloatAsState(if (on) 90f else 45f, tween(300, easing = LinearEasing), label = "circle-turn")
    val spin = rememberInfiniteTransition(label = "circle-ring")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "ring-angle"
    )
    val grey = if (LocalDarkTheme.current) Color(0xFF5A6478) else Color(0xFF8590A5)
    val outer = diameter + 14.dp

    Box(modifier = modifier.size(outer), contentAlignment = Alignment.Center) {
        // The thin blue ring, a comet of light that goes round and round.
        Canvas(
            Modifier
                .size(outer)
                .graphicsLayer { rotationZ = angle }
        ) {
            val width = 2.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(listOf(Color.Transparent, FillBlue.copy(alpha = 0.25f), FillBlue)),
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
                .shadow(
                    elevation = if (on) 12.dp else 5.dp,
                    shape = CircleShape,
                    ambientColor = FillBlue,
                    spotColor = FillBlue
                )
                .clip(CircleShape)
                .background(grey)
                .drawBehind {
                    if (fill > 0f) {
                        drawCircle(
                            color = FillBlue,
                            radius = size.width * 1.15f * fill,
                            center = Offset(0f, size.height / 2f)
                        )
                    }
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                Modifier
                    .size(diameter * 0.38f)
                    .graphicsLayer { rotationZ = turn }
            ) {
                // The arrow of the original 16 x 19 drawing: a stem and a head, scaled to fit.
                val s = minOf(size.width / 16f, size.height / 19f)
                val ox = (size.width - 16f * s) / 2f
                val oy = (size.height - 19f * s) / 2f
                val arrow = Path().apply {
                    moveTo(ox + 8f * s, oy + 18f * s)
                    lineTo(ox + 8f * s, oy + 1.5f * s)
                    moveTo(ox + 1.6f * s, oy + 8f * s)
                    lineTo(ox + 8f * s, oy + 1.5f * s)
                    lineTo(ox + 14.4f * s, oy + 8f * s)
                }
                drawPath(
                    path = arrow,
                    color = Color.White,
                    style = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
