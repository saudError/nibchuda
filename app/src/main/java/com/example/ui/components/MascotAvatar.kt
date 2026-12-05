package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.MascotExpression
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CobaltCapBlue
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.SkyMascotBlue
import kotlin.math.sin

@Composable
fun MascotAvatar(
    expression: MascotExpression,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mascot_idle")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )

    val talkPulse by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "talk_pulse"
    )

    val listenWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "listen_wave"
    )

    val scoldShake by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 140),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scold_shake"
    )

    val auraColor by animateColorAsState(
        targetValue = when (expression) {
            MascotExpression.LISTENING -> SkyMascotBlue
            MascotExpression.SCOLDING -> CoralRoast
            MascotExpression.CELEBRATING -> MintSuccess
            MascotExpression.THINKING -> AmberStreak
            MascotExpression.SPEAKING -> SkyMascotBlue
            MascotExpression.IDLE -> CobaltCapBlue
        },
        animationSpec = tween(300),
        label = "aura_color"
    )

    val headTilt by animateFloatAsState(
        targetValue = when (expression) {
            MascotExpression.SCOLDING -> -4f
            MascotExpression.THINKING -> 6f
            MascotExpression.CELEBRATING -> 3f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.6f),
        label = "head_tilt"
    )

    val mouthOpenAmount = when (expression) {
        MascotExpression.SPEAKING -> talkPulse
        MascotExpression.SCOLDING -> 0.55f + talkPulse * 0.3f
        MascotExpression.CELEBRATING -> 0.6f
        else -> 0f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)
            val cx = w / 2f
            val bobY = sin(breathPhase) * minDim * 0.014f +
                if (expression == MascotExpression.CELEBRATING) -minDim * 0.025f else 0f
            val shakeX = if (expression == MascotExpression.SCOLDING) scoldShake * minDim * 0.008f else 0f
            val cy = h * 0.52f + bobY

            // Ambient studio glow behind mascot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = 0.34f),
                        auraColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = minDim * 0.50f
                ),
                radius = minDim * 0.50f,
                center = Offset(cx, cy)
            )

            // Listening pulse rings
            if (expression == MascotExpression.LISTENING) {
                val ringRadius = minDim * (0.34f + listenWave * 0.16f)
                drawCircle(
                    color = SkyMascotBlue.copy(alpha = (1f - listenWave) * 0.55f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = Stroke(width = minDim * 0.012f)
                )
            }

            // Red casual tee shoulders
            val shirtTop = cy + minDim * 0.21f
            val shirtPath = Path().apply {
                moveTo(cx - minDim * 0.26f, h * 0.98f)
                quadraticTo(
                    cx - minDim * 0.24f, shirtTop,
                    cx - minDim * 0.11f, shirtTop - minDim * 0.02f
                )
                lineTo(cx + minDim * 0.11f, shirtTop - minDim * 0.02f)
                quadraticTo(
                    cx + minDim * 0.24f, shirtTop,
                    cx + minDim * 0.26f, h * 0.98f
                )
                close()
            }
            drawPath(
                path = shirtPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                )
            )
            // Shirt neckline
            drawArc(
                color = Color(0xFF991B1B),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - minDim * 0.08f, shirtTop - minDim * 0.055f),
                size = Size(minDim * 0.16f, minDim * 0.07f),
                style = Stroke(width = minDim * 0.016f, cap = StrokeCap.Round)
            )

            rotate(degrees = headTilt, pivot = Offset(cx + shakeX, cy)) {
                val headCenter = Offset(cx + shakeX, cy)
                val headRadiusX = minDim * 0.27f
                val headRadiusY = minDim * 0.24f

                // Cat ears behind cap
                val leftEar = Path().apply {
                    moveTo(headCenter.x - headRadiusX * 0.78f, headCenter.y - headRadiusY * 0.38f)
                    lineTo(headCenter.x - headRadiusX * 0.96f, headCenter.y - headRadiusY * 1.12f)
                    lineTo(headCenter.x - headRadiusX * 0.26f, headCenter.y - headRadiusY * 0.80f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(headCenter.x + headRadiusX * 0.78f, headCenter.y - headRadiusY * 0.38f)
                    lineTo(headCenter.x + headRadiusX * 0.96f, headCenter.y - headRadiusY * 1.12f)
                    lineTo(headCenter.x + headRadiusX * 0.26f, headCenter.y - headRadiusY * 0.80f)
                    close()
                }
                drawPath(leftEar, color = Color(0xFF2B95D6))
                drawPath(rightEar, color = Color(0xFF2B95D6))

                // Inner pink ear triangles
                val leftInnerEar = Path().apply {
                    moveTo(headCenter.x - headRadiusX * 0.72f, headCenter.y - headRadiusY * 0.50f)
                    lineTo(headCenter.x - headRadiusX * 0.85f, headCenter.y - headRadiusY * 0.95f)
                    lineTo(headCenter.x - headRadiusX * 0.40f, headCenter.y - headRadiusY * 0.75f)
                    close()
                }
                val rightInnerEar = Path().apply {
                    moveTo(headCenter.x + headRadiusX * 0.72f, headCenter.y - headRadiusY * 0.50f)
                    lineTo(headCenter.x + headRadiusX * 0.85f, headCenter.y - headRadiusY * 0.95f)
                    lineTo(headCenter.x + headRadiusX * 0.40f, headCenter.y - headRadiusY * 0.75f)
                    close()
                }
                drawPath(leftInnerEar, color = Color(0xFFF9A8D4))
                drawPath(rightInnerEar, color = Color(0xFFF9A8D4))

                // Cat head
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF67D1FF), SkyMascotBlue, Color(0xFF0284C7)),
                        center = Offset(headCenter.x - headRadiusX * 0.2f, headCenter.y - headRadiusY * 0.2f),
                        radius = headRadiusX * 1.4f
                    ),
                    topLeft = Offset(headCenter.x - headRadiusX, headCenter.y - headRadiusY),
                    size = Size(headRadiusX * 2f, headRadiusY * 2f)
                )

                // Backwards blue baseball cap crown
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF3B82F6), CobaltCapBlue)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(headCenter.x - headRadiusX * 0.94f, headCenter.y - headRadiusY * 1.24f),
                    size = Size(headRadiusX * 1.88f, headRadiusY * 1.38f)
                )
                // Backwards brim sticking out to the right
                drawRoundRect(
                    color = Color(0xFF1D4ED8),
                    topLeft = Offset(headCenter.x + headRadiusX * 0.25f, headCenter.y - headRadiusY * 0.68f),
                    size = Size(headRadiusX * 0.96f, headRadiusY * 0.23f),
                    cornerRadius = CornerRadius(minDim * 0.04f, minDim * 0.04f)
                )
                // Cap snapback strap cutout on forehead
                drawArc(
                    color = Color(0xFF1E3A8A),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(headCenter.x - headRadiusX * 0.36f, headCenter.y - headRadiusY * 0.82f),
                    size = Size(headRadiusX * 0.72f, headRadiusY * 0.44f),
                    style = Stroke(width = minDim * 0.018f, cap = StrokeCap.Round)
                )

                // Cheeks
                val cheekColor = if (expression == MascotExpression.SCOLDING) {
                    CoralRoast.copy(alpha = 0.45f)
                } else {
                    Color(0xFFBAE6FD).copy(alpha = 0.42f)
                }
                drawCircle(
                    color = cheekColor,
                    radius = minDim * 0.045f,
                    center = Offset(headCenter.x - headRadiusX * 0.62f, headCenter.y + headRadiusY * 0.24f)
                )
                drawCircle(
                    color = cheekColor,
                    radius = minDim * 0.045f,
                    center = Offset(headCenter.x + headRadiusX * 0.62f, headCenter.y + headRadiusY * 0.24f)
                )

                // Eyes
                val eyeY = headCenter.y - headRadiusY * 0.06f
                val eyeOffsetX = headRadiusX * 0.40f
                val eyeW = headRadiusX * 0.30f
                val eyeH = headRadiusY * 0.42f

                if (expression == MascotExpression.CELEBRATING) {
                    // Happy curved ^ ^ eyes
                    listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                        drawArc(
                            color = Color(0xFF0F172A),
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(headCenter.x + dx - eyeW * 0.6f, eyeY - eyeH * 0.2f),
                            size = Size(eyeW * 1.2f, eyeH * 0.9f),
                            style = Stroke(width = minDim * 0.022f, cap = StrokeCap.Round)
                        )
                    }
                } else {
                    listOf(-eyeOffsetX, eyeOffsetX).forEach { dx ->
                        val ex = headCenter.x + dx
                        drawOval(
                            color = Color.White,
                            topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                            size = Size(eyeW, eyeH)
                        )
                        val pupilOffsetY = if (expression == MascotExpression.THINKING) -eyeH * 0.14f else 0f
                        val pupilOffsetX = if (expression == MascotExpression.THINKING) eyeW * 0.12f else 0f
                        drawCircle(
                            color = Color(0xFF0F172A),
                            radius = eyeW * 0.32f,
                            center = Offset(ex + pupilOffsetX, eyeY + pupilOffsetY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = eyeW * 0.11f,
                            center = Offset(ex + pupilOffsetX - eyeW * 0.10f, eyeY + pupilOffsetY - eyeH * 0.10f)
                        )
                        // Half-lidded scolding eyelids
                        if (expression == MascotExpression.SCOLDING) {
                            drawRect(
                                color = SkyMascotBlue,
                                topLeft = Offset(ex - eyeW * 0.6f, eyeY - eyeH * 0.6f),
                                size = Size(eyeW * 1.2f, eyeH * 0.42f)
                            )
                        }
                    }
                }

                // Eyebrows
                val browY = eyeY - eyeH * 0.68f
                val browStroke = Stroke(width = minDim * 0.020f, cap = StrokeCap.Round)
                when (expression) {
                    MascotExpression.SCOLDING -> {
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x - eyeOffsetX - eyeW * 0.55f, browY - minDim * 0.015f),
                            end = Offset(headCenter.x - eyeOffsetX + eyeW * 0.45f, browY + minDim * 0.022f),
                            strokeWidth = browStroke.width,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x + eyeOffsetX - eyeW * 0.45f, browY + minDim * 0.022f),
                            end = Offset(headCenter.x + eyeOffsetX + eyeW * 0.55f, browY - minDim * 0.015f),
                            strokeWidth = browStroke.width,
                            cap = StrokeCap.Round
                        )
                    }
                    MascotExpression.THINKING, MascotExpression.LISTENING -> {
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x - eyeOffsetX - eyeW * 0.45f, browY - minDim * 0.018f),
                            end = Offset(headCenter.x - eyeOffsetX + eyeW * 0.45f, browY - minDim * 0.028f),
                            strokeWidth = browStroke.width,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x + eyeOffsetX - eyeW * 0.45f, browY),
                            end = Offset(headCenter.x + eyeOffsetX + eyeW * 0.45f, browY),
                            strokeWidth = browStroke.width,
                            cap = StrokeCap.Round
                        )
                    }
                    else -> {
                        // Gentle relaxed brows
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x - eyeOffsetX - eyeW * 0.4f, browY),
                            end = Offset(headCenter.x - eyeOffsetX + eyeW * 0.4f, browY - minDim * 0.006f),
                            strokeWidth = browStroke.width * 0.85f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(headCenter.x + eyeOffsetX - eyeW * 0.4f, browY - minDim * 0.006f),
                            end = Offset(headCenter.x + eyeOffsetX + eyeW * 0.4f, browY),
                            strokeWidth = browStroke.width * 0.85f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Nose
                val noseY = headCenter.y + headRadiusY * 0.16f
                val nosePath = Path().apply {
                    moveTo(headCenter.x - minDim * 0.025f, noseY)
                    lineTo(headCenter.x + minDim * 0.025f, noseY)
                    lineTo(headCenter.x, noseY + minDim * 0.026f)
                    close()
                }
                drawPath(nosePath, color = Color(0xFF0F172A))

                // Whiskers
                val whiskerStroke = minDim * 0.009f
                listOf(-1f, 1f).forEach { side ->
                    val wxStart = headCenter.x + side * headRadiusX * 0.62f
                    val wxEnd = headCenter.x + side * headRadiusX * 1.04f
                    drawLine(
                        color = Color(0xFF0F172A),
                        start = Offset(wxStart, noseY + minDim * 0.01f),
                        end = Offset(wxEnd, noseY - minDim * 0.015f),
                        strokeWidth = whiskerStroke,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF0F172A),
                        start = Offset(wxStart, noseY + minDim * 0.04f),
                        end = Offset(wxEnd, noseY + minDim * 0.045f),
                        strokeWidth = whiskerStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Mouth (reactive open or cute cat 'w' smile)
                val mouthY = noseY + minDim * 0.048f
                if (mouthOpenAmount > 0.05f) {
                    val mouthH = minDim * (0.026f + mouthOpenAmount * 0.048f)
                    val mouthW = minDim * 0.095f
                    drawOval(
                        color = Color(0xFF7F1D1D),
                        topLeft = Offset(headCenter.x - mouthW / 2f, mouthY - mouthH * 0.25f),
                        size = Size(mouthW, mouthH)
                    )
                    // Tongue hint
                    drawArc(
                        color = CoralRoast,
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(headCenter.x - mouthW * 0.34f, mouthY + mouthH * 0.15f),
                        size = Size(mouthW * 0.68f, mouthH * 0.52f)
                    )
                } else {
                    val smilePath = Path().apply {
                        moveTo(headCenter.x - minDim * 0.055f, mouthY)
                        quadraticTo(
                            headCenter.x - minDim * 0.025f, mouthY + minDim * 0.032f,
                            headCenter.x, mouthY + minDim * 0.008f
                        )
                        quadraticTo(
                            headCenter.x + minDim * 0.025f, mouthY + minDim * 0.032f,
                            headCenter.x + minDim * 0.055f, mouthY
                        )
                    }
                    drawPath(
                        path = smilePath,
                        color = Color(0xFF0F172A),
                        style = Stroke(
                            width = minDim * 0.015f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}
