package com.fortunenote.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.HoraryDto
import com.fortunenote.app.data.ProfileDto
import com.fortunenote.app.ui.HomeSectionTab
import com.fortunenote.app.ui.components.AstroRecordCardShell
import com.fortunenote.app.ui.components.AstroRecordListPane
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

@Composable
fun HomeScreen(
    profiles: List<ProfileDto>,
    horaryQuestions: List<HoraryDto>,
    searchQuery: String,
    onProfileClick: (String) -> Unit,
    onHoraryClick: (String) -> Unit,
    onAddProfile: () -> Unit,
    onAddHorary: () -> Unit,
    onSearch: (String) -> Unit,
    onNavigateToDataManagement: () -> Unit
) {
    val colors = AstroTheme.colors
    var selectedTab by rememberSaveable { mutableStateOf(HomeSectionTab.PROFILES) }

    Scaffold(
        topBar = { HomeTopBar(onNavigateToDataManagement = onNavigateToDataManagement) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        HomeSectionTab.PROFILES -> onAddProfile()
                        HomeSectionTab.HORARY -> onAddHorary()
                    }
                },
                containerColor = colors.accentPrimary,
                contentColor = colors.background,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        },
        containerColor = colors.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            HomeSearchField(searchQuery = searchQuery, onSearch = onSearch)
            HomeSectionTabRow(
                selectedTab = selectedTab,
                profileCount = profiles.size,
                horaryCount = horaryQuestions.size,
                onSelect = { selectedTab = it }
            )
            when (selectedTab) {
                HomeSectionTab.PROFILES -> AstroRecordListPane(
                    items = profiles,
                    searchQuery = searchQuery,
                    emptyResId = R.string.home_empty_profiles,
                    emptySearchResId = R.string.home_empty_profiles_search,
                    keyOf = { it.id }
                ) { profile ->
                    ProfileCard(profile = profile, onClick = { onProfileClick(profile.id) })
                }
                HomeSectionTab.HORARY -> AstroRecordListPane(
                    items = horaryQuestions,
                    searchQuery = searchQuery,
                    emptyResId = R.string.home_empty_horary,
                    emptySearchResId = R.string.home_empty_horary_search,
                    keyOf = { it.id }
                ) { horary ->
                    HoraryCard(horary = horary, onClick = { onHoraryClick(horary.id) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(onNavigateToDataManagement: () -> Unit) {
    val colors = AstroTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.home_title),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 0.8.sp,
                color = colors.textPrimary,
                style = TabularMonoStyle
            )
        },
        actions = {
            IconButton(onClick = onNavigateToDataManagement) {
                Icon(Icons.Default.Storage, contentDescription = stringResource(R.string.data_mgmt_title), tint = colors.textPrimary)
            }
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.action_more_options), tint = colors.textPrimary)
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(colors.background)
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.home_backup_restore), color = colors.textPrimary, fontSize = 13.sp) },
                    onClick = {
                        showMenu = false
                        onNavigateToDataManagement()
                    }
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.background,
            titleContentColor = colors.textPrimary
        )
    )
}

@Composable
private fun HomeSearchField(searchQuery: String, onSearch: (String) -> Unit) {
    val colors = AstroTheme.colors
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearch,
        placeholder = { Text(stringResource(R.string.home_search_hint), color = colors.textSecondary, fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearch("") }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close), tint = colors.textSecondary)
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accentPrimary,
            unfocusedBorderColor = colors.border,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary
        )
    )
}

@Composable
private fun HomeSectionTabRow(
    selectedTab: HomeSectionTab,
    profileCount: Int,
    horaryCount: Int,
    onSelect: (HomeSectionTab) -> Unit
) {
    val colors = AstroTheme.colors
    val tabs = listOf(
        HomeSectionTab.PROFILES to stringResource(R.string.home_tab_profiles, profileCount),
        HomeSectionTab.HORARY to stringResource(R.string.home_tab_horary, horaryCount)
    )
    TabRow(
        selectedTabIndex = selectedTab.ordinal,
        containerColor = colors.surface,
        contentColor = colors.accentPrimary
    ) {
        tabs.forEach { (tab, label) ->
            Tab(
                selected = selectedTab == tab,
                onClick = { onSelect(tab) },
                text = {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        style = TabularMonoStyle
                    )
                }
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileDto,
    onClick: () -> Unit
) {
    val colors = AstroTheme.colors
    val isMale = profile.gender == "male"
    AstroRecordCardShell(
        title = profile.name,
        badgeText = if (isMale) "MALE" else "FEMALE",
        badgeColor = if (isMale) colors.celestialBlue else colors.textSecondary,
        onClick = onClick
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(
                    Locale.US,
                    "%04d-%02d-%02d %02d:%02d:%02d",
                    profile.birthYear,
                    profile.birthMonth,
                    profile.birthDay,
                    profile.birthHour,
                    profile.birthMinute,
                    profile.birthSecond.toInt()
                ),
                color = colors.textSecondary,
                fontSize = 12.sp,
                style = TabularMonoStyle
            )
            Text(
                text = profile.timezoneId,
                color = colors.textSecondary,
                fontSize = 11.sp,
                style = TabularMonoStyle,
                maxLines = 1
            )
        }
        if (profile.notes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = profile.notes,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HoraryCard(
    horary: HoraryDto,
    onClick: () -> Unit
) {
    val colors = AstroTheme.colors
    AstroRecordCardShell(
        title = horary.title,
        badgeText = horary.category,
        badgeColor = colors.celestialBlue,
        onClick = onClick
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = String.format(
                Locale.US,
                "%04d-%02d-%02d %02d:%02d:%02d · %s",
                horary.queryYear,
                horary.queryMonth,
                horary.queryDay,
                horary.queryHour,
                horary.queryMinute,
                horary.querySecond.toInt(),
                horary.timezoneId
            ),
            color = colors.textSecondary,
            fontSize = 12.sp,
            style = TabularMonoStyle,
            maxLines = 1
        )
        if (horary.questionText.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = horary.questionText,
                color = colors.textPrimary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (horary.resultNotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = horary.resultNotes,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
