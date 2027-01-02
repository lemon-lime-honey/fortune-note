package com.fortunenote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.VedicChartData
import com.fortunenote.app.data.WesternChartData
import com.fortunenote.app.ui.HoraryDetailUiState
import com.fortunenote.app.ui.HoraryDomainTab
import com.fortunenote.app.ui.HoraryPrashnaSubTab
import com.fortunenote.app.ui.HoraryWesternSubTab
import com.fortunenote.app.ui.components.AstroDetailTopBar
import com.fortunenote.app.ui.components.AstroDomainTabRow
import com.fortunenote.app.ui.components.AstroEnumSubTabBar
import com.fortunenote.app.ui.components.AstroPanelCard
import com.fortunenote.app.ui.components.AstroStatusBadge
import com.fortunenote.app.ui.components.DomainErrorCard
import com.fortunenote.app.ui.components.LoadingStateBox
import com.fortunenote.app.ui.components.VedicArudhaPadasCard
import com.fortunenote.app.ui.components.VedicChartDiamond
import com.fortunenote.app.ui.components.VedicDrishtiCard
import com.fortunenote.app.ui.components.VedicPanchangaCard
import com.fortunenote.app.ui.components.VedicPlacementsTableCard
import com.fortunenote.app.ui.components.WesternAnglesGrid
import com.fortunenote.app.ui.components.WesternChartWheel
import com.fortunenote.app.ui.components.WesternTraditionalSection
import com.fortunenote.app.ui.components.copyTextToClipboard
import com.fortunenote.app.ui.components.formatEventTimestamp
import com.fortunenote.app.ui.components.formatVedicLagnaSummary
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

private class HoraryTabNavState(
    domainTab: MutableState<HoraryDomainTab>,
    westernSubTab: MutableState<HoraryWesternSubTab>,
    prashnaSubTab: MutableState<HoraryPrashnaSubTab>
) {
    var selectedTab by domainTab
    var selectedWesternSubTab by westernSubTab
    var selectedPrashnaSubTab by prashnaSubTab
}

@Composable
private fun rememberHoraryTabNavState(): HoraryTabNavState {
    val domainTab = rememberSaveable { mutableStateOf(HoraryDomainTab.WESTERN) }
    val westernSubTab = rememberSaveable { mutableStateOf(HoraryWesternSubTab.PLACEMENTS) }
    val prashnaSubTab = rememberSaveable { mutableStateOf(HoraryPrashnaSubTab.PLACEMENTS) }
    return remember(domainTab, westernSubTab, prashnaSubTab) {
        HoraryTabNavState(domainTab, westernSubTab, prashnaSubTab)
    }
}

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
    val tabs = rememberHoraryTabNavState()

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
                onBack = onBack,
                onEdit = onEdit,
                onCopyActive = { if (tabs.selectedTab == HoraryDomainTab.WESTERN) copyWestern() else copyPrashna() },
                onCopyWestern = copyWestern,
                onCopyPrashna = copyPrashna,
                onDelete = onDelete
            )
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AstroDomainTabRow(
                entries = HoraryDomainTab.entries,
                selected = tabs.selectedTab,
                labelOf = { it.tabTitle },
                onSelect = { tabs.selectedTab = it }
            )
            when {
                state.isLoading -> LoadingStateBox()
                state.errorMessage != null -> Box(modifier = Modifier.padding(14.dp)) {
                    DomainErrorCard(message = state.errorMessage, onRetry = onRetry)
                }
                state.western != null && state.vedic != null -> HoraryChartBody(
                    horary = horary,
                    western = state.western,
                    vedic = state.vedic,
                    tabs = tabs
                )
            }
        }
    }
}

@Composable
private fun HoraryDetailTopBar(
    horary: HoraryDto,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCopyActive: () -> Unit,
    onCopyWestern: () -> Unit,
    onCopyPrashna: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    val ts = formatEventTimestamp(
        horary.queryYear,
        horary.queryMonth,
        horary.queryDay,
        horary.queryHour,
        horary.queryMinute,
        horary.querySecond
    )
    AstroDetailTopBar(
        title = horary.title,
        subtitle = "$ts · ${horary.category.uppercase(Locale.US)}",
        onBack = onBack
    ) {
        IconButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit), tint = colors.textPrimary)
        }
        IconButton(onClick = onCopyActive) {
            Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.action_copy_markdown), tint = colors.textPrimary)
        }
        IconButton(onClick = { showMenu = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more_options), tint = colors.textPrimary)
        }
        HoraryOverflowMenu(
            expanded = showMenu,
            onDismiss = { showMenu = false },
            onCopyWestern = onCopyWestern,
            onCopyPrashna = onCopyPrashna,
            onDelete = onDelete
        )
    }
}

@Composable
private fun HoraryOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onCopyWestern: () -> Unit,
    onCopyPrashna: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = AstroTheme.colors
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, modifier = Modifier.background(colors.background)) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.horary_menu_copy_western), color = colors.textPrimary, fontSize = 13.sp) },
            onClick = { onDismiss(); onCopyWestern() }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.horary_menu_copy_prashna), color = colors.textPrimary, fontSize = 13.sp) },
            onClick = { onDismiss(); onCopyPrashna() }
        )
        HorizontalDivider(color = colors.border)
        DropdownMenuItem(
            text = { Text(stringResource(R.string.horary_menu_delete), color = colors.crimsonAlert, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
            onClick = { onDismiss(); onDelete() }
        )
    }
}

@Composable
private fun HoraryChartBody(
    horary: HoraryDto,
    western: WesternChartData,
    vedic: VedicChartData,
    tabs: HoraryTabNavState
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

        when (tabs.selectedTab) {
            HoraryDomainTab.WESTERN -> HoraryWesternTab(western, tabs.selectedWesternSubTab) { tabs.selectedWesternSubTab = it }
            HoraryDomainTab.PRASHNA -> HoraryPrashnaTab(vedic, tabs.selectedPrashnaSubTab) { tabs.selectedPrashnaSubTab = it }
        }
    }
}

@Composable
private fun HoraryWesternTab(
    w: WesternChartData,
    selectedSubTab: HoraryWesternSubTab,
    onSelectSubTab: (HoraryWesternSubTab) -> Unit
) {
    WesternChartWheel(data = w)
    WesternAnglesGrid(ascendant = w.ascendant, midheaven = w.midheaven)
    AstroEnumSubTabBar(
        entries = HoraryWesternSubTab.entries,
        selected = selectedSubTab,
        labelOf = { it.label },
        onSelect = onSelectSubTab
    )
    when (selectedSubTab) {
        HoraryWesternSubTab.PLACEMENTS -> WesternPlacementsSubSection(w)
        HoraryWesternSubTab.ASPECTS -> WesternAspectsSubSection(w)
        HoraryWesternSubTab.TRADITIONAL -> if (w.traditional != null || w.hellenistic != null) {
            WesternTraditionalSection(data = w.traditional, hellenistic = w.hellenistic, isHorary = true)
        }
    }
}

@Composable
private fun HoraryPrashnaTab(
    v: VedicChartData,
    selectedSubTab: HoraryPrashnaSubTab,
    onSelectSubTab: (HoraryPrashnaSubTab) -> Unit
) {
    VedicChartDiamond(data = v)
    AstroEnumSubTabBar(
        entries = HoraryPrashnaSubTab.entries,
        selected = selectedSubTab,
        labelOf = { it.label },
        onSelect = onSelectSubTab
    )
    when (selectedSubTab) {
        HoraryPrashnaSubTab.PLACEMENTS -> VedicPlacementsTableCard(
            v = v,
            title = "Prashna Sidereal Placements",
            subtitle = "Prashna Lagna: ${formatVedicLagnaSummary(v.lagnaSign, v.lagnaSidereal)}"
        )
        HoraryPrashnaSubTab.PANCHANGA_PADAS -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VedicPanchangaCard(v.panchanga, title = "Prashna Panchanga")
            VedicArudhaPadasCard(v.arudhaPadas, title = "Prashna Arudha Padas")
        }
        HoraryPrashnaSubTab.DRISHTI -> VedicDrishtiCard(v.drishti, title = "Prashna Graha Drishti", targetColumnHeader = "TARGET")
    }
}
