package com.grayscroll.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.grayscroll.app.data.repository.BrainMood
import com.grayscroll.app.ui.theme.AmberWarn
import com.grayscroll.app.ui.theme.EmeraldOk
import com.grayscroll.app.ui.theme.IndigoAccent
import com.grayscroll.app.ui.theme.TextSecondary

@Composable
fun BrainMascot(
    mood: BrainMood,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    showCaption: Boolean = true
) {
    val targetColor = when (mood) {
        BrainMood.FRESH -> IndigoAccent
        BrainMood.ALERT -> EmeraldOk
        BrainMood.WORRIED -> AmberWarn
        BrainMood.OVERLOADED -> Color(0xFF9CA3AF)
    }

    val brainColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 500),
        label = "brain_color"
    )

    val caption = when (mood) {
        BrainMood.FRESH -> "Brain is fresh & focused"
        BrainMood.ALERT -> "Staying mindful of the scroll"
        BrainMood.WORRIED -> "Whoa — nearing daily limit!"
        BrainMood.OVERLOADED -> "Overload! Grayscale resting mode"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Soft aura behind brain
            drawCircle(
                color = brainColor.copy(alpha = 0.16f),
                radius = w * 0.48f,
                center = Offset(cx, cy)
            )

            // Left and right brain lobes
            drawOval(
                color = brainColor,
                topLeft = Offset(w * 0.14f, h * 0.22f),
                size = Size(w * 0.42f, h * 0.56f)
            )
            drawOval(
                color = brainColor,
                topLeft = Offset(w * 0.44f, h * 0.22f),
                size = Size(w * 0.42f, h * 0.56f)
            )
            // Top crown bridge
            drawOval(
                color = brainColor,
                topLeft = Offset(w * 0.24f, h * 0.16f),
                size = Size(w * 0.52f, h * 0.36f)
            )

            // Center hemisphere fold
            drawLine(
                color = Color(0xFF090D16).copy(alpha = 0.35f),
                start = Offset(cx, h * 0.20f),
                end = Offset(cx, h * 0.36f),
                strokeWidth = w * 0.03f,
                cap = StrokeCap.Round
            )

            // Brain squiggles
            val squiggleColor = Color(0xFF090D16).copy(alpha = 0.28f)
            drawArc(
                color = squiggleColor,
                startAngle = 190f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.22f, h * 0.26f),
                size = Size(w * 0.18f, h * 0.12f),
                style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
            )
            drawArc(
                color = squiggleColor,
                startAngle = 210f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.60f, h * 0.26f),
                size = Size(w * 0.18f, h * 0.12f),
                style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
            )

            val faceInk = Color(0xFF090D16)
            val eyeY = h * 0.48f
            val leftEyeX = w * 0.38f
            val rightEyeX = w * 0.62f

            // Eyes based on mood
            when (mood) {
                BrainMood.FRESH -> {
                    drawCircle(faceInk, radius = w * 0.042f, center = Offset(leftEyeX, eyeY))
                    drawCircle(faceInk, radius = w * 0.042f, center = Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, radius = w * 0.015f, center = Offset(leftEyeX - w * 0.01f, eyeY - w * 0.01f))
                    drawCircle(Color.White, radius = w * 0.015f, center = Offset(rightEyeX - w * 0.01f, eyeY - w * 0.01f))
                }
                BrainMood.ALERT -> {
                    drawCircle(faceInk, radius = w * 0.044f, center = Offset(leftEyeX, eyeY))
                    drawCircle(faceInk, radius = w * 0.044f, center = Offset(rightEyeX, eyeY))
                    // Little sweat drop on temple
                    drawCircle(Color(0xFF38BDF8), radius = w * 0.03f, center = Offset(w * 0.78f, h * 0.34f))
                }
                BrainMood.WORRIED -> {
                    // Wide eyes with furrowed brows
                    drawCircle(faceInk, radius = w * 0.052f, center = Offset(leftEyeX, eyeY))
                    drawCircle(faceInk, radius = w * 0.052f, center = Offset(rightEyeX, eyeY))
                    drawCircle(Color.White, radius = w * 0.02f, center = Offset(leftEyeX, eyeY))
                    drawCircle(Color.White, radius = w * 0.02f, center = Offset(rightEyeX, eyeY))
                    drawLine(
                        faceInk,
                        Offset(w * 0.30f, h * 0.39f),
                        Offset(w * 0.44f, h * 0.42f),
                        strokeWidth = w * 0.03f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        faceInk,
                        Offset(w * 0.70f, h * 0.39f),
                        Offset(w * 0.56f, h * 0.42f),
                        strokeWidth = w * 0.03f,
                        cap = StrokeCap.Round
                    )
                }
                BrainMood.OVERLOADED -> {
                    // X_X tired eyes
                    val r = w * 0.045f
                    listOf(leftEyeX, rightEyeX).forEach { ex ->
                        drawLine(faceInk, Offset(ex - r, eyeY - r), Offset(ex + r, eyeY + r), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
                        drawLine(faceInk, Offset(ex + r, eyeY - r), Offset(ex - r, eyeY + r), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
                    }
                }
            }

            // Mouth based on mood
            when (mood) {
                BrainMood.FRESH -> {
                    drawArc(
                        color = faceInk,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.39f, h * 0.54f),
                        size = Size(w * 0.22f, h * 0.14f),
                        style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
                    )
                }
                BrainMood.ALERT -> {
                    drawLine(
                        color = faceInk,
                        start = Offset(w * 0.42f, h * 0.62f),
                        end = Offset(w * 0.58f, h * 0.61f),
                        strokeWidth = w * 0.034f,
                        cap = StrokeCap.Round
                    )
                }
                BrainMood.WORRIED -> {
                    val wavy = Path().apply {
                        moveTo(w * 0.38f, h * 0.63f)
                        quadraticTo(w * 0.44f, h * 0.58f, w * 0.50f, h * 0.63f)
                        quadraticTo(w * 0.56f, h * 0.68f, w * 0.62f, h * 0.62f)
                    }
                    drawPath(wavy, color = faceInk, style = Stroke(width = w * 0.034f, cap = StrokeCap.Round))
                }
                BrainMood.OVERLOADED -> {
                    drawOval(
                        color = faceInk,
                        topLeft = Offset(w * 0.45f, h * 0.59f),
                        size = Size(w * 0.10f, h * 0.08f)
                    )
                }
            }
        }

        if (showCaption) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = TextSecondary
            )
        }
    }
}
