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
import com.fortunenote.app.ui.HoraryDetailViewModel
import com.fortunenote.app.ui.ProfileDetailViewModel
import com.fortunenote.app.ui.screens.DataManagementScreen
import com.fortunenote.app.ui.screens.HomeScreen
import com.fortunenote.app.ui.screens.HomeScreenActions
import com.fortunenote.app.ui.screens.HoraryDetailScreen
import com.fortunenote.app.ui.screens.HoraryEditScreen
import com.fortunenote.app.ui.screens.ProfileDetailScreen
import com.fortunenote.app.ui.screens.ProfileEditScreen
import com.fortunenote.app.ui.theme.FortuneNoteTheme

private object AppRoutes {
    const val HOME = "home"
    const val DATA_MANAGEMENT = "data_management"
    const val PROFILE_EDIT_PATTERN = "profile_edit?id={id}"
    const val PROFILE_DETAIL_PATTERN = "profile_detail/{id}"
    const val HORARY_EDIT_PATTERN = "horary_edit?id={id}"
    const val HORARY_DETAIL_PATTERN = "horary_detail/{id}"

    fun profileEdit(id: String? = null): String =
        if (id == null) "profile_edit" else "profile_edit?id=$id"

    fun profileDetail(id: String): String = "profile_detail/$id"

    fun horaryEdit(id: String? = null): String =
        if (id == null) "horary_edit" else "horary_edit?id=$id"

    fun horaryDetail(id: String): String = "horary_detail/$id"
}

private class NavGraphContext(
    val container: AppContainer,
    val vm: FortuneViewModel,
    val navController: NavHostController,
    val showToast: (String) -> Unit
)

private fun optionalIdNavArgs() = listOf(
    navArgument("id") {
        type = NavType.StringType
        nullable = true
        defaultValue = null
    }
)

private fun requiredIdNavArgs() = listOf(
    navArgument("id") { type = NavType.StringType }
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = applicationContext.appContainer()

        setContent {
            FortuneNoteTheme {
                val vm: FortuneViewModel = viewModel(
                    factory = FortuneViewModel.factory(container.profileCrud, container.horaryCrud)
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
    val nav = NavGraphContext(
        container = container,
        vm = vm,
        navController = navController,
        showToast = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() }
    )

    NavHost(navController = navController, startDestination = AppRoutes.HOME) {
        composable(AppRoutes.HOME) {
            HomeScreen(
                profiles = homeState.displayedProfiles,
                horaryQuestions = homeState.displayedHorary,
                searchQuery = homeState.searchQuery,
                actions = HomeScreenActions(
                    onProfileClick = { id -> navController.navigate(AppRoutes.profileDetail(id)) },
                    onHoraryClick = { id -> navController.navigate(AppRoutes.horaryDetail(id)) },
                    onAddProfile = { navController.navigate(AppRoutes.profileEdit()) },
                    onAddHorary = { navController.navigate(AppRoutes.horaryEdit()) },
                    onSearch = vm::updateSearchQuery,
                    onNavigateToDataManagement = { navController.navigate(AppRoutes.DATA_MANAGEMENT) }
                )
            )
        }
        composable(AppRoutes.DATA_MANAGEMENT) {
            DataManagementRoute(nav = nav, homeState = homeState)
        }
        composable(AppRoutes.PROFILE_EDIT_PATTERN, arguments = optionalIdNavArgs()) { entry ->
            ProfileEditRoute(editId = entry.arguments?.getString("id"), nav = nav, homeState = homeState)
        }
        composable(AppRoutes.PROFILE_DETAIL_PATTERN, arguments = requiredIdNavArgs()) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            ProfileDetailRoute(id = id, nav = nav, homeState = homeState)
        }
        composable(AppRoutes.HORARY_EDIT_PATTERN, arguments = optionalIdNavArgs()) { entry ->
            HoraryEditRoute(editId = entry.arguments?.getString("id"), nav = nav, homeState = homeState)
        }
        composable(AppRoutes.HORARY_DETAIL_PATTERN, arguments = requiredIdNavArgs()) { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            HoraryDetailRoute(id = id, nav = nav, homeState = homeState)
        }
    }
}

@Composable
private fun DataManagementRoute(nav: NavGraphContext, homeState: FortuneHomeUiState) {
    val dataVm: DataManagementViewModel = viewModel(
        factory = DataManagementViewModel.factory(
            backupDataSource = nav.container.backup,
            fileGateway = nav.container.backupFileGateway,
            messages = nav.container.backupUiMessages
        )
    )
    DataManagementScreen(
        profileCount = homeState.allProfiles.size,
        horaryCount = homeState.horaryList.size,
        viewModel = dataVm,
        onBack = { nav.navController.popBackStack() },
        onDataRestored = {
            nav.vm.refreshAll(onComplete = { nav.navController.popBackStack() })
        }
    )
}

@Composable
private fun ProfileDetailRoute(
    id: String,
    nav: NavGraphContext,
    homeState: FortuneHomeUiState
) {
    val context = LocalContext.current
    val profile = homeState.allProfiles.find { it.id == id } ?: return
    val detailVm: ProfileDetailViewModel = viewModel(
        key = "profile_detail_$id",
        factory = ProfileDetailViewModel.factory(
            calculationSource = nav.container.profileCalculation,
            markdownExporter = nav.container.profileMarkdownExport,
            errorMessages = nav.container.chartErrorMessages
        )
    )
    val deleteErr = context.getString(R.string.err_profile_delete_failed)
    ProfileDetailScreen(
        profile = profile,
        detailViewModel = detailVm,
        onBack = { nav.navController.popBackStack() },
        onEdit = { nav.navController.navigate(AppRoutes.profileEdit(id)) },
        onDelete = { nav.vm.deleteProfile(id, deleteErr, { nav.navController.popBackStack() }, nav.showToast) }
    )
}

@Composable
private fun ProfileEditRoute(
    editId: String?,
    nav: NavGraphContext,
    homeState: FortuneHomeUiState
) {
    val context = LocalContext.current
    val existing = homeState.allProfiles.find { it.id == editId }
    val fallbackErr = context.getString(
        if (editId != null) R.string.err_profile_update_failed else R.string.err_profile_create_failed
    )
    ProfileEditScreen(
        initialProfile = existing,
        locationSearcher = nav.container.locationSearcher,
        onBack = { nav.navController.popBackStack() },
        onSave = { req -> nav.vm.saveProfile(editId, req, fallbackErr, { nav.navController.popBackStack() }, nav.showToast) }
    )
}

@Composable
private fun HoraryEditRoute(
    editId: String?,
    nav: NavGraphContext,
    homeState: FortuneHomeUiState
) {
    val context = LocalContext.current
    val existing = homeState.horaryList.find { it.id == editId }
    val fallbackErr = context.getString(
        if (editId != null) R.string.err_horary_update_failed else R.string.err_horary_create_failed
    )
    HoraryEditScreen(
        initialHorary = existing,
        profiles = homeState.allProfiles,
        locationSearcher = nav.container.locationSearcher,
        onBack = { nav.navController.popBackStack() },
        onSave = { req -> nav.vm.saveHorary(editId, req, fallbackErr, { nav.navController.popBackStack() }, nav.showToast) }
    )
}

@Composable
private fun HoraryDetailRoute(
    id: String,
    nav: NavGraphContext,
    homeState: FortuneHomeUiState
) {
    val context = LocalContext.current
    val horary = homeState.horaryList.find { it.id == id } ?: return
    val detailVm: HoraryDetailViewModel = viewModel(
        key = "horary_detail_$id",
        factory = HoraryDetailViewModel.factory(nav.container.horaryCalculation)
    )
    val detailState by detailVm.state.collectAsState()
    val calcErr = context.getString(R.string.err_horary_calc_failed)
    val deleteErr = context.getString(R.string.err_horary_delete_failed)

    LaunchedEffect(id, horary.updatedAt) {
        detailVm.bindHorary(id, horary.updatedAt, calcErr)
    }

    HoraryDetailScreen(
        horary = horary,
        state = detailState,
        onRetry = { detailVm.retry(calcErr) },
        onBack = { nav.navController.popBackStack() },
        onEdit = { nav.navController.navigate(AppRoutes.horaryEdit(id)) },
        onDelete = { nav.vm.deleteHorary(id, deleteErr, { nav.navController.popBackStack() }, nav.showToast) }
    )
}
