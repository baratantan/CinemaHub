package com.cinemahub.app.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.R
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.PrimaryRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private data class PosterCardTheme(
    val title: String,
    val tag: String,
    val topColor: Color,
    val bottomColor: Color,
    val accentColor: Color
)

private val splashPosterCatalog = listOf(
    PosterCardTheme("DUNE", "SCI-FI", Color(0xFF4A2511), Color(0xFF120B08), Color(0xFFF5C451)),
    PosterCardTheme("OPPENHEIMER", "DRAMA", Color(0xFF5D1D14), Color(0xFF100809), Color(0xFFFF6B35)),
    PosterCardTheme("INTERSTELLAR", "SPACE", Color(0xFF13293D), Color(0xFF070C14), Color(0xFF60A5FA)),
    PosterCardTheme("THE BATMAN", "NOIR", Color(0xFF4D0B12), Color(0xFF0B070A), Color(0xFFE50914)),
    PosterCardTheme("INCEPTION", "THRILLER", Color(0xFF1F2B3E), Color(0xFF090C12), Color(0xFF93C5FD)),
    PosterCardTheme("GLADIATOR", "EPIC", Color(0xFF4F3416), Color(0xFF140D07), Color(0xFFFBBF24)),
    PosterCardTheme("BLADE RUNNER", "CYBER", Color(0xFF3E1842), Color(0xFF0B0712), Color(0xFFF472B6)),
    PosterCardTheme("GODFATHER", "CLASSIC", Color(0xFF3A1414), Color(0xFF0C0708), Color(0xFFF5C451)),
    PosterCardTheme("AVATAR", "FANTASY", Color(0xFF0E3B43), Color(0xFF061015), Color(0xFF2DD4BF)),
    PosterCardTheme("JOKER", "CRIME", Color(0xFF541C16), Color(0xFF0D080A), Color(0xFFF59E0B))
)

private data class FilmGrainDot(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val alpha: Float
)

private val SplashDimBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xD406070B),
        Color(0xBF06070B),
        Color(0xE006070B)
    )
)

private val SplashEmblemShape = RoundedCornerShape(30.dp)
private val SplashEmblemBorderBrush = Brush.linearGradient(
    colors = listOf(
        AccentGold.copy(alpha = 0.92f),
        PrimaryRed.copy(alpha = 0.85f),
        Color.White.copy(alpha = 0.28f)
    )
)
private val SplashWordmarkBrush = Brush.linearGradient(
    colors = listOf(Color.White, Color(0xFFFFE6A7), AccentGold)
)
private val SplashPosterTileShape = RoundedCornerShape(12.dp)

/**
 * Luxury animated splash screen built entirely with Jetpack Compose & Canvas:
 * 1. Tilted (-12°) infinite parallax movie poster wall in opposing directions + dim scrim.
 * 2. Pulsing cinematic projector cone + radial ruby-gold spotlight & lens flare.
 * 3. Subtle film grain texture + deep vignette + scaled CineStream emblem & tagline.
 */
@Composable
fun CinemaHubSplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val strings = LocalAppStrings.current
    val logoScale = remember { Animatable(0.75f) }
    val contentAlpha = remember { Animatable(0f) }
    val grainDots = remember {
        val rng = Random(2026)
        List(120) {
            FilmGrainDot(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radius = 0.7f + rng.nextFloat() * 1.4f,
                alpha = 0.03f + rng.nextFloat() * 0.06f
            )
        }
    }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(680L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)),
        exit = fadeOut(tween(260))
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "splashMotion")
        val scrollProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "posterParallax"
        )
        val spotlightPulse by infiniteTransition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "spotlightPulse"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF06070B))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                ),
            contentAlignment = Alignment.Center
        ) {
            // 1. Tilted (-12°) Animated Movie Poster Wall with opposing infinite parallax rows
            TiltedPosterWallBackground(
                scrollProgressProvider = { scrollProgress },
                modifier = Modifier.fillMaxSize()
            )

            // Dark scrim layer so the poster wall stays atmospheric without distracting
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SplashDimBrush)
            )

            // 2. Cinematic Projector Beam, Ruby-Gold Radial Spotlight & Lens Flare
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.44f)

                // Conical projector beam sweeping downward from top-center
                val beamPath = Path().apply {
                    moveTo(size.width * 0.44f, -size.height * 0.05f)
                    lineTo(size.width * 0.56f, -size.height * 0.05f)
                    lineTo(size.width * 1.05f, size.height * 0.88f)
                    lineTo(-size.width * 0.05f, size.height * 0.88f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            AccentGold.copy(alpha = 0.14f * spotlightPulse),
                            PrimaryRed.copy(alpha = 0.10f * spotlightPulse),
                            Color.Transparent
                        )
                    )
                )

                // Pulsing radial ruby & warm gold glow behind CineStream emblem
                val glowRadius = (size.minDimension * 0.62f * spotlightPulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AccentGold.copy(alpha = 0.24f * contentAlpha.value),
                            PrimaryRed.copy(alpha = 0.26f * contentAlpha.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )

                // Anamorphic horizontal lens flare streak
                val flareWidth = size.width * 0.72f * spotlightPulse
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            AccentGold.copy(alpha = 0.22f * contentAlpha.value),
                            Color.White.copy(alpha = 0.34f * contentAlpha.value),
                            PrimaryRed.copy(alpha = 0.22f * contentAlpha.value),
                            Color.Transparent
                        ),
                        startX = center.x - flareWidth / 2f,
                        endX = center.x + flareWidth / 2f
                    ),
                    start = Offset(center.x - flareWidth / 2f, center.y),
                    end = Offset(center.x + flareWidth / 2f, center.y),
                    strokeWidth = 3.dp.toPx()
                )
            }

            // 3. Subtle Film Grain & Deep Cinema Vignette
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.45f)
                val vignetteRadius = (size.maxDimension * 0.68f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.48f to Color(0x33050609),
                            0.80f to Color(0xBF050609),
                            1.0f to Color(0xFA040508)
                        ),
                        center = center,
                        radius = vignetteRadius
                    )
                )

                // Deterministic micro film grain overlay (zero allocations during draw)
                grainDots.forEach { dot ->
                    drawCircle(
                        color = Color.White.copy(alpha = dot.alpha),
                        radius = dot.radius,
                        center = Offset(dot.xFraction * size.width, dot.yFraction * size.height)
                    )
                }
            }

            // Center Brand Reveal: Film-strip / Play CineStream Emblem + Wordmark + Tagline
            Column(
                modifier = Modifier
                    .alpha(contentAlpha.value)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .scale(logoScale.value)
                        .clip(SplashEmblemShape)
                        .border(
                            width = 1.6.dp,
                            brush = SplashEmblemBorderBrush,
                            shape = SplashEmblemShape
                        )
                        .background(Color(0xFF090C15)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.cinestream_icon_fg),
                        contentDescription = strings.splashLogoDescription,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = strings.appName,
                    style = TextStyle(
                        brush = SplashWordmarkBrush,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.75.dp, AccentGold.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.splashTagline,
                            color = Color(0xFFDCE1EE),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TiltedPosterWallBackground(
    scrollProgressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val cardWidth = 96.dp
    val cardHeight = 142.dp
    val cardSpacing = 10.dp
    val density = LocalDensity.current
    val cycleDistancePx = remember(density) { with(density) { ((cardWidth + cardSpacing) * 5).toPx() } }
    val allRows = remember {
        List(5) { rowIndex ->
            val startOffset = (rowIndex * 2) % splashPosterCatalog.size
            List(15) { idx ->
                splashPosterCatalog[(startOffset + (idx % 5)) % splashPosterCatalog.size]
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .graphicsLayer {
                    rotationZ = -12f
                    scaleX = 1.42f
                    scaleY = 1.42f
                },
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            allRows.forEachIndexed { rowIndex, rowPosters ->
                val direction = if (rowIndex % 2 == 0) -1f else 1f
                Row(
                    modifier = Modifier
                        .wrapContentWidth(unbounded = true)
                        .graphicsLayer {
                            translationX = direction * ((scrollProgressProvider() * cycleDistancePx) % cycleDistancePx)
                        },
                    horizontalArrangement = Arrangement.spacedBy(cardSpacing)
                ) {
                    rowPosters.forEach { poster ->
                        ProceduralPosterTile(
                            theme = poster,
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProceduralPosterTile(
    theme: PosterCardTheme,
    modifier: Modifier = Modifier
) {
    val backgroundBrush = remember(theme.topColor, theme.bottomColor) {
        Brush.linearGradient(colors = listOf(theme.topColor, theme.bottomColor))
    }
    Box(
        modifier = modifier
            .clip(SplashPosterTileShape)
            .background(backgroundBrush)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), SplashPosterTileShape)
            .padding(8.dp)
    ) {
        // Subtle stylized cinema artwork geometry
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.accentColor.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.72f, size.height * 0.28f),
                    radius = size.minDimension * 0.65f
                ),
                center = Offset(size.width * 0.72f, size.height * 0.28f),
                radius = size.minDimension * 0.65f
            )
            // Film strip accent stripe
            drawLine(
                color = theme.accentColor.copy(alpha = 0.45f),
                start = Offset(0f, size.height * 0.72f),
                end = Offset(size.width, size.height * 0.65f),
                strokeWidth = 2.dp.toPx()
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = theme.tag,
                    color = theme.accentColor.copy(alpha = 0.85f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = theme.accentColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(9.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(28.dp)
                    .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = theme.title,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
