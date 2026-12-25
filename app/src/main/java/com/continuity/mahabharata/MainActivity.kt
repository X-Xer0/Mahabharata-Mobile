package com.continuity.mahabharata

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.AppIcon
import com.continuity.mahabharata.ui.components.AppIconView
import com.continuity.mahabharata.ui.screens.FatalErrorScreen
import com.continuity.mahabharata.ui.screens.GitaScreen
import com.continuity.mahabharata.ui.screens.HomeScreen
import com.continuity.mahabharata.ui.screens.LibraryScreen
import com.continuity.mahabharata.ui.screens.PreparingScreen
import com.continuity.mahabharata.ui.screens.ReaderScreen
import com.continuity.mahabharata.ui.screens.SearchScreen
import com.continuity.mahabharata.ui.screens.SettingsScreen
import com.continuity.mahabharata.ui.theme.MahabharataTheme

private enum class Screen { HOME, READ, SEARCH, LIBRARY, GITA, SETTINGS }

class MainActivity : ComponentActivity() {
    private lateinit var controller: AppController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        controller = AppController(applicationContext)
        controller.start()
        setContent {
            MahabharataTheme(controller.themeChoice) {
                val context = LocalContext.current
                DisposableEffect(controller.keepScreenOn) {
                    val activity = context as? ComponentActivity
                    if (controller.keepScreenOn) {
                        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
                when {
                    controller.fatalError != null -> FatalErrorScreen(
                        message = controller.fatalError!!,
                        onRetry = { (context as? ComponentActivity)?.recreate() },
                    )
                    !controller.ready -> PreparingScreen(controller.prepareProgress)
                    else -> AppRoot(controller)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        controller.audio.foreground(true)
    }

    override fun onStop() {
        controller.audio.foreground(false)
        super.onStop()
    }

    override fun onDestroy() {
        controller.close()
        super.onDestroy()
    }
}

@Composable
private fun AppRoot(controller: AppController) {
    val scheme = MaterialTheme.colorScheme
    var screenName by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    val screen = runCatching { Screen.valueOf(screenName) }.getOrDefault(Screen.HOME)
    var libraryTab by remember { mutableIntStateOf(0) }

    var immersive by rememberSaveable { mutableStateOf(false) }
    var settingsFromReader by rememberSaveable { mutableStateOf(false) }

    fun go(s: Screen) {
        settingsFromReader = screen == Screen.READ && s == Screen.SETTINGS
        immersive = false
        screenName = s.name
    }
    fun openPage(page: Int, mode: ReadMode) {
        controller.goTo(page, mode)
        go(Screen.READ)
    }

    BackHandler(enabled = screen != Screen.HOME) {
        when {
            immersive -> immersive = false
            screen == Screen.SETTINGS && settingsFromReader -> go(Screen.READ)
            else -> go(Screen.HOME)
        }
    }
    val window = (LocalContext.current as ComponentActivity).window
    DisposableEffect(immersive) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val types = WindowInsetsCompat.Type.systemBars()
        if (immersive) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(types)
        } else bars.show(types)
        onDispose {
            if (immersive) {
                bars.show(types)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            }
        }
    }
    LaunchedEffect(screen) {
        controller.audio.reading(screen == Screen.READ || screen == Screen.GITA)
    }

    Column(
        Modifier.fillMaxSize().background(scheme.background).displayCutoutPadding()
            .then(if (immersive) Modifier else Modifier.systemBarsPadding()).imePadding(),
    ) {
        Box(Modifier.weight(1f)) {
            when (screen) {
                Screen.HOME -> HomeScreen(
                    controller = controller,
                    onRead = { go(Screen.READ) },
                    onSearch = { go(Screen.SEARCH) },
                    onLibraryBookmarks = { libraryTab = 5; go(Screen.LIBRARY) },
                    onLibrary = { libraryTab = 0; go(Screen.LIBRARY) },
                    onGita = { go(Screen.GITA) },
                    onSettings = { go(Screen.SETTINGS) },
                )
                Screen.READ -> ReaderScreen(
                    immersive = immersive,
                    toggle = { immersive = !immersive },
                    controller = controller,
                    onBack = { go(Screen.HOME) },
                    onOpenSettings = { go(Screen.SETTINGS) },
                )
                Screen.SEARCH -> SearchScreen(
                    controller = controller,
                    onOpenPage = ::openPage,
                )
                Screen.LIBRARY -> LibraryScreen(
                    controller = controller,
                    initialTab = libraryTab,
                    onOpenPage = ::openPage,
                )
                Screen.GITA -> GitaScreen(
                    immersive = immersive,
                    toggle = { immersive = !immersive },
                    controller = controller,
                    onOpenPage = ::openPage,
                )
                Screen.SETTINGS -> SettingsScreen(controller = controller)
            }
        }

        if (screen != Screen.READ && !immersive && WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
            NavigationBar(
                containerColor = scheme.surface,
                contentColor = scheme.onSurface,
                tonalElevation = 0.dp,
            ) {
                NavItem(screen == Screen.HOME, "Home", AppIcon.HOME) { go(Screen.HOME) }
                NavItem(screen == Screen.READ, "Read", AppIcon.BOOK) { go(Screen.READ) }
                NavItem(screen == Screen.SEARCH, "Search", AppIcon.SEARCH) { go(Screen.SEARCH) }
                NavigationBarItem(
                    selected = screen == Screen.LIBRARY,
                    onClick = { libraryTab = 0; go(Screen.LIBRARY) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (controller.bookmarks.isNotEmpty()) {
                                    Badge { Text("${controller.bookmarks.size}") }
                                }
                            },
                        ) {
                            AppIconView(
                                AppIcon.LIBRARY,
                                tint = if (screen == Screen.LIBRARY) scheme.primary else scheme.onSurfaceVariant,
                                size = 24.dp,
                            )
                        }
                    },
                    label = { Text("Library", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = navColors(),
                    modifier = Modifier.semantics { contentDescription = "Library" },
                )
                NavItem(screen == Screen.GITA, "Gita", AppIcon.BOOK) { go(Screen.GITA) }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    selected: Boolean,
    label: String,
    icon: AppIcon,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = {
            AppIconView(
                icon,
                tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                size = 24.dp,
            )
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        colors = navColors(),
        modifier = Modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
)
