package com.suvo.playtube.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import kotlin.math.abs
import kotlin.math.roundToInt

private val FREQ_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "6k", "8k", "12k", "16k")

/**
 * Flow-style equalizer: one smooth spline through 12 draggable points over a gradient fill.
 * Touch a point and drag up/down. The touched point grows into a glass lens with a dB bubble,
 * values spring-animate when a preset is applied, and every step gives a haptic tick.
 */
@Composable
fun EqCurveEditor(
    bands: List<Float>,
    onBandChange: (Int, Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxDb: Float = 12f
) {
    val palette = LocalDynamicPalette.current
    val view = LocalView.current
    val textMeasurer = rememberTextMeasurer()
    val n = bands.size

    val latestBands by rememberUpdatedState(bands)
    val latestOnChange by rememberUpdatedState(onBandChange)
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeIdx by remember { mutableIntStateOf(-1) }
    var lastIdx by remember { mutableIntStateOf(0) }
    val press by animateFloatAsState(if (activeIdx >= 0) 1f else 0f, spring(0.6f, 450f), label = "eqPress")

    // Dragged band follows the finger instantly, every other change springs (preset morphs).
    val shown = List(n) { i ->
        animateFloatAsState(
            targetValue = bands[i],
            animationSpec = if (activeIdx == i) snap() else spring(dampingRatio = 0.78f, stiffness = 330f),
            label = "band$i"
        ).value
    }

    val line = lerp(palette.primary, Color.White, 0.5f)
    val labelColor = Color.White.copy(alpha = 0.55f)
    val freqStyle = TextStyle(fontSize = 10.sp, color = labelColor)
    val dbStyle = TextStyle(fontSize = 9.sp, color = line)
    val dbStyleZero = TextStyle(fontSize = 9.sp, color = labelColor)
    val bubbleStyle = TextStyle(fontSize = 12.sp, color = Color.White)

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .pointerInput(enabled, n) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = boxSize.width.toFloat()
                    val h = boxSize.height.toFloat()
                    if (w <= 1f || h <= 1f) return@awaitEachGesture
                    val padX = 18.dp.toPx()
                    val plotTop = 30.dp.toPx()
                    val plotBottom = h - 26.dp.toPx()
                    val plotH = (plotBottom - plotTop).coerceAtLeast(1f)
                    val idx = (((down.position.x - padX) / (w - 2 * padX)) * (n - 1)).roundToInt().coerceIn(0, n - 1)

                    fun apply(y: Float) {
                        var v = maxDb - ((y - plotTop) / plotH) * 2f * maxDb
                        v = (v * 2f).roundToInt() / 2f
                        if (abs(v) < 0.8f) v = 0f
                        v = v.coerceIn(-maxDb, maxDb)
                        if (v != latestBands[idx]) {
                            view.performHapticFeedback(
                                if (v == 0f) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.CLOCK_TICK
                            )
                            latestOnChange(idx, v)
                        }
                    }

                    activeIdx = idx
                    lastIdx = idx
                    apply(down.position.y)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        apply(change.position.y)
                        change.consume()
                    }
                    activeIdx = -1
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val padX = 18.dp.toPx()
            val plotTop = 30.dp.toPx()
            val plotBottom = h - 26.dp.toPx()
            val plotH = plotBottom - plotTop
            val colAlpha = if (enabled) 1f else 0.5f

            fun xOf(i: Int) = padX + i * (w - 2 * padX) / (n - 1)
            fun yOf(db: Float) = plotTop + (1f - (db + maxDb) / (2f * maxDb)) * plotH

            // Grid: dashed at +-6/+-12, solid at 0 dB, plus a faint guide per band
            val dash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 8.dp.toPx()))
            listOf(-12f, -6f, 6f, 12f).forEach {
                drawLine(
                    Color.White.copy(alpha = 0.07f), Offset(padX, yOf(it)), Offset(w - padX, yOf(it)),
                    strokeWidth = 1.dp.toPx(), pathEffect = dash
                )
            }
            drawLine(Color.White.copy(alpha = 0.20f), Offset(padX, yOf(0f)), Offset(w - padX, yOf(0f)), strokeWidth = 1.dp.toPx())
            for (i in 0 until n) {
                drawLine(
                    Color.White.copy(alpha = 0.04f), Offset(xOf(i), plotTop), Offset(xOf(i), plotBottom),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Smooth spline (Catmull-Rom -> cubic Bezier), passes through every point
            val pts = List(n) { Offset(xOf(it), yOf(shown[it])) }
            val curve = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 0 until n - 1) {
                    val p0 = pts.getOrElse(i - 1) { pts[i] }
                    val p1 = pts[i]
                    val p2 = pts[i + 1]
                    val p3 = pts.getOrElse(i + 2) { pts[i + 1] }
                    cubicTo(
                        p1.x + (p2.x - p0.x) / 6f, (p1.y + (p2.y - p0.y) / 6f).coerceIn(plotTop, plotBottom),
                        p2.x - (p3.x - p1.x) / 6f, (p2.y - (p3.y - p1.y) / 6f).coerceIn(plotTop, plotBottom),
                        p2.x, p2.y
                    )
                }
            }
            val fill = Path().apply {
                addPath(curve)
                lineTo(pts.last().x, plotBottom)
                lineTo(pts.first().x, plotBottom)
                close()
            }
            drawPath(
                fill,
                Brush.verticalGradient(
                    listOf(line.copy(alpha = 0.34f * colAlpha), line.copy(alpha = 0.02f)),
                    startY = plotTop, endY = plotBottom
                )
            )
            // Soft glow under the stroke, then the crisp line
            drawPath(curve, line.copy(alpha = 0.16f * colAlpha), style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round))
            drawPath(curve, line.copy(alpha = colAlpha), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

            // Points
            pts.forEachIndexed { i, p ->
                val isActive = i == lastIdx
                val r = if (isActive) 4.5.dp.toPx() * (1f - 0.6f * press) else 4.5.dp.toPx()
                drawCircle(Color(0xFF0B0B0E).copy(alpha = 0.55f), r + 2.dp.toPx(), p)
                drawCircle(line.copy(alpha = colAlpha), r, p)
            }

            // Glass lens + dB bubble on the touched point
            if (press > 0.01f) {
                val p = pts[lastIdx]
                val lensW = (14.dp + 34.dp * press).toPx()
                val lensH = (14.dp + 22.dp * press).toPx()
                val tl = Offset(p.x - lensW / 2f, p.y - lensH / 2f)
                drawRoundRect(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.30f * press), Color.White.copy(alpha = 0.08f * press)),
                        startY = tl.y, endY = tl.y + lensH
                    ),
                    tl, Size(lensW, lensH), CornerRadius(lensH / 2f)
                )
                drawRoundRect(
                    Color.White.copy(alpha = 0.7f * press), tl, Size(lensW, lensH),
                    CornerRadius(lensH / 2f), style = Stroke(1.2.dp.toPx())
                )

                val db = shown[lastIdx]
                val txt = (if (db > 0.04f) "+" else "") + (if (db == db.toInt().toFloat()) db.toInt().toString() else "%.1f".format(db)) + " dB"
                val layout = textMeasurer.measure(txt, bubbleStyle)
                val bw = layout.size.width + 20.dp.toPx()
                val bh = layout.size.height + 10.dp.toPx()
                val bx = (p.x - bw / 2f).coerceIn(2.dp.toPx(), w - bw - 2.dp.toPx())
                val by = (p.y - lensH / 2f - bh - 8.dp.toPx()).coerceAtLeast(2.dp.toPx())
                drawRoundRect(Color.Black.copy(alpha = 0.55f * press), Offset(bx, by), Size(bw, bh), CornerRadius(bh / 2f))
                drawRoundRect(
                    Color.White.copy(alpha = 0.35f * press), Offset(bx, by), Size(bw, bh),
                    CornerRadius(bh / 2f), style = Stroke(1.dp.toPx())
                )
                drawText(layout, color = Color.White.copy(alpha = press), topLeft = Offset(bx + 10.dp.toPx(), by + 5.dp.toPx()))
            }

            // Labels: dB on top, frequency at the bottom, both centered on the band x
            for (i in 0 until n) {
                val db = shown[i]
                val t = if (abs(db) < 0.05f) "0" else if (db == db.toInt().toFloat()) "%+d".format(db.toInt()) else "%+.1f".format(db)
                val dl = textMeasurer.measure(t, if (abs(db) < 0.05f) dbStyleZero else dbStyle)
                drawText(dl, topLeft = Offset(xOf(i) - dl.size.width / 2f, 6.dp.toPx()), alpha = colAlpha)
                val fl = textMeasurer.measure(FREQ_LABELS[i], freqStyle)
                drawText(fl, topLeft = Offset(xOf(i) - fl.size.width / 2f, h - fl.size.height - 4.dp.toPx()), alpha = colAlpha)
            }
        }
    }
}
