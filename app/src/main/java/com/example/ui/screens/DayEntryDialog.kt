package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthConfig
import com.example.data.model.OvertimeEntry
import com.example.util.BengaliFormatters
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayEntryDialog(
    dayInfo: BengaliFormatters.MonthDayInfo,
    existingEntry: OvertimeEntry?,
    config: MonthConfig,
    onSave: (
        otHours: Double,
        jhukiChecked: Boolean,
        nightChecked: Boolean,
        tiffinChecked: Boolean,
        bonusChecked: Boolean,
        lunchChecked: Boolean,
        note: String,
    ) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var otHoursText by remember {
        mutableStateOf(
            if (existingEntry == null || existingEntry.otHours == 0.0) ""
            else if (existingEntry.otHours % 1.0 == 0.0) existingEntry.otHours.toLong().toString()
            else existingEntry.otHours.toString()
        )
    }
    var jhukiChecked by remember { mutableStateOf((existingEntry?.jhukiAmount ?: 0L) > 0L) }
    var nightChecked by remember { mutableStateOf((existingEntry?.nightAmount ?: 0L) > 0L) }
    var tiffinChecked by remember { mutableStateOf((existingEntry?.tiffinAmount ?: 0L) > 0L) }
    var bonusChecked by remember { mutableStateOf((existingEntry?.bonusAmount ?: 0L) > 0L) }
    var lunchChecked by remember { mutableStateOf((existingEntry?.lunchAmount ?: 0L) > 0L) }
    var note by remember { mutableStateOf(existingEntry?.note ?: "") }

    val hours = otHoursText.toDoubleOrNull() ?: 0.0
    val otAmount = (hours * config.otRate).roundToLong()
    val totalDay = otAmount +
        (if (jhukiChecked) config.jhukiRate else 0L) +
        (if (nightChecked) config.nightRate else 0L) +
        (if (tiffinChecked) config.tiffinRate else 0L) +
        (if (bonusChecked) config.bonusRate else 0L) +
        (if (lunchChecked) config.lunchRate else 0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "${dayInfo.dayPadded} • ${dayInfo.dayName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = BengaliFormatters.formatDisplayDate(dayInfo.dateIso),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = otHoursText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) otHoursText = cleaned
                    },
                    label = { Text("ওভার টাইম (ঘন্টা)") },
                    placeholder = { Text("যেমন: 3") },
                    trailingIcon = {
                        Text(
                            text = BengaliFormatters.formatTaka(otAmount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 10.dp),
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf("1", "2", "3", "4", "5", "6", "7").forEach { hr ->
                        val selected = otHoursText == hr
                        FilterChip(
                            selected = selected,
                            onClick = { otHoursText = if (selected) "" else hr },
                            label = { Text("${BengaliFormatters.toBengaliDigits(hr)}ঘ") },
                        )
                    }
                }

                QuickToggleChipRow("আয়রন ঝুঁকি (I/J)", config.jhukiRate, jhukiChecked) {
                    jhukiChecked = !jhukiChecked
                }
                QuickToggleChipRow("টিফিন বিল (T/B)", config.tiffinRate, tiffinChecked) {
                    tiffinChecked = !tiffinChecked
                }
                QuickToggleChipRow("নাইট বিল (N/B)", config.nightRate, nightChecked) {
                    nightChecked = !nightChecked
                }
                QuickToggleChipRow("হাজিরা বোনাস", config.bonusRate, bonusChecked) {
                    bonusChecked = !bonusChecked
                }
                QuickToggleChipRow("লাঞ্চ বিল", config.lunchRate, lunchChecked) {
                    lunchChecked = !lunchChecked
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("এই দিনের মোট", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = BengaliFormatters.formatTaka(totalDay),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("মুছুন", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            hours.coerceIn(0.0, 24.0),
                            jhukiChecked,
                            nightChecked,
                            tiffinChecked,
                            bonusChecked,
                            lunchChecked,
                            note,
                        )
                    }
                ) {
                    Text("সেভ করুন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}

@Composable
private fun QuickToggleChipRow(
    title: String,
    rate: Long,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        },
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = BengaliFormatters.formatTaka(rate),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
