package com.fortunenote.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fortunenote.app.ui.DataManagementViewModel
import com.fortunenote.app.ui.FortuneHomeUiState
import com.fortunenote.app.ui.FortuneViewModel
import com.fortunenote.app.ui.ProfileDetailViewModel
import com.fortunenote.app.ui.screens.DataManagementScreen
import com.fortunenote.app.ui.screens.HomeScreen
import com.fortunenote.app.ui.screens.HoraryDetailScreen
import com.fortunenote.app.ui.screens.HoraryEditScreen
import com.fortunenote.app.ui.screens.ProfileDetailScreen
import com.fortunenote.app.ui.screens.ProfileEditScreen
import com.fortunenote.app.ui.theme.FortuneNoteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = applicationContext.appContainer()

        setContent {
            FortuneNoteTheme {
                val vm: FortuneViewModel = viewModel(
                    factory = FortuneViewModel.factory(container.repository)
                )
                FortuneNavGraph(container, vm)
            }
        }
    }
}

@Composable
private fun FortuneNavGraph(container: AppContainer, vm: FortuneViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val homeState by vm.homeState.collectAsState()
    val showToast = { msg: String -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                profiles = homeState.displayedProfiles,
                horaryQuestions = homeState.displayedHorary,
                searchQuery = homeState.searchQuery,
                onProfileClick = { id -> navController.navigate("profile_detail/$id") },
                onHoraryClick = { id -> navController.navigate("horary_detail/$id") },
                onAddProfile = { navController.navigate("profile_edit") },
                onAddHorary = { navController.navigate("horary_edit") },
                onSearch = vm::updateSearchQuery,
                onNavigateToDataManagement = { navController.navigate("data_management") }
            )
        }

        composable("data_management") {
            val dataVm: DataManagementViewModel = viewModel(
                factory = DataManagementViewModel.factory(container.backup, container.backupFileGateway)
            )
            DataManagementScreen(
                profileCount = homeState.allProfiles.size,
                horaryCount = homeState.horaryList.size,
                viewModel = dataVm,
                onBack = { navController.popBackStack() },
                onDataRestored = {
                    vm.refreshAll()
                    navController.popBackStack()
                }
            )
        }

        composable(
            "profile_edit?id={id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            ProfileEditRoute(entry.arguments?.getString("id"), homeState, vm, navController, showToast)
        }

        composable(
            "profile_detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            val profile = homeState.allProfiles.find { it.id == id } ?: return@composable
            val detailVm: ProfileDetailViewModel = viewModel(
                key = "profile_detail_$id",
                factory = ProfileDetailViewModel.factory(container.profiles, container.chartErrorMessages)
            )
            val deleteErr = context.getString(R.string.err_profile_delete_failed)
            ProfileDetailScreen(
                profile = profile,
                profileRepository = container.profiles,
                detailViewModel = detailVm,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate("profile_edit?id=$id") },
                onDelete = { vm.deleteProfile(id, deleteErr, { navController.popBackStack() }, showToast) }
            )
        }

        composable(
            "horary_edit?id={id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            HoraryEditRoute(entry.arguments?.getString("id"), homeState, vm, navController, showToast)
        }

        composable(
            "horary_detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            HoraryDetailRoute(id, homeState, vm, navController, showToast)
        }
    }
}

@Composable
private fun ProfileEditRoute(
    editId: String?,
    homeState: FortuneHomeUiState,
    vm: FortuneViewModel,
    navController: NavHostController,
    showToast: (String) -> Unit
) {
    val context = LocalContext.current
    val existing = homeState.allProfiles.find { it.id == editId }
    val fallbackErr = context.getString(
        if (editId != null) R.string.err_profile_update_failed else R.string.err_profile_create_failed
    )
    ProfileEditScreen(
        initialProfile = existing,
        onBack = { navController.popBackStack() },
        onSave = { req -> vm.saveProfile(editId, req, fallbackErr, { navController.popBackStack() }, showToast) }
    )
}

@Composable
private fun HoraryEditRoute(
    editId: String?,
    homeState: FortuneHomeUiState,
    vm: FortuneViewModel,
    navController: NavHostController,
    showToast: (String) -> Unit
) {
    val context = LocalContext.current
    val existing = homeState.horaryList.find { it.id == editId }
    val fallbackErr = context.getString(
        if (editId != null) R.string.err_horary_update_failed else R.string.err_horary_create_failed
    )
    HoraryEditScreen(
        initialHorary = existing,
        profiles = homeState.allProfiles,
        onBack = { navController.popBackStack() },
        onSave = { req -> vm.saveHorary(editId, req, fallbackErr, { navController.popBackStack() }, showToast) }
    )
}

@Composable
private fun HoraryDetailRoute(
    id: String,
    homeState: FortuneHomeUiState,
    vm: FortuneViewModel,
    navController: NavHostController,
    showToast: (String) -> Unit
) {
    val context = LocalContext.current
    val horary = homeState.horaryList.find { it.id == id } ?: return
    val detailState by vm.horaryDetailState.collectAsState()
    val calcErr = context.getString(R.string.err_horary_calc_failed)
    val deleteErr = context.getString(R.string.err_horary_delete_failed)

    LaunchedEffect(id, horary.updatedAt) {
        vm.loadHoraryDetail(id, calcErr)
    }

    HoraryDetailScreen(
        horary = horary,
        state = detailState,
        onRetry = { vm.loadHoraryDetail(id, calcErr) },
        onBack = { navController.popBackStack() },
        onEdit = { navController.navigate("horary_edit?id=$id") },
        onDelete = { vm.deleteHorary(id, deleteErr, { navController.popBackStack() }, showToast) }
    )
}
