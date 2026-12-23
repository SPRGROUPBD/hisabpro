package com.example.presentation.loans

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalStrings
import com.example.core.util.DateUtils
import com.example.core.util.MoneyUtils
import com.example.data.local.LoanEntity
import com.example.domain.model.LoanType
import com.example.presentation.HisabUiState
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealPrimary
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onSaveLoan: (type: String, person: String, amountPoisha: Long, dateMillis: Long, dueMillis: Long, desc: String) -> Unit,
    onRepay: (loanId: String, amountPoisha: Long, note: String) -> Unit,
    onDeleteLoan: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var repayTarget by remember { mutableStateOf<LoanEntity?>(null) }

    val activeType = if (tabIndex == 0) LoanType.LENT.key else LoanType.BORROWED.key
    val filteredLoans = remember(state.loans, activeType) {
        state.loans.filter { it.type == activeType }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.loansAndDues, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = TealPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addLoan)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text(strings.moneyLent) }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text(strings.moneyBorrowed) }
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        strings.loanSeparateNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (filteredLoans.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Handshake,
                            title = strings.noDataYet,
                            subtitle = strings.noLoansHint,
                            actionLabel = strings.addLoan,
                            onAction = { showAdd = true }
                        )
                    }
                } else {
                    items(filteredLoans, key = { it.id }) { loan ->
                        val remaining = (loan.principalPoisha - loan.repaidPoisha).coerceAtLeast(0L)
                        val ratio = if (loan.principalPoisha > 0L) {
                            (loan.repaidPoisha.toFloat() / loan.principalPoisha.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val settled = remaining == 0L
                        val payments = state.loanPayments.filter { it.loanId == loan.id }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(loan.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${strings.dueDate}: ${DateUtils.formatDate(loan.dueDateMillis, strings)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteLoan(loan.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ExpenseRed)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                    color = if (settled) IncomeGreen else TealPrimary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${strings.repaid}: ${MoneyUtils.formatPoisha(loan.repaidPoisha, currency, language)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        if (settled) strings.settled else "${strings.remaining}: ${MoneyUtils.formatPoisha(remaining, currency, language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (settled) IncomeGreen else ExpenseRed
                                    )
                                }
                                if (!settled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { repayTarget = loan },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(strings.partialRepayment, maxLines = 1) }
                                        OutlinedButton(
                                            onClick = { onRepay(loan.id, remaining, strings.fullRepayment) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text(strings.fullRepayment, maxLines = 1) }
                                    }
                                }
                                if (payments.isNotEmpty()) {
                                    Text(strings.paymentHistory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    payments.take(3).forEach { p ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(DateUtils.formatDate(p.timestamp, strings), style = MaterialTheme.typography.bodySmall)
                                            Text(MoneyUtils.formatPoisha(p.amountPoisha, currency, language), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = IncomeGreen)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showAdd) {
        val context = LocalContext.current
        var type by remember { mutableStateOf(activeType) }
        var person by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var dueMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 30L * 86_400_000L) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addLoan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == LoanType.LENT.key, onClick = { type = LoanType.LENT.key }, label = { Text(strings.moneyLent) })
                        FilterChip(selected = type == LoanType.BORROWED.key, onClick = { type = LoanType.BORROWED.key }, label = { Text(strings.moneyBorrowed) })
                    }
                    OutlinedTextField(person, { person = it; err = null }, label = { Text(strings.personName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(amount, { amount = it; err = null }, label = { Text("${strings.amount} (${currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dueMillis }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); dueMillis = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.dueDate}: ${DateUtils.formatDate(dueMillis, strings)}")
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text(strings.description) }, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(amount)
                    if (person.isBlank()) err = strings.requiredField
                    else if (poisha == null || poisha <= 0L) err = strings.invalidAmount
                    else { onSaveLoan(type, person, poisha, System.currentTimeMillis(), dueMillis, desc); showAdd = false }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }

    repayTarget?.let { loan ->
        val remaining = (loan.principalPoisha - loan.repaidPoisha).coerceAtLeast(0L)
        var amt by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { repayTarget = null },
            title = { Text(strings.recordRepayment, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${strings.remaining}: ${MoneyUtils.formatPoisha(remaining, currency, language)}")
                    OutlinedTextField(amt, { amt = it; err = null }, label = { Text("${strings.amount} (${currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text(strings.noteOptional) }, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(amt)
                    if (poisha == null || poisha <= 0L) err = strings.invalidAmount
                    else if (poisha > remaining) err = strings.repayExceedsRemaining
                    else { onRepay(loan.id, poisha, note); repayTarget = null }
                }) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { repayTarget = null }) { Text(strings.cancel) } }
        )
    }
}
