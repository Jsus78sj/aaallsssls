package com.natormail.app.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.natormail.app.R
import com.natormail.app.core.designsystem.NatorSpacing
import com.natormail.app.feature.addresses.AddressesRoute
import com.natormail.app.feature.inbox.InboxRoute
import com.natormail.app.feature.reader.ReaderRoute
import com.natormail.app.feature.settings.SettingsRoute
import kotlin.reflect.KClass

private enum class TopLevelTab(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    INBOX(
        route = InboxDestination,
        routeClass = InboxDestination::class,
        labelRes = R.string.nav_inbox,
        icon = Icons.Rounded.Inbox,
    ),
    ADDRESSES(
        route = AddressesDestination,
        routeClass = AddressesDestination::class,
        labelRes = R.string.nav_addresses,
        icon = Icons.Rounded.AlternateEmail,
    ),
    SETTINGS(
        route = SettingsDestination,
        routeClass = SettingsDestination::class,
        labelRes = R.string.nav_settings,
        icon = Icons.Rounded.Settings,
    ),
}

@Composable
fun NatorMailAppHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isTopLevel = currentDestination == null || TopLevelTab.entries.any { tab ->
        currentDestination.hasRoute(tab.routeClass)
    }

    val navigateToTab: (TopLevelTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= NatorSpacing.adaptiveRailBreakpoint

        if (useNavigationRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTopLevel) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TopLevelTab.entries.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.routeClass) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = stringResource(id = tab.labelRes),
                                    )
                                },
                                label = { Text(text = stringResource(id = tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                }

                NatorMailNavGraph(
                    navController = navController,
                    onSelectTab = navigateToTab,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevel) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.routeClass) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = stringResource(id = tab.labelRes),
                                        )
                                    },
                                    label = { Text(text = stringResource(id = tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                NatorMailNavGraph(
                    navController = navController,
                    onSelectTab = navigateToTab,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun NatorMailNavGraph(
    navController: NavHostController,
    onSelectTab: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = InboxDestination,
        modifier = modifier,
    ) {
        composable<InboxDestination> {
            InboxRoute(
                onOpenMessage = { messageId, email ->
                    navController.navigate(ReaderDestination(messageId = messageId, email = email))
                },
                onOpenSettings = { onSelectTab(TopLevelTab.SETTINGS) },
            )
        }

        composable<AddressesDestination> {
            AddressesRoute(
                onSwitchToInbox = { onSelectTab(TopLevelTab.INBOX) },
                onOpenSettings = { onSelectTab(TopLevelTab.SETTINGS) },
            )
        }

        composable<SettingsDestination> {
            SettingsRoute()
        }

        composable<ReaderDestination> { backStackEntry ->
            val args = backStackEntry.toRoute<ReaderDestination>()
            ReaderRoute(
                messageId = args.messageId,
                email = args.email,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
