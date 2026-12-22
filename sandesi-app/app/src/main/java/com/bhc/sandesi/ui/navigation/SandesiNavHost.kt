package com.bhc.sandesi.ui.navigation

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bhc.sandesi.ui.banking.AccountDetailScreen
import com.bhc.sandesi.ui.banking.AccountDetailViewModel
import com.bhc.sandesi.ui.banking.BankingScreen
import com.bhc.sandesi.ui.compose.ComposeMessageScreen
import com.bhc.sandesi.ui.inbox.InboxScreen
import com.bhc.sandesi.ui.payments.AddPaymentScreen
import com.bhc.sandesi.ui.settings.SettingsScreen
import com.bhc.sandesi.ui.thread.ThreadScreen
import com.bhc.sandesi.ui.thread.ThreadViewModel

private const val INBOX = "inbox"
private const val BANKING = "banking"
private const val ACCOUNT = "banking/account"
private const val SETTINGS = "settings"
private const val COMPOSE = "compose"
private const val THREAD = "thread"
private const val ADD_PAYMENT = "payments/new"
private const val EDIT_PAYMENT = "payments/{paymentId}/edit"

/** The three main sections, shown in the bottom bar. Detail screens (thread, forms) hide the bar. */
private enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    MESSAGES(INBOX, "Messages", Icons.Rounded.ChatBubble),
    BANKING_TAB(BANKING, "Banking", Icons.Rounded.AccountBalance),
    SETTINGS_TAB(SETTINGS, "Settings", Icons.Rounded.Settings),
}

/**
 * Declares every screen of the app and how to move between them.
 * Each `composable("route")` is a destination; `navController.navigate(route)` moves to it.
 * The outer Scaffold owns the bottom navigation bar and the screens inside handle their own top area.
 */
@Composable
fun SandesiNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showBar = Tab.entries.any { tab -> destination?.hierarchy?.any { it.route == tab.route } == true }

    fun openTab(route: String) = navController.navigate(route) {
        // Standard bottom-bar behaviour: one copy of each tab, state restored when you come back.
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(visible = showBar) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            modifier = Modifier.testTag("tab_${tab.route}"), // lets UI tests find each tab reliably
                            selected = destination?.hierarchy?.any { it.route == tab.route } == true,
                            onClick = { openTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) },
                            // Brand indigo for the selected pill (Material's default would be the amber accent).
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
        contentWindowInsets = WindowInsets(0), // each screen handles its own top inset
    ) { inner ->
        NavHost(navController, startDestination = INBOX, modifier = Modifier.padding(bottom = inner.calculateBottomPadding())) {
            composable(INBOX) {
                InboxScreen(
                    onOpenThread = { threadId, address -> navController.navigate("$THREAD/$threadId/${Uri.encode(address)}") },
                    onNewMessage = { navController.navigate(COMPOSE) },
                    onOpenSettings = { openTab(SETTINGS) },
                )
            }
            composable(BANKING) {
                BankingScreen(
                    onOpenAccount = { key -> navController.navigate("$ACCOUNT/${Uri.encode(key)}") },
                    onAddPayment = { navController.navigate(ADD_PAYMENT) },
                    onEditPayment = { id -> navController.navigate("payments/$id/edit") },
                )
            }
            composable(
                route = "$ACCOUNT/{${AccountDetailViewModel.ARG_ACCOUNT_KEY}}",
                arguments = listOf(navArgument(AccountDetailViewModel.ARG_ACCOUNT_KEY) { type = NavType.StringType }),
            ) { AccountDetailScreen(onBack = { navController.popBackStack() }) }
            composable(SETTINGS) { SettingsScreen() }
            composable(ADD_PAYMENT) { AddPaymentScreen(onDone = { navController.popBackStack() }) }
            composable(
                route = EDIT_PAYMENT,
                arguments = listOf(navArgument("paymentId") { type = NavType.LongType }),
            ) { AddPaymentScreen(onDone = { navController.popBackStack() }) }
            composable(
                route = "$THREAD/{${ThreadViewModel.ARG_THREAD_ID}}/{${ThreadViewModel.ARG_ADDRESS}}",
                arguments = listOf(navArgument(ThreadViewModel.ARG_THREAD_ID) { type = NavType.LongType }),
            ) { ThreadScreen(onBack = { navController.popBackStack() }) }
            composable(COMPOSE) { ComposeMessageScreen(onDone = { navController.popBackStack() }) }
        }
    }
}
