package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.ui.components.studioAtmosphere
import com.example.ui.screens.AiBioScreen
import com.example.ui.screens.FontsScreen
import com.example.ui.screens.GamerDiscordScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SymbolsScreen
import com.example.ui.theme.AiFancyTextTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.isDarkThemeForMode
import com.example.viewmodel.AiBioViewModel
import com.example.viewmodel.FontsViewModel
import com.example.viewmodel.GamerDiscordViewModel
import com.example.viewmodel.SavedViewModel
import com.example.viewmodel.StudioAppContainer
import com.example.viewmodel.StudioViewModelFactory
import com.example.viewmodel.SymbolsViewModel
import kotlinx.coroutines.launch

enum class StudioDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val routeTag: String
) {
    FONTS(
        labelRes = R.string.nav_fonts,
        selectedIcon = Icons.Rounded.TextFields,
        unselectedIcon = Icons.Outlined.TextFields,
        routeTag = "nav_fonts"
    ),
    AI_BIO(
        labelRes = R.string.nav_ai_bio,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        routeTag = "nav_ai_bio"
    ),
    GAMER_DISCORD(
        labelRes = R.string.nav_gamer_discord,
        selectedIcon = Icons.Rounded.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        routeTag = "nav_gamer_discord"
    ),
    SYMBOLS(
        labelRes = R.string.nav_symbols,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        routeTag = "nav_symbols"
    ),
    SAVED(
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Rounded.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
        routeTag = "nav_saved"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before Compose UI or ViewModels.
        configureAppCheck(this, intent)

        val container = StudioAppContainer.getInstance(applicationContext)
        val viewModelFactory = StudioViewModelFactory(container)
        val initialThemeMode = ThemePreferences.load(applicationContext)

        setContent {
            var themeMode by rememberSaveable { mutableStateOf(initialThemeMode) }
            val isDarkTheme = isDarkThemeForMode(themeMode)

            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            AiFancyTextTheme(darkTheme = isDarkTheme) {
                AiFancyTextApp(
                    viewModelFactory = viewModelFactory,
                    themeMode = themeMode,
                    isDarkTheme = isDarkTheme,
                    onThemeModeChange = { newMode ->
                        themeMode = newMode
                        ThemePreferences.save(applicationContext, newMode)
                    }
                )
            }
        }
    }
}

@Composable
fun AiFancyTextApp(
    viewModelFactory: StudioViewModelFactory,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val fontsViewModel: FontsViewModel = viewModel(factory = viewModelFactory)
    val aiBioViewModel: AiBioViewModel = viewModel(factory = viewModelFactory)
    val gamerDiscordViewModel: GamerDiscordViewModel = viewModel(factory = viewModelFactory)
    val symbolsViewModel: SymbolsViewModel = viewModel(factory = viewModelFactory)
    val savedViewModel: SavedViewModel = viewModel(factory = viewModelFactory)

    var currentDestination by rememberSaveable { mutableStateOf(StudioDestination.FONTS) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Support system back gesture returning to Fonts from secondary studio tabs
    BackHandler(enabled = currentDestination != StudioDestination.FONTS) {
        currentDestination = StudioDestination.FONTS
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .studioAtmosphere(scheme, isDarkTheme)
    ) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = scheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = scheme.onPrimaryContainer,
                                    selectedTextColor = scheme.primary,
                                    indicatorColor = scheme.primaryContainer,
                                    unselectedIconColor = scheme.onSurfaceVariant,
                                    unselectedTextColor = scheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.routeTag)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        StudioDestinationContent(
                            destination = currentDestination,
                            fontsViewModel = fontsViewModel,
                            aiBioViewModel = aiBioViewModel,
                            gamerDiscordViewModel = gamerDiscordViewModel,
                            symbolsViewModel = symbolsViewModel,
                            savedViewModel = savedViewModel,
                            themeMode = themeMode,
                            isDarkTheme = isDarkTheme,
                            onThemeModeChange = onThemeModeChange,
                            onOpenCachedPhrase = { phrase ->
                                fontsViewModel.loadCachedPhraseFromRoom(phrase)
                                currentDestination = StudioDestination.FONTS
                                showMessage("Loaded offline cache for \"$phrase\"")
                            },
                            onShowMessage = ::showMessage,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 780.dp)
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = scheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StudioDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = scheme.onPrimaryContainer,
                                    selectedTextColor = scheme.primary,
                                    indicatorColor = scheme.primaryContainer,
                                    unselectedIconColor = scheme.onSurfaceVariant,
                                    unselectedTextColor = scheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.routeTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding()
                ) {
                    StudioDestinationContent(
                        destination = currentDestination,
                        fontsViewModel = fontsViewModel,
                        aiBioViewModel = aiBioViewModel,
                        gamerDiscordViewModel = gamerDiscordViewModel,
                        symbolsViewModel = symbolsViewModel,
                        savedViewModel = savedViewModel,
                        themeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        onThemeModeChange = onThemeModeChange,
                        onOpenCachedPhrase = { phrase ->
                            fontsViewModel.loadCachedPhraseFromRoom(phrase)
                            currentDestination = StudioDestination.FONTS
                            showMessage("Loaded offline cache for \"$phrase\"")
                        },
                        onShowMessage = ::showMessage,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioDestinationContent(
    destination: StudioDestination,
    fontsViewModel: FontsViewModel,
    aiBioViewModel: AiBioViewModel,
    gamerDiscordViewModel: GamerDiscordViewModel,
    symbolsViewModel: SymbolsViewModel,
    savedViewModel: SavedViewModel,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onOpenCachedPhrase: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = destination,
        label = "studioTabCrossfade",
        modifier = modifier
    ) { tab ->
        when (tab) {
            StudioDestination.FONTS -> FontsScreen(
                viewModel = fontsViewModel,
                isDarkTheme = isDarkTheme,
                onToggleLightDark = {
                    onThemeModeChange(if (isDarkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                onShowMessage = onShowMessage
            )
            StudioDestination.AI_BIO -> AiBioScreen(
                viewModel = aiBioViewModel,
                onShowMessage = onShowMessage
            )
            StudioDestination.GAMER_DISCORD -> GamerDiscordScreen(
                viewModel = gamerDiscordViewModel,
                onShowMessage = onShowMessage
            )
            StudioDestination.SYMBOLS -> SymbolsScreen(
                viewModel = symbolsViewModel,
                onShowMessage = onShowMessage
            )
            StudioDestination.SAVED -> SavedScreen(
                viewModel = savedViewModel,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onOpenPhraseInFonts = onOpenCachedPhrase,
                onShowMessage = onShowMessage
            )
        }
    }
}
