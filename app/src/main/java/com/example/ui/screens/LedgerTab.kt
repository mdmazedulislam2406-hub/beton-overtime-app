package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.util.BengaliFormatters

@Composable
fun LedgerTab(
    config: MonthConfig,
    summary: MonthlySummary,
    entries: List<OvertimeEntry>,
    isSyncingCloud: Boolean,
    onSaveQuickDayEntry: (
        existingEntryId: String?,
        dateIso: String,
        dayName: String,
        otHours: Double,
        jhukiChecked: Boolean,
        nightChecked: Boolean,
        tiffinChecked: Boolean,
        bonusChecked: Boolean,
        lunchChecked: Boolean,
        note: String,
    ) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onSyncCloud: () -> Unit,
    onGoToPayslip: () -> Unit,
) {
    val monthDays = remember(config.monthKey) {
        BengaliFormatters.getDaysInMonth(config.monthKey)
    }
    val entryByDate = remember(entries) {
        entries.groupBy { it.date }
    }
    val todayIso = remember { BengaliFormatters.todayIsoDate() }
    var selectedDay by remember { mutableStateOf<BengaliFormatters.MonthDayInfo?>(null) }

    if (selectedDay != null) {
        val day = selectedDay!!
        val dayEntries = entryByDate[day.dateIso].orEmpty()
        val existing = dayEntries.firstOrNull()
        DayEntryDialog(
            dayInfo = day,
            existingEntry = existing,
            config = config,
            onSave = { otHours, jhuki, night, tiffin, bonus, lunch, note ->
                onSaveQuickDayEntry(
                    existing?.id,
                    day.dateIso,
                    day.dayName,
                    otHours,
                    jhuki,
                    night,
                    tiffin,
                    bonus,
                    lunch,
                    note,
                )
                selectedDay = null
            },
            onDelete = if (existing != null) {
                {
                    onDeleteEntry(existing.id)
                    selectedDay = null
                }
            } else null,
            onDismiss = { selectedDay = null },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Table Card Header (matches video's blue/teal header bar)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "তারিখ ও দিন",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(2.2f),
                    )
                    TableHeaderCell("OT", Modifier.weight(0.8f))
                    TableHeaderCell("I/J", Modifier.weight(0.8f))
                    TableHeaderCell("T/B", Modifier.weight(0.8f))
                    TableHeaderCell("N/B", Modifier.weight(0.9f))
                }
            }
        }

        // 1..31 Days Rows
        itemsIndexed(items = monthDays, key = { _, d -> d.dateIso }) { index, day ->
            val dayEntries = entryByDate[day.dateIso].orEmpty()
            val otHoursSum = dayEntries.sumOf { it.otHours }
            val jhukiSum = dayEntries.sumOf { it.jhukiAmount }
            val tiffinSum = dayEntries.sumOf { it.tiffinAmount }
            val nightSum = dayEntries.sumOf { it.nightAmount }
            val hasBonusOrLunch = dayEntries.any { it.bonusAmount > 0L || it.lunchAmount > 0L }
            val isOffDay = config.offDayOfWeek != 0 && day.dayOfWeek == config.offDayOfWeek
            val isToday = day.dateIso == todayIso

            val rowBg = when {
                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                isOffDay -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                index % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.surface
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { selectedDay = day }
                    .testTag("ledger_day_${day.dayNumber}"),
                color = rowBg,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(2.2f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isToday) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.dayPadded,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isToday) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = day.dayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isToday || dayEntries.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isOffDay) {
                                Text(
                                    text = "ছুটির দিন",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            } else if (hasBonusOrLunch) {
                                Text(
                                    text = "বোনাস/লাঞ্চ যুক্ত",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    TableValueCell(
                        text = if (otHoursSum > 0.0) BengaliFormatters.formatHours(otHoursSum) else "—",
                        active = otHoursSum > 0.0,
                        activeColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = if (jhukiSum > 0L) BengaliFormatters.formatInt(jhukiSum) else "০",
                        active = jhukiSum > 0L,
                        activeColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = if (tiffinSum > 0L) BengaliFormatters.formatInt(tiffinSum) else "০",
                        active = tiffinSum > 0L,
                        activeColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = if (nightSum > 0L) BengaliFormatters.formatInt(nightSum) else "০",
                        active = nightSum > 0L,
                        activeColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }

        // Total Row (matches video's bottom Total row)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "মোট (Total)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(2.2f),
                    )
                    TableValueCell(
                        text = BengaliFormatters.formatHours(summary.totalOtHours),
                        active = true,
                        activeColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = BengaliFormatters.formatInt(summary.jhukiCount.toLong()),
                        active = true,
                        activeColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = BengaliFormatters.formatInt(summary.tiffinCount.toLong()),
                        active = true,
                        activeColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(0.8f),
                    )
                    TableValueCell(
                        text = BengaliFormatters.formatInt(summary.nightCount.toLong()),
                        active = true,
                        activeColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Summary Breakdown Pills (matches video's Salary, OT Rate, Attendance Bonus, OT Salary, Iron Joki, Tiffine Bill, Night Bill, Final Salary)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatRow(
                    label = "Salary (মূল বেতন)",
                    value = BengaliFormatters.formatTaka(summary.baseSalary),
                    containerColor = MaterialTheme.colorScheme.surface,
                    trailingEdit = true,
                    onClick = onOpenSettings,
                )
                SummaryStatRow(
                    label = "OT Rate (ঘণ্টা প্রতি)",
                    value = BengaliFormatters.formatTaka(config.otRate),
                    containerColor = MaterialTheme.colorScheme.surface,
                    trailingEdit = true,
                    onClick = onOpenSettings,
                )
                SummaryStatRow(
                    label = "OT Salary (${BengaliFormatters.formatHours(summary.totalOtHours)} ঘণ্টা)",
                    value = BengaliFormatters.formatTaka(summary.totalOtAmount),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                )
                SummaryStatRow(
                    label = "Iron Joki / আয়রন ঝুঁকি (${BengaliFormatters.formatInt(summary.jhukiCount.toLong())}×)",
                    value = BengaliFormatters.formatTaka(summary.totalJhukiAmount),
                    containerColor = MaterialTheme.colorScheme.surface,
                )
                SummaryStatRow(
                    label = "Tiffine Bill / টিফিন বিল (${BengaliFormatters.formatInt(summary.tiffinCount.toLong())}×)",
                    value = BengaliFormatters.formatTaka(summary.totalTiffinAmount),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                )
                SummaryStatRow(
                    label = "Night Bill / নাইট বিল (${BengaliFormatters.formatInt(summary.nightCount.toLong())}×)",
                    value = BengaliFormatters.formatTaka(summary.totalNightAmount),
                    containerColor = MaterialTheme.colorScheme.surface,
                )
                SummaryStatRow(
                    label = "Attendance Bonus / হাজিরা বোনাস",
                    value = BengaliFormatters.formatTaka(summary.totalBonusAmount),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                )
                SummaryStatRow(
                    label = "Lunch Bill / লাঞ্চ বিল",
                    value = BengaliFormatters.formatTaka(summary.totalLunchAmount),
                    containerColor = MaterialTheme.colorScheme.surface,
                )

                // Final Salary Banner (matches video's bright green Final Salary card)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondary,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Final Salary",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.85f),
                            )
                            Text(
                                text = "সর্বমোট প্রদেয় বেতন",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondary,
                            )
                        }
                        Text(
                            text = BengaliFormatters.formatTaka(summary.grandTotalSalary),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondary,
                        )
                    }
                }
            }
        }

        // Backup & Restore + Quick PDF Payslip Card (matches video's bottom Backup & Restore card)
        item {
            Spacer(Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "Backup & Restore (জিমেইল ক্লাউড সিঙ্ক)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "অ্যাপ ডিলিট করে পুনরায় ইনস্টল করে জিমেইলে সাইন-ইন করলেই সব তথ্য ফিরে আসবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSyncCloud,
                            enabled = !isSyncingCloud,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ledger_restore_sync_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isSyncingCloud) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Sync / Restore")
                        }
                        Button(
                            onClick = onGoToPayslip,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ledger_goto_payslip_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF পে-স্লিপ")
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun TableValueCell(
    text: String,
    active: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun SummaryStatRow(
    label: String,
    value: String,
    containerColor: Color,
    trailingEdit: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (trailingEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "পরিবর্তন করুন",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
