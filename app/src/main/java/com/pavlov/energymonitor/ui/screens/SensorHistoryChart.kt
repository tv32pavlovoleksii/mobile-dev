package com.pavlov.energymonitor.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.pavlov.energymonitor.domain.SensorReading

/**
 * ПЗ 19: історія показників сенсора — лінія (тренд) і стовпчики (ті самі точки для
 * порівняння) одночасно, із жестовим масштабуванням/прокруткою (`zoomEnabled`/`scrollEnabled`)
 * та підказкою (marker) при натисканні на точку.
 */
@Composable
fun SensorHistoryChart(history: List<SensorReading>, modifier: Modifier = Modifier) {
    val producer = remember { CartesianChartModelProducer() }
    LaunchedEffect(history) {
        if (history.isNotEmpty()) {
            val values = history.map { it.value.toDouble() }
            producer.runTransaction {
                lineSeries { series(values) }
                columnSeries { series(values) }
            }
        }
    }
    val marker = rememberDefaultCartesianMarker(label = rememberTextComponent())
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(),
            rememberColumnCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom(),
            marker = marker,
        ),
        modelProducer = producer,
        scrollState = rememberVicoScrollState(scrollEnabled = true),
        zoomState = rememberVicoZoomState(zoomEnabled = true),
        modifier = modifier.fillMaxWidth().height(220.dp),
    )
}
