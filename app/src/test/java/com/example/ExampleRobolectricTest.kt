package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.util.BengaliFormatters
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("বেতন ও ওভারটাইম", appName)
    }

    @Test
    fun `monthly summary calculates base salary, overtime, and allowances accurately`() {
        val config = MonthConfig.defaultForMonth("uid_1", "2026-12")
        val entries = listOf(
            OvertimeEntry(
                id = "1",
                userId = "uid_1",
                monthKey = "2026-12",
                date = "2026-12-10",
                dayName = "বৃহস্পতিবার",
                otHours = 3.0,
                otAmount = 321L,
                jhukiAmount = 35L,
                nightAmount = 180L,
                tiffinAmount = 60L,
                bonusAmount = 0L,
                lunchAmount = 0L,
            ),
            OvertimeEntry(
                id = "2",
                userId = "uid_1",
                monthKey = "2026-12",
                date = "2026-12-11",
                dayName = "শুক্রবার",
                otHours = 2.0,
                otAmount = 214L,
                jhukiAmount = 35L,
                nightAmount = 0L,
                tiffinAmount = 0L,
                bonusAmount = 850L,
                lunchAmount = 700L,
            ),
        )

        val summary = MonthlySummary.calculate(config, entries)
        assertEquals(19200L, summary.baseSalary)
        assertEquals(5.0, summary.totalOtHours, 0.01)
        assertEquals(535L, summary.totalOtAmount)
        assertEquals(70L, summary.totalJhukiAmount)
        assertEquals(2, summary.jhukiCount)
        assertEquals(180L, summary.totalNightAmount)
        assertEquals(60L, summary.totalTiffinAmount)
        assertEquals(850L, summary.totalBonusAmount)
        assertEquals(700L, summary.totalLunchAmount)
        assertEquals(21595L, summary.grandTotalSalary)
    }

    @Test
    fun `bengali weekday and formatter work accurately`() {
        assertEquals("শুক্রবার", BengaliFormatters.getBengaliWeekday("2026-12-11"))
        assertEquals("ডিসেম্বর ২০২৬", BengaliFormatters.getBengaliMonthTitle("2026-12"))
        assertEquals("১৯,২০০ ৳", BengaliFormatters.formatTaka(19200L))
    }
}
