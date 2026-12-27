package com.fortunenote.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.DEFAULT_HOUSE_SYSTEM
import com.fortunenote.app.data.PredictiveSuiteRequestDto
import com.fortunenote.app.data.ProfileDataSource
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.data.SajuCalculationOutputDto
import com.fortunenote.app.ui.ProfileDetailViewModel
import com.fortunenote.app.ui.components.*
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Calendar
import java.util.Locale

@Composable
fun ProfileDetailScreen(
    profile: ProfileDto,
    profileRepository: ProfileDataSource,
    detailViewModel: ProfileDetailViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    var selectedDomainTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedWesternSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedVedicSubTab by rememberSaveable { mutableIntStateOf(0) }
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
    val shouldLoadPredictive = selectedDomainTab == 1 && (selectedWesternSubTab == 3 || showSelectiveCopySheet)

    LaunchedEffect(profile.id, profile.updatedAt) {
        detailViewModel.bindProfile(profile.id, profile.updatedAt)
    }
    LaunchedEffect(profile.id, profile.updatedAt, selectedDomainTab, selectedHouse) {
        if (selectedDomainTab == 1) {
            detailViewModel.ensureWesternLoaded(selectedHouse)
        } else if (selectedDomainTab == 2) {
            detailViewModel.ensureVedicLoaded()
        }
    }
    LaunchedEffect(profile.id, profile.updatedAt, shouldLoadPredictive, effectivePredReq) {
        if (shouldLoadPredictive) {
            detailViewModel.ensurePredictiveLoaded(effectivePredReq)
        }
    }

    val isCopyEnabled = when (selectedDomainTab) {
        0 -> charts.sajuOutput != null
        1 -> charts.westernOutput != null
        else -> charts.vedicOutput != null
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                when (selectedDomainTab) {
                    0 -> SajuDomainBody(
                        sajuOutput = charts.sajuOutput,
                        isLoading = charts.isSajuLoading,
                        error = charts.sajuError,
                        onRetry = { detailViewModel.loadSaju(force = true) }
                    )
                    1 -> WesternDomainContent(
                        profile = profile,
                        state = WesternDomainUiState(
                            westernOutput = charts.westernOutput,
                            isLoading = charts.isWesternLoading,
                            error = charts.westernError,
                            selectedHouse = selectedHouse,
                            selectedSubTab = selectedWesternSubTab,
                            predictiveData = charts.predictiveData,
                            predictiveControl = PredictiveControlState(
                                targetYear = effectivePredReq.targetYear,
                                targetMonth = effectivePredReq.targetMonth,
                                targetDay = effectivePredReq.targetDay,
                                isLoading = charts.isPredictiveLoading,
                                onYearChange = { yr -> predRequest = predRequest.copy(targetYear = yr) },
                                onDateTimeChange = { y, m, d, hr, min ->
                                    predRequest = predRequest.copy(
                                        targetYear = y,
                                        targetMonth = m,
                                        targetDay = d,
                                        targetHour = hr,
                                        targetMinute = min
                                    )
                                }
                            )
                        ),
                        onSelectHouse = { selectedHouse = it },
                        onSelectSubTab = { selectedWesternSubTab = it },
                        onRetry = { detailViewModel.ensureWesternLoaded(selectedHouse, force = true) }
                    )
                    2 -> VedicDomainContent(
                        state = VedicDomainUiState(
                            vedicOutput = charts.vedicOutput,
                            isLoading = charts.isVedicLoading,
                            error = charts.vedicError,
                            selectedVarga = selectedVarga,
                            selectedSubTab = selectedVedicSubTab,
                            expandedDashaKey = expandedDashaKey
                        ),
                        onOpenVargaPicker = { showVargaPickerSheet = true },
                        onSelectSubTab = { selectedVedicSubTab = it },
                        onToggleDashaKey = { key ->
                            expandedDashaKey = if (expandedDashaKey == key) null else key
                        },
                        onRetry = { detailViewModel.ensureVedicLoaded(force = true) }
                    )
                }
            }
        }

        if (showVargaPickerSheet) {
            VargaPickerModalSheet(
                selectedVarga = selectedVarga,
                onSelect = { selectedVarga = it; showVargaPickerSheet = false },
                onDismiss = { showVargaPickerSheet = false }
            )
        }

        SelectiveCopyBottomSheet(
            isOpen = showSelectiveCopySheet,
            onDismiss = { showSelectiveCopySheet = false },
            payload = SelectiveCopyPayload(
                profile = profile,
                profileRepository = profileRepository,
                houseSystem = selectedHouse,
                saju = charts.sajuOutput?.saju,
                western = charts.westernOutput?.western,
                predictive = charts.predictiveData,
                vedic = charts.vedicOutput?.vedic
            ),
            selectedDomainTab = selectedDomainTab,
            isPredictiveLoading = charts.isPredictiveLoading
        )
    }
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
private fun ProfileDomainTabs(selectedTab: Int, onSelect: (Int) -> Unit) {
    val colors = AstroTheme.colors
    val labels = listOf("FOUR PILLARS", "WESTERN", "VEDIC")
    TabRow(selectedTabIndex = selectedTab, containerColor = colors.surface, contentColor = colors.accentPrimary) {
        labels.forEachIndexed { idx, label ->
            Tab(
                selected = selectedTab == idx,
                onClick = { onSelect(idx) },
                text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) }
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
