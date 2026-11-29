// From Uiverse.io by nathAd17 - https://uiverse.io/nathAd17/heavy-warthog-57
// MIT License, Copyright (c) nathAd17 (nathan ady)
package com.v2ray.ang.ui.compose

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Gray50 = Color(0xFFF9FAFB)
private val Gray700 = Color(0xFF374151)
private val Gray800 = Color(0xFF1F2937)
private val FillBlue = Color(0xFF1B8BFF)

/**
 * MatixNET: the connect button, a port of the Uiverse "heavy warthog" button. A pill with a text and a round arrow
 * badge. Where the web button reacts to the pointer hovering, this one reacts to a press and to the connected state
 * ([active]): a blue disc grows over the pill from its left edge, the text turns light and the arrow badge turns a
 * quarter turn and fills white.
 */
@Composable
fun ConnectPillButton(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val on = active || pressed
    val fill by animateFloatAsState(if (on) 1f else 0f, tween(700), label = "pill-fill")
    val turn by animateFloatAsState(if (on) 90f else 45f, tween(300, easing = LinearEasing), label = "pill-turn")

    val dark = LocalDarkTheme.current
    val base = if (dark) Color(0xFF111826) else Gray50
    val idleText = if (dark) Gray50 else Gray800
    val textColor = lerp(idleText, Gray50, fill)
    val arrowColor = if (on || !dark) Gray800 else Gray50
    val badgeBorder = if (dark) Color(0xFF6B7280) else Gray700
    val shadowTone = Color(0x401B3A66)

    Row(
        modifier = modifier
            .shadow(10.dp, CircleShape, ambientColor = shadowTone, spotColor = shadowTone)
            .clip(CircleShape)
            .background(base)
            .drawBehind {
                if (fill > 0f) {
                    drawCircle(
                        color = FillBlue,
                        radius = size.width * 1.15f * fill,
                        center = Offset(0f, size.height / 2f)
                    )
                }
            }
            .border(2.dp, base, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = onClickLabel,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .size(32.dp)
                .graphicsLayer { rotationZ = turn }
                .clip(CircleShape)
                .background(if (on) Gray50 else Color.Transparent)
                .then(if (on) Modifier else Modifier.border(1.dp, badgeBorder, CircleShape)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(16.dp)) {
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
                    color = arrowColor,
                    style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
