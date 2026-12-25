package com.almudier.mygarage.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.almudier.mygarage.R
import com.almudier.mygarage.core.presentation.R as CoreR
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButton
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonSize
import com.almudier.mygarage.core.presentation.components.buttons.GarageIconButtonStyle
import com.almudier.mygarage.core.presentation.components.icons.GarageIcons
import com.almudier.mygarage.core.presentation.components.navigation.GarageBottomNavigation
import com.almudier.mygarage.core.presentation.components.navigation.GarageNavItem
import com.almudier.mygarage.core.presentation.components.navigation.LocalMainBottomBarInset
import com.almudier.mygarage.core.presentation.motion.GarageSharedShell
import com.almudier.mygarage.core.presentation.motion.coversSharedRows
import com.almudier.mygarage.core.presentation.motion.enterTab
import com.almudier.mygarage.core.presentation.motion.garageSharedContainer
import com.almudier.mygarage.core.presentation.motion.ignoreSecondTap
import com.almudier.mygarage.core.presentation.motion.onlyOpenScreenTakesTouches
import com.almudier.mygarage.core.presentation.motion.tabPredictiveBack
import com.almudier.mygarage.core.presentation.motion.tabSwitch
import com.almudier.mygarage.core.presentation.motion.tapsWhereItRests
import com.almudier.mygarage.core.presentation.navigation.Navigator
import com.almudier.mygarage.core.presentation.shared.ADD_RECORD_KEY
import com.almudier.mygarage.core.presentation.theme.GarageDesignTheme
import com.almudier.mygarage.maintenance.api.MaintenanceFormRoute
import com.almudier.mygarage.navigation.EarlyBack
import com.almudier.mygarage.navigation.ShellTakesBack
import com.almudier.mygarage.navigation.contentKey
import com.almudier.mygarage.settings.api.SettingsRoute
import com.almudier.mygarage.settings.navigation.settingsNavGraph
import com.almudier.mygarage.vehicle.api.CarHomeRoute
import com.almudier.mygarage.vehicle.api.DashRoute
import com.almudier.mygarage.vehicle.api.InsightsRoute
import com.almudier.mygarage.vehicle.api.LogRoute
import com.almudier.mygarage.vehicle.navigation.vehicleNavGraph

/** How far a tab's content travels when it is chosen. */
private val TAB_SLIDE = 24.dp

/**
 * The picked car's home. Each tab keeps its own back stack; detail screens are pushed on the
 * app-level stack through [Navigator], above this shell.
 */
@Composable
internal fun MainScreen(vehicleId: String, navigator: Navigator, earlyBack: EarlyBack) {
    val tabs = remember(vehicleId) {
        listOf(
            Tab(DashRoute(vehicleId), R.string.tab_dash, GarageIcons.Dash, GarageIcons.DashSelected),
            Tab(LogRoute(vehicleId), R.string.tab_log, GarageIcons.Log, GarageIcons.LogSelected),
            Tab(InsightsRoute(vehicleId), R.string.tab_insights, GarageIcons.Insights, GarageIcons.InsightsSelected),
            Tab(SettingsRoute, CoreR.string.common_settings, GarageIcons.Settings, GarageIcons.SettingsSelected),
        )
    }
    val tabBackStacks: List<NavBackStack<NavKey>> = tabs.map { rememberNavBackStack(it.route) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    // 1 when the last chosen tab is after the one before it, -1 when it comes earlier, 0 before any choice.
    var direction by remember { mutableIntStateOf(0) }
    val selectTab = { index: Int ->
        if (index != selectedTab) {
            direction = if (index > selectedTab) 1 else -1
            selectedTab = index
        }
    }

    // One NavDisplay over every tab's stack, selected tab last, so inactive tabs keep their state.
    // The others run from last to first: back from any tab leads to Dash, so Dash sits right below.
    val displayedBackStack by remember {
        derivedStateOf {
            buildList {
                tabBackStacks.indices.reversed().forEach { index -> if (index != selectedTab) addAll(tabBackStacks[index]) }
                addAll(tabBackStacks[selectedTab])
            }
        }
    }
    val slidePx = with(LocalDensity.current) { TAB_SLIDE.roundToPx() } *
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = GarageDesignTheme.colors.background,
        bottomBar = {
            GarageBottomNavigation(
                action = {
                    val addRecord = { navigator.navigate(MaintenanceFormRoute(vehicleId)) }
                    GarageIconButton(
                        icon = GarageIcons.Add,
                        contentDescription = stringResource(R.string.tab_add_record),
                        onClick = addRecord,
                        style = GarageIconButtonStyle.FILLED,
                        size = GarageIconButtonSize.LARGE,
                        modifier = Modifier
                            .coversSharedRows(CircleShape)
                            .tapsWhereItRests(addRecord)
                            .garageSharedContainer(ADD_RECORD_KEY, isOpened = false, buttonRadius = 32.dp),
                    )
                },
            ) {
                tabs.forEachIndexed { index, tab ->
                    GarageNavItem(
                        selected = index == selectedTab,
                        onClick = { selectTab(index) },
                        icon = tab.icon,
                        selectedIcon = tab.selectedIcon,
                        label = stringResource(tab.label),
                    )
                }
            }
        },
    ) { innerPadding ->
        val activeStack = tabBackStacks[selectedTab]
        // Asked when a finger goes down too, so it must not wait for the next composition.
        val activeEntry by remember { derivedStateOf { tabBackStacks[selectedTab].last().contentKey() } }
        val chosenOffset by rememberUpdatedState(slidePx * direction)
        val shellBack = checkNotNull(LocalNavigationEventDispatcherOwner.current)
        val tabEntrance = remember(shellBack) {
            NavEntryDecorator<NavKey> { entry ->
                // The back gesture shows Dash before it is the chosen tab; the finger moves it then.
                val isActive = entry.contentKey == activeEntry
                Box(Modifier.enterTab(if (isActive) chosenOffset else 0)) {
                    CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides shellBack) {
                        HandlesBackWhile(isActive) { entry.Content() }
                    }
                }
            }
        }
        val onlyActiveTakesTouches = remember { onlyOpenScreenTakesTouches { it == activeEntry } }

        GarageSharedShell {
            CompositionLocalProvider(LocalMainBottomBarInset provides innerPadding.calculateBottomPadding()) {
                // On Dash, back leaves the app. NavDisplay would take it for the tab that happens to sit below
                // Dash in the list, and Android can only show its own animation when nothing in the app wants it.
                HandlesBackWhile(selectedTab != 0 || activeStack.size > 1) {
                    NavDisplay(
                        modifier = Modifier.fillMaxSize().ignoreSecondTap { activeEntry },
                        backStack = displayedBackStack,
                        transitionSpec = { tabSwitch() },
                        popTransitionSpec = { tabSwitch() },
                        predictivePopTransitionSpec = { tabPredictiveBack(-slidePx) },
                        onBack = {
                            if (activeStack.size > 1) activeStack.removeAt(activeStack.lastIndex) else selectTab(0)
                        },
                        entryDecorators = listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            onlyActiveTakesTouches,
                            tabEntrance,
                        ),
                        entryProvider = entryProvider {
                            vehicleNavGraph(onShowLog = { selectTab(tabs.indexOfFirst { it.route is LogRoute }) })
                            settingsNavGraph()
                        },
                    )
                    ShellTakesBack(earlyBack, CarHomeRoute(vehicleId))
                }
            }
        }
    }
}

private data class Tab(
    val route: NavKey,
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)
