package com.anurag.activestudent.ui.tracurrency

import com.anurag.activestudent.data.parseAnuragEmail
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anurag.activestudent.data.LedgerTx
import com.anurag.activestudent.data.TracurrencyEvent
import com.anurag.activestudent.data.formatRupees
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppSheet
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.BlueButton
import com.anurag.activestudent.ui.components.BtnSize
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.ChoiceChips
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.DonutChart
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.FieldLabel
import com.anurag.activestudent.ui.components.InfoBanner
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.MetaText
import com.anurag.activestudent.ui.components.Metric
import com.anurag.activestudent.ui.components.StatusDot
import com.anurag.activestudent.ui.theme.success
import java.util.Locale

private const val UPI_PAYEE = "tej.2334-6@waaxis"
private val NumberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

/** The amount a student pays from the sheet: fixed, else minimum, else null (student types it). */
private val TracurrencyEvent.presetAmount get() = fixedContribution.takeIf { it > 0 } ?: minContribution.takeIf { it > 0 }

@Composable
fun TracurrencyScreen(state: TracurrencyUiState, viewModel: TracurrencyViewModel) {
    var showCreate by remember { mutableStateOf(false) }
    val event = state.selectedEvent
    val adminEvent = event?.takeIf { state.isAdmin }
    val paid = remember(state.myCredits) { state.myCredits.groupBy { it.eventId }.mapValues { (_, l) -> l.sumOf { it.amount } } }

    AppScaffold(
        title = adminEvent?.fundTitle ?: "Transparent Campus Tracurrency",
        subtitle = when {
            adminEvent != null -> "Created: ${formatShortDate(adminEvent.createdAtMillis)}"
            state.isAdmin -> "Admin • Verified event budgets & ledgers"
            else -> "Verified event budgets & student ledgers"
        },
        onBack = adminEvent?.let { { viewModel.exitEvent() } },
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
        actionIcon = if (adminEvent == null) Icons.Outlined.AccountBalanceWallet else null,
        actionLabel = "Ledger status",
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
        if (adminEvent != null) {
            EventDetail(adminEvent, state, viewModel)
            return@AppScaffold
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
            item {
                InfoBanner(
                    Icons.AutoMirrored.Filled.ReceiptLong,
                    "Transparent Event Budgets & Ledgers",
                    "Real-time fund tracking, atomic UPI credits, and verified event debits."
                )
            }
            item { DotLegend() }
            when {
                state.isLoading -> item { LoadingBox("Loading rooms…") }
                state.events.isEmpty() -> item {
                    EmptyState(Icons.Default.AccountBalanceWallet, "No fund rooms yet", "Event fund rooms you join show up here.")
                }
                else -> items(state.events, key = { it.id }) { ev ->
                    EventCard(ev, paid[ev.id], state.isAdmin, onOpen = { viewModel.openEvent(ev) }, onDelete = { viewModel.deleteRoom(ev.id) })
                }
            }
        }
    }

    if (!state.isAdmin && event != null) LedgerSheet(event, state, paid[event.id], viewModel)
    if (showCreate) CreateRoomDialog(onDismiss = { showCreate = false }) { title, budget, min, fixed ->
        viewModel.createRoom(title, budget, min, fixed)
        showCreate = false
    }
}

@Composable
private fun EventCard(event: TracurrencyEvent, paid: Double?, isAdmin: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CardTitleRow(event.fundTitle, if (paid != null) DotStatus.Done else DotStatus.Open)
                MetaText(listOfNotNull("Created: ${formatShortDate(event.createdAtMillis)}", paid?.let { "Paid ${formatRupees(it)}" }).joinToString(" • "))
            }
            if (isAdmin) {
                IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete room", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Metric("Allocated budget", formatRupees(event.fundsGiven), Modifier.weight(1f))
            when {
                event.fixedContribution > 0 -> Metric("Fixed contrib", formatRupees(event.fixedContribution), Modifier.weight(1f))
                event.minContribution > 0 -> Metric("Min deposit", formatRupees(event.minContribution), Modifier.weight(1f))
                else -> Metric("Contribution", "Any amount", Modifier.weight(1f))
            }
        }
        BlueButton(if (isAdmin) "Manage Ledger" else "View Ledger", onOpen, size = BtnSize.Full)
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

/** Student ledger: metrics, every credit/debit, and a one-tap UPI contribution. */
@Composable
private fun LedgerSheet(event: TracurrencyEvent, state: TracurrencyUiState, paid: Double?, viewModel: TracurrencyViewModel) {
    val cs = MaterialTheme.colorScheme
    var amount by remember(event.id) { mutableStateOf(event.presetAmount?.toInt()?.toString().orEmpty()) }
    // UPI apps return "…&Status=SUCCESS&txnId=…" in the "response" extra.
    val upi = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val response = result.data?.getStringExtra("response").orEmpty()
        val fields = response.split('&').associate { it.substringBefore('=').lowercase(Locale.ROOT) to it.substringAfter('=', "") }
        if (result.resultCode == Activity.RESULT_OK && fields["status"].equals("success", ignoreCase = true)) {
            viewModel.submitTransaction(amount, "UPI contribution", paymentMethod = "UPI", stripePaymentId = fields["txnid"].orEmpty())
        } else {
            viewModel.notify("UPI payment was not completed.")
        }
    }
    val entries = remember(state.credits, state.debits) { (state.credits + state.debits).sortedByDescending { it.timestampMillis } }

    AppSheet(
        onDismiss = viewModel::exitEvent,
        header = {
            StatusDot(if (paid != null) DotStatus.Done else DotStatus.Open)
            Text(event.fundTitle, style = MaterialTheme.typography.titleMedium)
        }
    ) {
        Row(Modifier.padding(top = 4.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Metric("Allocated budget", formatRupees(event.fundsGiven), Modifier.weight(1f))
            Metric("Verified spend", formatRupees(state.totalSpent), Modifier.weight(1f))
        }
        Column(Modifier.padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (entries.isEmpty()) MetaText("No ledger entries yet.")
            entries.forEach { LedgerEntry(it) }
        }
        when {
            paid != null && event.presetAmount != null -> BlueButton("Contribution Paid ✓", {}, size = BtnSize.Full, completed = true)
            else -> {
                if (event.presetAmount == null) {
                    AppTextField(amount, { amount = it }, "Amount (₹)", Modifier.padding(bottom = 12.dp), keyboardOptions = NumberKeyboard)
                }
                val amt = amount.toDoubleOrNull()
                BlueButton(
                    text = "Pay ${amt?.let { formatRupees(it) } ?: "₹"} via UPI",
                    onClick = {
                        val uri = Uri.Builder().scheme("upi").authority("pay")
                            .appendQueryParameter("pa", UPI_PAYEE)
                            .appendQueryParameter("pn", "Tracurrency")
                            .appendQueryParameter("am", String.format(Locale.US, "%.2f", amt ?: 0.0))
                            .appendQueryParameter("cu", "INR")
                            .appendQueryParameter("tn", event.fundTitle)
                            .build()
                        runCatching { upi.launch(Intent(Intent.ACTION_VIEW, uri)) }
                            .onFailure { viewModel.notify("No UPI app found on this phone.") }
                    },
                    size = BtnSize.Full,
                    enabled = !state.isActionBusy && amt != null && amt > 0
                )
            }
        }
    }
}

@Composable
private fun LedgerEntry(tx: LedgerTx, trailing: (@Composable () -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val credit = tx.type == "credit"
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerHigh)
            .border(1.dp, cs.outlineVariant, shape)
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = if (trailing != null) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (credit) tx.userName.ifBlank { tx.desc } else tx.desc.ifBlank { "Expense" },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            MetaText(listOf(if (credit) "CREDIT" else "DEBIT", if (tx.status == "Pending") "PENDING" else "", tx.dateStr).filter(String::isNotBlank).joinToString(" • "))
        }
        Text(
            "${if (credit) "+" else "-"}${formatRupees(tx.amount)}",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (credit) cs.success else cs.onSurface
        )
        trailing?.invoke()
    }
}

@Composable
private fun EventDetail(event: TracurrencyEvent, state: TracurrencyUiState, viewModel: TracurrencyViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        AppCard(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Allocated budget", formatRupees(event.fundsGiven), Modifier.weight(1f))
                Metric("Live balance", formatRupees(state.liveBalance), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Collected", "+${formatRupees(state.totalCollected)}", Modifier.weight(1f), MaterialTheme.colorScheme.success)
                Metric("Verified spend", "-${formatRupees(state.totalSpent)}", Modifier.weight(1f))
            }
        }
        AppTabs(listOf("Ledger", "Expense", "Analytics"), tab) { tab = it }
        when (tab) {
            0 -> LedgerTab(state.credits, state.debits, viewModel::deleteTx, viewModel::confirmTx)
            1 -> AdminTab(event, state.isActionBusy, viewModel)
            else -> AnalyticsTab(state.credits)
        }
    }
}

@Composable
private fun LedgerTab(credits: List<LedgerTx>, debits: List<LedgerTx>, onDelete: (LedgerTx) -> Unit, onConfirm: (LedgerTx) -> Unit) {
    var showCredits by remember { mutableStateOf(true) }
    val list = if (showCredits) credits else debits
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            val labels = listOf("Contributions (${credits.size})", "Expenses (${debits.size})")
            ChoiceChips(labels, labels[if (showCredits) 0 else 1], { showCredits = it == labels[0] })
        }
        if (list.isEmpty()) {
            item { EmptyState(Icons.AutoMirrored.Filled.ReceiptLong, if (showCredits) "No contributions yet" else "No expenses yet") }
        }
        items(list, key = { "${it.collection}_${it.id}" }) { tx ->
            LedgerEntry(tx) {
                if (tx.status == "Pending") IconButton(onClick = { onConfirm(tx) }) { Icon(Icons.Default.CheckCircle, contentDescription = "Confirm payment", tint = MaterialTheme.colorScheme.primary) }
                IconButton(onClick = { onDelete(tx) }) { Icon(Icons.Default.Delete, contentDescription = "Reverse", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun AdminTab(event: TracurrencyEvent, isBusy: Boolean, viewModel: TracurrencyViewModel) {
    var amount by remember(event.id) { mutableStateOf("") }
    var purpose by remember(event.id) { mutableStateOf("") }
    var editTitle by remember(event.id, event.fundTitle) { mutableStateOf(event.fundTitle) }
    var editMin by remember(event.id, event.minContribution) { mutableStateOf(event.minContribution.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }
    var editFixed by remember(event.id, event.fixedContribution) { mutableStateOf(event.fixedContribution.takeIf { it > 0 }?.toInt()?.toString().orEmpty()) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Text("Record expense", style = MaterialTheme.typography.titleMedium)
                AppTextField(value = amount, onValueChange = { amount = it }, label = "Amount (₹)", keyboardOptions = NumberKeyboard)
                AppTextField(value = purpose, onValueChange = { purpose = it }, label = "Expense description", placeholder = "Stage lights")
                BlueButton(
                    "Record expense",
                    { viewModel.submitTransaction(amount, purpose, paymentMethod = "Cash"); amount = ""; purpose = "" },
                    size = BtnSize.Full,
                    enabled = !isBusy
                )
            }
        }
        item {
            AppCard {
                Text("Room settings", style = MaterialTheme.typography.titleMedium)
                AppTextField(value = editTitle, onValueChange = { editTitle = it }, label = "Title")
                AppTextField(value = editMin, onValueChange = { editMin = it }, label = "Min contribution (₹)", keyboardOptions = NumberKeyboard)
                AppTextField(value = editFixed, onValueChange = { editFixed = it }, label = "Fixed contribution (₹)", keyboardOptions = NumberKeyboard)
                BlueButton("Save settings", { viewModel.saveSettings(event.id, editTitle, editMin, editFixed) }, size = BtnSize.Full, enabled = !isBusy)
            }
        }
    }
}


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
            val m = parseAnuragEmail(tx.userEmail)
            if (m.batch.isNotBlank()) {
                val batch = m.batch
                val sec = m.section
                if ((year.isBlank() || batch == year) && (section.isBlank() || sec == section)) {
                    total += tx.amount
                    count++
                }
                val key = when {
                    year.isBlank() -> "${m.yearOfStudy} ($batch)"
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
                FieldLabel("Batch")
                ChoiceChips(listOf("", "25", "24", "23", "22"), year, { year = it }) { if (it.isBlank()) "All" else "Batch $it" }
                FieldLabel("Section")
                ChoiceChips(listOf("") + ('A'..'V').map(Char::toString), section, { section = it }) { it.ifBlank { "All" } }
                Row {
                    Metric("Collected", formatRupees(stats.first), Modifier.weight(1f), MaterialTheme.colorScheme.success)
                    Metric("Contributors", "${stats.second}", align = Alignment.End)
                }
            }
        }
        item {
            AppCard {
                Text(if (year.isNotBlank()) "By section" else "By batch", style = MaterialTheme.typography.titleMedium)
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
