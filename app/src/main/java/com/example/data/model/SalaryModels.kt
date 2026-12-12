package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MonthConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val baseSalary: Long = DEFAULT_BASE_SALARY,
    val employeeName: String = "",
    val designation: String = "",
    val offDayOfWeek: Int = DEFAULT_OFF_DAY_OF_WEEK, // Calendar.SUNDAY=1 .. Calendar.SATURDAY=7, 0=None
    val otRate: Long = DEFAULT_OT_RATE,
    val jhukiRate: Long = DEFAULT_JHUKI_RATE,
    val nightRate: Long = DEFAULT_NIGHT_RATE,
    val tiffinRate: Long = DEFAULT_TIFFIN_RATE,
    val bonusRate: Long = DEFAULT_BONUS_RATE,
    val lunchRate: Long = DEFAULT_LUNCH_RATE,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        const val DEFAULT_BASE_SALARY = 19200L
        const val DEFAULT_OFF_DAY_OF_WEEK = 6 // Calendar.FRIDAY
        const val DEFAULT_OT_RATE = 107L
        const val DEFAULT_JHUKI_RATE = 35L
        const val DEFAULT_NIGHT_RATE = 180L
        const val DEFAULT_TIFFIN_RATE = 60L
        const val DEFAULT_BONUS_RATE = 850L
        const val DEFAULT_LUNCH_RATE = 700L

        fun defaultForMonth(userId: String, monthKey: String): MonthConfig = MonthConfig(
            id = "",
            userId = userId,
            monthKey = monthKey,
            baseSalary = DEFAULT_BASE_SALARY,
            offDayOfWeek = DEFAULT_OFF_DAY_OF_WEEK,
            otRate = DEFAULT_OT_RATE,
            jhukiRate = DEFAULT_JHUKI_RATE,
            nightRate = DEFAULT_NIGHT_RATE,
            tiffinRate = DEFAULT_TIFFIN_RATE,
            bonusRate = DEFAULT_BONUS_RATE,
            lunchRate = DEFAULT_LUNCH_RATE,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class OvertimeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val date: String = "",
    val dayName: String = "",
    val otHours: Double = 0.0,
    val otAmount: Long = 0L,
    val jhukiAmount: Long = 0L,
    val nightAmount: Long = 0L,
    val tiffinAmount: Long = 0L,
    val bonusAmount: Long = 0L,
    val lunchAmount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    @get:Exclude
    val totalDayAmount: Long
        get() = otAmount + jhukiAmount + nightAmount + tiffinAmount + bonusAmount + lunchAmount
}

data class MonthlySummary(
    val monthKey: String = "",
    val baseSalary: Long = MonthConfig.DEFAULT_BASE_SALARY,
    val totalOtHours: Double = 0.0,
    val totalOtAmount: Long = 0L,
    val totalJhukiAmount: Long = 0L,
    val jhukiCount: Int = 0,
    val totalNightAmount: Long = 0L,
    val nightCount: Int = 0,
    val totalTiffinAmount: Long = 0L,
    val tiffinCount: Int = 0,
    val totalBonusAmount: Long = 0L,
    val bonusCount: Int = 0,
    val totalLunchAmount: Long = 0L,
    val lunchCount: Int = 0,
    val entryCount: Int = 0,
) {
    val totalAllowancesAndBonus: Long
        get() = totalJhukiAmount + totalNightAmount + totalTiffinAmount + totalBonusAmount + totalLunchAmount

    val totalOvertimeAndAllowances: Long
        get() = totalOtAmount + totalAllowancesAndBonus

    val grandTotalSalary: Long
        get() = baseSalary + totalOvertimeAndAllowances

    companion object {
        fun calculate(config: MonthConfig, entries: List<OvertimeEntry>): MonthlySummary {
            var otHours = 0.0
            var otAmount = 0L
            var jhukiAmount = 0L
            var jhukiCount = 0
            var nightAmount = 0L
            var nightCount = 0
            var tiffinAmount = 0L
            var tiffinCount = 0
            var bonusAmount = 0L
            var bonusCount = 0
            var lunchAmount = 0L
            var lunchCount = 0

            entries.forEach { entry ->
                otHours += entry.otHours
                otAmount += entry.otAmount
                if (entry.jhukiAmount > 0L) {
                    jhukiAmount += entry.jhukiAmount
                    jhukiCount++
                }
                if (entry.nightAmount > 0L) {
                    nightAmount += entry.nightAmount
                    nightCount++
                }
                if (entry.tiffinAmount > 0L) {
                    tiffinAmount += entry.tiffinAmount
                    tiffinCount++
                }
                if (entry.bonusAmount > 0L) {
                    bonusAmount += entry.bonusAmount
                    bonusCount++
                }
                if (entry.lunchAmount > 0L) {
                    lunchAmount += entry.lunchAmount
                    lunchCount++
                }
            }

            return MonthlySummary(
                monthKey = config.monthKey,
                baseSalary = config.baseSalary,
                totalOtHours = otHours,
                totalOtAmount = otAmount,
                totalJhukiAmount = jhukiAmount,
                jhukiCount = jhukiCount,
                totalNightAmount = nightAmount,
                nightCount = nightCount,
                totalTiffinAmount = tiffinAmount,
                tiffinCount = tiffinCount,
                totalBonusAmount = bonusAmount,
                bonusCount = bonusCount,
                totalLunchAmount = lunchAmount,
                lunchCount = lunchCount,
                entryCount = entries.size,
            )
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
