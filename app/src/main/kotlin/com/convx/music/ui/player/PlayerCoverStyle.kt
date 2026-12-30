package com.convx.music.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.convx.music.constants.PlayerArtworkStyle
import com.convx.music.ui.component.shapes.ContinuousRoundedRectangle

/** How a cover joins a page change: its bounds travel into the header, or both dissolve in place. */
internal enum class CoverMorph { SHARED, FADE }

/**
 * One cover presentation (card, vinyl, clover, anything added later). The cover, the page header's
 * small cover and the transition between them all read the style, so a new look needs only a new
 * implementation here and is animated like the rest: pick [morph] and the page change does the work.
 */
@Stable
internal interface PlayerCoverStyle {
    val morph: CoverMorph

    /** Turns while playing. */
    val spins: Boolean

    /** The art turns with the shape (a record's label); false keeps the art upright under a turning shape. */
    val artSpinsWithShape: Boolean

    @Composable
    fun shape(cornerRadius: Dp): Shape

    /** Drawn over the art, e.g. a record's grooves. */
    @Composable
    fun Decoration(modifier: Modifier)
}

internal object CardCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true
    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) = Unit
}

internal object VinylCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = true
    override val artSpinsWithShape = true
    @Composable
    override fun shape(cornerRadius: Dp): Shape = CircleShape

    @Composable
    override fun Decoration(modifier: Modifier) {
        Canvas(modifier) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            // Black record body drawn as a ring, so the art stays visible in the middle as the paper label.
            drawCircle(
                color = Color.Black.copy(alpha = 0.82f),
                radius = r * 0.67f,
                center = c,
                style = Stroke(width = r * 0.66f),
            )
            for (i in 1..7) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = r * (0.40f + i * 0.083f),
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            drawCircle(Color.Black, radius = r * 0.055f, center = c)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object CloverCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = true
    override val artSpinsWithShape = false
    @Composable
    override fun shape(cornerRadius: Dp): Shape = MaterialShapes.Clover8Leaf.toShape()

    @Composable
    override fun Decoration(modifier: Modifier) = Unit
}

internal object WaveCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true

    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) {
        val phase = rememberHeroPhase(4800L)
        Canvas(modifier) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val base = size.minDimension * 0.5f
            for (ring in 0..2) {
                val p = (phase.value + ring / 3f) % 1f
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = (1f - p) * 0.38f),
                    radius = base * (0.48f + p * 0.52f),
                    center = c,
                    style = Stroke(width = (3f + (1f - p) * 4f).dp.toPx() * 0.5f),
                )
            }
        }
    }
}

internal object StarkArcCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true

    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) {
        val phase = rememberHeroPhase(6000L)
        Canvas(modifier) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.44f
            val deg = phase.value * 360f
            drawCircle(
                color = Color(0xAA67E8F9),
                radius = r * (0.94f + 0.03f * sin(phase.value * 2f * PI).toFloat()),
                center = c,
                style = Stroke(width = 2.dp.toPx()),
            )
            rotate(degrees = deg, pivot = c) {
                for (seg in 0 until 6) {
                    drawArc(
                        color = Color(0xCC22D3EE),
                        startAngle = seg * 60f + 10f,
                        sweepAngle = 30f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 1.04f, c.y - r * 1.04f),
                        size = Size(r * 2.08f, r * 2.08f),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            rotate(degrees = -deg * 1.4f, pivot = c) {
                for (tick in 0 until 12) {
                    val rad = tick * 30.0 * PI / 180.0
                    drawLine(
                        color = Color(0x88BAE6FD),
                        start = Offset(c.x + (cos(rad) * r * 0.80f).toFloat(), c.y + (sin(rad) * r * 0.80f).toFloat()),
                        end = Offset(c.x + (cos(rad) * r * 0.88f).toFloat(), c.y + (sin(rad) * r * 0.88f).toFloat()),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

internal object VibraniumCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true

    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) {
        val phase = rememberHeroPhase(4200L)
        Canvas(modifier) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val base = size.minDimension * 0.5f
            for (ring in 0..2) {
                val p = (phase.value + ring / 3f) % 1f
                drawCircle(
                    color = (if (ring % 2 == 0) Color(0xFFA855F7) else Color(0xFFE879F9))
                        .copy(alpha = (1f - p) * 0.45f),
                    radius = base * (0.42f + p * 0.58f),
                    center = c,
                    style = Stroke(width = (2.5f + (1f - p) * 5f).dp.toPx() * 0.55f),
                )
            }
        }
    }
}

internal object LightningCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true

    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) {
        val phase = rememberHeroPhase(2800L)
        Canvas(modifier) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.46f
            val deg = phase.value * 360f
            for (i in 0 until 4) {
                val start = deg * (if (i % 2 == 0) 1.3f else -1.1f) + i * 90f
                val r = baseR * (0.94f + 0.06f * sin((phase.value * 6f + i) * PI).toFloat())
                drawArc(
                    color = if (i % 2 == 0) Color(0xFFE0F2FE) else Color(0xFF38BDF8),
                    startAngle = start,
                    sweepAngle = 40f,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

internal object ComicBurstCoverStyle : PlayerCoverStyle {
    override val morph = CoverMorph.SHARED
    override val spins = false
    override val artSpinsWithShape = true

    @Composable
    override fun shape(cornerRadius: Dp): Shape = ContinuousRoundedRectangle(cornerRadius)

    @Composable
    override fun Decoration(modifier: Modifier) {
        val phase = rememberHeroPhase(9000L)
        Canvas(modifier) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val inner = size.minDimension * 0.36f
            val outer = size.minDimension * 0.54f
            rotate(degrees = phase.value * 360f, pivot = c) {
                val rays = 16
                for (i in 0 until rays) {
                    val rad = i * (360.0 / rays) * PI / 180.0
                    drawLine(
                        color = if (i % 2 == 0) Color(0x55FACC15) else Color(0x55EF4444),
                        start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                        end = Offset(c.x + (cos(rad) * outer).toFloat(), c.y + (sin(rad) * outer).toFloat()),
                        strokeWidth = (if (i % 2 == 0) 3.dp else 5.dp).toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.Transparent, Color(0x22000000)),
                    center = c,
                    radius = outer,
                ),
                radius = outer,
                center = c,
            )
        }
    }
}

@Composable
private fun rememberHeroPhase(periodMs: Long): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(periodMs) {
        while (true) {
            androidx.compose.runtime.withFrameMillis { frame ->
                phase.floatValue = (frame % periodMs) / periodMs.toFloat()
            }
        }
    }
    return phase
}

internal fun PlayerArtworkStyle.coverStyle(): PlayerCoverStyle = when (this) {
    PlayerArtworkStyle.CARD -> CardCoverStyle
    PlayerArtworkStyle.VINYL -> VinylCoverStyle
    PlayerArtworkStyle.CLOVER -> CloverCoverStyle
    PlayerArtworkStyle.WAVE -> WaveCoverStyle
    PlayerArtworkStyle.STARK_ARC -> StarkArcCoverStyle
    PlayerArtworkStyle.VIBRANIUM -> VibraniumCoverStyle
    PlayerArtworkStyle.LIGHTNING -> LightningCoverStyle
    PlayerArtworkStyle.COMIC_BURST -> ComicBurstCoverStyle
}

/** Joins the cover to the page header only for styles that travel; the others dissolve in place. */
@Composable
internal fun Modifier.coverMorph(style: PlayerCoverStyle): Modifier =
    if (style.morph == CoverMorph.SHARED) auxiliaryArtworkMorph() else this

/**
 * Shared by the big cover and the header cover so a record keeps turning as it shrinks.
 *
 * The angle comes from the frame clock, which every caller reads, not from a transition each
 * caller starts for itself: two transitions begin at different moments, so swapping the big
 * cover for the header one (or back) jumped the record to a different angle.
 */
@Composable
internal fun rememberCoverRotation(style: PlayerCoverStyle, isPlaying: Boolean): State<Float> =
    if (isPlaying && style.spins) {
        val angle = remember { mutableFloatStateOf(0f) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            while (true) {
                androidx.compose.runtime.withFrameMillis { frame ->
                    angle.floatValue = (frame % CoverRotationMillis) / CoverRotationMillis.toFloat() * 360f
                }
            }
        }
        angle
    } else {
        remember { mutableFloatStateOf(0f) }
    }

private const val CoverRotationMillis = 20_000L
