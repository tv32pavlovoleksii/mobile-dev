package com.pavlov.energymonitor.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pavlov.energymonitor.ui.theme.energyColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * ПЗ 20: користувацький UI-компонент, що малює напрямок і модуль вектора сенсора
 * (акселерометр чи гіроскоп) стрілкою на циферблаті — аналог компаса. Малюється
 * вручну на [Canvas], а не збирається з готових Material-компонентів, саме тому
 * є «кастомним» у сенсі методички. Колір і масштаб — параметри, тобто налаштовувані.
 *
 * @param vector сирі (x, y, z) з [android.hardware.SensorEvent.values]
 * @param maxMagnitude значення вектора, за яким стрілка сягає краю циферблата
 */
@Composable
fun SensorVectorGauge(
    vector: FloatArray,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    maxMagnitude: Float = 20f,
) {
    val magnitude = sqrt(vector.getOrElse(0) { 0f } * vector.getOrElse(0) { 0f } + vector.getOrElse(1) { 0f } * vector.getOrElse(1) { 0f })
    val angleDeg = Math.toDegrees(atan2(vector.getOrElse(1) { 0f }.toDouble(), vector.getOrElse(0) { 0f }.toDouble())).toFloat()
    val fraction = (magnitude / maxMagnitude).coerceIn(0f, 1f)

    // ПЗ 20: «реактивність» + плавність — animate*AsState сам інтерполює між старим і новим кутом/довжиною.
    val animatedAngle by animateFloatAsState(angleDeg, spring(dampingRatio = 0.7f), label = "angle")
    val animatedFraction by animateFloatAsState(fraction, spring(dampingRatio = 0.7f), label = "fraction")

    val track = MaterialTheme.energyColors.separator
    val needleColor = color

    androidx.compose.foundation.layout.Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(size)) {
            val radius = min(this.size.width, this.size.height) / 2f - 8.dp.toPx()
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            // Циферблат
            drawCircle(color = track, radius = radius, center = center, style = Stroke(width = 3.dp.toPx()))
            // Поділки кожні 45°
            for (tick in 0 until 8) {
                val a = Math.toRadians((tick * 45).toDouble())
                val outer = Offset(center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
                val inner = Offset(center.x + (radius - 10.dp.toPx()) * cos(a).toFloat(), center.y + (radius - 10.dp.toPx()) * sin(a).toFloat())
                drawLine(track, inner, outer, strokeWidth = 2.dp.toPx())
            }
            // Стрілка: довжина — від модуля вектора, напрямок — від кута x/y
            val needleLen = radius * (0.25f + 0.75f * animatedFraction)
            val rad = Math.toRadians(animatedAngle.toDouble())
            val tip = Offset(center.x + needleLen * cos(rad).toFloat(), center.y + needleLen * sin(rad).toFloat())
            drawLine(needleColor, center, tip, strokeWidth = 5.dp.toPx())
            drawCircle(needleColor, radius = 6.dp.toPx(), center = center)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.energyColors.secondaryLabel)
        Text("%.1f %s".format(magnitude, unit), style = MaterialTheme.typography.titleMedium)
    }
}
