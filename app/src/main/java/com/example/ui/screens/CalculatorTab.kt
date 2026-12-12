package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.ui.EntryFormState
import com.example.util.BengaliFormatters
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalculatorTab(
    config: MonthConfig,
    summary: MonthlySummary,
    formState: EntryFormState,
    isSavingConfig: Boolean,
    onSaveBaseSalary: (Long) -> Unit,
    onOpenRateSettings: () -> Unit,
    onDateSelected: (String) -> Unit,
    onOtHoursChanged: (String) -> Unit,
    onToggleJhuki: () -> Unit,
    onToggleNight: () -> Unit,
    onToggleTiffin: () -> Unit,
    onToggleBonus: () -> Unit,
    onToggleLunch: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onSubmitEntry: () -> Unit,
    onCancelEdit: () -> Unit,
    onGoToEntries: () -> Unit,
) {
    var baseSalaryInput by remember(config.monthKey, config.baseSalary) {
        mutableStateOf(config.baseSalary.toString())
    }
    LaunchedEffect(config.baseSalary) {
        baseSalaryInput = config.baseSalary.toString()
    }

    var showDatePicker by remember { mutableStateOf(false) }

    val enteredHours = formState.otHoursText.toDoubleOrNull() ?: 0.0
    val previewOtAmount = (enteredHours * config.otRate).roundToLong()
    val previewDayTotal = previewOtAmount +
        (if (formState.jhukiChecked) config.jhukiRate else 0L) +
        (if (formState.nightChecked) config.nightRate else 0L) +
        (if (formState.tiffinChecked) config.tiffinRate else 0L) +
        (if (formState.bonusChecked) config.bonusRate else 0L) +
        (if (formState.lunchChecked) config.lunchRate else 0L)

    if (showDatePicker) {
        val initialMillis = BengaliFormatters.isoDateToUtcMillis(formState.dateIso)
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = datePickerState.selectedDateMillis
                        if (selected != null) {
                            onDateSelected(BengaliFormatters.parseUtcMillisToIsoDate(selected))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Hero Grand Total Card
        val heroGradient = Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.surface,
            )
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .background(heroGradient)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.total_salary_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onGoToEntries),
                    ) {
                        Text(
                            text = "${BengaliFormatters.formatInt(summary.entryCount.toLong())} দিনের হিসাব",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = BengaliFormatters.formatTaka(summary.grandTotalSalary),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryMiniPill(
                        label = "মূল বেতন",
                        value = BengaliFormatters.formatTaka(summary.baseSalary),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMiniPill(
                        label = "ওভার (${BengaliFormatters.formatHours(summary.totalOtHours)}ঘ)",
                        value = BengaliFormatters.formatTaka(summary.totalOtAmount),
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMiniPill(
                        label = "ভাতা ও বোনাস",
                        value = BengaliFormatters.formatTaka(summary.totalAllowancesAndBonus),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Basic Salary & Fixed Rates Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.basic_salary_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(
                        onClick = onOpenRateSettings,
                        modifier = Modifier.testTag("open_rate_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.rates_settings_btn))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = baseSalaryInput,
                        onValueChange = { input ->
                            baseSalaryInput = input.filter { it.isDigit() }.take(8)
                        },
                        label = { Text("টাকা (যেমন: 19200)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("basic_salary_input"),
                    )
                    Button(
                        onClick = {
                            val amount = baseSalaryInput.toLongOrNull() ?: 0L
                            onSaveBaseSalary(amount)
                        },
                        enabled = !isSavingConfig,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("save_salary_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (isSavingConfig) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.save_salary_btn))
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AssistChip(
                        onClick = {
                            baseSalaryInput = "19200"
                            onSaveBaseSalary(19200L)
                        },
                        label = { Text("১৯,২০০ ৳") },
                    )
                    AssistChip(
                        onClick = {
                            baseSalaryInput = "15000"
                            onSaveBaseSalary(15000L)
                        },
                        label = { Text("১৫,০০০ ৳") },
                    )
                    AssistChip(
                        onClick = {
                            baseSalaryInput = "20000"
                            onSaveBaseSalary(20000L)
                        },
                        label = { Text("২০,০০০ ৳") },
                    )
                }

                Text(
                    text = "ফিক্সড রেট: ওভার ${BengaliFormatters.formatInt(config.otRate)} / ঝুঁকি ${BengaliFormatters.formatInt(config.jhukiRate)} / নাইট ${BengaliFormatters.formatInt(config.nightRate)} / টিফিন ${BengaliFormatters.formatInt(config.tiffinRate)} / বোনাস ${BengaliFormatters.formatInt(config.bonusRate)} / লাঞ্চ ${BengaliFormatters.formatInt(config.lunchRate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 3. Daily Overtime & Allowances Form Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (formState.editingEntryId != null) 2.dp else 1.dp,
                color = if (formState.editingEntryId != null) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (formState.editingEntryId != null) {
                            stringResource(R.string.edit_entry_title)
                        } else {
                            stringResource(R.string.add_entry_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (formState.editingEntryId != null) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (formState.editingEntryId != null) {
                        TextButton(onClick = onCancelEdit) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.cancel_edit_btn))
                        }
                    }
                }

                // Date & Auto Bengali Weekday row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(54.dp)
                            .testTag("date_picker_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "তারিখ নির্বাচন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = BengaliFormatters.formatDisplayDate(formState.dateIso),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .weight(0.7f)
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = formState.dayName.ifBlank { "বার" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Daily OT Hours input + quick hour chips
                OutlinedTextField(
                    value = formState.otHoursText,
                    onValueChange = onOtHoursChanged,
                    label = { Text("দৈনিক ওভার টাইম (ঘন্টা)") },
                    placeholder = { Text("যেমন: 3 বা 2.5") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingIcon = {
                        Text(
                            text = "= ${BengaliFormatters.formatTaka(previewOtAmount)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ot_hours_input"),
                )

                // Quick hour chips for fast 1-tap entry
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("1", "2", "3", "4", "5", "6").forEach { hr ->
                        val selected = formState.otHoursText == hr
                        FilterChip(
                            selected = selected,
                            onClick = { onOtHoursChanged(if (selected) "" else hr) },
                            label = { Text("${BengaliFormatters.toBengaliDigits(hr)} ঘন্টা") },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Text(
                    text = "ভাতা ও বোনাস নির্বাচন করুন",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                AllowanceToggleRow(
                    title = "আয়রন ঝুঁকি",
                    rate = config.jhukiRate,
                    checked = formState.jhukiChecked,
                    icon = Icons.Filled.Shield,
                    testTag = "toggle_jhuki",
                    onClick = onToggleJhuki,
                )
                AllowanceToggleRow(
                    title = "নাইট বিল",
                    rate = config.nightRate,
                    checked = formState.nightChecked,
                    icon = Icons.Filled.NightsStay,
                    testTag = "toggle_night",
                    onClick = onToggleNight,
                )
                AllowanceToggleRow(
                    title = "টিফিন বিল",
                    rate = config.tiffinRate,
                    checked = formState.tiffinChecked,
                    icon = Icons.Filled.FreeBreakfast,
                    testTag = "toggle_tiffin",
                    onClick = onToggleTiffin,
                )
                AllowanceToggleRow(
                    title = "হাজিরা বোনাস",
                    rate = config.bonusRate,
                    checked = formState.bonusChecked,
                    icon = Icons.Filled.Star,
                    testTag = "toggle_bonus",
                    onClick = onToggleBonus,
                )
                AllowanceToggleRow(
                    title = "লাঞ্চ বিল",
                    rate = config.lunchRate,
                    checked = formState.lunchChecked,
                    icon = Icons.Filled.LocalDining,
                    testTag = "toggle_lunch",
                    onClick = onToggleLunch,
                )

                OutlinedTextField(
                    value = formState.note,
                    onValueChange = onNoteChanged,
                    label = { Text("নোট (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: এক্সট্রা ডিউটি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                AnimatedVisibility(visible = previewDayTotal > 0L) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "এই দিনের মোট যোগ হবে",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = BengaliFormatters.formatTaka(previewDayTotal),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                Button(
                    onClick = onSubmitEntry,
                    enabled = !formState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("add_entry_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (formState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = if (formState.editingEntryId != null) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (formState.editingEntryId != null) {
                                stringResource(R.string.update_entry_btn)
                            } else {
                                stringResource(R.string.add_entry_btn)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SummaryMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AllowanceToggleRow(
    title: String,
    rate: Long,
    checked: Boolean,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (checked) 1.5.dp else 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (checked) "$title নির্বাচিত" else "$title নির্বাচন করুন",
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = BengaliFormatters.formatTaka(rate),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
