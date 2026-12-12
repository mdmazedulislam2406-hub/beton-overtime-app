package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.data.model.UiState
import com.example.data.repository.SalaryRepository
import com.example.pdf.PayslipPdfGenerator
import com.example.util.BengaliFormatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.roundToLong

enum class AppTab {
    LEDGER,
    CALCULATOR,
    ENTRIES,
    PAYSLIP,
}

data class EntryFormState(
    val editingEntryId: String? = null,
    val dateIso: String = BengaliFormatters.todayIsoDate(),
    val dayName: String = BengaliFormatters.getBengaliWeekday(BengaliFormatters.todayIsoDate()),
    val otHoursText: String = "",
    val jhukiChecked: Boolean = false,
    val nightChecked: Boolean = false,
    val tiffinChecked: Boolean = false,
    val bonusChecked: Boolean = false,
    val lunchChecked: Boolean = false,
    val note: String = "",
    val isSaving: Boolean = false,
)

data class PayslipUiState(
    val isGenerating: Boolean = false,
    val pdfFile: File? = null,
    val previewPages: List<Bitmap> = emptyList(),
    val lastGeneratedMonthKey: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
class SalaryViewModel(
    private val repository: SalaryRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val userPhotoUrl: String = "",
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.LEDGER)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(BengaliFormatters.currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _formState = MutableStateFlow(EntryFormState())
    val formState: StateFlow<EntryFormState> = _formState.asStateFlow()

    private val _payslipState = MutableStateFlow(PayslipUiState())
    val payslipState: StateFlow<PayslipUiState> = _payslipState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _isSavingConfig = MutableStateFlow(false)
    val isSavingConfig: StateFlow<Boolean> = _isSavingConfig.asStateFlow()

    private val _isSyncingCloud = MutableStateFlow(false)
    val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

    val monthConfigState: StateFlow<UiState<MonthConfig>> = _selectedMonthKey
        .flatMapLatest { monthKey ->
            repository.observeMonthConfig(currentUserId, monthKey)
                .map<MonthConfig, UiState<MonthConfig>> { config ->
                    val withDefaultName = if (config.employeeName.isBlank() && userDisplayName.isNotBlank()) {
                        config.copy(employeeName = userDisplayName)
                    } else {
                        config
                    }
                    UiState.Success(withDefaultName)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing month config", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "বেতন তথ্য লোড করা যায়নি"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val entriesState: StateFlow<UiState<List<OvertimeEntry>>> = _selectedMonthKey
        .flatMapLatest { monthKey ->
            repository.observeEntriesForMonth(currentUserId, monthKey)
                .map<List<OvertimeEntry>, UiState<List<OvertimeEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing entries", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "ওভারটাইম তালিকা লোড করা যায়নি"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val summaryState: StateFlow<MonthlySummary> = combine(
        _selectedMonthKey,
        monthConfigState,
        entriesState,
    ) { monthKey, configUi, entriesUi ->
        val config = (configUi as? UiState.Success)?.data
            ?: MonthConfig.defaultForMonth(currentUserId, monthKey)
        val entries = (entriesUi as? UiState.Success)?.data ?: emptyList()
        MonthlySummary.calculate(config, entries)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = MonthlySummary(monthKey = BengaliFormatters.currentMonthKey()),
    )

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun shiftMonth(deltaMonths: Int) {
        val next = BengaliFormatters.shiftMonthKey(_selectedMonthKey.value, deltaMonths)
        _selectedMonthKey.value = next
        _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
    }

    fun selectYearMonth(year: Int, month: Int) {
        val formatted = String.format(Locale.US, "%04d-%02d", year, month.coerceIn(1, 12))
        _selectedMonthKey.value = formatted
        _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
    }

    fun syncFromCloud() {
        val monthKey = _selectedMonthKey.value
        viewModelScope.launch {
            _isSyncingCloud.value = true
            val result = repository.syncFromServer(currentUserId, monthKey)
            _isSyncingCloud.value = false
            if (result.isSuccess) {
                val count = result.getOrNull() ?: 0
                _snackbarMessages.tryEmit(
                    "জিমেইল ক্লাউড সিঙ্ক সম্পন্ন (${BengaliFormatters.formatInt(count.toLong())}টি এন্ট্রি রিস্টোর হয়েছে)"
                )
            } else {
                _snackbarMessages.tryEmit("সার্ভারের সাথে সিঙ্ক করা যায়নি, ইন্টারনেট সংযোগ দেখুন")
            }
        }
    }

    fun updateDate(dateIso: String) {
        val dayName = BengaliFormatters.getBengaliWeekday(dateIso)
        _formState.update { it.copy(dateIso = dateIso, dayName = dayName) }
    }

    fun updateOtHours(value: String) {
        val cleaned = value.filter { it.isDigit() || it == '.' }
        if (cleaned.count { it == '.' } <= 1) {
            _formState.update { it.copy(otHoursText = cleaned) }
        }
    }

    fun toggleJhuki() {
        _formState.update { it.copy(jhukiChecked = !it.jhukiChecked) }
    }

    fun toggleNight() {
        _formState.update { it.copy(nightChecked = !it.nightChecked) }
    }

    fun toggleTiffin() {
        _formState.update { it.copy(tiffinChecked = !it.tiffinChecked) }
    }

    fun toggleBonus() {
        _formState.update { it.copy(bonusChecked = !it.bonusChecked) }
    }

    fun toggleLunch() {
        _formState.update { it.copy(lunchChecked = !it.lunchChecked) }
    }

    fun updateNote(note: String) {
        _formState.update { it.copy(note = note.take(200)) }
    }

    fun startEditingEntry(entry: OvertimeEntry) {
        _formState.value = EntryFormState(
            editingEntryId = entry.id,
            dateIso = entry.date,
            dayName = entry.dayName,
            otHoursText = if (entry.otHours == 0.0) "" else {
                if (entry.otHours % 1.0 == 0.0) entry.otHours.toLong().toString()
                else entry.otHours.toString()
            },
            jhukiChecked = entry.jhukiAmount > 0L,
            nightChecked = entry.nightAmount > 0L,
            tiffinChecked = entry.tiffinAmount > 0L,
            bonusChecked = entry.bonusAmount > 0L,
            lunchChecked = entry.lunchAmount > 0L,
            note = entry.note,
        )
        _selectedTab.value = AppTab.CALCULATOR
    }

    fun cancelEditing() {
        val today = BengaliFormatters.todayIsoDate()
        _formState.value = EntryFormState(
            dateIso = today,
            dayName = BengaliFormatters.getBengaliWeekday(today),
        )
    }

    fun saveQuickDayEntry(
        config: MonthConfig,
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
    ) {
        val otAmount = (otHours * config.otRate).roundToLong()
        val jhukiAmount = if (jhukiChecked) config.jhukiRate else 0L
        val nightAmount = if (nightChecked) config.nightRate else 0L
        val tiffinAmount = if (tiffinChecked) config.tiffinRate else 0L
        val bonusAmount = if (bonusChecked) config.bonusRate else 0L
        val lunchAmount = if (lunchChecked) config.lunchRate else 0L

        if (otAmount == 0L && jhukiAmount == 0L && nightAmount == 0L &&
            tiffinAmount == 0L && bonusAmount == 0L && lunchAmount == 0L
        ) {
            if (!existingEntryId.isNullOrBlank()) {
                deleteEntry(existingEntryId)
            } else {
                _snackbarMessages.tryEmit("ওভারটাইম ঘণ্টা অথবা ভাতা নির্বাচন করুন")
            }
            return
        }

        val entryMonthKey = BengaliFormatters.monthKeyFromDate(dateIso)
        viewModelScope.launch {
            val result = repository.saveOvertimeEntry(
                userId = currentUserId,
                existingEntryId = existingEntryId,
                monthKey = entryMonthKey,
                date = dateIso,
                dayName = dayName.ifBlank { BengaliFormatters.getBengaliWeekday(dateIso) },
                otHours = otHours,
                otAmount = otAmount,
                jhukiAmount = jhukiAmount,
                nightAmount = nightAmount,
                tiffinAmount = tiffinAmount,
                bonusAmount = bonusAmount,
                lunchAmount = lunchAmount,
                note = note,
            )
            if (result.isSuccess) {
                _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
                _snackbarMessages.tryEmit("হিসাব ক্লাউডে সেভ হয়েছে")
            } else {
                _snackbarMessages.tryEmit("সেভ করা যায়নি, আবার চেষ্টা করুন")
            }
        }
    }

    fun saveEntry(config: MonthConfig) {
        val form = _formState.value
        val hours = form.otHoursText.toDoubleOrNull() ?: 0.0
        if (form.dateIso.isBlank()) {
            _snackbarMessages.tryEmit("অনুগ্রহ করে তারিখ নির্বাচন করুন")
            return
        }
        if (hours < 0.0 || hours > 24.0) {
            _snackbarMessages.tryEmit("ওভারটাইম ০ থেকে ২৪ ঘণ্টার মধ্যে হতে হবে")
            return
        }
        val otAmount = (hours * config.otRate).roundToLong()
        val jhukiAmount = if (form.jhukiChecked) config.jhukiRate else 0L
        val nightAmount = if (form.nightChecked) config.nightRate else 0L
        val tiffinAmount = if (form.tiffinChecked) config.tiffinRate else 0L
        val bonusAmount = if (form.bonusChecked) config.bonusRate else 0L
        val lunchAmount = if (form.lunchChecked) config.lunchRate else 0L

        if (otAmount == 0L && jhukiAmount == 0L && nightAmount == 0L &&
            tiffinAmount == 0L && bonusAmount == 0L && lunchAmount == 0L
        ) {
            _snackbarMessages.tryEmit("ওভারটাইম ঘণ্টা অথবা অন্তত একটি ভাতা নির্বাচন করুন")
            return
        }

        val entryMonthKey = BengaliFormatters.monthKeyFromDate(form.dateIso)
        val dayName = form.dayName.ifBlank { BengaliFormatters.getBengaliWeekday(form.dateIso) }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true) }
            val result = repository.saveOvertimeEntry(
                userId = currentUserId,
                existingEntryId = form.editingEntryId,
                monthKey = entryMonthKey,
                date = form.dateIso,
                dayName = dayName,
                otHours = hours,
                otAmount = otAmount,
                jhukiAmount = jhukiAmount,
                nightAmount = nightAmount,
                tiffinAmount = tiffinAmount,
                bonusAmount = bonusAmount,
                lunchAmount = lunchAmount,
                note = form.note,
            )
            _formState.update { it.copy(isSaving = false) }
            if (result.isSuccess) {
                val wasEdit = form.editingEntryId != null
                if (entryMonthKey != _selectedMonthKey.value) {
                    _selectedMonthKey.value = entryMonthKey
                }
                _formState.value = EntryFormState(
                    dateIso = form.dateIso,
                    dayName = dayName,
                )
                _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
                _snackbarMessages.tryEmit(if (wasEdit) "হিসাব আপডেট করা হয়েছে" else "নতুন হিসাব যোগ করা হয়েছে")
            } else {
                _snackbarMessages.tryEmit("সংরক্ষণ করা যায়নি, আবার চেষ্টা করুন")
            }
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteEntry(currentUserId, entryId)
            if (result.isSuccess) {
                _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
                _snackbarMessages.tryEmit("এন্ট্রি মুছে ফেলা হয়েছে")
            } else {
                _snackbarMessages.tryEmit("মুছে ফেলা যায়নি")
            }
        }
    }

    fun clearAllEntriesForMonth() {
        val monthKey = _selectedMonthKey.value
        viewModelScope.launch {
            val result = repository.deleteAllEntriesForMonth(currentUserId, monthKey)
            if (result.isSuccess) {
                _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
                _snackbarMessages.tryEmit("এই মাসের সব এন্ট্রি মুছে ফেলা হয়েছে")
            } else {
                _snackbarMessages.tryEmit("সব এন্ট্রি মুছে ফেলা যায়নি")
            }
        }
    }

    fun saveMonthConfig(
        baseSalary: Long,
        employeeName: String,
        designation: String,
        offDayOfWeek: Int,
        otRate: Long,
        jhukiRate: Long,
        nightRate: Long,
        tiffinRate: Long,
        bonusRate: Long,
        lunchRate: Long,
        successMessage: String = "বেতন ও রেট সংরক্ষিত হয়েছে",
    ) {
        val monthKey = _selectedMonthKey.value
        viewModelScope.launch {
            _isSavingConfig.value = true
            val result = repository.saveMonthConfig(
                userId = currentUserId,
                monthKey = monthKey,
                baseSalary = baseSalary,
                employeeName = employeeName,
                designation = designation,
                offDayOfWeek = offDayOfWeek,
                otRate = otRate,
                jhukiRate = jhukiRate,
                nightRate = nightRate,
                tiffinRate = tiffinRate,
                bonusRate = bonusRate,
                lunchRate = lunchRate,
            )
            _isSavingConfig.value = false
            if (result.isSuccess) {
                _payslipState.update { it.copy(previewPages = emptyList(), pdfFile = null) }
                _snackbarMessages.tryEmit(successMessage)
            } else {
                _snackbarMessages.tryEmit("বেতন তথ্য সংরক্ষণ করা যায়নি")
            }
        }
    }

    fun generatePayslipPdf(
        context: Context,
        config: MonthConfig,
        summary: MonthlySummary,
        entries: List<OvertimeEntry>,
    ) {
        viewModelScope.launch {
            _payslipState.update { it.copy(isGenerating = true) }
            try {
                val (file, bitmaps) = withContext(Dispatchers.IO) {
                    val pdfFile = PayslipPdfGenerator.generatePayslipPdf(
                        context = context.applicationContext,
                        config = config,
                        summary = summary,
                        entries = entries,
                        userEmail = userEmail,
                    )
                    val pages = PayslipPdfGenerator.renderPdfPreviewPages(pdfFile)
                    pdfFile to pages
                }
                _payslipState.value = PayslipUiState(
                    isGenerating = false,
                    pdfFile = file,
                    previewPages = bitmaps,
                    lastGeneratedMonthKey = config.monthKey,
                )
                _snackbarMessages.tryEmit("PDF বেতন স্লিপ তৈরি হয়েছে")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate PDF payslip", e)
                _payslipState.update { it.copy(isGenerating = false) }
                _snackbarMessages.tryEmit("PDF তৈরি করতে সমস্যা হয়েছে")
            }
        }
    }

    private companion object {
        const val TAG = "SalaryViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
