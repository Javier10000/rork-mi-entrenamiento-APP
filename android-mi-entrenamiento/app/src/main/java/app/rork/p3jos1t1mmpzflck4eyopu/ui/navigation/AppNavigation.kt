package app.rork.p3jos1t1mmpzflck4eyopu.ui.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.rork.p3jos1t1mmpzflck4eyopu.timer.RestTimer
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.BackupScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.CompareScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.DayScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.ExerciseConfigScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.ExerciseDetailScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.ExerciseEditScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.HistoryDetailScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.HistoryScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.InjuriesScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.InjuryDetailScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.InjuryEditScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.LibraryScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.PickExerciseScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.ProfileScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.ProgressScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.RoutineDetailScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.RoutinesScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.SessionScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.screens.TodayScreen
import app.rork.p3jos1t1mmpzflck4eyopu.ui.theme.C

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("today", "Hoy", Icons.Rounded.Today),
    Tab("routines", "Rutinas", Icons.Rounded.CalendarMonth),
    Tab("progress", "Progreso", Icons.Rounded.ShowChart),
    Tab("library", "Biblioteca", Icons.Rounded.FitnessCenter),
    Tab("profile", "Perfil", Icons.Rounded.Person),
)

private fun NavHostController.switchTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

fun hasNotificationPermission(ctx: Context): Boolean =
    Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val ctx = LocalContext.current
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = TABS.any { it.route == route }

    // Permiso de notificaciones (Android 13+): necesario para el aviso del descanso con el móvil bloqueado.
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        val prefs = ctx.getSharedPreferences("app_state", Context.MODE_PRIVATE)
        if (!hasNotificationPermission(ctx) && !prefs.getBoolean("asked_notif", false)) {
            prefs.edit().putBoolean("asked_notif", true).apply()
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val timer by RestTimer.state.collectAsStateWithLifecycle()
    var timerExpanded by rememberSaveable { mutableStateOf(true) }
    var lastEnd by remember { mutableStateOf(0L) }
    LaunchedEffect(timer?.endAt) {
        val t = timer
        if (t != null && t.endAt != lastEnd && lastEnd == 0L) timerExpanded = true
        lastEnd = t?.endAt ?: 0L
    }

    Box(Modifier.fillMaxSize().background(C.Canvas)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                NavHost(nav, startDestination = "today", modifier = Modifier.fillMaxSize()) {
                    composable("today") { TodayScreen(nav) }
                    composable("routines") { RoutinesScreen(nav) }
                    composable("progress") { ProgressScreen(nav) }
                    composable("library") { LibraryScreen(nav) }
                    composable("profile") { ProfileScreen(nav) }

                    composable("routine/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        RoutineDetailScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("day/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        DayScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable(
                        "pick/{mode}/{target}",
                        listOf(navArgument("mode") { type = NavType.StringType }, navArgument("target") { type = NavType.LongType }),
                    ) { PickExerciseScreen(nav, it.arguments!!.getString("mode")!!, it.arguments!!.getLong("target")) }
                    composable(
                        "addcfg/{dayId}/{exerciseId}",
                        listOf(navArgument("dayId") { type = NavType.LongType }, navArgument("exerciseId") { type = NavType.LongType }),
                    ) { ExerciseConfigScreen(nav, dayId = it.arguments!!.getLong("dayId"), exerciseId = it.arguments!!.getLong("exerciseId"), routineExerciseId = 0) }
                    composable("reconfig/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        ExerciseConfigScreen(nav, dayId = 0, exerciseId = 0, routineExerciseId = it.arguments!!.getLong("id"))
                    }
                    composable("session") { SessionScreen(nav) }
                    composable("history") { HistoryScreen(nav) }
                    composable("historyDetail/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        HistoryDetailScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("compare") { CompareScreen(nav) }
                    composable("exercise/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        ExerciseDetailScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("exerciseEdit/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        ExerciseEditScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("injuries") { InjuriesScreen(nav) }
                    composable("injury/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        InjuryDetailScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("injuryEdit/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                        InjuryEditScreen(nav, it.arguments!!.getLong("id"))
                    }
                    composable("backup") { BackupScreen(nav) }
                }
            }
            val t = timer
            AnimatedVisibility(t != null && !timerExpanded, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                if (t != null) MiniTimerBar(t, onExpand = { timerExpanded = true }, modifier = if (showBar) Modifier else Modifier.navigationBarsPadding())
            }
            if (showBar) {
                NavigationBar(containerColor = C.Surface, tonalElevation = 0.dp) {
                    TABS.forEach { tab ->
                        val selected = route == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { if (!selected) nav.switchTab(tab.route) },
                            icon = { Icon(tab.icon, tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = C.OnAccent, selectedTextColor = C.Accent, indicatorColor = C.Accent,
                                unselectedIconColor = C.Muted, unselectedTextColor = C.Muted,
                            ),
                        )
                    }
                }
            }
        }
        val t = timer
        AnimatedVisibility(t != null && timerExpanded, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
            if (t != null) TimerOverlay(t, onMinimize = { timerExpanded = false })
        }
    }
}
