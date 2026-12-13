package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.ThemePack
import com.example.ui.ThemeBoxViewModel
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.IconStudioScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ThemeDetailScreen
import com.example.ui.theme.ThemeBoxTheme

object AppRoutes {
    const val ROUTE_DISCOVER = "discover"
    const val ROUTE_LIBRARY = "library"
    const val ROUTE_ICONS = "icons"
    const val ROUTE_STUDIO = "studio"
    const val ROUTE_DETAIL = "detail/{themeId}"

    fun detailRoute(themeId: String) = "detail/$themeId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(AppRoutes.ROUTE_DISCOVER, "Khám phá", Icons.Rounded.Explore, Icons.Outlined.Explore),
    TopTab(AppRoutes.ROUTE_LIBRARY, "Đã nhập", Icons.Rounded.FolderZip, Icons.Outlined.FolderZip),
    TopTab(AppRoutes.ROUTE_ICONS, "Biểu tượng", Icons.Rounded.Apps, Icons.Outlined.Apps),
    TopTab(AppRoutes.ROUTE_STUDIO, "Tạo theme", Icons.Rounded.Brush, Icons.Outlined.Brush)
)

class MainActivity : ComponentActivity() {

    private val viewModel: ThemeBoxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingUri(intent?.data)
        setContent {
            ThemeBoxTheme {
                ThemeBoxApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingUri(intent.data)
    }

    private fun handleIncomingUri(uri: Uri?) {
        if (uri != null) {
            viewModel.importExternalUri(uri)
        }
    }
}

@Composable
fun ThemeBoxApp(viewModel: ThemeBoxViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val themes by viewModel.themes.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val launcherApps by viewModel.launcherApps.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val pendingNavigateThemeId by viewModel.pendingNavigateThemeId.collectAsStateWithLifecycle()

    var pendingExportTheme by remember { mutableStateOf<ThemePack?>(null) }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importExternalUri(uri)
        }
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val themeToExport = pendingExportTheme
        pendingExportTheme = null
        if (uri != null && themeToExport != null) {
            viewModel.exportThemeToUri(themeToExport, uri)
        }
    }

    val launchExternalImport = {
        importDocumentLauncher.launch(
            arrayOf(
                "application/zip",
                "application/octet-stream",
                "application/vnd.android.package-archive",
                "application/json",
                "image/*",
                "*/*"
            )
        )
    }

    val launchExportTheme: (ThemePack) -> Unit = { theme ->
        pendingExportTheme = theme
        val fileSlug = theme.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifBlank { "themebox" }
        exportDocumentLauncher.launch("${fileSlug}.theme")
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(pendingNavigateThemeId) {
        val targetId = pendingNavigateThemeId
        if (!targetId.isNullOrBlank()) {
            navController.navigate(AppRoutes.detailRoute(targetId))
            viewModel.consumePendingNavigation()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topTabs.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.ROUTE_DISCOVER
                    ) {
                        composable(AppRoutes.ROUTE_DISCOVER) {
                            DiscoverScreen(
                                themes = themes,
                                activeTheme = activeTheme,
                                selectedCategory = selectedCategory,
                                resolveDrawable = viewModel::resolveBundledDrawableRes,
                                onSelectCategory = viewModel::selectCategory,
                                onImportExternalClick = launchExternalImport,
                                onExportSampleClick = launchExportTheme,
                                onPinWidgetClick = viewModel::pinClockWidget,
                                onThemeClick = { id ->
                                    navController.navigate(AppRoutes.detailRoute(id))
                                }
                            )
                        }

                        composable(AppRoutes.ROUTE_LIBRARY) {
                            LibraryScreen(
                                themes = themes,
                                resolveDrawable = viewModel::resolveBundledDrawableRes,
                                onImportExternalClick = launchExternalImport,
                                onExportThemeClick = launchExportTheme,
                                onThemeClick = { id ->
                                    navController.navigate(AppRoutes.detailRoute(id))
                                },
                                onDeleteTheme = viewModel::deleteTheme
                            )
                        }

                        composable(AppRoutes.ROUTE_ICONS) {
                            IconStudioScreen(
                                themes = themes,
                                activeTheme = activeTheme,
                                launcherApps = launcherApps,
                                loadCustomIcons = viewModel::loadCustomIcons,
                                onPinAppShortcut = viewModel::pinAppShortcut
                            )
                        }

                        composable(AppRoutes.ROUTE_STUDIO) {
                            StudioScreen(
                                onSaveTheme = viewModel::createCustomTheme
                            )
                        }

                        composable(
                            route = AppRoutes.ROUTE_DETAIL,
                            arguments = listOf(navArgument("themeId") { type = NavType.StringType })
                        ) { entry ->
                            val themeId = entry.arguments?.getString("themeId").orEmpty()
                            val theme by viewModel.observeTheme(themeId)
                                .collectAsStateWithLifecycle(initialValue = themes.firstOrNull { it.id == themeId })

                            ThemeDetailScreen(
                                theme = theme,
                                isBusy = isBusy,
                                resolveDrawable = viewModel::resolveBundledDrawableRes,
                                onBack = { navController.popBackStack() },
                                onInstallTheme = viewModel::installThemeToPhone,
                                onPinWidget = viewModel::pinClockWidget,
                                onGoToIconStudio = {
                                    navController.navigate(AppRoutes.ROUTE_ICONS) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onExportTheme = launchExportTheme,
                                onShareTheme = { pack ->
                                    viewModel.buildShareThemeIntent(pack) { shareIntent ->
                                        context.startActivity(shareIntent)
                                    }
                                },
                                onOpenSystemStyle = viewModel::openSystemStyle,
                                onShareMtzForThemes = viewModel::shareMtzForThemes,
                                onDeleteTheme = viewModel::deleteTheme
                            )
                        }
                    }
                }
            }
        }
    }
}
