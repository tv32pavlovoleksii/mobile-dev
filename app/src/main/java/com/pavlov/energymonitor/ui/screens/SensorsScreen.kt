package com.pavlov.energymonitor.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pavlov.energymonitor.domain.PhoneSensorType
import com.pavlov.energymonitor.domain.SensorSortOption
import com.pavlov.energymonitor.ui.components.IosCard
import com.pavlov.energymonitor.ui.components.IosPrimaryButton
import com.pavlov.energymonitor.ui.components.IosTintedButton
import com.pavlov.energymonitor.ui.components.LargeTitle
import com.pavlov.energymonitor.ui.components.SectionHeader
import com.pavlov.energymonitor.ui.components.SegmentedControl
import com.pavlov.energymonitor.ui.components.SensorVectorGauge
import com.pavlov.energymonitor.ui.components.iosSliderColors
import com.pavlov.energymonitor.ui.theme.energyColors
import com.pavlov.energymonitor.viewmodel.SensorCard
import com.pavlov.energymonitor.viewmodel.SensorsViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.forLanguageTag("uk-UA"))

/**
 * Один екран для всіх чотирьох занять ПЗ 5: живі показники сенсорів з порогом (ПЗ 17),
 * локальні сповіщення (ПЗ 18), історія на графіку (ПЗ 19), кастомний індикатор (ПЗ 20).
 */
@Composable
fun SensorsScreen(vm: SensorsViewModel, modifier: Modifier = Modifier) {
    // ПЗ 18: на Android 13+ показ сповіщень вимагає окремого дозволу під час виконання.
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val cards by vm.cards.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val threshold by vm.threshold.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val actionLog by vm.actionLog.collectAsStateWithLifecycle()

    var gaugeType by remember { mutableStateOf(PhoneSensorType.ACCELEROMETER) }
    var chartType by remember { mutableStateOf(PhoneSensorType.ACCELEROMETER) }
    val vectorFlow = remember(gaugeType) { vm.vectorFlow(gaugeType) }
    val vector by vectorFlow.collectAsStateWithLifecycle(initialValue = floatArrayOf(0f, 0f, 0f))

    Column(modifier) {
        LargeTitle("Сенсори", "Акселерометр, гіроскоп, освітлення — у реальному часі")

        SectionHeader("Сенсори телефону · ПЗ 17")
        IosCard {
            Text("Поріг сповіщення: %.1f".format(threshold), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.energyColors.secondaryLabel)
            Slider(
                value = threshold,
                onValueChange = vm::onThresholdChange,
                valueRange = 0f..40f,
                colors = iosSliderColors(),
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(4.dp))
            SegmentedControl(
                options = SensorSortOption.entries.map { it.label },
                selectedIndex = SensorSortOption.entries.indexOf(sort),
                onSelected = { vm.onSortChange(SensorSortOption.entries[it]) },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PhoneSensorType.entries.forEach { type ->
                SensorFilterChip(type.label, type in selected, modifier = Modifier.weight(1f)) { vm.toggleSelected(type) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.forEach { card -> SensorRow(card) }
        }

        SectionHeader("Кастомний індикатор · ПЗ 20")
        IosCard {
            SegmentedControl(
                options = listOf(PhoneSensorType.ACCELEROMETER.label, PhoneSensorType.GYROSCOPE.label),
                selectedIndex = if (gaugeType == PhoneSensorType.ACCELEROMETER) 0 else 1,
                onSelected = { gaugeType = if (it == 0) PhoneSensorType.ACCELEROMETER else PhoneSensorType.GYROSCOPE },
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                SensorVectorGauge(
                    vector = vector,
                    label = gaugeType.label,
                    unit = gaugeType.unit,
                    color = if (gaugeType == PhoneSensorType.ACCELEROMETER) MaterialTheme.colorScheme.primary else MaterialTheme.energyColors.warning,
                    maxMagnitude = if (gaugeType == PhoneSensorType.ACCELEROMETER) 20f else 10f,
                )
            }
        }

        SectionHeader("Історія показників · ПЗ 19")
        IosCard {
            SegmentedControl(
                options = listOf(PhoneSensorType.ACCELEROMETER.label, PhoneSensorType.GYROSCOPE.label, PhoneSensorType.LIGHT.label),
                selectedIndex = PhoneSensorType.entries.indexOf(chartType),
                onSelected = { chartType = PhoneSensorType.entries[it] },
            )
            Spacer(Modifier.height(8.dp))
            val points = history[chartType].orEmpty()
            if (points.size < 2) {
                Text("Збираємо дані для графіка…", color = MaterialTheme.energyColors.secondaryLabel)
            } else {
                SensorHistoryChart(points)
            }
            Text(
                "Лінія — тренд, стовпчики — ті самі точки. Щипок/прокрутка — масштаб і часовий інтервал.",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.energyColors.secondaryLabel,
            )
        }

        SectionHeader("Сповіщення · ПЗ 18")
        IosCard {
            IosTintedButton("Тестове сповіщення (базовий)", onClick = vm::sendTestNotification, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            IosPrimaryButton("Запланувати нагадування через 10 с (середній)", onClick = vm::scheduleReminder)
            Text(
                "Перевищення порогу вище автоматично надсилає інтерактивне сповіщення з кнопками «Підтвердити»/«Відкласти» (просунутий рівень).",
                Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.energyColors.secondaryLabel,
            )
            if (actionLog.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                actionLog.forEach { event ->
                    Text(
                        "${timeFormat.format(event.atMs)} · ${event.sensorLabel}: ${if (event.action == "CONFIRM") "підтверджено" else "відкладено"}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SensorFilterChip(text: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text,
            Modifier.padding(vertical = 10.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SensorRow(card: SensorCard) {
    val color = when {
        !card.available -> MaterialTheme.energyColors.secondaryLabel
        card.exceeded -> MaterialTheme.energyColors.danger
        else -> MaterialTheme.energyColors.good
    }
    IosCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.height(10.dp).width(10.dp).clip(CircleShape).background(color))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(card.type.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        !card.available -> "Недоступний на цьому пристрої"
                        card.value == null -> "Очікуємо перше значення…"
                        else -> "%.2f ${card.type.unit}".format(card.value)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.energyColors.secondaryLabel,
                )
            }
            if (card.exceeded) {
                Text("ПОРІГ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.energyColors.danger, fontWeight = FontWeight.Bold)
            }
        }
    }
}
