package com.anurag.activestudent.ui.canteen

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anurag.activestudent.data.CanteenItem
import com.anurag.activestudent.data.CanteenOrder
import com.anurag.activestudent.data.formatDateTime
import com.anurag.activestudent.data.formatRupees
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.AvatarOrImage
import com.anurag.activestudent.ui.components.ChoiceChips
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.DonutChart
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.MessageBanner
import com.anurag.activestudent.ui.components.Metric
import com.anurag.activestudent.ui.components.QrCodeImage
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.components.StripeCardPaymentForm
import com.anurag.activestudent.ui.theme.success
import com.anurag.activestudent.ui.theme.muted
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.SearchField
import com.anurag.activestudent.ui.components.StatusDot
import com.anurag.activestudent.ui.components.Tag
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

private val MenuCategories = listOf("All", "Veg", "Non-Veg", "Essentials")
private const val GST = 0.05

@Composable
private fun orderStatusColor(status: String) = when (status) {
    "ready" -> MaterialTheme.colorScheme.success
    "picked_up" -> MaterialTheme.colorScheme.outline
    else -> MaterialTheme.colorScheme.tertiary
}

/** Red = ready, pick it up now; green = being prepared; blue = picked up. */
private fun orderDot(status: String) = when (status) {
    "ready" -> DotStatus.Urgent
    "picked_up" -> DotStatus.Done
    else -> DotStatus.Open
}

private fun orderStatusLabel(status: String) = status.replace('_', ' ').replaceFirstChar { it.uppercase() }
private fun CanteenOrder.summary() = items.joinToString(", ") { "${it.qty}× ${it.name}" }

@Composable
fun CanteenScreen(state: CanteenUiState, viewModel: CanteenViewModel) {
    if (state.isAdmin) AdminView(state, viewModel) else StudentView(state, viewModel)

    state.activeReceipt?.let { ReceiptDialog(it, viewModel::closeReceipt) }
    state.claimedPopupOrderId?.let { id ->
        AlertDialog(
            onDismissRequest = viewModel::dismissClaimedPopup,
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.success) },
            title = { Text("Order picked up") },
            text = { Text("Order $id was verified at the counter. Enjoy your meal!") },
            confirmButton = { TextButton(onClick = viewModel::dismissClaimedPopup) { Text("OK") } }
        )
    }
}

// ---------- Student ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentView(state: CanteenUiState, viewModel: CanteenViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf("All") }
    var query by remember { mutableStateOf("") }
    var showCart by remember { mutableStateOf(false) }
    val cartCount = state.cart.sumOf { it.qty }
    val subtotal = state.cart.sumOf { it.price * it.qty }

    AppScaffold(
        title = "Online Canteen",
        subtitle = "Skip the queue • Pre-order meals",
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
        actions = {
            IconButton(onClick = { if (cartCount > 0) showCart = true }) {
                BadgedBox(badge = { if (cartCount > 0) Badge { Text("$cartCount") } }) {
                    Icon(Icons.Default.ShoppingBag, contentDescription = "Tray", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    ) {
        AppTabs(listOf("Menu", "My Orders (${state.myOrders.size})"), tab) { tab = it }
        if (tab == 0) {
            val menu = state.menuItems.filter {
                (filter == "All" || it.category.equals(filter, ignoreCase = true)) &&
                    (query.isBlank() || it.name.contains(query, true) || it.desc.contains(query, true))
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                item { SearchField(query, { query = it }, "Biryani, Chai, Samosa…") }
                item { ChoiceChips(MenuCategories, filter, { filter = it }, bleed = 16.dp) }
                if (cartCount > 0) item { TrayBar(cartCount, subtotal * (1 + GST)) { showCart = true } }
                when {
                    state.isLoading -> item { LoadingBox("Loading today's menu…") }
                    menu.isEmpty() -> item { EmptyState(Icons.Default.Fastfood, "Nothing matches") }
                    else -> items(menu, key = { it.id }) { item ->
                        MenuItemCard(
                            item = item,
                            qty = state.cart.find { it.id == item.id }?.qty ?: 0,
                            onAdd = { viewModel.addToCart(item) },
                            onDelta = { viewModel.updateCartQty(item.id, it) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                item { DotLegend(urgent = "Ready for pickup", open = "Preparing", done = "Picked up") }
                if (state.myOrders.isEmpty()) item { EmptyState(Icons.Default.Fastfood, "No orders yet", "Orders you place show up here with a QR receipt.") }
                items(state.myOrders, key = { it.docId }) { order ->
                    AppCard(onClick = { viewModel.showReceipt(order) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(order.orderId, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Tag(orderStatusLabel(order.status).uppercase(), emphasized = true)
                                Spacer(Modifier.weight(1f))
                                StatusDot(orderDot(order.status))
                            }
                            Text(order.summary(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    "${if (order.paymentMethod == "Stripe") "Card" else order.paymentMethod} • ${formatDateTime(order.timestampMillis)} • Tap for QR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.muted,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(formatRupees(order.totalAmount, true), style = PriceStyle, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCart && state.cart.isNotEmpty()) {
        CartSheet(state, viewModel, subtotal) { showCart = false }
    }
}

private val PriceStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold)

/** "n items in tray / Total …" bar with Place Order; opens the checkout sheet. */
@Composable
private fun TrayBar(count: Int, total: Double, onPlace: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("$count ${if (count == 1) "item" else "items"} in tray", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("Total: ${formatRupees(total, true)} incl. GST", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.muted)
            }
            Button(onClick = onPlace, contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.height(36.dp)) { Text("Place Order") }
        }
    }
}

@Composable
private fun QtyStepper(qty: Int, onDelta: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = cs.primaryContainer, border = BorderStroke(1.dp, cs.primary)) {
        Row(Modifier.height(36.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDelta(-1) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "Less", tint = cs.onSurface, modifier = Modifier.size(18.dp))
            }
            Text("$qty", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
            IconButton(onClick = { onDelta(1) }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Add, contentDescription = "More", tint = cs.onSurface, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MenuItemCard(item: CanteenItem, qty: Int, onAdd: () -> Unit, onDelta: (Int) -> Unit) {
    val soldOut = item.stock <= 0
    val cs = MaterialTheme.colorScheme
    // Text-forward card: name, diet dot + category + stock, one-line description, blue price; Add / stepper on the right.
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val diet = when {
                        item.category.equals("Veg", true) -> cs.success
                        item.category.equals("Non-Veg", true) -> cs.error
                        else -> cs.outline
                    }
                    Box(Modifier.size(8.dp).clip(CircleShape).background(diet))
                    Text(item.category, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("•", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text(
                        if (soldOut) "Sold out" else "${item.stock} left",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (soldOut) cs.error else cs.muted
                    )
                }
                if (item.desc.isNotBlank()) {
                    Text(item.desc, style = MaterialTheme.typography.bodySmall, color = cs.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(formatRupees(item.price, true), style = PriceStyle, color = cs.primary, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.width(14.dp))
            when {
                soldOut -> Unit
                qty > 0 -> QtyStepper(qty, onDelta)
                else -> Button(onClick = onAdd, contentPadding = PaddingValues(horizontal = 16.dp), modifier = Modifier.height(36.dp)) { Text("Add") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartSheet(state: CanteenUiState, viewModel: CanteenViewModel, subtotal: Double, onClose: () -> Unit) {
    var method by remember { mutableStateOf("Stripe") }
    val gst = subtotal * GST
    val total = subtotal + gst

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Your order", style = MaterialTheme.typography.titleLarge)
            state.cart.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall)
                        Text("${formatRupees(c.price)} each", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    QtyStepper(c.qty) { viewModel.updateCartQty(c.id, it) }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            TotalRow("Subtotal", formatRupees(subtotal, true))
            TotalRow("GST (5%)", formatRupees(gst, true))
            TotalRow("Total", formatRupees(total, true), emphasize = true)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))

            Text("Payment", style = MaterialTheme.typography.titleSmall)
            listOf(
                Triple("Stripe", "Card", "Visa, Mastercard, RuPay, Amex"),
                Triple("UPI", "Campus UPI", "GPay, PhonePe, Paytm"),
                Triple("Cash", "Cash on pickup", "Pay at the counter")
            ).forEach { (id, title, desc) ->
                Row(
                    Modifier.fillMaxWidth().clickable { method = id }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = method == id, onClick = { method = id })
                    Column {
                        Text(title, style = MaterialTheme.typography.bodyLarge)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (method == "Stripe") {
                StripeCardPaymentForm(
                    amount = total,
                    userFullName = viewModel.getCurrentUser()?.fullName?.takeIf { it.isNotBlank() } ?: "Student"
                ) { result ->
                    onClose()
                    viewModel.placeOrder(paymentMethod = "Stripe", stripePaymentId = result.paymentId)
                }
            } else {
                Button(
                    onClick = { viewModel.placeOrder(paymentMethod = method, stripePaymentId = "", onSuccessCloseBill = onClose) },
                    enabled = !state.isActionBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (state.isActionBusy) "Placing order…" else "Place order · ${formatRupees(total, true)}") }
            }
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, emphasize: Boolean = false) {
    val style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = style, modifier = Modifier.weight(1f))
        Text(value, style = style)
    }
}

@Composable
private fun ReceiptDialog(receipt: CanteenOrder, onClose: () -> Unit) {
    val subtotal = receipt.totalAmount / (1 + GST)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Order receipt") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(receipt.orderId, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
                Text(formatDateTime(receipt.timestampMillis), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                QrCodeImage(receipt.orderId, size = 180.dp)
                Spacer(Modifier.height(4.dp))
                Text("Show this at the counter", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                receipt.items.forEach { TotalRow("${it.qty}× ${it.name}", formatRupees(it.price * it.qty, true)) }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                TotalRow("GST (5%)", formatRupees(receipt.totalAmount - subtotal, true))
                TotalRow("Total", formatRupees(receipt.totalAmount, true), emphasize = true)
                if (receipt.paymentMethod.isNotBlank()) {
                    TotalRow("Payment", if (receipt.paymentMethod == "Stripe") "Card (paid)" else receipt.paymentMethod)
                }
                if (receipt.stripePaymentId.isNotBlank()) {
                    Text(receipt.stripePaymentId, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
    )
}

// ---------- Admin ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminView(state: CanteenUiState, viewModel: CanteenViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var showItemDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CanteenItem?>(null) }

    AppScaffold(
        title = "Online Canteen",
        subtitle = "Staff • ${state.adminActiveOrders.count { it.status == "pending" }} pending",
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
        floatingActionButton = {
            if (tab == 1) {
                ExtendedFloatingActionButton(
                    onClick = { editing = null; showItemDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add item") }
                )
            }
        }
    ) {
        AppTabs(listOf("Orders", "Menu (${state.menuItems.size})", "Sales"), tab) { tab = it }
        when (tab) {
            0 -> OrdersTab(state, viewModel)
            1 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                items(state.menuItems, key = { it.id }) { item ->
                    var confirmDelete by remember { mutableStateOf(false) }
                    AppCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarOrImage(item.img, item.name, Modifier.size(48.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${item.category} · ${formatRupees(item.price)} · ${item.stock} in stock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editing = item; showItemDialog = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                        }
                    }
                    if (confirmDelete) {
                        ConfirmDialog("Delete ${item.name}?", "It will be removed from the menu.", "Delete", { viewModel.deleteMenuItem(item.id) }, { confirmDelete = false }, destructive = true)
                    }
                }
            }
            else -> SalesTab(state.adminCompletedOrders)
        }
    }

    if (showItemDialog) {
        MenuItemDialog(editing, onDismiss = { showItemDialog = false }) { name, price, stock, category, desc, img ->
            viewModel.saveMenuItem(editing?.id, name, price, stock, category, desc, img)
            showItemDialog = false
        }
    }
}

@Composable
private fun OrdersTab(state: CanteenUiState, viewModel: CanteenViewModel) {
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }
    val verify = { id: String -> code = id; viewModel.verifyAndClaimOrder(id) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Text("Verify order", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
                        GmsBarcodeScanning.getClient(context, options).startScan()
                            .addOnSuccessListener { b -> b.rawValue?.trim()?.takeIf { it.isNotBlank() }?.let(verify) }
                            .addOnFailureListener { e -> viewModel.setScanError("Scanner: ${e.localizedMessage ?: "Camera scan failed"}") }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Scan QR")
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppTextField(value = code, onValueChange = { code = it }, label = "Or enter order ID", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(onClick = { viewModel.verifyAndClaimOrder(code) }) { Text("Verify") }
                }
                ScanResultView(state.scanResult) { viewModel.resetScanResult(); code = "" }
            }
        }
        item { Text("Active orders (${state.adminActiveOrders.size})", style = MaterialTheme.typography.titleMedium) }
        if (state.adminActiveOrders.isEmpty()) {
            item { Text("Queue is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(state.adminActiveOrders, key = { it.docId }) { order ->
            val ready = order.status == "ready"
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(order.orderId, style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    StatusPill(orderStatusLabel(order.status), orderStatusColor(order.status))
                }
                Text(order.summary(), style = MaterialTheme.typography.bodyMedium)
                Text("${order.userName} · ${formatRupees(order.totalAmount, true)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!ready) {
                        Button(onClick = { viewModel.updateOrderStatus(order.docId, "ready") }, modifier = Modifier.weight(1f)) { Text("Mark ready") }
                    }
                    OutlinedButton(onClick = { verify(order.orderId) }, modifier = Modifier.weight(1f)) { Text("Hand over") }
                }
            }
        }
    }
}

@Composable
private fun ScanResultView(result: ScanResultState, onReset: () -> Unit) {
    if (result is ScanResultState.Idle) return
    Spacer(Modifier.height(12.dp))
    when (result) {
        ScanResultState.Checking -> Text("Checking…", style = MaterialTheme.typography.bodyMedium)
        is ScanResultState.Invalid -> MessageBanner("Invalid order ID: ${result.orderId}", onDismiss = onReset)
        is ScanResultState.AlreadyClaimed -> MessageBanner("Already claimed (${result.orderId}) at ${formatDateTime(result.claimedAtMillis)}", onDismiss = onReset)
        is ScanResultState.Error -> MessageBanner(result.message, onDismiss = onReset)
        is ScanResultState.Approved -> {
            val o = result.order
            MessageBanner(
                "Approved · ${o.orderId}\n${o.userName} · ${formatRupees(o.totalAmount, true)}\n${o.summary()}",
                isError = false
            )
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(onClick = onReset) { Text("Scan next") }
            }
        }
        ScanResultState.Idle -> Unit
    }
}

@Composable
private fun SalesTab(completed: List<CanteenOrder>) {
    val revenue = completed.sumOf { it.totalAmount }
    val top = remember(completed) {
        completed.flatMap { it.items }.groupBy { it.name }.mapValues { (_, v) -> v.sumOf { it.qty } }
            .entries.sortedByDescending { it.value }.take(8).map { it.key to it.value }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Row {
                    Metric("Revenue", formatRupees(revenue), Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                    Metric("Orders", "${completed.size}", Modifier.weight(1f))
                    Metric("Average", formatRupees(if (completed.isEmpty()) 0.0 else revenue / completed.size), align = Alignment.End)
                }
            }
        }
        item {
            AppCard {
                Text("Top sellers", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                if (top.isEmpty()) {
                    Text("No completed sales yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    DonutChart(top)
                }
            }
        }
    }
}

@Composable
private fun MenuItemDialog(
    editing: CanteenItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var price by remember { mutableStateOf(editing?.price?.toInt()?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(editing?.stock?.toString() ?: "50") }
    var category by remember { mutableStateOf(editing?.category ?: "Veg") }
    var desc by remember { mutableStateOf(editing?.desc.orEmpty()) }
    var img by remember { mutableStateOf(editing?.img.orEmpty()) }
    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "Add item" else "Edit item") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = name, onValueChange = { name = it }, label = "Name")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = price, onValueChange = { price = it }, label = "Price (₹)", keyboardOptions = numbers, modifier = Modifier.weight(1f))
                    AppTextField(value = stock, onValueChange = { stock = it }, label = "Stock", keyboardOptions = numbers, modifier = Modifier.weight(1f))
                }
                ChoiceChips(MenuCategories.drop(1), category, { category = it })
                AppTextField(value = desc, onValueChange = { desc = it }, label = "Description")
                AppTextField(value = img, onValueChange = { img = it }, label = "Image URL (optional)")
            }
        },
        confirmButton = { Button(onClick = { onSave(name, price, stock, category, desc, img) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
