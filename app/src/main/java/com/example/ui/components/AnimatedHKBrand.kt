package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioRoyalBlue

@Composable
fun AnimatedHKLogoMark(
    size: Dp = 84.dp,
    ringWidth: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hk_logo_motion")
    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val sheenOffset by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_sweep"
    )

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val entranceScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "logo_entrance"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = entranceScale
                scaleY = entranceScale
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer luminous Royal Blue + Gold orbital aura
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = glowPulse
                    scaleY = glowPulse
                }
        ) {
            rotate(ringRotation) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to StudioGold,
                        0.28f to StudioGoldBright,
                        0.50f to StudioRoyalBlue,
                        0.76f to StudioBlueBright,
                        0.92f to PureWhite,
                        1.0f to StudioGold
                    ),
                    radius = this.size.minDimension / 2f - ringWidth.toPx() / 2f,
                    style = Stroke(width = ringWidth.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Inner circular monogram emblem + light sweep
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(ringWidth + 2.dp)
                .clip(CircleShape)
                .background(ObsidianBlack)
        ) {
            Image(
                painter = painterResource(id = R.drawable.hk_royal_mark_1797219292792),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle traveling specular sheen across the monogram
            Canvas(modifier = Modifier.fillMaxSize()) {
                val xStart = this.size.width * sheenOffset
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            PureWhite.copy(alpha = 0.16f),
                            StudioGoldBright.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        start = Offset(xStart - this.size.width * 0.35f, 0f),
                        end = Offset(xStart + this.size.width * 0.35f, this.size.height)
                    )
                )
            }
        }
    }
}

@Composable
fun AnimatedHKWordmark(
    fontSize: TextUnit = 20.sp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hk_wordmark_motion")
    val shimmerX by infiniteTransition.animateFloat(
        initialValue = -250f,
        targetValue = 950f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val accentSlide by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "accent_slide"
    )

    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val letterSpacingAnim by animateFloatAsState(
        targetValue = if (revealed) (if (compact) 1.4f else 2.6f) else 6.0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "letter_spacing"
    )

    val kineticBrush = Brush.linearGradient(
        colors = listOf(
            PureWhite,
            StudioGoldBright,
            StudioGold,
            StudioBlueBright,
            PureWhite
        ),
        start = Offset(shimmerX - 240f, 0f),
        end = Offset(shimmerX + 240f, 80f)
    )

    Column(
        modifier = modifier,
        horizontalAlignment = if (compact) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp)
    ) {
        Text(
            text = "HK MOTION STUDIO",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = letterSpacingAnim.sp,
                brush = kineticBrush
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Kinetic Gold + Royal Blue cinema progress accent bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 26.dp else 52.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(StudioRoyalBlue, StudioGold, PureWhite)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (accentSlide > 0.5f) StudioGoldBright else StudioBlueBright)
            )
            if (!compact) {
                Box(
                    modifier = Modifier
                        .width(52.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(PureWhite, StudioGold, StudioRoyalBlue)
                            )
                        )
                )
            }
        }
    }
}
