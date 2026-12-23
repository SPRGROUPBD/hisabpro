package com.example.presentation.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.i18n.LocalStrings
import com.example.data.local.TransactionEntity
import com.example.domain.model.TransactionType
import com.example.presentation.HisabProViewModel
import com.example.presentation.HisabUiState
import com.example.presentation.UiEvent
import com.example.presentation.budget.BudgetsScreen
import com.example.presentation.calendar.CalendarScreen
import com.example.presentation.dashboard.DashboardScreen
import com.example.presentation.loans.LoansScreen
import com.example.presentation.recurring.RecurringScreen
import com.example.presentation.reports.ReportsScreen
import com.example.presentation.savings.SavingsScreen
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.transactions.AddEntryMode
import com.example.presentation.transactions.AddTransactionSheet
import com.example.presentation.transactions.TransactionsScreen
import com.example.presentation.wallet.WalletsScreen
import com.example.ui.theme.TealPrimary

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val REPORTS = "reports"
    const val PROFILE = "profile"
    const val WALLETS = "wallets"
    const val BUDGETS = "budgets"
    const val SAVINGS = "savings"
    const val LOANS = "loans"
    const val RECURRING = "recurring"
    const val CALENDAR = "calendar"
}

@Composable
fun HisabProAppShell(
    state: HisabUiState,
    viewModel: HisabProViewModel
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME
    val strings = LocalStrings.current
    val context = LocalContext.current

    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetMode by remember { mutableStateOf(AddEntryMode.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is UiEvent.ShowMessage) {
                val msg = when (event.message) {
                    "SAVED" -> strings.successSaved
                    "DELETED" -> strings.successDeleted
                    "LAST_WALLET" -> strings.cannotDeleteLastWallet
                    "EXCEEDS_BALANCE" -> strings.withdrawExceedsBalance
                    "EXCEEDS_REMAINING" -> strings.repayExceedsRemaining
                    else -> event.message
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val topLevelRoutes = setOf(Routes.HOME, Routes.TRANSACTIONS, Routes.REPORTS, Routes.PROFILE)
    val showBottomBar = currentRoute in topLevelRoutes

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(if (currentRoute == Routes.HOME) Icons.Filled.Home else Icons.Outlined.Home, contentDescription = strings.navHome) },
                        label = { Text(strings.navHome, maxLines = 1) },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.TRANSACTIONS,
                        onClick = {
                            navController.navigate(Routes.TRANSACTIONS) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(if (currentRoute == Routes.TRANSACTIONS) Icons.Filled.ReceiptLong else Icons.Outlined.ReceiptLong, contentDescription = strings.navTransactions) },
                        label = { Text(strings.navTransactions, maxLines = 1) },
                        modifier = Modifier.testTag("nav_transactions")
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            editingTx = null
                            addSheetMode = AddEntryMode.EXPENSE
                            showAddSheet = true
                        },
                        icon = {
                            FloatingActionButton(
                                onClick = {
                                    editingTx = null
                                    addSheetMode = AddEntryMode.EXPENSE
                                    showAddSheet = true
                                },
                                shape = CircleShape,
                                containerColor = TealPrimary,
                                contentColor = Color.White,
                                modifier = Modifier.testTag("nav_add_fab")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = strings.navAdd)
                            }
                        },
                        label = { Text(strings.navAdd, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.REPORTS,
                        onClick = {
                            navController.navigate(Routes.REPORTS) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(if (currentRoute == Routes.REPORTS) Icons.Filled.BarChart else Icons.Outlined.BarChart, contentDescription = strings.navReports) },
                        label = { Text(strings.navReports, maxLines = 1) },
                        modifier = Modifier.testTag("nav_reports")
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.PROFILE,
                        onClick = {
                            navController.navigate(Routes.PROFILE) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(if (currentRoute == Routes.PROFILE) Icons.Filled.Person else Icons.Outlined.Person, contentDescription = strings.navProfile) },
                        label = { Text(strings.navProfile, maxLines = 1) },
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(navController = navController, startDestination = Routes.HOME) {
                composable(Routes.HOME) {
                    DashboardScreen(
                        state = state,
                        onPrevMonth = viewModel::selectPreviousMonth,
                        onNextMonth = viewModel::selectNextMonth,
                        onQuickAdd = { type ->
                            editingTx = null
                            addSheetMode = if (type == TransactionType.INCOME) AddEntryMode.INCOME else AddEntryMode.EXPENSE
                            showAddSheet = true
                        },
                        onQuickTransfer = {
                            editingTx = null
                            addSheetMode = AddEntryMode.TRANSFER
                            showAddSheet = true
                        },
                        onOpenTransactions = { navController.navigate(Routes.TRANSACTIONS) },
                        onOpenWallets = { navController.navigate(Routes.WALLETS) },
                        onOpenBudgets = { navController.navigate(Routes.BUDGETS) },
                        onOpenSavings = { navController.navigate(Routes.SAVINGS) },
                        onOpenLoans = { navController.navigate(Routes.LOANS) },
                        onOpenRecurring = { navController.navigate(Routes.RECURRING) },
                        onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                        onTransactionClick = { txId ->
                            val found = state.transactions.firstOrNull { it.id == txId }
                            if (found != null && !found.type.startsWith("TRANSFER")) {
                                editingTx = found
                                showAddSheet = true
                            } else {
                                navController.navigate(Routes.TRANSACTIONS)
                            }
                        }
                    )
                }
                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(
                        state = state,
                        onEditTransaction = { tx ->
                            editingTx = tx
                            showAddSheet = true
                        },
                        onDeleteTransaction = viewModel::deleteTransaction
                    )
                }
                composable(Routes.REPORTS) {
                    ReportsScreen(state = state)
                }
                composable(Routes.PROFILE) {
                    SettingsScreen(state = state, viewModel = viewModel)
                }
                composable(Routes.WALLETS) {
                    WalletsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onOpenTransfer = {
                            editingTx = null
                            addSheetMode = AddEntryMode.TRANSFER
                            showAddSheet = true
                        },
                        onSaveWallet = viewModel::saveWallet,
                        onDeleteWallet = viewModel::deleteWallet
                    )
                }
                composable(Routes.BUDGETS) {
                    BudgetsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onPrevMonth = viewModel::selectPreviousMonth,
                        onNextMonth = viewModel::selectNextMonth,
                        onSaveBudget = viewModel::saveBudget,
                        onDeleteBudget = viewModel::deleteBudget
                    )
                }
                composable(Routes.SAVINGS) {
                    SavingsScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveGoal = { name, target, targetDate, desc ->
                            viewModel.saveSavingsGoal(null, name, target, targetDate, desc)
                        },
                        onAllocate = viewModel::allocateSavings,
                        onDeleteGoal = viewModel::deleteSavingsGoal
                    )
                }
                composable(Routes.LOANS) {
                    LoansScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveLoan = viewModel::saveLoan,
                        onRepay = viewModel::recordRepayment,
                        onDeleteLoan = viewModel::deleteLoan
                    )
                }
                composable(Routes.RECURRING) {
                    RecurringScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onSaveRule = { type, amt, cat, wallet, method, desc, freq, start, end, active ->
                            viewModel.saveRecurring(null, type, amt, cat, wallet, method, desc, freq, start, end, active)
                        },
                        onToggleActive = viewModel::toggleRecurringActive,
                        onDeleteRule = viewModel::deleteRecurring,
                        onProcessDueNow = {
                            viewModel.processDueRecurringNow { count ->
                                Toast.makeText(
                                    context,
                                    "$count ${strings.recurringProcessedMsg}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
                composable(Routes.CALENDAR) {
                    CalendarScreen(
                        state = state,
                        onBack = { navController.popBackStack() },
                        onPrevMonth = viewModel::selectPreviousMonth,
                        onNextMonth = viewModel::selectNextMonth
                    )
                }
            }
        }
    }

    if (showAddSheet && state.wallets.isNotEmpty()) {
        AddTransactionSheet(
            initialMode = addSheetMode,
            editing = editingTx,
            wallets = state.wallets,
            categories = state.categories,
            currency = state.settings.currency,
            onDismiss = { showAddSheet = false; editingTx = null },
            onSaveTx = { existingId, type, amt, cat, wallet, ts, method, desc, note, linked ->
                viewModel.saveTransaction(existingId, type, amt, cat, wallet, ts, method, desc, note, linked)
            },
            onSaveTransfer = viewModel::createTransfer
        )
    }
}
