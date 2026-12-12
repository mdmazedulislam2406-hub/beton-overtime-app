package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.util.BengaliFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntriesTab(
    entries: List<OvertimeEntry>,
    summary: MonthlySummary,
    onEditEntry: (OvertimeEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onAddNewClick: () -> Unit,
) {
    var entryToDelete by remember { mutableStateOf<OvertimeEntry?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    if (entryToDelete != null) {
        val target = entryToDelete!!
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("এন্ট্রি মুছবেন?") },
            text = {
                Text(
                    "${BengaliFormatters.formatDisplayDate(target.date)} (${target.dayName})-এর হিসাব মুছে ফেলতে চান?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(target.id)
                        entryToDelete = null
                    }
                ) {
                    Text("হ্যাঁ, মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) {
                    Text("বাতিল")
                }
            },
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("সব মুছে ফেলবেন?") },
            text = {
                Text(
                    "${BengaliFormatters.getBengaliMonthTitle(summary.monthKey)} মাসের সব (${BengaliFormatters.formatInt(entries.size.toLong())}টি) এন্ট্রি মুছে যাবে।"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        showClearAllDialog = false
                    }
                ) {
                    Text("সব মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("না")
                }
            },
        )
    }

    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.EventNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp),
                )
                Text(
                    text = "এই মাসে এখনো কোনো ওভারটাইম যোগ করা হয়নি",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "প্রতিদিনের ওভারটাইম ঘণ্টা, আয়রন ঝুঁকি ও ভাতা যোগ করলে এখানে তালিকা দেখাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onAddNewClick,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("প্রথম হিসাব যোগ করুন")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "মাসিক মোট: ${BengaliFormatters.formatTaka(summary.totalOvertimeAndAllowances)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${BengaliFormatters.formatHours(summary.totalOtHours)} ঘণ্টা OT",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (summary.jhukiCount > 0) {
                            BreakdownBadge("ঝুঁকি ${BengaliFormatters.formatInt(summary.jhukiCount.toLong())}× (${BengaliFormatters.formatTaka(summary.totalJhukiAmount)})")
                        }
                        if (summary.nightCount > 0) {
                            BreakdownBadge("নাইট ${BengaliFormatters.formatInt(summary.nightCount.toLong())}× (${BengaliFormatters.formatTaka(summary.totalNightAmount)})")
                        }
                        if (summary.tiffinCount > 0) {
                            BreakdownBadge("টিফিন ${BengaliFormatters.formatInt(summary.tiffinCount.toLong())}× (${BengaliFormatters.formatTaka(summary.totalTiffinAmount)})")
                        }
                        if (summary.bonusCount > 0) {
                            BreakdownBadge("বোনাস ${BengaliFormatters.formatInt(summary.bonusCount.toLong())}× (${BengaliFormatters.formatTaka(summary.totalBonusAmount)})")
                        }
                        if (summary.lunchCount > 0) {
                            BreakdownBadge("লাঞ্চ ${BengaliFormatters.formatInt(summary.lunchCount.toLong())}× (${BengaliFormatters.formatTaka(summary.totalLunchAmount)})")
                        }
                    }
                }
            }
        }

        items(items = entries, key = { it.id }) { entry ->
            EntryCard(
                entry = entry,
                onEdit = { onEditEntry(entry) },
                onDelete = { entryToDelete = entry },
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = { showClearAllDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("clear_all_entries_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.clear_all_btn))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryCard(
    entry: OvertimeEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = BengaliFormatters.formatDisplayDate(entry.date),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = entry.dayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = BengaliFormatters.formatTaka(entry.totalDayAmount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "সম্পাদনা করুন",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (entry.otHours > 0.0 || entry.otAmount > 0L) {
                    BreakdownBadge(
                        text = "ওভার ${BengaliFormatters.formatHours(entry.otHours)}ঘ (${BengaliFormatters.formatTaka(entry.otAmount)})",
                        highlighted = true,
                    )
                }
                if (entry.jhukiAmount > 0L) {
                    BreakdownBadge("ঝুঁকি ${BengaliFormatters.formatTaka(entry.jhukiAmount)}")
                }
                if (entry.nightAmount > 0L) {
                    BreakdownBadge("নাইট ${BengaliFormatters.formatTaka(entry.nightAmount)}")
                }
                if (entry.tiffinAmount > 0L) {
                    BreakdownBadge("টিফিন ${BengaliFormatters.formatTaka(entry.tiffinAmount)}")
                }
                if (entry.bonusAmount > 0L) {
                    BreakdownBadge("বোনাস ${BengaliFormatters.formatTaka(entry.bonusAmount)}")
                }
                if (entry.lunchAmount > 0L) {
                    BreakdownBadge("লাঞ্চ ${BengaliFormatters.formatTaka(entry.lunchAmount)}")
                }
            }

            if (entry.note.isNotBlank()) {
                Text(
                    text = "নোট: ${entry.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BreakdownBadge(
    text: String,
    highlighted: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
