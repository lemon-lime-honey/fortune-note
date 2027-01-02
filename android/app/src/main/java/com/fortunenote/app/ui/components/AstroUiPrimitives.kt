package com.fortunenote.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.ui.theme.AstroColorPalette
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

val TabularMonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

val TabularSansStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontFeatureSettings = "tnum"
)

@Composable
fun AstroPanelCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AstroTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AstroPanelHeader(title = title, subtitle = subtitle, headerAction = headerAction)
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

@Composable
private fun AstroPanelHeader(
    title: String,
    subtitle: String?,
    headerAction: (@Composable () -> Unit)?
) {
    val colors = AstroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(Locale.US),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TabularSansStyle
                )
            }
        }
        if (headerAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            headerAction()
        }
    }
}

@Composable
fun AstroSubTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AstroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .background(colors.surface, RoundedCornerShape(6.dp))
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) colors.accentPrimary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label.uppercase(Locale.US),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                    color = if (selected) colors.background else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun <E : Enum<E>> AstroEnumSubTabBar(
    entries: List<E>,
    selected: E,
    labelOf: (E) -> String,
    onSelect: (E) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIdx = entries.indexOf(selected).coerceAtLeast(0)
    AstroSubTabBar(
        tabs = entries.map(labelOf),
        selectedIndex = selectedIdx,
        onSelect = { idx -> entries.getOrNull(idx)?.let(onSelect) },
        modifier = modifier
    )
}

@Composable
fun AstroActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val colors = AstroTheme.colors
    val bgColor = if (selected) colors.accentPrimary else colors.surface
    val borderColor = if (selected) colors.accentPrimary else colors.border
    val textColor = if (selected) colors.background else colors.textPrimary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            style = TabularMonoStyle,
            maxLines = 1
        )
    }
}

data class TableColSpec(
    val header: String,
    val weight: Float,
    val align: TextAlign = TextAlign.Start,
    val monospace: Boolean = false
)

data class TableCellData(
    val text: String,
    val color: Color = Color.Unspecified,
    val fontWeight: FontWeight = FontWeight.Normal,
    val badgeColor: Color? = null
)

@Composable
fun AstroTableHeader(
    columns: List<TableColSpec>,
    modifier: Modifier = Modifier
) {
    val colors = AstroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(colors.surface)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        columns.forEach { col ->
            Text(
                text = col.header.uppercase(Locale.US),
                modifier = Modifier.weight(col.weight),
                textAlign = col.align,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
    HorizontalDivider(color = colors.border, thickness = 1.dp)
}

@Composable
fun AstroTableRow(
    columns: List<TableColSpec>,
    cells: List<TableCellData>,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    striped: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val colors = AstroTheme.colors
    val bgColor = if (striped) colors.surface.copy(alpha = 0.45f) else colors.background
    val rowMod = modifier
        .fillMaxWidth()
        .height(height)
        .background(bgColor)
        .let { if (onClick != null) it.clickable { onClick() } else it }
        .padding(horizontal = 10.dp)

    Row(modifier = rowMod, verticalAlignment = Alignment.CenterVertically) {
        columns.forEachIndexed { idx, col ->
            val cell = cells.getOrNull(idx) ?: TableCellData("")
            AstroTableCellBox(col = col, cell = cell, modifier = Modifier.weight(col.weight))
        }
    }
    HorizontalDivider(color = colors.border.copy(alpha = 0.5f), thickness = 0.5.dp)
}

@Composable
private fun AstroTableCellBox(
    col: TableColSpec,
    cell: TableCellData,
    modifier: Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = when (col.align) {
            TextAlign.End -> Alignment.CenterEnd
            TextAlign.Center -> Alignment.Center
            else -> Alignment.CenterStart
        }
    ) {
        if (cell.badgeColor != null && cell.text.isNotEmpty()) {
            AstroStatusBadge(
                text = cell.text,
                color = cell.badgeColor,
                monospace = col.monospace,
                preserveCase = true
            )
        } else {
            val resolvedColor = if (cell.color != Color.Unspecified) cell.color else AstroTheme.colors.textPrimary
            Text(
                text = cell.text,
                textAlign = col.align,
                fontSize = 12.sp,
                fontWeight = cell.fontWeight,
                color = resolvedColor,
                style = if (col.monospace) TabularMonoStyle else TabularSansStyle,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class MetricTileItem(
    val tag: String,
    val primary: String,
    val secondary: String = "",
    val highlightColor: Color? = null
)

@Composable
fun CompactMetricGrid(
    items: List<MetricTileItem>,
    columns: Int = 4,
    modifier: Modifier = Modifier,
    tileHeight: Dp = 48.dp
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until columns) {
                    val item = rowItems.getOrNull(i)
                    if (item != null) {
                        MetricTileBox(item = item, tileHeight = tileHeight, modifier = Modifier.weight(1f))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTileBox(
    item: MetricTileItem,
    tileHeight: Dp,
    modifier: Modifier
) {
    val colors = AstroTheme.colors
    val borderCol = item.highlightColor?.copy(alpha = 0.45f) ?: colors.border
    val bgCol = item.highlightColor?.copy(alpha = 0.05f) ?: colors.surface.copy(alpha = 0.55f)
    Column(
        modifier = modifier
            .height(tileHeight)
            .background(bgCol, RoundedCornerShape(6.dp))
            .border(1.dp, borderCol, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.tag,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = item.highlightColor ?: colors.textSecondary,
                style = TabularMonoStyle,
                maxLines = 1
            )
            if (item.secondary.isNotEmpty()) {
                Text(
                    text = item.secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    style = TabularMonoStyle,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            style = TabularMonoStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AstroStatusBadge(
    text: String,
    color: Color,
    fontSize: TextUnit = 10.sp,
    monospace: Boolean = true,
    preserveCase: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = if (preserveCase) text else text.uppercase(Locale.US),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = color,
            style = if (monospace) TabularMonoStyle else TabularSansStyle,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

fun retrogradeStateCell(
    isRetrograde: Boolean,
    colors: AstroColorPalette
): TableCellData = TableCellData(
    text = if (isRetrograde) "RETRO" else "DIR",
    color = if (isRetrograde) colors.crimsonAlert else colors.textSecondary,
    badgeColor = if (isRetrograde) colors.crimsonAlert else null
)

@Composable
fun <E : Enum<E>> AstroDomainTabRow(
    entries: List<E>,
    selected: E,
    labelOf: (E) -> String,
    onSelect: (E) -> Unit,
    monospace: Boolean = false
) {
    val colors = AstroTheme.colors
    TabRow(
        selectedTabIndex = selected.ordinal,
        containerColor = colors.surface,
        contentColor = colors.accentPrimary
    ) {
        entries.forEach { tab ->
            Tab(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                text = {
                    Text(
                        text = labelOf(tab),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        style = if (monospace) TabularMonoStyle else TabularSansStyle
                    )
                }
            )
        }
    }
}

@Composable
fun AstroTableDetailDrawer(
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    verticalSpacing: Dp = 3.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = AstroTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
    HorizontalDivider(color = colors.border, thickness = 0.5.dp)
}

@Composable
fun WesternAnglesGrid(
    ascendant: Double,
    midheaven: Double,
    mcHouseTag: String = "H10"
) {
    val colors = AstroTheme.colors
    CompactMetricGrid(
        items = listOf(
            MetricTileItem("ASC", formatLongitudeSignDeg(ascendant), "H1", colors.crimsonAlert),
            MetricTileItem("MC", formatLongitudeSignDeg(midheaven), mcHouseTag, colors.celestialBlue),
            MetricTileItem("DSC", formatLongitudeSignDeg((ascendant + 180.0) % 360.0), "H7"),
            MetricTileItem("IC", formatLongitudeSignDeg((midheaven + 180.0) % 360.0), "H4")
        ),
        columns = 4,
        tileHeight = 44.dp
    )
}
