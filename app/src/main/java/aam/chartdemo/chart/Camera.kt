package aam.chartdemo.chart

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/**
 * Камера — мост между данными и пикселями.
 *
 *   pxX(index) = index * scaleX + translateX
 *   pxY(price) = price * scaleY + translateY
 *
 * scaleX/translateX — состояние (перерисовка при скролле/зуме).
 * scaleY/translateY пересчитываются каждый кадр в autoY, поэтому обычные поля.
 *
 * @param pointCount число точек — нужно, чтобы не увести график за края.
 */
class Camera(private val pointCount: Int, private val startScaleX: Float = 40f) {
    var scaleX by mutableFloatStateOf(0f)
    var translateX by mutableFloatStateOf(0f)

    private var scaleY = 0f
    private var translateY = 0f
    private var viewWidth = 0f

    fun pxX(index: Float): Float = index * scaleX + translateX
    fun pxY(price: Float): Float = price * scaleY + translateY

    /** Пиксель → дробный индекс (для тапа и определения видимого окна). */
    fun indexAt(px: Float): Float = if (scaleX == 0f) 0f else (px - translateX) / scaleX

    /** Масштаб по X: постоянная ширина отрезка; фиксируем ширину вьюпорта для клампа. */
    fun autoX(width: Float) {
        viewWidth = width
        if (scaleX == 0f) scaleX = startScaleX
        clampX()
    }

    /** Масштаб по Y: вписываем [min, max] в высоту (ось экрана смотрит вниз → scaleY < 0). */
    fun autoY(min: Float, max: Float, height: Float) {
        val range = (max - min).let { if (it == 0f) 1f else it }
        scaleY = -height / range
        translateY = height - min * scaleY
    }

    fun scrollBy(dx: Float) {
        translateX += dx
        clampX()
    }

    fun scrollTo(x: Float) {
        translateX = x
        clampX()
    }

    /** Зум вокруг точки фокуса: индекс под пальцами остаётся на месте. */
    fun zoomBy(factor: Float, focusPx: Float) {
        if (factor == 1f) return
        val index = indexAt(focusPx)
        scaleX = (scaleX * factor).coerceIn(6f, 240f)
        translateX = focusPx - index * scaleX
        clampX()
    }

    /** Не даём увести график за левый/правый край. */
    private fun clampX() {
        if (viewWidth == 0f || scaleX == 0f) return
        val minTx = viewWidth - (pointCount - 1) * scaleX
        translateX = translateX.coerceIn(minOf(minTx, 0f), 0f)
    }
}
