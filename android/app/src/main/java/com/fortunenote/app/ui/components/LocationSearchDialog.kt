package com.fortunenote.app.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fortunenote.app.R
import com.fortunenote.app.data.CachedLocation
import com.fortunenote.app.data.LocationSearchRepository
import com.fortunenote.app.ui.theme.AstroTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LocationSearchDialog(
    searchRepository: LocationSearchRepository,
    onLocationSelected: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = AstroTheme.colors
    val keyboardController = LocalSoftwareKeyboardController.current
    val dialogScope = rememberCoroutineScope()
    val directCoordTemplate = stringResource(R.string.location_direct_coord_fmt)

    var query by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var locations by remember { mutableStateOf(emptyList<CachedLocation>()) }
    var searchSeq by remember { mutableIntStateOf(0) }
    var activeOnlineJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(query) {
        searchSeq += 1
        activeOnlineJob?.cancel()
        isSearching = false
        val local = withContext(Dispatchers.IO) { searchRepository.searchLocal(query, directCoordTemplate) }
        currentCoroutineContext().ensureActive()
        locations = local
    }

    fun executeOnlineSearch() {
        if (query.isBlank() || isSearching) return
        keyboardController?.hide()
        val requestSeq = ++searchSeq
        val searchTarget = query
        isSearching = true
        activeOnlineJob?.cancel()
        activeOnlineJob = dialogScope.launch {
            val onlineResult = searchRepository.searchOnline(searchTarget, directCoordTemplate)
            val localResults = withContext(Dispatchers.IO) {
                searchRepository.searchLocal(searchTarget, directCoordTemplate)
            }
            currentCoroutineContext().ensureActive()
            if (requestSeq != searchSeq) return@launch
            onlineResult
                .onSuccess { fetched ->
                    locations = searchRepository.mergeLocations(fetched, localResults)
                    if (fetched.isEmpty() && locations.isEmpty()) {
                        Toast.makeText(context, context.getString(R.string.location_search_no_results), Toast.LENGTH_SHORT).show()
                    }
                }
                .onFailure {
                    locations = localResults
                    Toast.makeText(context, context.getString(R.string.location_search_failed), Toast.LENGTH_SHORT).show()
                }
            isSearching = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = { Text(stringResource(R.string.location_btn_search), color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LocationSearchField(
                    query = query,
                    isSearching = isSearching,
                    onQueryChange = { query = it },
                    onClear = { query = "" },
                    onSearch = ::executeOnlineSearch
                )
                Spacer(modifier = Modifier.height(12.dp))
                LocationResultsList(
                    locations = locations,
                    isSearching = isSearching,
                    onSelect = { loc ->
                        onLocationSelected(loc.latitude, loc.longitude)
                        Toast.makeText(context, context.getString(R.string.location_applied_fmt, loc.displayName), Toast.LENGTH_SHORT).show()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close), color = colors.textPrimary) }
        }
    )
}

@Composable
private fun LocationSearchField(
    query: String,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSearch: () -> Unit
) {
    val colors = AstroTheme.colors
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.location_search_placeholder), fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.textSecondary) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty() && !isSearching) {
                    IconButton(onClick = onClear, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close), tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                if (isSearching) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 12.dp).size(20.dp),
                        color = colors.celestialBlue,
                        strokeWidth = 2.dp
                    )
                } else if (query.isNotBlank()) {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.location_btn_search), tint = colors.accentPrimary)
                    }
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
private fun LocationResultsList(
    locations: List<CachedLocation>,
    isSearching: Boolean,
    onSelect: (CachedLocation) -> Unit
) {
    val colors = AstroTheme.colors
    if (locations.isEmpty() && !isSearching) {
        Box(
            modifier = Modifier.fillMaxWidth().height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.location_search_empty),
                color = colors.textSecondary,
                fontSize = 13.sp
            )
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp)) {
        items(locations) { loc ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(loc) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                Text(text = loc.displayName, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.location_current_fmt, loc.latitude, loc.longitude),
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            }
            HorizontalDivider(color = colors.border)
        }
    }
}
