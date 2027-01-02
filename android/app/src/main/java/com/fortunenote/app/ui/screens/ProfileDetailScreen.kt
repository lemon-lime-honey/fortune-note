package com.fortunenote.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.DEFAULT_HOUSE_SYSTEM
import com.fortunenote.app.data.PredictiveSuiteRequestDto
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.SajuCalculationOutputDto
import com.fortunenote.app.data.WesternHouseSystemDto
import com.fortunenote.app.data.isWholeSignHouseSystem
import com.fortunenote.app.ui.ProfileDetailChartsState
import com.fortunenote.app.ui.ProfileDetailViewModel
import com.fortunenote.app.ui.ProfileDomainTab
import com.fortunenote.app.ui.VedicSubTab
import com.fortunenote.app.ui.WesternSubTab
import com.fortunenote.app.ui.components.DomainErrorCard
import com.fortunenote.app.ui.components.LoadingStateBox
import com.fortunenote.app.ui.components.PredictiveControlState
import com.fortunenote.app.ui.components.SajuChartTable
import com.fortunenote.app.ui.components.SelectiveCopyBottomSheet
import com.fortunenote.app.ui.components.SelectiveCopySheetState
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.components.copyTextToClipboard
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar
import java.util.Locale

private class ProfileDetailNavState(
    selectedDomainTab: MutableState<ProfileDomainTab>,
    selectedWesternSubTab: MutableState<WesternSubTab>,
    selectedVedicSubTab: MutableState<VedicSubTab>,
    selectedVarga: MutableState<String>,
    selectedHouse: MutableState<WesternHouseSystemDto>
) {
    var selectedDomainTab by selectedDomainTab
    var selectedWesternSubTab by selectedWesternSubTab
    var selectedVedicSubTab by selectedVedicSubTab
    var selectedVarga by selectedVarga
    var selectedHouse by selectedHouse
    var showVargaPickerSheet by mutableStateOf(false)
    var expandedDashaKey by mutableStateOf<String?>(null)
    var showSelectiveCopySheet by mutableStateOf(false)

    fun toggleDashaKey(key: String) {
        expandedDashaKey = if (expandedDashaKey == key) null else key
    }
}

@Composable
private fun rememberProfileDetailNavState(): ProfileDetailNavState {
    val domainTab = rememberSaveable { mutableStateOf(ProfileDomainTab.SAJU) }
    val westernSubTab = rememberSaveable { mutableStateOf(WesternSubTab.PLACEMENTS) }
    val vedicSubTab = rememberSaveable { mutableStateOf(VedicSubTab.PLACEMENTS) }
    val varga = rememberSaveable { mutableStateOf("D1") }
    val house = rememberSaveable { mutableStateOf(DEFAULT_HOUSE_SYSTEM) }
    return remember(domainTab, westernSubTab, vedicSubTab, varga, house) {
        ProfileDetailNavState(domainTab, westernSubTab, vedicSubTab, varga, house)
    }
}

@Composable
private fun rememberInitialPredictiveRequest(
    defaultHouse: WesternHouseSystemDto
): MutableState<PredictiveSuiteRequestDto> {
    val todayCal = remember { Calendar.getInstance() }
    return remember {
        mutableStateOf(
            PredictiveSuiteRequestDto(
                targetYear = todayCal.get(Calendar.YEAR),
                targetMonth = todayCal.get(Calendar.MONTH) + 1,
                targetDay = todayCal.get(Calendar.DAY_OF_MONTH),
                targetHour = null,
                targetMinute = null,
                houseSystem = defaultHouse
            )
        )
    }
}

private fun isDomainChartReady(
    domainTab: ProfileDomainTab,
    charts: ProfileDetailChartsState
): Boolean = when (domainTab) {
    ProfileDomainTab.SAJU -> charts.saju.data != null
    ProfileDomainTab.WESTERN -> charts.western.data != null
    ProfileDomainTab.VEDIC -> charts.vedic.data != null
}

@Composable
fun ProfileDetailScreen(
    profile: ProfileDto,
    detailViewModel: ProfileDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    val navState = rememberProfileDetailNavState()
    var predRequest by rememberInitialPredictiveRequest(navState.selectedHouse)
    val charts by detailViewModel.state.collectAsState()
    val effectivePredReq = predRequest.copy(houseSystem = navState.selectedHouse)
    val shouldLoadPredictive = navState.selectedDomainTab == ProfileDomainTab.WESTERN &&
        (navState.selectedWesternSubTab == WesternSubTab.PREDICTIVE || navState.showSelectiveCopySheet)

    ProfileDetailLoadEffects(
        profile = profile,
        detailViewModel = detailViewModel,
        selectedDomainTab = navState.selectedDomainTab,
        selectedHouse = navState.selectedHouse,
        shouldLoadPredictive = shouldLoadPredictive,
        effectivePredReq = effectivePredReq
    )

    val isCopyEnabled = isDomainChartReady(navState.selectedDomainTab, charts)

    Scaffold(
        topBar = {
            ProfileDetailTopBar(
                profile = profile,
                isCopyEnabled = isCopyEnabled,
                onBack = onBack,
                onOpenCopy = { navState.showSelectiveCopySheet = true },
                onEdit = onEdit,
                onDelete = onDelete
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProfileDomainTabs(navState.selectedDomainTab) { navState.selectedDomainTab = it }
            ProfileDomainBody(
                profile = profile,
                charts = charts,
                detailViewModel = detailViewModel,
                navState = navState,
                effectivePredReq = effectivePredReq,
                onUpdatePredRequest = { predRequest = it }
            )
        }
        ProfileDetailSheets(
            navState = navState,
            isCopyEnabled = isCopyEnabled,
            effectivePredReq = effectivePredReq,
            charts = charts,
            detailViewModel = detailViewModel
        )
    }
}

@Composable
private fun ProfileDetailSheets(
    navState: ProfileDetailNavState,
    isCopyEnabled: Boolean,
    effectivePredReq: PredictiveSuiteRequestDto,
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel
) {
    if (navState.showVargaPickerSheet) {
        VargaPickerModalSheet(
            selectedVarga = navState.selectedVarga,
            onSelect = { navState.selectedVarga = it; navState.showVargaPickerSheet = false },
            onDismiss = { navState.showVargaPickerSheet = false }
        )
    }
    ProfileSelectiveCopyHost(
        navState = navState,
        isCopyEnabled = isCopyEnabled,
        effectivePredReq = effectivePredReq,
        charts = charts,
        detailViewModel = detailViewModel
    )
}

@Composable
private fun ProfileDetailLoadEffects(
    profile: ProfileDto,
    detailViewModel: ProfileDetailViewModel,
    selectedDomainTab: ProfileDomainTab,
    selectedHouse: WesternHouseSystemDto,
    shouldLoadPredictive: Boolean,
    effectivePredReq: PredictiveSuiteRequestDto
) {
    LaunchedEffect(profile.id, profile.updatedAt) {
        detailViewModel.bindProfile(profile.id, profile.updatedAt)
    }
    LaunchedEffect(profile.id, profile.updatedAt, selectedDomainTab, selectedHouse) {
        when (selectedDomainTab) {
            ProfileDomainTab.SAJU -> Unit
            ProfileDomainTab.WESTERN -> detailViewModel.ensureWesternLoaded(selectedHouse)
            ProfileDomainTab.VEDIC -> detailViewModel.ensureVedicLoaded()
        }
    }
    LaunchedEffect(profile.id, profile.updatedAt, shouldLoadPredictive, effectivePredReq) {
        if (shouldLoadPredictive) {
            detailViewModel.ensurePredictiveLoaded(effectivePredReq)
        }
    }
}

private fun clampDayOfMonth(year: Int, month: Int, day: Int): Int {
    val clampedMonth = month.coerceIn(1, 12)
    val isLeap = (Math.floorMod(year, 4) == 0 && Math.floorMod(year, 100) != 0) ||
        Math.floorMod(year, 400) == 0
    val maxDay = when (clampedMonth) {
        2 -> if (isLeap) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    return day.coerceIn(1, maxDay)
}

private fun buildPredictiveControlState(
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel,
    effectivePredReq: PredictiveSuiteRequestDto,
    onUpdatePredRequest: (PredictiveSuiteRequestDto) -> Unit
): PredictiveControlState = PredictiveControlState(
    targetYear = effectivePredReq.targetYear,
    targetMonth = effectivePredReq.targetMonth,
    targetDay = effectivePredReq.targetDay,
    isLoading = charts.predictive.isLoading,
    error = charts.predictive.error,
    onRetry = { detailViewModel.ensurePredictiveLoaded(effectivePredReq, force = true) },
    onYearChange = { yr ->
        val clampedDay = clampDayOfMonth(yr, effectivePredReq.targetMonth, effectivePredReq.targetDay)
        onUpdatePredRequest(effectivePredReq.copy(targetYear = yr, targetDay = clampedDay))
    },
    onDateTimeChange = { y, m, d, hr, min ->
        onUpdatePredRequest(
            effectivePredReq.copy(
                targetYear = y,
                targetMonth = m,
                targetDay = clampDayOfMonth(y, m, d),
                targetHour = hr,
                targetMinute = min
            )
        )
    }
)

@Composable
private fun ProfileDomainBody(
    profile: ProfileDto,
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel,
    navState: ProfileDetailNavState,
    effectivePredReq: PredictiveSuiteRequestDto,
    onUpdatePredRequest: (PredictiveSuiteRequestDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        when (navState.selectedDomainTab) {
            ProfileDomainTab.SAJU -> SajuDomainBody(
                sajuOutput = charts.saju.data,
                isLoading = charts.saju.isLoading,
                error = charts.saju.error,
                onRetry = { detailViewModel.loadSaju(force = true) }
            )
            ProfileDomainTab.WESTERN -> WesternDomainContent(
                profile = profile,
                state = WesternDomainUiState(
                    westernOutput = charts.western.data,
                    isLoading = charts.western.isLoading,
                    error = charts.western.error,
                    selectedHouse = navState.selectedHouse,
                    selectedSubTab = navState.selectedWesternSubTab,
                    predictiveData = charts.predictive.data,
                    predictiveControl = buildPredictiveControlState(
                        charts = charts,
                        detailViewModel = detailViewModel,
                        effectivePredReq = effectivePredReq,
                        onUpdatePredRequest = onUpdatePredRequest
                    )
                ),
                onSelectHouse = { navState.selectedHouse = it },
                onSelectSubTab = { navState.selectedWesternSubTab = it },
                onRetry = { detailViewModel.ensureWesternLoaded(navState.selectedHouse, force = true) }
            )
            ProfileDomainTab.VEDIC -> VedicDomainContent(
                state = VedicDomainUiState(
                    vedicOutput = charts.vedic.data,
                    isLoading = charts.vedic.isLoading,
                    error = charts.vedic.error,
                    selectedVarga = navState.selectedVarga,
                    selectedSubTab = navState.selectedVedicSubTab,
                    expandedDashaKey = navState.expandedDashaKey
                ),
                onOpenVargaPicker = { navState.showVargaPickerSheet = true },
                onSelectSubTab = { navState.selectedVedicSubTab = it },
                onToggleDashaKey = navState::toggleDashaKey,
                onRetry = { detailViewModel.ensureVedicLoaded(force = true) }
            )
        }
    }
}

@Composable
private fun ProfileSelectiveCopyHost(
    navState: ProfileDetailNavState,
    isCopyEnabled: Boolean,
    effectivePredReq: PredictiveSuiteRequestDto,
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel
) {
    val context = LocalContext.current
    val dismiss = { navState.showSelectiveCopySheet = false }
    SelectiveCopyBottomSheet(
        state = SelectiveCopySheetState(
            isOpen = navState.showSelectiveCopySheet,
            domain = navState.selectedDomainTab,
            isDomainReady = isCopyEnabled,
            isWholeSignWestern = isWholeSignHouseSystem(charts.western.data?.western, navState.selectedHouse),
            predictiveTargetYear = effectivePredReq.targetYear,
            isPredictiveLoading = charts.predictive.isLoading,
            isExporting = charts.isExportingMarkdown
        ),
        onDismiss = dismiss,
        onConfirmCopy = { selection ->
            detailViewModel.exportSelectiveMarkdown(
                houseSystem = navState.selectedHouse,
                predictiveTarget = effectivePredReq,
                selection = selection,
                fallbackError = context.getString(R.string.copy_toast_failed),
                onSuccess = { markdown ->
                    context.copyTextToClipboard(
                        label = "Fortune Note Data",
                        text = markdown,
                        toastMessage = context.getString(R.string.copy_toast_success)
                    )
                    dismiss()
                },
                onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileDetailTopBar(
    profile: ProfileDto,
    isCopyEnabled: Boolean,
    onBack: () -> Unit,
    onOpenCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    TopAppBar(
        title = {
            Column {
                Text(
                    text = profile.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(
                        Locale.US,
                        "%04d-%02d-%02d %02d:%02d:%02d · %s",
                        profile.birthYear, profile.birthMonth, profile.birthDay,
                        profile.birthHour, profile.birthMinute, profile.birthSecond.toInt(),
                        if (profile.gender == "male") "M" else "F"
                    ),
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    style = TabularMonoStyle
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = colors.textPrimary)
            }
        },
        actions = {
            IconButton(onClick = onOpenCopy, enabled = isCopyEnabled) {
                Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.action_copy_markdown), tint = colors.textPrimary)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = colors.textPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete), tint = colors.crimsonAlert)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            titleContentColor = colors.textPrimary,
            navigationIconContentColor = colors.textPrimary
        )
    )
}

@Composable
private fun ProfileDomainTabs(selectedTab: ProfileDomainTab, onSelect: (ProfileDomainTab) -> Unit) {
    val colors = AstroTheme.colors
    val tabs = ProfileDomainTab.entries
    TabRow(selectedTabIndex = selectedTab.ordinal, containerColor = colors.surface, contentColor = colors.accentPrimary) {
        tabs.forEach { tab ->
            Tab(
                selected = selectedTab == tab,
                onClick = { onSelect(tab) },
                text = { Text(tab.tabTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) }
            )
        }
    }
}

@Composable
private fun SajuDomainBody(
    sajuOutput: SajuCalculationOutputDto?,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit
) {
    when {
        isLoading -> LoadingStateBox()
        error != null -> DomainErrorCard(message = error, onRetry = onRetry)
        sajuOutput != null -> SajuChartTable(chart = sajuOutput.saju, modifier = Modifier.padding(0.dp))
    }
}
