package com.fortunenote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.VedicChartData
import com.fortunenote.app.data.WesternChartData
import com.fortunenote.app.ui.components.*
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

data class HoraryDetailUiState(
    val western: WesternChartData? = null,
    val vedic: VedicChartData? = null,
    val westernMarkdown: String? = null,
    val prashnaMarkdown: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoraryDetailScreen(
    horary: HoraryDto,
    state: HoraryDetailUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedWesternSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedPrashnaSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }

    val copyWestern = {
        context.copyTextToClipboard(
            label = "Western Horary Data",
            text = state.westernMarkdown,
            toastMessage = context.getString(R.string.horary_copied_western)
        )
    }
    val copyPrashna = {
        context.copyTextToClipboard(
            label = "Vedic Prashna Data",
            text = state.prashnaMarkdown,
            toastMessage = context.getString(R.string.horary_copied_prashna)
        )
    }

    Scaffold(
        topBar = {
            HoraryDetailTopBar(
                horary = horary,
                showMenu = showMenu,
                onToggleMenu = { showMenu = it },
                onBack = onBack,
                onEdit = onEdit,
                onCopyActive = { if (selectedTab == 0) copyWestern() else copyPrashna() },
                onCopyWestern = copyWestern,
                onCopyPrashna = copyPrashna,
                onDelete = onDelete
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = colors.surface, contentColor = colors.accentPrimary) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("HORARY (WESTERN)", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("PRASHNA (VEDIC)", fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp) }
                )
            }

            when {
                state.isLoading -> LoadingStateBox()
                state.errorMessage != null -> Box(modifier = Modifier.padding(14.dp)) {
                    DomainErrorCard(message = state.errorMessage, onRetry = onRetry)
                }
                state.western != null && state.vedic != null -> HoraryChartBody(
                    horary = horary,
                    western = state.western,
                    vedic = state.vedic,
                    selectedTab = selectedTab,
                    selectedWesternSubTab = selectedWesternSubTab,
                    onSelectWesternSubTab = { selectedWesternSubTab = it },
                    selectedPrashnaSubTab = selectedPrashnaSubTab,
                    onSelectPrashnaSubTab = { selectedPrashnaSubTab = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoraryDetailTopBar(
    horary: HoraryDto,
    showMenu: Boolean,
    onToggleMenu: (Boolean) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCopyActive: () -> Unit,
    onCopyWestern: () -> Unit,
    onCopyPrashna: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    TopAppBar(
        title = {
            Column {
                Text(horary.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = String.format(
                        Locale.US,
                        "%04d-%02d-%02d %02d:%02d:%02d · %s",
                        horary.queryYear, horary.queryMonth, horary.queryDay,
                        horary.queryHour, horary.queryMinute, horary.querySecond.toInt(),
                        horary.category.uppercase(Locale.US)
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
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = colors.textPrimary)
            }
            IconButton(onClick = onCopyActive) {
                Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.action_copy_markdown), tint = colors.textPrimary)
            }
            IconButton(onClick = { onToggleMenu(true) }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more_options), tint = colors.textPrimary)
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { onToggleMenu(false) }, modifier = Modifier.background(colors.background)) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.horary_menu_copy_western), color = colors.textPrimary, fontSize = 13.sp) },
                    onClick = { onToggleMenu(false); onCopyWestern() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.horary_menu_copy_prashna), color = colors.textPrimary, fontSize = 13.sp) },
                    onClick = { onToggleMenu(false); onCopyPrashna() }
                )
                HorizontalDivider(color = colors.border)
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.horary_menu_delete), color = colors.crimsonAlert, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
                    onClick = { onToggleMenu(false); onDelete() }
                )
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
private fun HoraryChartBody(
    horary: HoraryDto,
    western: WesternChartData,
    vedic: VedicChartData,
    selectedTab: Int,
    selectedWesternSubTab: Int,
    onSelectWesternSubTab: (Int) -> Unit,
    selectedPrashnaSubTab: Int,
    onSelectPrashnaSubTab: (Int) -> Unit
) {
    val colors = AstroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AstroPanelCard(title = "Query Statement", headerAction = { AstroStatusBadge(horary.category, colors.celestialBlue) }) {
            Text(horary.questionText, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (horary.resultNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(horary.resultNotes, color = colors.textSecondary, fontSize = 12.sp)
            }
        }

        if (selectedTab == 0) {
            HoraryWesternTab(western, selectedWesternSubTab, onSelectWesternSubTab)
        } else {
            HoraryPrashnaTab(vedic, selectedPrashnaSubTab, onSelectPrashnaSubTab)
        }
    }
}

@Composable
private fun HoraryWesternTab(
    w: WesternChartData,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit
) {
    val colors = AstroTheme.colors
    WesternChartWheel(data = w)
    CompactMetricGrid(
        items = listOf(
            MetricTileItem("ASC", formatLongitudeSignDeg(w.ascendant), "H1", colors.crimsonAlert),
            MetricTileItem("MC", formatLongitudeSignDeg(w.midheaven), "H10", colors.celestialBlue),
            MetricTileItem("DSC", formatLongitudeSignDeg((w.ascendant + 180.0) % 360.0), "H7"),
            MetricTileItem("IC", formatLongitudeSignDeg((w.midheaven + 180.0) % 360.0), "H4")
        ),
        columns = 4,
        tileHeight = 44.dp
    )
    AstroSubTabBar(tabs = listOf("Placements", "Aspects", "Traditional"), selectedIndex = selectedSubTab, onSelect = onSelectSubTab)
    when (selectedSubTab) {
        0 -> WesternPlacementsSubSection(w)
        1 -> WesternAspectsSubSection(w)
        2 -> if (w.traditional != null || w.hellenistic != null) {
            WesternTraditionalSection(data = w.traditional, hellenistic = w.hellenistic, isHorary = true)
        }
    }
}

@Composable
private fun HoraryPrashnaTab(
    v: VedicChartData,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit
) {
    VedicChartDiamond(data = v)
    AstroSubTabBar(tabs = listOf("Placements", "Panchanga & Padas", "Drishti"), selectedIndex = selectedSubTab, onSelect = onSelectSubTab)
    when (selectedSubTab) {
        0 -> VedicPlacementsTableCard(
            v = v,
            title = "Prashna Sidereal Placements",
            subtitle = "Prashna Lagna: ${vedicRasiCode(v.lagnaSign)} ${formatDegMin(v.lagnaSidereal % 30.0)}"
        )
        1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VedicPanchangaCard(v.panchanga, title = "Prashna Panchanga")
            VedicArudhaPadasCard(v.arudhaPadas, title = "Prashna Arudha Padas")
        }
        2 -> VedicDrishtiCard(v.drishti, title = "Prashna Graha Drishti", targetColumnHeader = "TARGET")
    }
}
