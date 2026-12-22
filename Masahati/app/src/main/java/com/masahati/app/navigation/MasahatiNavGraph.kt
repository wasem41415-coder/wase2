package com.masahati.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.masahati.app.AppContainer
import com.masahati.app.ui.screens.ArchiveScreen
import com.masahati.app.ui.screens.EditorScreen
import com.masahati.app.ui.screens.FolderDetailScreen
import com.masahati.app.ui.screens.FoldersScreen
import com.masahati.app.ui.screens.HomeScreen
import com.masahati.app.ui.screens.NoteDetailScreen
import com.masahati.app.ui.screens.RecentScreen
import com.masahati.app.ui.screens.SearchScreen
import com.masahati.app.ui.screens.SettingsScreen
import com.masahati.app.ui.screens.StatsScreen
import com.masahati.app.ui.screens.TasksScreen
import com.masahati.app.ui.screens.ThemesScreen
import com.masahati.app.ui.screens.TrashScreen
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.launch

// ---------- Typed routes ----------
@kotlinx.serialization.Serializable object HomeRoute
@kotlinx.serialization.Serializable object SearchRoute
@kotlinx.serialization.Serializable object FoldersRoute
@kotlinx.serialization.Serializable data class FolderDetailRoute(val folderId: String)
@kotlinx.serialization.Serializable object RecentRoute
@kotlinx.serialization.Serializable object ArchiveRoute
@kotlinx.serialization.Serializable object TrashRoute
@kotlinx.serialization.Serializable object TasksRoute
@kotlinx.serialization.Serializable object StatsRoute
@kotlinx.serialization.Serializable object SettingsRoute
@kotlinx.serialization.Serializable object ThemesRoute
@kotlinx.serialization.Serializable data class NoteRoute(val noteId: String)
@kotlinx.serialization.Serializable data class EditorRoute(val noteId: String? = null)

data class DrawerEntry(val route: Any, val label: String, val icon: ImageVector, val marker: String)

val DRAWER_ENTRIES = listOf(
    DrawerEntry(HomeRoute, "الرئيسية", Icons.Filled.Home, "HomeRoute"),
    DrawerEntry(FoldersRoute, "المجلدات", Icons.Filled.Folder, "FoldersRoute"),
    DrawerEntry(SearchRoute, "البحث", Icons.Filled.Search, "SearchRoute"),
    DrawerEntry(RecentRoute, "آخر ما فتحته", Icons.Filled.History, "RecentRoute"),
    DrawerEntry(ArchiveRoute, "الأرشيف", Icons.Filled.Archive, "ArchiveRoute"),
    DrawerEntry(TrashRoute, "سلة المحذوفات", Icons.Filled.Delete, "TrashRoute"),
    DrawerEntry(TasksRoute, "المهام", Icons.Filled.CheckCircle, "TasksRoute"),
    DrawerEntry(StatsRoute, "الإحصائيات وسجل النشاط", Icons.Filled.BarChart, "StatsRoute"),
    DrawerEntry(ThemesRoute, "تخصيص المظهر وأنماط الواجهة", Icons.Filled.Palette, "ThemesRoute"),
    DrawerEntry(SettingsRoute, "الإعدادات", Icons.Filled.Settings, "SettingsRoute")
)

private fun NavDestination?.routeContains(marker: String): Boolean =
    this?.route?.contains(marker) == true

private fun titleFor(dest: NavDestination?): String = when {
    dest.routeContains("FolderDetailRoute") -> "مجلد"
    dest.routeContains("NoteRoute") -> "ملاحظة"
    dest.routeContains("EditorRoute") -> "ملاحظة"
    dest.routeContains("SearchRoute") -> "البحث السريع"
    dest.routeContains("FoldersRoute") -> "المجلدات"
    dest.routeContains("RecentRoute") -> "آخر ما فتحته"
    dest.routeContains("ArchiveRoute") -> "الأرشيف"
    dest.routeContains("TrashRoute") -> "سلة المحذوفات"
    dest.routeContains("TasksRoute") -> "المهام"
    dest.routeContains("StatsRoute") -> "الإحصائيات والنشاط"
    dest.routeContains("SettingsRoute") -> "الإعدادات"
    dest.routeContains("ThemesRoute") -> "تخصيص المظهر"
    else -> "مساحتي"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasahatiNavGraph(
    navController: androidx.navigation.NavHostController,
    container: AppContainer,
    openNoteId: String? = null
) {
    val c = MasahatiTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
        scope.launch { drawerState.close() }
    }

    // Deep link from a reminder notification.
    LaunchedEffect(openNoteId) {
        if (openNoteId != null) {
            navController.navigate(NoteRoute(openNoteId)) { launchSingleTop = true }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = c.surface,
                drawerContentColor = c.text
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("م", color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("مساحتي", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.text)
                            Text("دفتر الأفكار والملاحظات", fontSize = 11.sp, color = c.muted)
                        }
                    }
                }
                DRAWER_ENTRIES.forEach { entry ->
                    val selected = destination.routeContains(entry.marker) ||
                        (entry.marker == "FoldersRoute" && destination.routeContains("FolderDetailRoute"))
                    NavigationDrawerItem(
                        label = { Text(entry.label, fontSize = 14.sp) },
                        selected = selected,
                        onClick = { navigateTo(entry.route) },
                        icon = { Icon(entry.icon, null, Modifier.size(21.dp)) },
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = c.primary.copy(alpha = 0.14f),
                            selectedTextColor = c.primary,
                            selectedIconColor = c.primary,
                            unselectedTextColor = c.muted,
                            unselectedIconColor = c.muted
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    "مساحتي — تطبيق أندرويد أصلي · البيانات محفوظة على جهازك",
                    fontSize = 10.5.sp, color = c.faint, modifier = Modifier.padding(16.dp)
                )
            }
        }
    ) {
        Scaffold(
            containerColor = c.bg.copy(alpha = 0f),
            topBar = {
                TopAppBar(
                    title = { Text(titleFor(destination), fontWeight = FontWeight.Bold, fontSize = 17.sp) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, "القائمة")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = c.bg.copy(alpha = 0.85f),
                        titleContentColor = c.text,
                        navigationIconContentColor = c.muted
                    )
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = c.surface.copy(alpha = 0.92f),
                    tonalElevation = 0.dp
                ) {
                    val onHome = destination.routeContains("HomeRoute")
                    val onFolders = destination.routeContains("FoldersRoute") ||
                        destination.routeContains("FolderDetailRoute")
                    NavigationBarItem(
                        selected = onHome,
                        onClick = { navigateTo(HomeRoute) },
                        icon = { Icon(Icons.Filled.Home, "الرئيسية") },
                        label = { Text("الرئيسية", fontSize = 10.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.primary, selectedTextColor = c.primary,
                            unselectedIconColor = c.muted, unselectedTextColor = c.muted,
                            indicatorColor = c.primary.copy(alpha = 0.14f)
                        )
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { navController.navigate(EditorRoute()) },
                        icon = {
                            FloatingActionButton(
                                onClick = { navController.navigate(EditorRoute()) },
                                containerColor = c.primary,
                                contentColor = c.onPrimary,
                                elevation = FloatingActionButtonDefaults.elevation(4.dp),
                                modifier = Modifier.size(48.dp)
                            ) { Icon(Icons.Filled.Add, "ملاحظة جديدة", Modifier.size(26.dp)) }
                        },
                        label = { Text("جديدة", fontSize = 10.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.primary, selectedTextColor = c.primary,
                            unselectedIconColor = c.muted, unselectedTextColor = c.muted
                        )
                    )
                    NavigationBarItem(
                        selected = onFolders,
                        onClick = { navigateTo(FoldersRoute) },
                        icon = { Icon(Icons.Filled.Folder, "المجلدات") },
                        label = { Text("المجلدات", fontSize = 10.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.primary, selectedTextColor = c.primary,
                            unselectedIconColor = c.muted, unselectedTextColor = c.muted,
                            indicatorColor = c.primary.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                NavHost(navController = navController, startDestination = HomeRoute) {
                    composable<HomeRoute> {
                        HomeScreen(
                            container = container,
                            onOpenNote = { navController.navigate(NoteRoute(it)) },
                            onNewNote = { navController.navigate(EditorRoute()) },
                            onSearch = { navController.navigate(SearchRoute) },
                            onRandom = { id -> navController.navigate(NoteRoute(id)) },
                            onRecentAll = { navController.navigate(RecentRoute) }
                        )
                    }
                    composable<SearchRoute> {
                        SearchScreen(container = container, onOpenNote = { navController.navigate(NoteRoute(it)) })
                    }
                    composable<FoldersRoute> {
                        FoldersScreen(
                            container = container,
                            onOpenFolder = { navController.navigate(FolderDetailRoute(it)) }
                        )
                    }
                    composable<FolderDetailRoute> { entry ->
                        val r = entry.toRoute<FolderDetailRoute>()
                        FolderDetailScreen(
                            container = container, folderId = r.folderId,
                            onOpenNote = { navController.navigate(NoteRoute(it)) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<RecentRoute> {
                        RecentScreen(container = container, onOpenNote = { navController.navigate(NoteRoute(it)) })
                    }
                    composable<ArchiveRoute> {
                        ArchiveScreen(container = container, onOpenNote = { navController.navigate(NoteRoute(it)) })
                    }
                    composable<TrashRoute> {
                        TrashScreen(container = container, onOpenNote = { navController.navigate(NoteRoute(it)) })
                    }
                    composable<TasksRoute> {
                        TasksScreen(container = container, onOpenNote = { navController.navigate(NoteRoute(it)) })
                    }
                    composable<StatsRoute> {
                        StatsScreen(container = container)
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(container = container)
                    }
                    composable<ThemesRoute> {
                        ThemesScreen(container = container)
                    }
                    composable<NoteRoute> { entry ->
                        val r = entry.toRoute<NoteRoute>()
                        NoteDetailScreen(
                            container = container, noteId = r.noteId,
                            onEdit = { navController.navigate(EditorRoute(r.noteId)) },
                            onOpenNote = { navController.navigate(NoteRoute(it)) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<EditorRoute> { entry ->
                        val r = entry.toRoute<EditorRoute>()
                        EditorScreen(
                            container = container, noteId = r.noteId,
                            onSaved = { id -> navController.navigate(NoteRoute(id)) { popUpTo(HomeRoute) } },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
