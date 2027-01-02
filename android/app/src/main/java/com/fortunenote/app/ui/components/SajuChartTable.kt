package com.fortunenote.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.PillarData
import com.fortunenote.app.data.SajuChartData
import com.fortunenote.app.ui.theme.AstroTheme

@Composable
fun SajuChartTable(
    chart: SajuChartData,
    modifier: Modifier = Modifier
) {
    val colors = AstroTheme.colors
    val directionLabel = stringResource(
        if (chart.isForwardDaeun) R.string.saju_direction_forward else R.string.saju_direction_backward
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AstroPanelCard(
            title = stringResource(R.string.saju_four_pillars_title),
            contentPadding = PaddingValues(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PillarBox(stringResource(R.string.saju_pillar_hour), chart.hourPillar, Modifier.weight(1f))
                PillarBox(stringResource(R.string.saju_pillar_day), chart.dayPillar, Modifier.weight(1f))
                PillarBox(stringResource(R.string.saju_pillar_month), chart.monthPillar, Modifier.weight(1f))
                PillarBox(stringResource(R.string.saju_pillar_year), chart.yearPillar, Modifier.weight(1f))
            }
        }

        AstroPanelCard(
            title = stringResource(R.string.saju_major_cycles_fmt, directionLabel),
            headerAction = {
                AstroStatusBadge(
                    text = "DAEUN ${chart.daeunNumber}",
                    color = colors.celestialBlue
                )
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                chart.daeunPeriods.forEach { period ->
                    DaeunPeriodBox(
                        startAge = period.startAge,
                        hanja = period.pillar.hanja,
                        korean = period.pillar.korean
                    )
                }
            }
        }
    }
}

@Composable
private fun DaeunPeriodBox(
    startAge: Int,
    hanja: String,
    korean: String
) {
    val colors = AstroTheme.colors
    Column(
        modifier = Modifier
            .width(56.dp)
            .background(colors.surface, RoundedCornerShape(6.dp))
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$startAge",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.celestialBlue,
            style = TabularMonoStyle,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = hanja,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = korean,
            fontSize = 11.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PillarBox(
    label: String,
    pillar: PillarData,
    modifier: Modifier = Modifier
) {
    val colors = AstroTheme.colors
    Column(
        modifier = modifier
            .background(colors.surface, RoundedCornerShape(6.dp))
            .border(1.dp, colors.border, RoundedCornerShape(6.dp))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
            style = TabularMonoStyle,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = pillar.stemHanja,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = pillar.stemKorean,
            fontSize = 11.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        HorizontalDivider(
            color = colors.border,
            thickness = 0.5.dp,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 10.dp)
        )
        Text(
            text = pillar.branchHanja,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = pillar.branchKorean,
            fontSize = 11.sp,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
    }
}
