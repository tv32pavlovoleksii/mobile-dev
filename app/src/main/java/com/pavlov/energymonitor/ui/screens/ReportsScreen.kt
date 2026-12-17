package com.pavlov.energymonitor.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pavlov.energymonitor.domain.EnergyLogEntry
import com.pavlov.energymonitor.domain.Evidence
import com.pavlov.energymonitor.domain.EvidenceType
import com.pavlov.energymonitor.ui.components.IosCard
import com.pavlov.energymonitor.ui.components.IosDivider
import com.pavlov.energymonitor.ui.components.IosPrimaryButton
import com.pavlov.energymonitor.ui.components.IosTintedButton
import com.pavlov.energymonitor.ui.components.LargeTitle
import com.pavlov.energymonitor.ui.components.SectionHeader
import com.pavlov.energymonitor.ui.theme.energyColors
import com.pavlov.energymonitor.viewmodel.ReportsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

private val entryTimeFormat = SimpleDateFormat("dd.MM HH:mm:ss", Locale.forLanguageTag("uk-UA"))

/**
 * ПЗ 22 (CSV/JSON) + ПЗ 23 (фото/документи) + ПЗ 24 (PDF-звіт) — об'єднані в один екран
 * «Звіти» за тим самим принципом, що й [SensorsScreen] для ПЗ 17-20: кожна секція —
 * окреме практичне заняття, усі працюють з одним журналом [ReportsViewModel.state].
 */
@Composable
fun ReportsScreen(vm: ReportsViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.addEvidence(uri.toString(), EvidenceType.PHOTO, "Фото лічильника")
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            vm.addEvidence(uri.toString(), EvidenceType.DOCUMENT, uri.lastPathSegment ?: "Документ")
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LargeTitle("Звіти", "Журнал показників, докази, PDF-звіт")

        SectionHeader("Журнал показників · ПЗ 22")
        IosCard {
            IosPrimaryButton("Додати поточний показник", onClick = vm::addCurrentReading)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosTintedButton("Зберегти у CSV", vm::saveCsv, Modifier.weight(1f))
                IosTintedButton("Завантажити CSV", vm::loadCsv, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosTintedButton("Зберегти у JSON", vm::saveJson, Modifier.weight(1f))
                IosTintedButton("Завантажити JSON", vm::loadJson, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosTintedButton("Видалити CSV", vm::deleteCsv, Modifier.weight(1f))
                IosTintedButton("Видалити JSON", vm::deleteJson, Modifier.weight(1f))
            }
        }
        IosCard(contentPadding = 0.dp) {
            if (state.entries.isEmpty()) {
                Text("Журнал порожній. Додайте перший показник вище.", Modifier.padding(16.dp), color = MaterialTheme.energyColors.secondaryLabel)
            } else {
                state.entries.asReversed().take(20).forEachIndexed { index, entry ->
                    if (index > 0) IosDivider(Modifier.padding(start = 16.dp))
                    EntryRow(entry)
                }
            }
        }

        SectionHeader("Докази показників · ПЗ 23")
        IosCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IosTintedButton("Додати фото лічильника", { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f))
                IosTintedButton("Додати документ", { documentPicker.launch(arrayOf("*/*")) }, Modifier.weight(1f))
            }
            if (state.evidence.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                state.evidence.forEach { evidence -> EvidenceRow(evidence, onRemove = { vm.removeEvidence(evidence) }) }
            }
        }

        SectionHeader("PDF-звіт · ПЗ 24")
        IosCard {
            IosPrimaryButton("Згенерувати PDF-звіт", onClick = vm::generatePdf)
            if (state.lastPdf != null) {
                Spacer(Modifier.height(8.dp))
                IosTintedButton("Відкрити останній PDF", onClick = { openPdf(context, state.lastPdf!!.name) }, modifier = Modifier.fillMaxWidth())
            }
        }

        state.message?.let { message ->
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.energyColors.secondaryLabel)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun openPdf(context: android.content.Context, fileName: String) {
    val file = java.io.File(context.filesDir, fileName)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Відкрити PDF-звіт")) }
}

@Composable
private fun EntryRow(entry: EnergyLogEntry) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(entryTimeFormat.format(entry.timestampMs), style = MaterialTheme.typography.bodyMedium)
        Text("${entry.powerW} Вт", style = MaterialTheme.typography.bodyMedium)
        Text("%.2f грн".format(entry.costUah), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.energyColors.secondaryLabel)
    }
}

@Composable
private fun EvidenceRow(evidence: Evidence, onRemove: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (evidence.type == EvidenceType.PHOTO) {
            PhotoThumbnail(evidence.uriString)
        } else {
            Text("📄", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.size(48.dp))
        }
        Text(
            evidence.displayName,
            Modifier.weight(1f).padding(start = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
        )
        IconButton(onRemove) { Icon(Icons.Default.Close, "Прибрати ${evidence.displayName}", tint = MaterialTheme.energyColors.secondaryLabel) }
    }
}

/** Мініатюра фото без сторонніх бібліотек: декодується з `ContentResolver` у фоновому потоці. */
@Composable
private fun PhotoThumbnail(uriString: String) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriString))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
    val current = bitmap
    if (current != null) {
        Image(current.asImageBitmap(), contentDescription = null, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)))
    } else {
        Text("🖼️", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.size(48.dp))
    }
}
