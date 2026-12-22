package com.bhc.sandesi.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bhc.sandesi.ui.compose.ComposeMessageScreen
import com.bhc.sandesi.ui.inbox.InboxScreen
import com.bhc.sandesi.ui.payments.AddPaymentScreen
import com.bhc.sandesi.ui.payments.PaymentsScreen
import com.bhc.sandesi.ui.settings.SettingsScreen
import com.bhc.sandesi.ui.thread.ThreadScreen
import com.bhc.sandesi.ui.thread.ThreadViewModel

private const val INBOX = "inbox"
private const val COMPOSE = "compose"
private const val THREAD = "thread"
private const val PAYMENTS = "payments"
private const val ADD_PAYMENT = "payments/new"
private const val EDIT_PAYMENT = "payments/{paymentId}/edit"
private const val SETTINGS = "settings"

/**
 * Declares every screen of the app and how to move between them.
 * Each `composable("route")` is a destination; `navController.navigate(route)` moves to it.
 * New screens (payments, calendar, settings) are added here as more routes.
 */
@Composable
fun SandesiNavHost() {
    val navController = rememberNavController()

    NavHost(navController, startDestination = INBOX) {
        composable(INBOX) {
            InboxScreen(
                onOpenThread = { threadId, address -> navController.navigate("$THREAD/$threadId/${Uri.encode(address)}") },
                onNewMessage = { navController.navigate(COMPOSE) },
                onOpenPayments = { navController.navigate(PAYMENTS) },
                onOpenSettings = { navController.navigate(SETTINGS) },
            )
        }
        composable(SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(PAYMENTS) {
            PaymentsScreen(
                onBack = { navController.popBackStack() },
                onAdd = { navController.navigate(ADD_PAYMENT) },
                onEdit = { id -> navController.navigate("payments/$id/edit") },
            )
        }
        composable(ADD_PAYMENT) {
            AddPaymentScreen(onDone = { navController.popBackStack() })
        }
        composable(
            route = EDIT_PAYMENT,
            arguments = listOf(navArgument("paymentId") { type = NavType.LongType }),
        ) {
            AddPaymentScreen(onDone = { navController.popBackStack() })
        }
        composable(
            route = "$THREAD/{${ThreadViewModel.ARG_THREAD_ID}}/{${ThreadViewModel.ARG_ADDRESS}}",
            arguments = listOf(navArgument(ThreadViewModel.ARG_THREAD_ID) { type = NavType.LongType }),
        ) {
            ThreadScreen(onBack = { navController.popBackStack() })
        }
        composable(COMPOSE) {
            ComposeMessageScreen(onDone = { navController.popBackStack() })
        }
    }
}
