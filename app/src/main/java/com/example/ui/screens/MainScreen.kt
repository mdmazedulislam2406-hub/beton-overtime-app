package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.model.MonthConfig
import com.example.data.model.UiState
import com.example.ui.AppTab
import com.example.ui.SalaryViewModel
import com.example.util.BengaliFormatters
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: SalaryViewModel,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val monthConfigUi by viewModel.monthConfigState.collectAsStateWithLifecycle()
    val entriesUi by viewModel.entriesState.collectAsStateWithLifecycle()
    val summary by viewModel.summaryState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val payslipState by viewModel.payslipState.collectAsStateWithLifecycle()
    val isSavingConfig by viewModel.isSavingConfig.collectAsStateWithLifecycle()
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showRateSettings by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Ensure system Back on secondary tabs returns to primary Ledger tab
    BackHandler(enabled = selectedTab != AppTab.LEDGER) {
        viewModel.selectTab(AppTab.LEDGER)
    }

    val currentConfig = (monthConfigUi as? UiState.Success)?.data
        ?: MonthConfig.defaultForMonth(viewModel.currentUserId, selectedMonthKey)
    val currentEntries = (entriesUi as? UiState.Success)?.data ?: emptyList()

    val monthParts = selectedMonthKey.split("-")
    val selectedYear = monthParts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val selectedMonth = monthParts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)

    if (showRateSettings) {
        RateSettingsDialog(
            config = currentConfig,
            onDismiss = { showRateSettings = false },
            onSaveSettings = { baseSalary, offDay, ot, jhuki, night, tiffin, bonus, lunch ->
                viewModel.saveMonthConfig(
                    baseSalary = baseSalary,
                    employeeName = currentConfig.employeeName,
                    designation = currentConfig.designation,
                    offDayOfWeek = offDay,
                    otRate = ot,
                    jhukiRate = jhuki,
                    nightRate = night,
                    tiffinRate = tiffin,
                    bonusRate = bonus,
                    lunchRate = lunch,
                    successMessage = "সেটিংস ও রেট সংরক্ষিত হয়েছে",
                )
                showRateSettings = false
            },
        )
    }

    var showOffDayMenu by remember { mutableStateOf(false) }
    val offDayOptions = remember { BengaliFormatters.getOffDayOptions() }

    if (showProfileDialog) {
        ProfileSyncDialog(
            displayName = currentConfig.employeeName.ifBlank { viewModel.userDisplayName },
            email = viewModel.userEmail,
            photoUrl = viewModel.userPhotoUrl,
            isSyncing = isSyncingCloud,
            onSyncNow = { viewModel.syncFromCloud() },
            onSignOut = {
                showProfileDialog = false
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut,
                )
            },
            onDismiss = { showProfileDialog = false },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { showProfileDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("account_menu_button"),
                            ) {
                                if (viewModel.userPhotoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = viewModel.userPhotoUrl,
                                        contentDescription = "আপনার প্রোফাইল",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AccountCircle,
                                        contentDescription = "আপনার প্রোফাইল",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "OVERTIME DETAILS",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = viewModel.userEmail.ifBlank { "Google Cloud Synced" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            Box {
                                val currentOffDayShort = offDayOptions
                                    .firstOrNull { it.first == currentConfig.offDayOfWeek }
                                    ?.second
                                    ?.substringBefore(" ")
                                    ?: "ছুটি"
                                Surface(
                                    onClick = { showOffDayMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier.testTag("quick_offday_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = currentOffDayShort,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = "সাপ্তাহিক ছুটি পরিবর্তন",
                                            modifier = Modifier.size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showOffDayMenu,
                                    onDismissRequest = { showOffDayMenu = false },
                                ) {
                                    offDayOptions.forEach { (dow, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                showOffDayMenu = false
                                                viewModel.saveMonthConfig(
                                                    baseSalary = currentConfig.baseSalary,
                                                    employeeName = currentConfig.employeeName,
                                                    designation = currentConfig.designation,
                                                    offDayOfWeek = dow,
                                                    otRate = currentConfig.otRate,
                                                    jhukiRate = currentConfig.jhukiRate,
                                                    nightRate = currentConfig.nightRate,
                                                    tiffinRate = currentConfig.tiffinRate,
                                                    bonusRate = currentConfig.bonusRate,
                                                    lunchRate = currentConfig.lunchRate,
                                                    successMessage = "সাপ্তাহিক ছুটি আপডেট হয়েছে",
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showRateSettings = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "রেট ও ছুটি সেটিংস",
                                )
                            }
                        },
                    )

                    // Sub-header bar matching the video: User badge | Year dropdown | Month dropdown
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1.3f),
                            ) {
                                Text(
                                    text = currentConfig.employeeName.ifBlank {
                                        viewModel.userDisplayName.ifBlank { "কর্মচারী" }
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }

                            // Year Picker
                            Box(modifier = Modifier.weight(0.85f)) {
                                Surface(
                                    onClick = { showYearMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = BengaliFormatters.toBengaliDigits(selectedYear.toString()),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = showYearMenu,
                                    onDismissRequest = { showYearMenu = false },
                                ) {
                                    (2024..2030).forEach { yr ->
                                        DropdownMenuItem(
                                            text = { Text(BengaliFormatters.toBengaliDigits(yr.toString())) },
                                            onClick = {
                                                viewModel.selectYearMonth(yr, selectedMonth)
                                                showYearMenu = false
                                            },
                                        )
                                    }
                                }
                            }

                            // Month Picker
                            Box(modifier = Modifier.weight(1.1f)) {
                                val months = remember { BengaliFormatters.getMonthNames() }
                                val currentMonthName = months.firstOrNull { it.first == selectedMonth }?.second ?: "ডিসেম্বর"
                                Surface(
                                    onClick = { showMonthMenu = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = currentMonthName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMonthMenu,
                                    onDismissRequest = { showMonthMenu = false },
                                ) {
                                    months.forEach { (mNum, mName) ->
                                        DropdownMenuItem(
                                            text = { Text(mName) },
                                            onClick = {
                                                viewModel.selectYearMonth(selectedYear, mNum)
                                                showMonthMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == AppTab.LEDGER,
                            onClick = { viewModel.selectTab(AppTab.LEDGER) },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_ledger)) },
                            modifier = Modifier.testTag("nav_ledger"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppTab.CALCULATOR,
                            onClick = { viewModel.selectTab(AppTab.CALCULATOR) },
                            icon = { Icon(Icons.Filled.Calculate, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_calculator)) },
                            modifier = Modifier.testTag("nav_calculator"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppTab.ENTRIES,
                            onClick = { viewModel.selectTab(AppTab.ENTRIES) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (currentEntries.isNotEmpty()) {
                                            Badge {
                                                Text(BengaliFormatters.formatInt(currentEntries.size.toLong()))
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(R.string.tab_entries)) },
                            modifier = Modifier.testTag("nav_entries"),
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppTab.PAYSLIP,
                            onClick = { viewModel.selectTab(AppTab.PAYSLIP) },
                            icon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_payslip)) },
                            modifier = Modifier.testTag("nav_payslip"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        NavigationRailItem(
                            selected = selectedTab == AppTab.LEDGER,
                            onClick = { viewModel.selectTab(AppTab.LEDGER) },
                            icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_ledger)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == AppTab.CALCULATOR,
                            onClick = { viewModel.selectTab(AppTab.CALCULATOR) },
                            icon = { Icon(Icons.Filled.Calculate, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_calculator)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == AppTab.ENTRIES,
                            onClick = { viewModel.selectTab(AppTab.ENTRIES) },
                            icon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_entries)) },
                        )
                        NavigationRailItem(
                            selected = selectedTab == AppTab.PAYSLIP,
                            onClick = { viewModel.selectTab(AppTab.PAYSLIP) },
                            icon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null) },
                            label = { Text(stringResource(R.string.tab_payslip)) },
                        )
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize(),
                    ) {
                        val isErrorState = monthConfigUi is UiState.Error || entriesUi is UiState.Error
                        val isLoadingInitial = monthConfigUi is UiState.Loading && entriesUi is UiState.Loading

                        when {
                            isLoadingInitial -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            isErrorState -> {
                                val errMsg = (monthConfigUi as? UiState.Error)?.message
                                    ?: (entriesUi as? UiState.Error)?.message
                                    ?: "তথ্য লোড করতে সমস্যা হয়েছে"
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }

                            else -> {
                                when (selectedTab) {
                                    AppTab.LEDGER -> {
                                        LedgerTab(
                                            config = currentConfig,
                                            summary = summary,
                                            entries = currentEntries,
                                            isSyncingCloud = isSyncingCloud,
                                            onSaveQuickDayEntry = { existingId, dateIso, dayName, otHours, jhuki, night, tiffin, bonus, lunch, note ->
                                                viewModel.saveQuickDayEntry(
                                                    config = currentConfig,
                                                    existingEntryId = existingId,
                                                    dateIso = dateIso,
                                                    dayName = dayName,
                                                    otHours = otHours,
                                                    jhukiChecked = jhuki,
                                                    nightChecked = night,
                                                    tiffinChecked = tiffin,
                                                    bonusChecked = bonus,
                                                    lunchChecked = lunch,
                                                    note = note,
                                                )
                                            },
                                            onDeleteEntry = viewModel::deleteEntry,
                                            onOpenSettings = { showRateSettings = true },
                                            onSyncCloud = { viewModel.syncFromCloud() },
                                            onGoToPayslip = { viewModel.selectTab(AppTab.PAYSLIP) },
                                        )
                                    }

                                    AppTab.CALCULATOR -> {
                                        CalculatorTab(
                                            config = currentConfig,
                                            summary = summary,
                                            formState = formState,
                                            isSavingConfig = isSavingConfig,
                                            onSaveBaseSalary = { salary ->
                                                viewModel.saveMonthConfig(
                                                    baseSalary = salary,
                                                    employeeName = currentConfig.employeeName,
                                                    designation = currentConfig.designation,
                                                    offDayOfWeek = currentConfig.offDayOfWeek,
                                                    otRate = currentConfig.otRate,
                                                    jhukiRate = currentConfig.jhukiRate,
                                                    nightRate = currentConfig.nightRate,
                                                    tiffinRate = currentConfig.tiffinRate,
                                                    bonusRate = currentConfig.bonusRate,
                                                    lunchRate = currentConfig.lunchRate,
                                                )
                                            },
                                            onOpenRateSettings = { showRateSettings = true },
                                            onDateSelected = viewModel::updateDate,
                                            onOtHoursChanged = viewModel::updateOtHours,
                                            onToggleJhuki = viewModel::toggleJhuki,
                                            onToggleNight = viewModel::toggleNight,
                                            onToggleTiffin = viewModel::toggleTiffin,
                                            onToggleBonus = viewModel::toggleBonus,
                                            onToggleLunch = viewModel::toggleLunch,
                                            onNoteChanged = viewModel::updateNote,
                                            onSubmitEntry = { viewModel.saveEntry(currentConfig) },
                                            onCancelEdit = viewModel::cancelEditing,
                                            onGoToEntries = { viewModel.selectTab(AppTab.ENTRIES) },
                                        )
                                    }

                                    AppTab.ENTRIES -> {
                                        EntriesTab(
                                            entries = currentEntries,
                                            summary = summary,
                                            onEditEntry = viewModel::startEditingEntry,
                                            onDeleteEntry = viewModel::deleteEntry,
                                            onClearAll = viewModel::clearAllEntriesForMonth,
                                            onAddNewClick = { viewModel.selectTab(AppTab.CALCULATOR) },
                                        )
                                    }

                                    AppTab.PAYSLIP -> {
                                        PayslipTab(
                                            config = currentConfig,
                                            summary = summary,
                                            entries = currentEntries,
                                            payslipState = payslipState,
                                            onSaveProfileAndGenerate = { empName, desig, updatedConfig ->
                                                viewModel.saveMonthConfig(
                                                    baseSalary = updatedConfig.baseSalary,
                                                    employeeName = empName,
                                                    designation = desig,
                                                    offDayOfWeek = updatedConfig.offDayOfWeek,
                                                    otRate = updatedConfig.otRate,
                                                    jhukiRate = updatedConfig.jhukiRate,
                                                    nightRate = updatedConfig.nightRate,
                                                    tiffinRate = updatedConfig.tiffinRate,
                                                    bonusRate = updatedConfig.bonusRate,
                                                    lunchRate = updatedConfig.lunchRate,
                                                    successMessage = "পে-স্লিপ তৈরি হচ্ছে…",
                                                )
                                                viewModel.generatePayslipPdf(
                                                    context = context,
                                                    config = updatedConfig,
                                                    summary = summary,
                                                    entries = currentEntries,
                                                )
                                            },
                                            onShowMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
