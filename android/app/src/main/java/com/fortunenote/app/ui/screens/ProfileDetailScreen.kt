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
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.components.copyTextToClipboard
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun ProfileDetailScreen(
    profile: ProfileDto,
    detailViewModel: ProfileDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    var selectedDomainTab by rememberSaveable { mutableStateOf(ProfileDomainTab.SAJU) }
    var selectedWesternSubTab by rememberSaveable { mutableStateOf(WesternSubTab.PLACEMENTS) }
    var selectedVedicSubTab by rememberSaveable { mutableStateOf(VedicSubTab.PLACEMENTS) }
    var selectedVarga by rememberSaveable { mutableStateOf("D1") }
    var selectedHouse by rememberSaveable { mutableStateOf(DEFAULT_HOUSE_SYSTEM) }
    var showVargaPickerSheet by remember { mutableStateOf(false) }
    var expandedDashaKey by remember { mutableStateOf<String?>(null) }
    var showSelectiveCopySheet by remember { mutableStateOf(false) }

    val todayCal = remember { Calendar.getInstance() }
    var predRequest by remember {
        mutableStateOf(
            PredictiveSuiteRequestDto(
                targetYear = todayCal.get(Calendar.YEAR),
                targetMonth = todayCal.get(Calendar.MONTH) + 1,
                targetDay = todayCal.get(Calendar.DAY_OF_MONTH),
                targetHour = null,
                targetMinute = null,
                houseSystem = selectedHouse
            )
        )
    }

    val charts by detailViewModel.state.collectAsState()
    val effectivePredReq = predRequest.copy(houseSystem = selectedHouse)
    val shouldLoadPredictive = selectedDomainTab == ProfileDomainTab.WESTERN &&
        (selectedWesternSubTab == WesternSubTab.PREDICTIVE || showSelectiveCopySheet)

    ProfileDetailLoadEffects(
        profile = profile,
        detailViewModel = detailViewModel,
        selectedDomainTab = selectedDomainTab,
        selectedHouse = selectedHouse,
        shouldLoadPredictive = shouldLoadPredictive,
        effectivePredReq = effectivePredReq
    )

    val isCopyEnabled = when (selectedDomainTab) {
        ProfileDomainTab.SAJU -> charts.saju.data != null
        ProfileDomainTab.WESTERN -> charts.western.data != null
        ProfileDomainTab.VEDIC -> charts.vedic.data != null
    }

    Scaffold(
        topBar = {
            ProfileDetailTopBar(
                profile = profile,
                isCopyEnabled = isCopyEnabled,
                onBack = onBack,
                onOpenCopy = { showSelectiveCopySheet = true },
                onEdit = onEdit,
                onDelete = onDelete
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProfileDomainTabs(selectedDomainTab) { selectedDomainTab = it }
            ProfileDomainBody(
                profile = profile,
                charts = charts,
                detailViewModel = detailViewModel,
                selectedDomainTab = selectedDomainTab,
                selectedHouse = selectedHouse,
                selectedWesternSubTab = selectedWesternSubTab,
                selectedVedicSubTab = selectedVedicSubTab,
                selectedVarga = selectedVarga,
                expandedDashaKey = expandedDashaKey,
                effectivePredReq = effectivePredReq,
                onSelectHouse = { selectedHouse = it },
                onSelectWesternSubTab = { selectedWesternSubTab = it },
                onSelectVedicSubTab = { selectedVedicSubTab = it },
                onOpenVargaPicker = { showVargaPickerSheet = true },
                onToggleDashaKey = { key -> expandedDashaKey = if (expandedDashaKey == key) null else key },
                onUpdatePredRequest = { predRequest = it }
            )
        }

        if (showVargaPickerSheet) {
            VargaPickerModalSheet(
                selectedVarga = selectedVarga,
                onSelect = { selectedVarga = it; showVargaPickerSheet = false },
                onDismiss = { showVargaPickerSheet = false }
            )
        }

        ProfileSelectiveCopyHost(
            isOpen = showSelectiveCopySheet,
            selectedDomainTab = selectedDomainTab,
            isCopyEnabled = isCopyEnabled,
            selectedHouse = selectedHouse,
            charts = charts,
            detailViewModel = detailViewModel,
            onDismiss = { showSelectiveCopySheet = false }
        )
    }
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

@Composable
private fun ProfileDomainBody(
    profile: ProfileDto,
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel,
    selectedDomainTab: ProfileDomainTab,
    selectedHouse: WesternHouseSystemDto,
    selectedWesternSubTab: WesternSubTab,
    selectedVedicSubTab: VedicSubTab,
    selectedVarga: String,
    expandedDashaKey: String?,
    effectivePredReq: PredictiveSuiteRequestDto,
    onSelectHouse: (WesternHouseSystemDto) -> Unit,
    onSelectWesternSubTab: (WesternSubTab) -> Unit,
    onSelectVedicSubTab: (VedicSubTab) -> Unit,
    onOpenVargaPicker: () -> Unit,
    onToggleDashaKey: (String) -> Unit,
    onUpdatePredRequest: (PredictiveSuiteRequestDto) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        when (selectedDomainTab) {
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
                    selectedHouse = selectedHouse,
                    selectedSubTab = selectedWesternSubTab,
                    predictiveData = charts.predictive.data,
                    predictiveControl = PredictiveControlState(
                        targetYear = effectivePredReq.targetYear,
                        targetMonth = effectivePredReq.targetMonth,
                        targetDay = effectivePredReq.targetDay,
                        isLoading = charts.predictive.isLoading,
                        error = charts.predictive.error,
                        onRetry = { detailViewModel.ensurePredictiveLoaded(effectivePredReq, force = true) },
                        onYearChange = { yr -> onUpdatePredRequest(effectivePredReq.copy(targetYear = yr)) },
                        onDateTimeChange = { y, m, d, hr, min ->
                            onUpdatePredRequest(
                                effectivePredReq.copy(
                                    targetYear = y,
                                    targetMonth = m,
                                    targetDay = d,
                                    targetHour = hr,
                                    targetMinute = min
                                )
                            )
                        }
                    )
                ),
                onSelectHouse = onSelectHouse,
                onSelectSubTab = onSelectWesternSubTab,
                onRetry = { detailViewModel.ensureWesternLoaded(selectedHouse, force = true) }
            )
            ProfileDomainTab.VEDIC -> VedicDomainContent(
                state = VedicDomainUiState(
                    vedicOutput = charts.vedic.data,
                    isLoading = charts.vedic.isLoading,
                    error = charts.vedic.error,
                    selectedVarga = selectedVarga,
                    selectedSubTab = selectedVedicSubTab,
                    expandedDashaKey = expandedDashaKey
                ),
                onOpenVargaPicker = onOpenVargaPicker,
                onSelectSubTab = onSelectVedicSubTab,
                onToggleDashaKey = onToggleDashaKey,
                onRetry = { detailViewModel.ensureVedicLoaded(force = true) }
            )
        }
    }
}

@Composable
private fun ProfileSelectiveCopyHost(
    isOpen: Boolean,
    selectedDomainTab: ProfileDomainTab,
    isCopyEnabled: Boolean,
    selectedHouse: WesternHouseSystemDto,
    charts: ProfileDetailChartsState,
    detailViewModel: ProfileDetailViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    SelectiveCopyBottomSheet(
        isOpen = isOpen,
        domain = selectedDomainTab,
        isDomainReady = isCopyEnabled,
        isWholeSignWestern = isWholeSignHouseSystem(charts.western.data?.western, selectedHouse),
        predictiveTargetYear = charts.predictive.data?.targetYear,
        isPredictiveLoading = charts.predictive.isLoading,
        isExporting = charts.isExportingMarkdown,
        onDismiss = onDismiss,
        onConfirmCopy = { selection ->
            detailViewModel.exportSelectiveMarkdown(
                houseSystem = selectedHouse,
                selection = selection,
                fallbackError = context.getString(R.string.copy_toast_failed),
                onSuccess = { markdown ->
                    context.copyTextToClipboard(
                        label = "Fortune Note Data",
                        text = markdown,
                        toastMessage = context.getString(R.string.copy_toast_success)
                    )
                    onDismiss()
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
