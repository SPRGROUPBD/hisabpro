package com.example.presentation.savings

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
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.local.SavingsGoalEntity
import com.example.presentation.HisabUiState
import com.example.presentation.components.EmptyStateCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.SavingsPurple
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onSaveGoal: (name: String, targetPoisha: Long, targetDateMillis: Long, desc: String) -> Unit,
    onAllocate: (goalId: String, deltaPoisha: Long, note: String) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalStrings.current
    val currency = state.settings.currency
    val language = state.settings.language
    var showAdd by remember { mutableStateOf(false) }
    var allocateGoal by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) } // goal, isDeposit

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.savingsGoals, fontWeight = FontWeight.Bold) },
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
                containerColor = SavingsPurple,
                contentColor = Color.White
            ) {
                Icon(Icons.Outlined.Add, contentDescription = strings.addGoal)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    strings.savingsSeparateNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = SavingsPurple
                )
            }
            if (state.savingsGoals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Savings,
                        title = strings.noDataYet,
                        subtitle = strings.noGoalsHint,
                        actionLabel = strings.addGoal,
                        onAction = { showAdd = true }
                    )
                }
            } else {
                items(state.savingsGoals, key = { it.id }) { goal ->
                    val ratio = if (goal.targetAmountPoisha > 0L) {
                        (goal.currentAmountPoisha.toFloat() / goal.targetAmountPoisha.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val isDone = goal.currentAmountPoisha >= goal.targetAmountPoisha
                    val allocs = state.savingsAllocations.filter { it.goalId == goal.id }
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
                                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${strings.targetDate}: ${DateUtils.formatDate(goal.targetDateMillis, strings)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ExpenseRed)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                                color = if (isDone) IncomeGreen else SavingsPurple,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${MoneyUtils.formatPoisha(goal.currentAmountPoisha, currency, language)} / ${MoneyUtils.formatPoisha(goal.targetAmountPoisha, currency, language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    MoneyUtils.formatPercent(ratio, language),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isDone) IncomeGreen else SavingsPurple,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isDone) {
                                Text(strings.goalCompleted, color = IncomeGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { allocateGoal = goal to true },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = SavingsPurple)
                                ) {
                                    Text(strings.addSavings, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { allocateGoal = goal to false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.withdrawSavings, maxLines = 1)
                                }
                            }
                            if (allocs.isNotEmpty()) {
                                Text(strings.goalHistory, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                allocs.take(3).forEach { a ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(DateUtils.formatDate(a.timestamp, strings), style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            MoneyUtils.formatPoisha(a.amountPoisha, currency, language, showSign = true),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (a.amountPoisha >= 0L) IncomeGreen else ExpenseRed
                                        )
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

    if (showAdd) {
        val context = LocalContext.current
        var name by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var targetDate by remember { mutableLongStateOf(System.currentTimeMillis() + 90L * 86_400_000L) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addGoal, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it; err = null }, label = { Text(strings.goalName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(target, { target = it; err = null }, label = { Text("${strings.targetAmount} (${currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = targetDate }
                        DatePickerDialog(context, { _, y, m, d ->
                            cal.set(y, m, d); targetDate = cal.timeInMillis
                        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.targetDate}: ${DateUtils.formatDate(targetDate, strings)}")
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text(strings.description) }, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(target)
                    if (name.isBlank()) err = strings.requiredField
                    else if (poisha == null || poisha <= 0L) err = strings.invalidAmount
                    else { onSaveGoal(name, poisha, targetDate, desc); showAdd = false }
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }

    allocateGoal?.let { (goal, isDeposit) ->
        var amtText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { allocateGoal = null },
            title = { Text(if (isDeposit) strings.addSavings else strings.withdrawSavings, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(amtText, { amtText = it; err = null }, label = { Text("${strings.amount} (${currency.symbol})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text(strings.noteOptional) }, modifier = Modifier.fillMaxWidth())
                    if (err != null) Text(err ?: "", color = ExpenseRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val poisha = MoneyUtils.parseToPoisha(amtText)
                    if (poisha == null || poisha <= 0L) {
                        err = strings.invalidAmount
                    } else if (!isDeposit && poisha > goal.currentAmountPoisha) {
                        err = strings.withdrawExceedsBalance
                    } else {
                        onAllocate(goal.id, if (isDeposit) poisha else -poisha, note)
                        allocateGoal = null
                    }
                }) { Text(strings.confirm) }
            },
            dismissButton = { TextButton(onClick = { allocateGoal = null }) { Text(strings.cancel) } }
        )
    }
}
