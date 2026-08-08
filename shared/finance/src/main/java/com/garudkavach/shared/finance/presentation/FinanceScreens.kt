package com.garudkavach.shared.finance.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkEmptyState
import com.garudkavach.core.designsystem.component.GkLoadingState
import com.garudkavach.core.network.model.Expense
import com.garudkavach.core.network.model.Invoice
import com.garudkavach.core.network.model.Payroll
import java.text.NumberFormat
import java.util.Locale

@Composable
fun InvoicesRoute(modifier: Modifier = Modifier, vm: InvoiceViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    Notice(state.notice, snackbar, vm::dismissNotice)
    Scaffold(modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text("Invoices", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            FilterRow(listOf("all", "pending", "paid", "refunded"), state.filter, vm::setFilter)
            when {
                state.loading -> GkLoadingState()
                state.error != null -> FinanceError(state.error!!, vm::retry)
                state.items.isEmpty() -> GkEmptyState("No invoices match this filter.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(state.items, key = Invoice::id) { invoice ->
                        Card(onClick = { vm.select(invoice.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(15.dp)) {
                                Row { Text(invoice.clientName ?: "Invoice #${invoice.id}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(invoice.status) }
                                Text(invoice.service ?: "No service")
                                Text(money(invoice.amount), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
    state.selected?.let { InvoiceDialog(it, state.mutating, vm::dismissDetail, vm::update) }
}

@Composable
private fun InvoiceDialog(invoice: Invoice, mutating: Boolean, dismiss: () -> Unit, update: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Invoice #${invoice.id}") },
        text = {
            Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Detail("Client", invoice.clientName); Detail("Email", invoice.clientEmail); Detail("Phone", invoice.clientPhone)
                Detail("Service", invoice.service); Detail("Amount", money(invoice.amount)); Detail("Status", invoice.status)
                Detail("Issued", invoice.issuedAt); Detail("Payment ref", invoice.paymentRef)
                if (invoice.status != "paid") Button({ update("paid") }, Modifier.fillMaxWidth(), enabled = !mutating) { Text("Mark paid") }
                if (invoice.status == "paid") OutlinedButton({ update("refunded") }, Modifier.fillMaxWidth(), enabled = !mutating) { Text("Mark refunded") }
            }
        },
        confirmButton = { TextButton(dismiss) { Text("Close") } },
    )
}

@Composable
fun ExpensesRoute(modifier: Modifier = Modifier, vm: ExpenseViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    Notice(state.notice, snackbar, vm::dismissNotice)
    Scaffold(modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Expenses", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(vm::open) { Text("Add") }
            }
            when {
                state.loading -> GkLoadingState()
                state.error != null -> FinanceError(state.error!!, vm::retry)
                state.items.isEmpty() -> GkEmptyState("No expenses recorded.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(state.items, key = Expense::id) { expense ->
                        Card(onClick = { vm.select(expense.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(15.dp)) {
                                Row { Text(expense.category ?: "Uncategorized", Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(money(expense.amount)) }
                                Text(expense.expenseDate); expense.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (state.editor) ExpenseEditor(state.saving, vm::close, vm::save)
    state.selected?.let { expense ->
        AlertDialog(
            onDismissRequest = vm::dismissDetail,
            title = { Text(expense.category ?: "Expense #${expense.id}") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(7.dp)) { Detail("Amount", money(expense.amount)); Detail("Date", expense.expenseDate); Detail("Description", expense.description); Detail("Added by", expense.addedByName ?: expense.addedByEmail) } },
            confirmButton = { TextButton(vm::dismissDetail) { Text("Close") } },
        )
    }
}

@Composable
private fun ExpenseEditor(saving: Boolean, dismiss: () -> Unit, save: (ExpenseDraft) -> Unit) {
    var draft by remember { mutableStateOf(ExpenseDraft()) }
    AlertDialog(
        onDismissRequest = { if (!saving) dismiss() }, title = { Text("Add expense") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(draft.category, { draft = draft.copy(category = it) }, Modifier.fillMaxWidth(), label = { Text("Category") })
            OutlinedTextField(draft.amount, { draft = draft.copy(amount = it) }, Modifier.fillMaxWidth(), label = { Text("Amount") })
            OutlinedTextField(draft.date, { draft = draft.copy(date = it) }, Modifier.fillMaxWidth(), label = { Text("Date (YYYY-MM-DD)") })
            OutlinedTextField(draft.description, { draft = draft.copy(description = it) }, Modifier.fillMaxWidth(), label = { Text("Description") }, minLines = 2)
        } },
        confirmButton = { Button({ save(draft) }, enabled = !saving) { Text("Add") } },
        dismissButton = { TextButton(dismiss, enabled = !saving) { Text("Cancel") } },
    )
}

@Composable
fun FinancePayrollRoute(modifier: Modifier = Modifier, vm: FinancePayrollViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }; Notice(state.notice, snackbar, vm::dismissNotice)
    Scaffold(modifier, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TitleMonth("Payroll Review", state.month, vm::setMonth)
            when {
                state.loading -> GkLoadingState()
                state.error != null -> FinanceError(state.error!!, vm::retry)
                state.items.isEmpty() -> GkEmptyState("No finalized payroll for ${state.month}.")
                else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(state.items, key = { it.id ?: it.guardId }) { payroll -> PayrollCard(payroll) { payroll.id?.let(vm::select) } }
                }
            }
        }
    }
    state.selected?.let { payroll ->
        AlertDialog(
            onDismissRequest = vm::dismissDetail, title = { Text(payroll.guardName ?: "Payroll #${payroll.id}") },
            text = { Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Detail("Month", payroll.month); Detail("Hours", "${payroll.totalHours} (${payroll.overtimeHours} OT)")
                Detail("Rate", money(payroll.ratePerHour)); Detail("Total", money(payroll.totalPay)); Detail("Status", payroll.status)
                Text("${payroll.shifts.size} included shifts")
                if (payroll.status != "paid") Button({ vm.update("paid") }, Modifier.fillMaxWidth(), enabled = !state.mutating) { Text("Mark paid") }
                else OutlinedButton({ vm.update("pending") }, Modifier.fillMaxWidth(), enabled = !state.mutating) { Text("Revert to pending") }
            } },
            confirmButton = { TextButton(vm::dismissDetail) { Text("Close") } },
        )
    }
}

@Composable private fun PayrollCard(payroll: Payroll, click: () -> Unit) = Card(onClick = click, modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(15.dp)) { Row { Text(payroll.guardName ?: "Guard #${payroll.guardId}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(payroll.status) }; Text(money(payroll.totalPay), style = MaterialTheme.typography.titleMedium); Text("${payroll.totalHours}h · ${payroll.overtimeHours}h OT") } }
@Composable private fun TitleMonth(title: String, month: String, change: (String) -> Unit) = Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); OutlinedTextField(month, change, Modifier.fillMaxWidth(), label = { Text("Month (YYYY-MM)") }, singleLine = true) }
@Composable private fun FilterRow(values: List<String>, selected: String, select: (String) -> Unit) = LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(values) { value -> FilterChip(selected == value, { select(value) }, { Text(value.replaceFirstChar(Char::uppercase)) }) } }
@Composable private fun Detail(label: String, value: String?) = Column { Text(label, style = MaterialTheme.typography.labelSmall); Text(value ?: "Not provided") }
@Composable private fun FinanceError(message: String, retry: () -> Unit) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(message, color = MaterialTheme.colorScheme.error); OutlinedButton(retry) { Text("Try again") } } }
@Composable private fun Notice(message: String?, host: SnackbarHostState, dismiss: () -> Unit) { LaunchedEffect(message) { message?.let { host.showSnackbar(it); dismiss() } } }
private fun money(value: Double) = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
