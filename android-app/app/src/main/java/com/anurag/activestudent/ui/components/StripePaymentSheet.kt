package com.anurag.activestudent.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.anurag.activestudent.data.formatRupees
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class StripePaymentResult(
    val paymentId: String,
    val cardLast4: String,
    val cardBrand: String,
    val amount: Double
)

/**
 * Simulated Stripe card form (test mode — no network call). Embeddable in any sheet.
 * ponytail: fake gateway; swap the delay block for the real Stripe SDK when payments go live.
 */
@Composable
fun StripeCardPaymentForm(
    amount: Double,
    userFullName: String,
    modifier: Modifier = Modifier,
    onPaymentSuccess: (StripePaymentResult) -> Unit
) {
    val scope = rememberCoroutineScope()
    var number by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("") }
    var cvc by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf(userFullName) }
    var stage by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val digits = number.filter { it.isDigit() }
    val brand = when {
        digits.startsWith("4") -> "Visa"
        digits.startsWith("34") || digits.startsWith("37") -> "Amex"
        digits.startsWith("5") || digits.startsWith("2") -> "Mastercard"
        digits.startsWith("60") || digits.startsWith("65") || digits.startsWith("81") -> "RuPay"
        else -> "Card"
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val processing = stage
        if (processing != null) {
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text(processing, style = MaterialTheme.typography.titleSmall)
                Text("Don't close this screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }

        MessageBanner(error)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Card details", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = { number = "4242 4242 4242 4242"; expiry = "12/28"; cvc = "123"; error = null }) {
                Text("Use test card")
            }
        }
        AppTextField(
            value = number,
            onValueChange = { number = it.filter(Char::isDigit).take(16).chunked(4).joinToString(" ") },
            label = "Card number",
            placeholder = "4242 4242 4242 4242",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = { Text(brand, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 12.dp)) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppTextField(
                value = expiry,
                onValueChange = { input ->
                    val d = input.filter(Char::isDigit).take(4)
                    expiry = if (d.length >= 3) "${d.take(2)}/${d.drop(2)}" else d
                },
                label = "MM/YY",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            AppTextField(
                value = cvc,
                onValueChange = { cvc = it.filter(Char::isDigit).take(4) },
                label = "CVC",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        AppTextField(
            value = holder,
            onValueChange = { holder = it },
            label = "Cardholder name",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                error = when {
                    digits.length < 15 -> "Enter a valid card number."
                    expiry.length < 5 -> "Enter expiry as MM/YY."
                    cvc.length < 3 -> "Enter the 3 or 4-digit CVC."
                    else -> null
                }
                if (error != null) return@Button
                scope.launch {
                    stage = "Contacting Stripe…"; delay(600)
                    stage = "Authorizing with bank…"; delay(700)
                    stage = "Confirming payment…"; delay(500)
                    val id = "pi_3P" + (1..18).map { "0123456789abcdef".random() }.joinToString("")
                    stage = null
                    onPaymentSuccess(StripePaymentResult(id, digits.takeLast(4), brand, amount))
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pay ${formatRupees(amount, true)}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StripePaymentSheet(
    amount: Double,
    userFullName: String,
    onPaymentSuccess: (StripePaymentResult) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pay with card", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                StatusPill("Test mode", MaterialTheme.colorScheme.tertiary)
            }
            Spacer(Modifier.height(16.dp))
            StripeCardPaymentForm(amount = amount, userFullName = userFullName, onPaymentSuccess = onPaymentSuccess)
        }
    }
}
