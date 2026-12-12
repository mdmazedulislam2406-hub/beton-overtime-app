package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthConfig
import com.example.util.BengaliFormatters

@Composable
fun RateSettingsDialog(
    config: MonthConfig,
    onDismiss: () -> Unit,
    onSaveSettings: (
        baseSalary: Long,
        offDayOfWeek: Int,
        ot: Long,
        jhuki: Long,
        night: Long,
        tiffin: Long,
        bonus: Long,
        lunch: Long,
    ) -> Unit,
) {
    var salaryText by remember { mutableStateOf(config.baseSalary.toString()) }
    var offDay by remember { mutableIntStateOf(config.offDayOfWeek) }
    var showOffDayMenu by remember { mutableStateOf(false) }

    var otText by remember { mutableStateOf(config.otRate.toString()) }
    var jhukiText by remember { mutableStateOf(config.jhukiRate.toString()) }
    var nightText by remember { mutableStateOf(config.nightRate.toString()) }
    var tiffinText by remember { mutableStateOf(config.tiffinRate.toString()) }
    var bonusText by remember { mutableStateOf(config.bonusRate.toString()) }
    var lunchText by remember { mutableStateOf(config.lunchRate.toString()) }

    val offDayOptions = remember { BengaliFormatters.getOffDayOptions() }
    val selectedOffDayLabel = offDayOptions.firstOrNull { it.first == offDay }?.second ?: "শুক্রবার (Friday)"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "সেটিংস ও রেট কনফিগারেশন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = salaryText,
                    onValueChange = { salaryText = it.filter(Char::isDigit).take(8) },
                    label = { Text("মোট / মূল বেতন (টাকা)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "সাপ্তাহিক ছুটি (Weekly Off Day)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Box {
                    OutlinedButton(
                        onClick = { showOffDayMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(selectedOffDayLabel, modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = showOffDayMenu,
                        onDismissRequest = { showOffDayMenu = false },
                    ) {
                        offDayOptions.forEach { (dow, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    offDay = dow
                                    showOffDayMenu = false
                                },
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RateField(
                        label = "ওভারটাইম / ঘণ্টা",
                        value = otText,
                        onValueChange = { otText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                    RateField(
                        label = "আয়রন ঝুঁকি",
                        value = jhukiText,
                        onValueChange = { jhukiText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RateField(
                        label = "নাইট বিল",
                        value = nightText,
                        onValueChange = { nightText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                    RateField(
                        label = "টিফিন বিল",
                        value = tiffinText,
                        onValueChange = { tiffinText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RateField(
                        label = "হাজিরা বোনাস",
                        value = bonusText,
                        onValueChange = { bonusText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                    RateField(
                        label = "লাঞ্চ বিল",
                        value = lunchText,
                        onValueChange = { lunchText = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(
                    onClick = {
                        salaryText = MonthConfig.DEFAULT_BASE_SALARY.toString()
                        offDay = MonthConfig.DEFAULT_OFF_DAY_OF_WEEK
                        otText = MonthConfig.DEFAULT_OT_RATE.toString()
                        jhukiText = MonthConfig.DEFAULT_JHUKI_RATE.toString()
                        nightText = MonthConfig.DEFAULT_NIGHT_RATE.toString()
                        tiffinText = MonthConfig.DEFAULT_TIFFIN_RATE.toString()
                        bonusText = MonthConfig.DEFAULT_BONUS_RATE.toString()
                        lunchText = MonthConfig.DEFAULT_LUNCH_RATE.toString()
                    }
                ) {
                    Text("ডিফল্টে ফিরে যান (১৯২০০ / ১০৭ / ৩৫ / ১৮০ / ৬০ / ৮৫০ / ৭০০)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveSettings(
                        salaryText.toLongOrNull() ?: MonthConfig.DEFAULT_BASE_SALARY,
                        offDay,
                        otText.toLongOrNull() ?: MonthConfig.DEFAULT_OT_RATE,
                        jhukiText.toLongOrNull() ?: MonthConfig.DEFAULT_JHUKI_RATE,
                        nightText.toLongOrNull() ?: MonthConfig.DEFAULT_NIGHT_RATE,
                        tiffinText.toLongOrNull() ?: MonthConfig.DEFAULT_TIFFIN_RATE,
                        bonusText.toLongOrNull() ?: MonthConfig.DEFAULT_BONUS_RATE,
                        lunchText.toLongOrNull() ?: MonthConfig.DEFAULT_LUNCH_RATE,
                    )
                }
            ) {
                Text("Save / সেভ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun RateField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
