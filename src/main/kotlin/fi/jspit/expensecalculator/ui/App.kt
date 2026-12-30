package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import java.nio.file.Path

/** Opens native file dialogs. Replaced in tests and when rendering screenshots. */
interface FileDialogs {
    fun save(title: String, suggestedName: String): Path?
    fun open(title: String): Path?
}

private data class NavItem(val screen: Screen, val icon: ImageVector, val label: (fi.jspit.expensecalculator.i18n.Strings) -> String)

private val navItems = listOf(
    NavItem(Screen.OVERVIEW, Icons.Filled.Home) { it.navOverview },
    NavItem(Screen.EXPENSES, Icons.AutoMirrored.Filled.List) { it.navExpenses },
    NavItem(Screen.UNIT_COSTS, Icons.Filled.Build) { it.navUnitCosts },
    NavItem(Screen.SCENARIOS, Icons.Filled.DateRange) { it.navScenarios },
    NavItem(Screen.COMPARE, Icons.Filled.ThumbUp) { it.navCompare },
    NavItem(Screen.CATEGORIES, Icons.Filled.Star) { it.navCategories },
    NavItem(Screen.SETTINGS, Icons.Filled.Settings) { it.navSettings },
)

@Composable
fun App(state: AppState, files: FileDialogs) {
    AppTheme(state.settings.theme) {
        val t = state.strings
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(state.message) {
            state.message?.let {
                snackbar.showSnackbar(it)
                state.message = null
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().width(104.dp),
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = { AppMark(Modifier.padding(top = 16.dp, bottom = 20.dp)) },
                ) {
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = state.screen == item.screen,
                            onClick = { state.screen = item.screen },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label(t), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                Column(Modifier.fillMaxSize()) {
                    TopBar(state)
                    Box(Modifier.fillMaxSize()) {
                        val scroll = rememberScrollState()
                        Column(
                            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 32.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(Modifier.widthIn(max = 1280.dp).fillMaxWidth()) {
                                when (state.screen) {
                                    Screen.OVERVIEW -> OverviewScreen(state)
                                    Screen.EXPENSES -> ExpensesScreen(state, files)
                                    Screen.UNIT_COSTS -> UnitCostsScreen(state, files)
                                    Screen.SCENARIOS -> ScenariosScreen(state, files)
                                    Screen.COMPARE -> CompareScreen(state, files)
                                    Screen.CATEGORIES -> CategoriesScreen(state)
                                    Screen.SETTINGS -> SettingsScreen(state)
                                }
                            }
                        }
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
                    }
                }
            }
        }
    }
}

/** The app mark: a rounded square with a rising bar chart. */
@Composable
fun AppMark(modifier: Modifier = Modifier, size: Int = 44) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Box(modifier.size(size.dp).clip(RoundedCornerShape((size * 0.27f).dp)).background(primary)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding((size * 0.22f).dp)) {
            val w = this.size.width
            val h = this.size.height
            val bar = w / 5
            listOf(0.45f, 0.7f, 1f).forEachIndexed { i, r ->
                drawRoundRect(
                    onPrimary,
                    topLeft = androidx.compose.ui.geometry.Offset(i * bar * 2, h * (1 - r)),
                    size = androidx.compose.ui.geometry.Size(bar, h * r),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(bar / 3, bar / 3),
                )
            }
        }
    }
}

@Composable
private fun TopBar(state: AppState) {
    val t = state.strings
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t.appName, style = MaterialTheme.typography.titleMedium)
                    Text(t.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val scenarios = state.scenarios
                val selected = state.selected
                if (selected != null && state.screen in setOf(Screen.OVERVIEW, Screen.EXPENSES, Screen.UNIT_COSTS)) {
                    Select(
                        label = t.scenario,
                        selected = selected,
                        options = scenarios,
                        display = { it.name },
                        onSelect = { state.select(it.id) },
                        modifier = Modifier.widthIn(min = 260.dp, max = 380.dp),
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        }
    }
}
