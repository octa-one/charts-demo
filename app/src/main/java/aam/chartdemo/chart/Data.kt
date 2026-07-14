package aam.chartdemo.chart

import kotlin.random.Random

/** Свеча: открытие, максимум, минимум, закрытие (порядок важен для деструктуризации). */
data class Candle(val open: Float, val high: Float, val low: Float, val close: Float)

/** Детерминированные данные — одинаковые при каждом запуске (seed). */
object Data {
    const val N = 260

    private val rnd = Random(42)

    /** Цены для линейного графика — плотное случайное блуждание (мелкий шаг → плавная линия). */
    val prices: List<Float> = buildList {
        var p = 300f
        repeat(N) {
            p = (p + (rnd.nextFloat() - 0.5f) * 22f).coerceIn(60f, 560f)
            add(p)
        }
    }

    /** Свечи — тело от open к close, фитиль от low к high. */
    val candles: List<Candle> = buildList {
        var p = 300f
        repeat(N) {
            val open = p
            val close = (open + (rnd.nextFloat() - 0.5f) * 46f).coerceIn(60f, 560f)
            val high = maxOf(open, close) + rnd.nextFloat() * 16f
            val low = minOf(open, close) - rnd.nextFloat() * 16f
            add(Candle(open, high, low, close))
            p = close
        }
    }

    /** Объёмы для столбиков. */
    val volume: List<Float> = List(N) { 20f + rnd.nextFloat() * 90f }
}
