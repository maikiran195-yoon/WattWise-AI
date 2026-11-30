package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.ui.WattWiseTab
import com.example.ui.WattWiseViewModel
import com.example.ui.components.AddApplianceSheet
import com.example.ui.screens.AppliancesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InsightScreen
import com.example.ui.theme.WattWiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            WattWiseTheme {
                WattWiseApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: WattWiseTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navDestinations = listOf(
    NavDestination(
        tab = WattWiseTab.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard",
    ),
    NavDestination(
        tab = WattWiseTab.APPLIANCES,
        labelRes = R.string.nav_appliances,
        selectedIcon = Icons.Rounded.ElectricalServices,
        unselectedIcon = Icons.Outlined.ElectricalServices,
        testTag = "nav_appliances",
    ),
    NavDestination(
        tab = WattWiseTab.INSIGHT,
        labelRes = R.string.nav_insight,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_insight",
    ),
)

@Composable
fun WattWiseApp(
    viewModel: WattWiseViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { viewModel.openAddAppliance() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_appliance"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_add_appliance),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp)

                    when (uiState.activeTab) {
                        WattWiseTab.DASHBOARD -> {
                            DashboardScreen(
                                uiState = uiState,
                                onLoadDemoData = { viewModel.loadDemoData() },
                                onAddAppliance = { viewModel.openAddAppliance() },
                                onOpenAppliancesTab = { viewModel.selectTab(WattWiseTab.APPLIANCES) },
                                onOpenInsightTab = { viewModel.selectTab(WattWiseTab.INSIGHT) },
                                modifier = contentModifier,
                            )
                        }

                        WattWiseTab.APPLIANCES -> {
                            AppliancesScreen(
                                uiState = uiState,
                                onSelectCategoryFilter = { viewModel.selectCategoryFilter(it) },
                                onAddAppliance = { viewModel.openAddAppliance() },
                                onEditAppliance = { viewModel.openAddAppliance(it) },
                                onDeleteAppliance = { viewModel.deleteAppliance(it) },
                                onLoadDemoData = { viewModel.loadDemoData() },
                                onClearAll = { viewModel.clearAllAppliances() },
                                onBackToDashboard = { viewModel.selectTab(WattWiseTab.DASHBOARD) },
                                modifier = contentModifier,
                            )
                        }

                        WattWiseTab.INSIGHT -> {
                            InsightScreen(
                                uiState = uiState,
                                onRefreshInsight = { viewModel.refreshInsight() },
                                onLoadDemoData = { viewModel.loadDemoData() },
                                onAddAppliance = { viewModel.openAddAppliance() },
                                onBackToDashboard = { viewModel.selectTab(WattWiseTab.DASHBOARD) },
                                modifier = contentModifier,
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAddSheetOpen) {
        AddApplianceSheet(
            editingAppliance = uiState.editingAppliance,
            defaultTariff = uiState.defaultTariff,
            onDismiss = { viewModel.closeAddAppliance() },
            onSave = { name, category, watts, quantity, hours, days, tariff, existingId ->
                viewModel.addOrUpdateAppliance(
                    name = name,
                    category = category,
                    watts = watts,
                    quantity = quantity,
                    hoursPerDay = hours,
                    daysPerMonth = days,
                    tariffPerKwh = tariff,
                    existingId = existingId,
                )
            },
        )
    }
}
