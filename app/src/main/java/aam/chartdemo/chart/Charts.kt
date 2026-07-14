package aam.chartdemo.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

val ChartGreen = Color(0xFF21A038)
val ChartRed = Color(0xFFE5484D)
private val TooltipBg = Color(0xFF263238)

/** Пункты меню — каждый показывает один приём со слайдов. */
enum class ChartKind(val title: String) {
    DRAGGABLE("Draggable"),
    LINE("Линия"),
    CANDLE("Свечи"),
    BARS("Столбики"),
    TOOLTIP("Тултип"),
}

/* ---------- индекс первой/последней видимой точки ---------- */
private fun DrawScope.firstVisible(camera: Camera) =
    camera.indexAt(0f).toInt().coerceAtLeast(0)

private fun DrawScope.lastVisible(camera: Camera, lastIndex: Int) =
    camera.indexAt(size.width).toInt().coerceAtMost(lastIndex)

/* =====================================================================
   Линейный график (используется и для Draggable, и для полного жеста).
   ===================================================================== */
@Composable
fun PriceLineChart(camera: Camera, gesture: Modifier) {
    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { camera.autoX(it.width.toFloat()) }
            .then(gesture)
    ) {
        val first = firstVisible(camera)
        val last = lastVisible(camera, Data.prices.lastIndex)
        if (last <= first) return@Canvas

        var min = Data.prices[first]
        var max = Data.prices[first]
        for (i in first..last) {
            min = minOf(min, Data.prices[i])
            max = maxOf(max, Data.prices[i])
        }
        camera.autoY(min, max, size.height)

        for (i in first until last) {
            drawLine(
                ChartGreen,
                Offset(camera.pxX(i.toFloat()), camera.pxY(Data.prices[i])),
                Offset(camera.pxX((i + 1).toFloat()), camera.pxY(Data.prices[i + 1])),
                strokeWidth = 4f,
            )
        }
    }
}

/* =====================================================================
   Свечи.
   ===================================================================== */
@Composable
fun CandleChart(camera: Camera, gesture: Modifier) {
    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { camera.autoX(it.width.toFloat()) }
            .then(gesture)
    ) {
        val first = firstVisible(camera)
        val last = lastVisible(camera, Data.candles.lastIndex)
        if (last < first) return@Canvas

        var min = Data.candles[first].low
        var max = Data.candles[first].high
        for (i in first..last) {
            min = minOf(min, Data.candles[i].low)
            max = maxOf(max, Data.candles[i].high)
        }
        camera.autoY(min, max, size.height)

        for (i in first..last) {
            val (open, high, low, close) = Data.candles[i]
            val centerX = camera.pxX(i + 0.5f)
            val color = if (close >= open) ChartGreen else ChartRed

            // фитиль — от максимума к минимуму
            drawLine(
                color,
                Offset(centerX, camera.pxY(high)),
                Offset(centerX, camera.pxY(low)),
                strokeWidth = 2.dp.toPx(),
            )
            // тело — от open до close
            drawRect(
                color,
                topLeft = Offset(camera.pxX(i + 0.2f), camera.pxY(maxOf(open, close))),
                size = Size(0.6f * camera.scaleX, abs(camera.pxY(open) - camera.pxY(close))),
            )
        }
    }
}

/* =====================================================================
   Столбики (+ опциональный тултип по тапу).
   ===================================================================== */
@Composable
fun BarsChart(camera: Camera, tooltip: Boolean) {
    val measurer = rememberTextMeasurer()
    var selected by remember { mutableIntStateOf(-1) }

    // любое движение камеры прячет тултип
    if (tooltip) {
        LaunchedEffect(camera) {
            snapshotFlow { camera.translateX }.collect { selected = -1 }
        }
    }

    val gesture =
        if (tooltip) {
            Modifier.chartGestures(camera) { px ->
                selected = camera.indexAt(px).toInt().coerceIn(0, Data.volume.lastIndex)
            }
        } else {
            Modifier.chartGestures(camera)
        }

    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { camera.autoX(it.width.toFloat()) }
            .then(gesture)
    ) {
        val first = firstVisible(camera)
        val last = lastVisible(camera, Data.volume.lastIndex)
        if (last < first) return@Canvas

        // запас сверху под подписи
        var max = Data.volume[first]
        for (i in first..last) max = maxOf(max, Data.volume[i])
        camera.autoY(0f, max * 1.2f, size.height)

        for (i in first..last) {
            val top = camera.pxY(Data.volume[i])
            drawRect(
                ChartGreen.copy(alpha = 0.45f),
                topLeft = Offset(camera.pxX(i + 0.15f), top),
                size = Size(0.7f * camera.scaleX, camera.pxY(0f) - top),
            )
            // подпись рисуем, только если влезает в слот
            val label = measurer.measure(Data.volume[i].roundToInt().toString())
            if (label.size.width < camera.scaleX) {
                drawText(
                    label,
                    topLeft = Offset(
                        camera.pxX(i + 0.5f) - label.size.width / 2f,
                        top - label.size.height - 8.dp.toPx(),
                    ),
                )
            }
        }

        if (tooltip && selected in first..last) {
            drawTooltip(camera, measurer, selected)
        }
    }
}

private fun DrawScope.drawTooltip(camera: Camera, measurer: TextMeasurer, selected: Int) {
    val tip = measurer.measure(
        "№$selected — ${Data.volume[selected].roundToInt()} ₽",
        style = TextStyle(color = Color.White, fontSize = 13.sp),
    )
    val x = camera.pxX(selected + 0.5f) - tip.size.width / 2f
    val y = camera.pxY(Data.volume[selected]) - tip.size.height - 48.dp.toPx()
    val pad = 12.dp.toPx()
    drawRoundRect(
        TooltipBg,
        topLeft = Offset(x - pad, y - pad),
        size = Size(tip.size.width + pad * 2, tip.size.height + pad * 2),
        cornerRadius = CornerRadius(16.dp.toPx()),
    )
    drawText(tip, topLeft = Offset(x, y))
}
