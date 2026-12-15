package com.anurag.activestudent.ui.tracurrency

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.anurag.activestudent.data.LedgerTx
import com.anurag.activestudent.data.TracurrencyEvent
import com.anurag.activestudent.data.formatRupees
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.ChoiceChips
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.DonutChart
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.Metric
import com.anurag.activestudent.ui.components.QrCodeImage
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.components.StripePaymentSheet
import com.anurag.activestudent.ui.theme.success
import com.anurag.activestudent.ui.theme.muted
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.InfoBanner
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale

private const val UPI_URI = "upi://pay?pa=tej.2334-6@waaxis&pn=Tracurrency&cu=INR"
private val NumberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

@Composable
fun TracurrencyScreen(state: TracurrencyUiState, viewModel: TracurrencyViewModel) {
    var showCreate by remember { mutableStateOf(false) }
    val event = state.selectedEvent

    AppScaffold(
        title = event?.fundTitle ?: "Transparent Campus Tracurrency",
        subtitle = when {
            event != null -> "Created: ${formatShortDate(event.createdAtMillis)}"
            state.isAdmin -> "Admin • Verified event budgets & ledgers"
            else -> "Verified event budgets & student ledgers"
        },
        onBack = event?.let { { viewModel.exitEvent() } },
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
        floatingActionButton = {
            if (state.isAdmin && event == null) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("New room") }
                )
            }
        }
    ) {
        when {
            event != null -> EventDetail(event, state, viewModel)
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                item {
                    InfoBanner(
                        Icons.AutoMirrored.Filled.ReceiptLong,
                        "Transparent Event Budgets & Ledgers",
                        "Real-time fund tracking, UPI credits, and verified event debits."
                    )
                }
                when {
                    state.isLoading -> item { LoadingBox("Loading rooms…") }
                    state.events.isEmpty() -> item {
                        EmptyState(Icons.Default.AccountBalanceWallet, "No fund rooms yet", "Event fund rooms you join show up here.")
                    }
                    else -> items(state.events, key = { it.id }) { ev ->
                        EventCard(ev, state.isAdmin, onOpen = { viewModel.openEvent(ev) }, onDelete = { viewModel.deleteRoom(ev.id) })
                    }
                }
            }
        }
    }

    if (showCreate) CreateRoomDialog(onDismiss = { showCreate = false }) { title, budget, min, fixed ->
        viewModel.createRoom(title, budget, min, fixed)
        showCreate = false
    }
}

@Composable
private fun EventCard(event: TracurrencyEvent, isAdmin: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    AppCard(onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CardTitleRow(event.fundTitle, DotStatus.Open)
                    Text("Created: ${formatShortDate(event.createdAtMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.muted)
                }
                if (isAdmin) {
                    IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete room", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row {
                Metric("Allocated budget", formatRupees(event.fundsGiven), Modifier.weight(1f))
                when {
                    event.fixedContribution > 0 -> Metric("Fixed contrib", formatRupees(event.fixedContribution), Modifier.weight(1f))
                    event.minContribution > 0 -> Metric("Min deposit", formatRupees(event.minContribution), Modifier.weight(1f))
                    else -> Metric("Contribution", "Any amount", Modifier.weight(1f))
                }
            }
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth().height(44.dp)) { Text("View ledger") }
        }
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete room?",
            text = "“${event.fundTitle}” will be deleted.",
            confirmLabel = "Delete",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
            destructive = true
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDetail(event: TracurrencyEvent, state: TracurrencyUiState, viewModel: TracurrencyViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        AppCard(Modifier.padding(16.dp)) {
            Row {
                Metric("Allocated budget", formatRupees(event.fundsGiven), Modifier.weight(1f))
                Metric("Live balance", formatRupees(state.liveBalance), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            Row {
                Metric("Collected", "+${formatRupees(state.totalCollected)}", Modifier.weight(1f), MaterialTheme.colorScheme.success)
                Metric("Verified spend", "−${formatRupees(state.totalSpent)}", Modifier.weight(1f))
            }
        }
        AppTabs(listOf("Ledger", if (state.isAdmin) "Expense" else "Contribute", "Analytics"), tab) { tab = it }
        when (tab) {
            0 -> LedgerTab(state.credits, state.debits, state.isAdmin, viewModel::deleteTx)
            1 -> TransactTab(event, state.isAdmin, state.isActionBusy, viewModel)
            else -> AnalyticsTab(state.credits)
        }
    }
}

@Composable
private fun LedgerTab(credits: List<LedgerTx>, debits: List<LedgerTx>, isAdmin: Boolean, onDelete: (LedgerTx) -> Unit) {
    var showCredits by remember { mutableStateOf(true) }
    val list = if (showCredits) credits else debits
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            val labels = listOf("Contributions (${credits.size})", "Expenses (${debits.size})")
            ChoiceChips(labels, labels[if (showCredits) 0 else 1], { showCredits = it == labels[0] }, bleed = 16.dp)
        }
        if (list.isEmpty()) {
            item { EmptyState(Icons.Default.ReceiptLong, if (showCredits) "No contributions yet" else "No expenses yet") }
        }
        items(list, key = { "${it.collection}_${it.id}" }) { tx ->
            val credit = tx.type == "credit"
            val cs = MaterialTheme.colorScheme
            Surface(
                shape = MaterialTheme.shapes.small,
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (isAdmin) 0.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (credit) tx.userName.ifBlank { tx.desc } else tx.desc.ifBlank { "Expense" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            listOf(
                                if (credit) "CREDIT" else "DEBIT",
                                if (tx.paymentMethod == "Stripe") "Card" else tx.paymentMethod.ifBlank { null },
                                if (credit) tx.desc else "by ${tx.userName}",
                                tx.dateStr
                            ).filterNot { it.isNullOrBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.muted
                        )
                    }
                    Text(
                        "${if (credit) "+" else "−"}${formatRupees(tx.amount)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (credit) cs.success else cs.onSurface
                    )
                    if (isAdmin) IconButton(onClick = { onDelete(tx) }) { Icon(Icons.Default.Delete, contentDescription = "Reverse", tint = cs.onSurfaceVariant) }
                }
            }
        }
    }
}

@Composable
private fun TransactTab(event: TracurrencyEvent, isAdmin: Boolean, isBusy: Boolean, viewModel: TracurrencyViewModel) {
    val context = LocalContext.current
    val fixed = event.fixedContribution
    var amount by remember(event.id) { mutableStateOf(if (!isAdmin && fixed > 0) fixed.toInt().toString() else "") }
    var purpose by remember(event.id) { mutableStateOf("") }
    var showCard by remember { mutableStateOf(false) }
    var editTitle by remember(event.id, event.fundTitle) { mutableStateOf(event.fundTitle) }
    var editMin by remember(event.id, event.minContribution) { mutableStateOf(event.minContribution.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var editFixed by remember(event.id, fixed) { mutableStateOf(fixed.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }

    fun reset() {
        if (isAdmin || fixed == 0.0) amount = ""
        purpose = ""
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Text(if (isAdmin) "Record expense" else "Contribute", style = MaterialTheme.typography.titleMedium)
                when {
                    isAdmin -> Unit
                    fixed > 0 -> Text("Fixed amount: ${formatRupees(fixed)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    event.minContribution > 0 -> Text("Minimum: ${formatRupees(event.minContribution)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = amount, onValueChange = { amount = it }, label = "Amount (₹)", keyboardOptions = NumberKeyboard)
                    AppTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        label = if (isAdmin) "Expense description" else "Note",
                        placeholder = if (isAdmin) "Stage lights" else "Event pass"
                    )
                    Spacer(Modifier.height(4.dp))
                    if (isAdmin) {
                        Button(
                            onClick = { viewModel.submitTransaction(amount, purpose, paymentMethod = "Cash"); reset() },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Record expense") }
                    } else {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        val valid = amt > 0 && (fixed == 0.0 || amt == fixed) &&
                            (event.minContribution == 0.0 || amt >= event.minContribution)
                        Button(onClick = { showCard = true }, enabled = !isBusy && valid, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pay by card")
                        }
                        OutlinedButton(
                            onClick = { viewModel.submitTransaction(amount, purpose, paymentMethod = "Offline/Cash"); reset() },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Record cash contribution") }
                    }
                }
            }
        }
        item {
            if (isAdmin) {
                AppCard {
                    Text("Room settings", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTextField(value = editTitle, onValueChange = { editTitle = it }, label = "Title")
                        AppTextField(value = editMin, onValueChange = { editMin = it }, label = "Min contribution (₹)", keyboardOptions = NumberKeyboard)
                        AppTextField(value = editFixed, onValueChange = { editFixed = it }, label = "Fixed contribution (₹)", keyboardOptions = NumberKeyboard)
                        Button(
                            onClick = { viewModel.saveSettings(event.id, editTitle, editMin, editFixed) },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save settings") }
                    }
                }
            } else {
                AppCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Pay via UPI", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        QrCodeImage(UPI_URI, size = 160.dp)
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, UPI_URI.toUri())) } }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open UPI app")
                        }
                    }
                }
            }
        }
    }

    if (showCard) {
        val user = viewModel.getCurrentUser()
        StripePaymentSheet(
            amount = amount.toDoubleOrNull() ?: 0.0,
            userFullName = user?.fullName?.takeIf { it.isNotBlank() } ?: "Student",
            onDismiss = { showCard = false },
            onPaymentSuccess = { result ->
                showCard = false
                viewModel.submitTransaction(
                    amountStr = amount,
                    purpose = purpose.ifBlank { "Card: ${result.cardBrand} ••••${result.cardLast4}" },
                    paymentMethod = "Stripe",
                    stripePaymentId = result.paymentId
                )
                reset()
            }
        )
    }
}

private val AnuragEmail = Regex("^(\\d{2})eg105([a-z])(\\d{2})@anurag\\.edu\\.in$")
private val BatchLabels = mapOf("26" to "1st year", "25" to "2nd year", "24" to "3rd year", "23" to "4th year")

@Composable
private fun AnalyticsTab(credits: List<LedgerTx>) {
    var year by remember { mutableStateOf("") }
    var section by remember { mutableStateOf("") }

    // total, contributors, breakdown (by section when a batch is picked, else by batch)
    val stats = remember(credits, year, section) {
        var total = 0.0
        var count = 0
        val breakdown = linkedMapOf<String, Int>()
        credits.forEach { tx ->
            val m = AnuragEmail.matchEntire(tx.userEmail.trim().lowercase(Locale.ROOT))
            if (m != null) {
                val batch = m.groupValues[1]
                val sec = m.groupValues[2].uppercase(Locale.ROOT)
                if ((year.isBlank() || batch == year) && (section.isBlank() || sec == section)) {
                    total += tx.amount
                    count++
                }
                val key = when {
                    year.isBlank() -> BatchLabels[batch] ?: "Batch $batch"
                    batch == year -> "Section $sec"
                    else -> null
                }
                if (key != null) breakdown[key] = (breakdown[key] ?: 0) + 1
            } else if (year.isBlank() && section.isBlank()) {
                breakdown["Other"] = (breakdown["Other"] ?: 0) + 1
                total += tx.amount
                count++
            }
        }
        Triple(total, count, breakdown.toList().sortedByDescending { it.second })
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Text("Batch", style = MaterialTheme.typography.labelLarge)
                ChoiceChips(listOf("", "25", "24", "23", "22"), year, { year = it }) { if (it.isBlank()) "All" else "Batch $it" }
                Spacer(Modifier.height(8.dp))
                Text("Section", style = MaterialTheme.typography.labelLarge)
                ChoiceChips(listOf("") + ('A'..'V').map(Char::toString), section, { section = it }) { it.ifBlank { "All" } }
                Spacer(Modifier.height(12.dp))
                Row {
                    Metric("Collected", formatRupees(stats.first), Modifier.weight(1f), MaterialTheme.colorScheme.success)
                    Metric("Contributors", "${stats.second}", align = Alignment.End)
                }
            }
        }
        item {
            AppCard {
                Text(if (year.isNotBlank()) "By section" else "By batch", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                if (stats.third.isEmpty()) {
                    Text("No contributor data yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    DonutChart(stats.third)
                }
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(onDismiss: () -> Unit, onCreate: (String, String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }
    var min by remember { mutableStateOf("") }
    var fixed by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New fund room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "InnoQuest #5")
                AppTextField(value = budget, onValueChange = { budget = it }, label = "Initial budget (₹)", keyboardOptions = NumberKeyboard)
                AppTextField(value = min, onValueChange = { min = it }, label = "Min contribution (optional)", keyboardOptions = NumberKeyboard)
                AppTextField(value = fixed, onValueChange = { fixed = it }, label = "Fixed contribution (optional)", keyboardOptions = NumberKeyboard)
            }
        },
        confirmButton = { Button(onClick = { onCreate(title, budget, min, fixed) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
