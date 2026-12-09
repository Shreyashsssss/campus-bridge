package com.example.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SplashBlue = Color(0xFF281E8C)
private val SplashRed = Color(0xFFE2261C)

/**
 * Animated launch screen.
 *
 * Sequence:
 *  1. Blue gear spins in from nothing (-360° -> 0°, scale up, fade in)
 *  2. Red segment slides in from the right with a springy snap
 *  3. Shock-ring + sparks burst out at the moment the parts lock together
 *  4. App name reveals letter-by-letter, tagline fades in
 *  5. Gradient loading bar sweeps, then the whole screen fades out -> onFinished()
 */
@Composable
fun AnimatedSplashScreen(
    appName: String = "Edu Bridge",
    tagline: String = "Engineering  •  Precision  •  Power",
    onFinished: () -> Unit
) {
    val blueP = remember { Animatable(0f) }
    val redP = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val textP = remember { Animatable(0f) }
    val tagP = remember { Animatable(0f) }
    val barP = remember { Animatable(0f) }
    val screenAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. blue gear
        launch { blueP.animateTo(1f, tween(1200, easing = FastOutSlowInEasing)) }
        delay(750)

        // 2. red segment snaps in (spring overshoots slightly for a "lock" feel)
        launch {
            redP.animateTo(
                1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)
            )
        }
        delay(520)

        // 3. burst
        launch { burst.animateTo(1f, tween(900, easing = CubicBezierEasing(0.1f, 0.8f, 0.2f, 1f))) }

        // 4. text
        launch { textP.animateTo(1f, tween(900, easing = LinearEasing)) }
        delay(500)
        launch { tagP.animateTo(1f, tween(700)) }

        // 5. loader bar then exit
        barP.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        delay(250)
        screenAlpha.animateTo(0f, tween(450))
        onFinished()
    }

    // Slow drifting background bubbles
    val infinite = rememberInfiniteTransition(label = "bg")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("animated_splash_screen")
            .alpha(screenAlpha.value)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFEFF1FF), Color(0xFFFBE9E7))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // ---------- ambient background ----------
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                SplashBlue.copy(alpha = 0.07f),
                radius = w * 0.45f,
                center = Offset(w * (0.1f + 0.1f * drift), h * (0.15f + 0.05f * drift))
            )
            drawCircle(
                SplashRed.copy(alpha = 0.07f),
                radius = w * 0.40f,
                center = Offset(w * (0.9f - 0.1f * drift), h * (0.85f - 0.05f * drift))
            )
        }

        Column(
            modifier = Modifier.safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------- logo ----------
            Box(modifier = Modifier.size(340.dp), contentAlignment = Alignment.Center) {

                // burst ring + sparks (centred on the gear hub)
                Canvas(Modifier.fillMaxSize()) {
                    val b = burst.value
                    if (b > 0f && b < 1f) {
                        val c = Offset(center.x + 12.dp.toPx(), center.y + 3.dp.toPx())
                        val fade = 1f - b
                        drawCircle(
                            SplashBlue.copy(alpha = 0.35f * fade),
                            radius = size.minDimension * (0.25f + 0.25f * b),
                            center = c,
                            style = Stroke(width = (10f * fade + 1f).dp.toPx())
                        )
                        drawCircle(
                            SplashRed.copy(alpha = 0.30f * fade),
                            radius = size.minDimension * (0.20f + 0.30f * b * b),
                            center = c,
                            style = Stroke(width = (4f * fade + 1f).dp.toPx())
                        )
                        val n = 16
                        for (i in 0 until n) {
                            val a = (i * 2 * PI / n).toFloat()
                            val r0 = size.minDimension * (0.34f + 0.12f * b)
                            val r1 = r0 + size.minDimension * 0.10f * (1f - b * 0.4f)
                            drawLine(
                                color = (if (i % 2 == 0) SplashBlue else SplashRed).copy(alpha = fade),
                                start = Offset(c.x + cos(a) * r0, c.y + sin(a) * r0),
                                end = Offset(c.x + cos(a) * r1, c.y + sin(a) * r1),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // little "thud" pulse when the parts lock
                val pulse = 1f + 0.06f * sin(PI.toFloat() * burst.value)

                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .graphicsLayer { scaleX = pulse; scaleY = pulse }
                ) {
                    // blue gear
                    Image(
                        painter = painterResource(R.drawable.logo_blue),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = blueP.value
                                rotationZ = (1f - p) * -360f
                                val s = 0.2f + 0.8f * p
                                scaleX = s
                                scaleY = s
                                alpha = (p * 2f).coerceAtMost(1f)
                            }
                    )
                    // red segment
                    Image(
                        painter = painterResource(R.drawable.logo_red),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = redP.value
                                translationX = (1f - p) * 520.dp.toPx()
                                rotationZ = (1f - p) * 40f
                                alpha = (p * 4f).coerceAtMost(1f)
                            }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ---------- app name: letter-by-letter ----------
            Row(horizontalArrangement = Arrangement.Center) {
                val n = appName.length
                appName.forEachIndexed { i, ch ->
                    val local = (textP.value * (n + 4) - i).coerceIn(0f, 1f)
                    Text(
                        text = ch.toString(),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        color = if (i % 2 == 0) SplashBlue else SplashRed,
                        modifier = Modifier.graphicsLayer {
                            alpha = local
                            translationY = (1f - local) * 40.dp.toPx()
                            scaleX = 0.6f + 0.4f * local
                            scaleY = 0.6f + 0.4f * local
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = tagline,
                fontSize = 13.sp,
                letterSpacing = 1.5.sp,
                color = Color(0xFF555570),
                modifier = Modifier.graphicsLayer {
                    alpha = tagP.value
                    translationY = (1f - tagP.value) * 16.dp.toPx()
                }
            )

            Spacer(Modifier.height(36.dp))

            // ---------- gradient loader bar ----------
            Canvas(
                Modifier
                    .width(180.dp)
                    .height(5.dp)
                    .alpha(tagP.value)
            ) {
                drawRoundRect(
                    Color(0x14000000),
                    size = size,
                    cornerRadius = CornerRadius(size.height / 2)
                )
                drawRoundRect(
                    Brush.horizontalGradient(listOf(SplashBlue, SplashRed)),
                    size = Size(size.width * barP.value, size.height),
                    cornerRadius = CornerRadius(size.height / 2)
                )
            }
        }
    }
}
