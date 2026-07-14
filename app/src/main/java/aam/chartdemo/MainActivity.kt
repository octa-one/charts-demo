package aam.chartdemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import aam.chartdemo.chart.BarsChart
import aam.chartdemo.chart.CandleChart
import aam.chartdemo.chart.Camera
import aam.chartdemo.chart.ChartKind
import aam.chartdemo.chart.Data
import aam.chartdemo.chart.PriceLineChart
import aam.chartdemo.chart.chartGestures
import aam.chartdemo.chart.scrollFling
import aam.chartdemo.ui.theme.ChartDemoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChartDemoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ChartsScreen()
                }
            }
        }
    }
}

@Composable
fun ChartsScreen() {
    var kind by remember { mutableStateOf(ChartKind.LINE) }
    // своя камера на каждый пример → переключение сбрасывает масштаб/сдвиг.
    // линия — плотный старт (много точек в кадре), свечи/столбики — шире.
    val camera = remember(kind) {
        val dense = kind == ChartKind.LINE || kind == ChartKind.DRAGGABLE
        Camera(Data.N, startScaleX = if (dense) 9f else 40f)
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            "Графики на Canvas",
            style = MaterialTheme.typography.titleLarge,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChartKind.entries.forEach { k ->
                FilterChip(
                    selected = k == kind,
                    onClick = { kind = k },
                    label = { Text(k.title) },
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // график занимает половину остатка (weight 1 у графика и у нижнего Spacer)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
        ) {
            when (kind) {
                ChartKind.DRAGGABLE -> PriceLineChart(camera, Modifier.scrollFling(camera))
                ChartKind.LINE -> PriceLineChart(camera, Modifier.chartGestures(camera))
                ChartKind.CANDLE -> CandleChart(camera, Modifier.chartGestures(camera))
                ChartKind.BARS -> BarsChart(camera, tooltip = false)
                ChartKind.TOOLTIP -> BarsChart(camera, tooltip = true)
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            hintFor(kind),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
        )

        Spacer(Modifier.weight(1f))
    }
}

private fun hintFor(kind: ChartKind): String = when (kind) {
    ChartKind.DRAGGABLE -> "scroll по горизонтали → fling (инерция)"
    ChartKind.LINE -> "scroll • pinch-to-zoom"
    ChartKind.CANDLE -> "scroll • pinch-to-zoom — зелёная вверх, красная вниз"
    ChartKind.BARS -> "scroll • pinch-to-zoom — подписи, когда влезают"
    ChartKind.TOOLTIP -> "tap по столбику → tooltip; scroll/zoom прячет"
}
