package com.fortunenote.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.fortunenote.app.ui.components.AstroStatusBadge
import com.fortunenote.app.ui.components.TabularMonoStyle
import com.fortunenote.app.ui.theme.AstroTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (selectedTab == 0) onAddProfile() else onAddHorary() },
                containerColor = colors.accentPrimary,
                contentColor = colors.background,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        },
        containerColor = colors.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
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

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = colors.surface,
                contentColor = colors.accentPrimary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = stringResource(R.string.home_tab_profiles, profiles.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            style = TabularMonoStyle
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = stringResource(R.string.home_tab_horary, horaryQuestions.size),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            style = TabularMonoStyle
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                if (profiles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(if (searchQuery.isNotBlank()) R.string.home_empty_profiles_search else R.string.home_empty_profiles),
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(profiles, key = { it.id }) { profile ->
                            ProfileCard(profile = profile, onClick = { onProfileClick(profile.id) })
                        }
                    }
                }
            } else {
                if (horaryQuestions.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(if (searchQuery.isNotBlank()) R.string.home_empty_horary_search else R.string.home_empty_horary),
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(horaryQuestions, key = { it.id }) { horary ->
                            HoraryCard(horary = horary, onClick = { onHoraryClick(horary.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: ProfileDto,
    onClick: () -> Unit
) {
    val colors = AstroTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = profile.name,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AstroStatusBadge(
                    text = if (profile.gender == "male") "MALE" else "FEMALE",
                    color = if (profile.gender == "male") colors.celestialBlue else colors.textSecondary
                )
            }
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
}

@Composable
private fun HoraryCard(
    horary: HoraryDto,
    onClick: () -> Unit
) {
    val colors = AstroTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = horary.title,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AstroStatusBadge(
                    text = horary.category,
                    color = colors.celestialBlue
                )
            }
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
}
