package com.pavlov.energymonitor.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pavlov.energymonitor.ui.components.IosCard
import com.pavlov.energymonitor.ui.components.LargeTitle
import com.pavlov.energymonitor.ui.components.SectionHeader
import com.pavlov.energymonitor.ui.theme.energyColors
import com.pavlov.energymonitor.viewmodel.DeviceViewModel

/**
 * ПЗ 21 (анімація й динамічна візуалізація) + ПЗ 26 (моніторинг ресурсів пристрою
 * у реальному часі). [DeviceViewModel] опитує [com.pavlov.energymonitor.data.DeviceStatsProvider]
 * кожні кілька секунд, поки цей екран на екрані (`DisposableEffect` вмикає опитування при
 * вході й вимикає при виході, щоб не витрачати CPU/батарею на невидиму вкладку) — сам
 * екран лише анімує перехід між старим і новим значенням (`animateFloatAsState`/`animateColorAsState`),
 * так само, як [PowerHeroCard] у ПЗ 1.
 */
@Composable
fun DeviceScreen(vm: DeviceViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()

    DisposableEffect(vm) {
        vm.startPolling()
        onDispose { vm.stopPolling() }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LargeTitle("Пристрій", "CPU, пам'ять, батарея — оновлюється кожні 2 секунди")

        SectionHeader("Поточне навантаження · ПЗ 21")
        IosCard {
            AnimatedResourceRow("Процесор (CPU)", state.stats.cpuPercent)
            Spacer(Modifier.height(14.dp))
            AnimatedResourceRow("Оперативна пам'ять", state.stats.memoryPercent)
            Spacer(Modifier.height(14.dp))
            AnimatedResourceRow("Батарея", state.stats.batteryPercent, invert = true)
        }

        SectionHeader("Історія за останні вимірювання · ПЗ 26")
        IosCard {
            ResourceHistoryRow("Процесор (CPU)", state.cpuHistory, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            ResourceHistoryRow("Оперативна пам'ять", state.memoryHistory, MaterialTheme.energyColors.warning)
            Spacer(Modifier.height(12.dp))
            ResourceHistoryRow("Батарея", state.batteryHistory, MaterialTheme.energyColors.good)
            Text(
                "Кожна точка — одне опитування системи (BatteryManager, ActivityManager, /proc/stat).",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.energyColors.secondaryLabel,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Підпис + анімований прогрес-бар, колір якого змінюється залежно від рівня навантаження. */
@Composable
private fun AnimatedResourceRow(label: String, percent: Int, invert: Boolean = false) {
    val colors = MaterialTheme.energyColors
    val level = if (invert) 100 - percent else percent
    val targetColor = when {
        level < 50 -> colors.good
        level < 80 -> colors.warning
        else -> colors.danger
    }
    val fraction by animateFloatAsState((percent / 100f).coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = label)
    val color by animateColorAsState(targetColor, tween(500), label = "$label-color")

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text("$percent%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(fraction).height(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        }
    }
}

/** Підпис + міні-графік історії значень (0..100), намальований на Canvas. */
@Composable
private fun ResourceHistoryRow(label: String, values: List<Int>, color: Color) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.energyColors.secondaryLabel)
    if (values.size < 2) {
        Text("Збираємо дані…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.energyColors.secondaryLabel)
        return
    }
    Canvas(Modifier.fillMaxWidth().height(48.dp)) {
        val stepX = size.width / (values.size - 1)
        val points = values.mapIndexed { i, v -> Offset(i * stepX, size.height * (1f - v / 100f)) }
        for (i in 0 until points.size - 1) {
            drawLine(color, points[i], points[i + 1], strokeWidth = 4f)
        }
    }
}
