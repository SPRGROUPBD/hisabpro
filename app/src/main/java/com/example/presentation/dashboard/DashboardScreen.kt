package com.example.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.domain.model.AccountingCalculator
import com.example.domain.model.MonthlyChartPoint
import com.example.domain.model.TransactionType
import com.example.presentation.HisabUiState
import com.example.presentation.components.CategoryDonutChart
import com.example.presentation.components.EmptyStateCard
import com.example.presentation.components.IncomeExpenseBarChart
import com.example.presentation.components.MonthSelectorBar
import com.example.presentation.components.SectionHeader
import com.example.presentation.components.SyncStatusPill
import com.example.presentation.components.TransactionRow
import com.example.presentation.components.walletIconFor
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsPurple
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealPrimaryDark
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.WarningAmber

@Composable
fun DashboardScreen(
    state: HisabUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onQuickAdd: (TransactionType) -> Unit,
    onQuickTransfer: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenWallets: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenSavings: () -> Unit,
    onOpenLoans: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenCalendar: () -> Unit,
    onTransactionClick: (String) -> Unit
) {
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language

    val (mStart, mEnd) = remember(state.selectedYear, state.selectedMonth) {
        DateUtils.monthRangeMillis(state.selectedYear, state.selectedMonth)
    }
    val monthTxs = remember(state.transactions, mStart, mEnd) {
        state.transactions.filter { it.timestamp in mStart..mEnd }
    }
    val totalBalance = remember(state.wallets, state.transactions) {
        AccountingCalculator.totalBalance(state.wallets, state.transactions)
    }
    val monthIncome = remember(monthTxs) { AccountingCalculator.totalIncome(monthTxs) }
    val monthExpense = remember(monthTxs) { AccountingCalculator.netExpense(monthTxs) }
    val monthSavings = monthIncome - monthExpense

    val overallBudget = remember(state.budgets, state.selectedYear, state.selectedMonth) {
        state.budgets.firstOrNull {
            it.categoryId == null && it.year == state.selectedYear && it.month == state.selectedMonth
        }
    }
    val totalSavingsTarget = remember(state.savingsGoals) { state.savingsGoals.sumOf { it.targetAmountPoisha } }
    val totalSavingsSaved = remember(state.savingsGoals) { state.savingsGoals.sumOf { it.currentAmountPoisha } }
    val breakdown = remember(monthTxs) { AccountingCalculator.expenseBreakdown(monthTxs) }
    val chartPoints = remember(state.transactions, state.selectedYear, state.selectedMonth) {
        DateUtils.lastNMonths(state.selectedYear, state.selectedMonth, 6).map { (y, m) ->
            val (s, e) = DateUtils.monthRangeMillis(y, m)
            val list = state.transactions.filter { it.timestamp in s..e }
            val inc = AccountingCalculator.totalIncome(list)
            val exp = AccountingCalculator.netExpense(list)
            MonthlyChartPoint(y, m, inc, exp, inc - exp)
        }
    }
    val walletMap = remember(state.wallets) { state.wallets.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting + Sync pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.user?.name ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SyncStatusPill(pendingCount = state.pendingSyncCount)
            }
        }

        // Month selector
        item {
            MonthSelectorBar(
                year = state.selectedYear,
                month = state.selectedMonth,
                onPrev = onPrevMonth,
                onNext = onNextMonth
            )
        }

        // Premium Total Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(SlateSecondary, TealPrimaryDark, TealPrimary)
                        )
                    )
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = strings.totalBalance,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = MoneyUtils.formatPoisha(totalBalance, currency, language),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dashboard_total_balance")
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BalanceMiniStat(
                            label = strings.totalIncome,
                            amount = MoneyUtils.formatPoisha(monthIncome, currency, language),
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            tint = Color(0xFF86EFAC),
                            modifier = Modifier.weight(1f)
                        )
                        BalanceMiniStat(
                            label = strings.totalExpense,
                            amount = MoneyUtils.formatPoisha(monthExpense, currency, language),
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.monthlySavings,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = MoneyUtils.formatPoisha(monthSavings, currency, language, showSign = true),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (monthSavings >= 0L) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
                        )
                    }
                }
            }
        }

        // Quick Actions (Income / Expense / Transfer)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionButton(
                    label = strings.quickAddIncome,
                    icon = Icons.Outlined.Add,
                    container = IncomeGreen.copy(alpha = 0.13f),
                    content = IncomeGreen,
                    onClick = { onQuickAdd(TransactionType.INCOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_income")
                )
                QuickActionButton(
                    label = strings.quickAddExpense,
                    icon = Icons.Outlined.Add,
                    container = ExpenseRed.copy(alpha = 0.13f),
                    content = ExpenseRed,
                    onClick = { onQuickAdd(TransactionType.EXPENSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_expense")
                )
                QuickActionButton(
                    label = strings.quickTransfer,
                    icon = Icons.Outlined.SwapHoriz,
                    container = TransferBlue.copy(alpha = 0.13f),
                    content = TransferBlue,
                    onClick = onQuickTransfer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_transfer")
                )
            }
        }

        // Feature Quick Tools Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickTools)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolShortcutTile(strings.wallets, Icons.Outlined.AccountBalanceWallet, TealPrimary, onOpenWallets, Modifier.weight(1f))
                    ToolShortcutTile(strings.budgets, Icons.Outlined.PieChart, WarningAmber, onOpenBudgets, Modifier.weight(1f))
                    ToolShortcutTile(strings.savingsGoals, Icons.Outlined.Savings, SavingsPurple, onOpenSavings, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolShortcutTile(strings.loansAndDues, Icons.Outlined.Handshake, Color(0xFF0284C7), onOpenLoans, Modifier.weight(1f))
                    ToolShortcutTile(strings.recurringTransactions, Icons.Outlined.Repeat, Color(0xFFEA580C), onOpenRecurring, Modifier.weight(1f))
                    ToolShortcutTile(strings.calendarView, Icons.Outlined.CalendarMonth, IncomeGreen, onOpenCalendar, Modifier.weight(1f))
                }
            }
        }

        // Monthly Budget Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBudgets),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.monthlyBudget, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (overallBudget != null) {
                            val pct = (monthExpense.toFloat() / overallBudget.limitPoisha.coerceAtLeast(1L)).coerceAtLeast(0f)
                            Text(
                                text = MoneyUtils.formatPercent(pct, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    pct >= 1f -> ExpenseRed
                                    pct >= 0.9f -> Color(0xFFEA580C)
                                    pct >= 0.7f -> WarningAmber
                                    else -> TealPrimary
                                }
                            )
                        }
                    }
                    if (overallBudget == null) {
                        Text(
                            text = strings.noBudgetHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val ratio = (monthExpense.toFloat() / overallBudget.limitPoisha.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        val barColor = when {
                            ratio >= 1f -> ExpenseRed
                            ratio >= 0.9f -> Color(0xFFEA580C)
                            ratio >= 0.7f -> WarningAmber
                            else -> TealPrimary
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = barColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${strings.usedBudget}: ${MoneyUtils.formatPoisha(monthExpense, currency, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${strings.remainingBudget}: ${MoneyUtils.formatPoisha(overallBudget.limitPoisha - monthExpense, currency, language)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Wallet Balance Summary Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.walletsSummary, actionLabel = strings.seeAll, onAction = onOpenWallets)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.wallets, key = { it.id }) { wallet ->
                        val bal = AccountingCalculator.walletBalance(wallet, state.transactions)
                        Surface(
                            onClick = onOpenWallets,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.width(152.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(wallet.colorHex).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = walletIconFor(wallet.type),
                                        contentDescription = null,
                                        tint = Color(wallet.colorHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = wallet.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = MoneyUtils.formatPoisha(bal, currency, language),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bal < 0L) ExpenseRed else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Savings Progress Card
        if (state.savingsGoals.isNotEmpty()) {
            item {
                val ratio = if (totalSavingsTarget > 0L) {
                    (totalSavingsSaved.toFloat() / totalSavingsTarget.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSavings),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(strings.savingsProgress, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = MoneyUtils.formatPercent(ratio, language),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SavingsPurple
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = SavingsPurple,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text(
                            text = "${MoneyUtils.formatPoisha(totalSavingsSaved, currency, language)} / ${MoneyUtils.formatPoisha(totalSavingsTarget, currency, language)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Income vs Expense Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(strings.incomeVsExpense, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    IncomeExpenseBarChart(points = chartPoints)
                }
            }
        }

        // Expense Breakdown Donut Chart
        if (breakdown.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(strings.expenseBreakdown, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        CategoryDonutChart(slices = breakdown, currency = currency)
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = strings.recentTransactions,
                actionLabel = if (state.transactions.isNotEmpty()) strings.seeAll else null,
                onAction = onOpenTransactions
            )
        }
        if (state.transactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = strings.noDataYet,
                    subtitle = strings.addFirstTransactionHint,
                    actionLabel = strings.quickAddExpense,
                    onAction = { onQuickAdd(TransactionType.EXPENSE) }
                )
            }
        } else {
            items(state.transactions.take(6), key = { it.id }) { tx ->
                TransactionRow(
                    tx = tx,
                    walletName = walletMap[tx.walletId]?.name ?: "",
                    currency = currency,
                    onClick = { onTransactionClick(tx.id) }
                )
            }
        }
    }
}

@Composable
private fun BalanceMiniStat(
    label: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
            Text(amount, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = container
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ToolShortcutTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
