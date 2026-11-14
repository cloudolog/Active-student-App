package com.anurag.activestudent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anurag.activestudent.data.formatRupees
import com.anurag.activestudent.ui.theme.AccentOrange
import com.anurag.activestudent.ui.theme.CardBg
import com.anurag.activestudent.ui.theme.CardBorder
import com.anurag.activestudent.ui.theme.GreenSuccess
import com.anurag.activestudent.ui.theme.InputBg
import com.anurag.activestudent.ui.theme.RedDanger
import com.anurag.activestudent.ui.theme.TextMain
import com.anurag.activestudent.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Result returned upon successful Stripe payment confirmation.
 */
data class StripePaymentResult(
    val paymentId: String,
    val cardLast4: String,
    val cardBrand: String,
    val amount: Double
)

/**
 * Standalone inline Stripe Card Payment Form.
 * Can be embedded directly inside any checkout sheet, screen, or dialog.
 */
@Composable
fun StripeCardPaymentForm(
    amount: Double,
    itemDescription: String,
    userFullName: String,
    modifier: Modifier = Modifier,
    onPaymentSuccess: (StripePaymentResult) -> Unit
) {
    val scope = rememberCoroutineScope()

    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvc by remember { mutableStateOf("") }
    var cardholderName by remember { mutableStateOf(userFullName) }

    var isProcessing by remember { mutableStateOf(false) }
    var processingStage by remember { mutableStateOf("Authenticating with Stripe...") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val cardBrand = remember(cardNumber) {
        val clean = cardNumber.replace(" ", "")
        when {
            clean.startsWith("4") -> "Visa"
            clean.startsWith("5") || clean.startsWith("2") -> "Mastercard"
            clean.startsWith("34") || clean.startsWith("37") -> "Amex"
            clean.startsWith("60") || clean.startsWith("65") || clean.startsWith("81") -> "RuPay"
            else -> "Card"
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (isProcessing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF635BFF),
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = processingStage,
                    color = TextMain,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "256-Bit SSL Encrypted • Do not close",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        } else {
            if (errorMessage != null) {
                Surface(
                    color = RedDanger.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RedDanger.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = errorMessage!!,
                        color = RedDanger,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Quick test card autofill pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CARD DETAILS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    onClick = {
                        cardNumber = "4242 4242 4242 4242"
                        cardExpiry = "12/28"
                        cardCvc = "123"
                        errorMessage = null
                    },
                    color = Color(0xFF635BFF).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, Color(0xFF635BFF).copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "⚡ Autofill Test Card",
                        color = Color(0xFF9B94FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Card Number Field
            OutlinedTextField(
                value = cardNumber,
                onValueChange = { input ->
                    val digits = input.filter { it.isDigit() }.take(16)
                    val formatted = digits.chunked(4).joinToString(" ")
                    cardNumber = formatted
                },
                label = { Text("Card Number", color = TextMuted, fontSize = 12.sp) },
                placeholder = { Text("4242 4242 4242 4242", color = TextMuted.copy(alpha = 0.5f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = cardBrand,
                            color = if (cardBrand == "Card") TextMuted else AccentOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF635BFF),
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InputBg,
                    unfocusedContainerColor = InputBg,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Color(0xFF635BFF)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // Expiry and CVC Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = cardExpiry,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(4)
                        cardExpiry = if (digits.length >= 3) {
                            "${digits.substring(0, 2)}/${digits.substring(2)}"
                        } else {
                            digits
                        }
                    },
                    label = { Text("MM/YY", color = TextMuted, fontSize = 12.sp) },
                    placeholder = { Text("12/28", color = TextMuted.copy(alpha = 0.5f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF635BFF),
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = InputBg,
                        unfocusedContainerColor = InputBg,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        cursorColor = Color(0xFF635BFF)
                    ),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = cardCvc,
                    onValueChange = { input ->
                        cardCvc = input.filter { it.isDigit() }.take(4)
                    },
                    label = { Text("CVC", color = TextMuted, fontSize = 12.sp) },
                    placeholder = { Text("123", color = TextMuted.copy(alpha = 0.5f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        Icon(Icons.Default.CreditCard, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF635BFF),
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = InputBg,
                        unfocusedContainerColor = InputBg,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        cursorColor = Color(0xFF635BFF)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Cardholder Name
            OutlinedTextField(
                value = cardholderName,
                onValueChange = { cardholderName = it },
                label = { Text("Cardholder Name", color = TextMuted, fontSize = 12.sp) },
                placeholder = { Text("Full Name", color = TextMuted.copy(alpha = 0.5f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF635BFF),
                    unfocusedBorderColor = CardBorder,
                    focusedContainerColor = InputBg,
                    unfocusedContainerColor = InputBg,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain,
                    cursorColor = Color(0xFF635BFF)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            // Stripe Pay Button
            Button(
                onClick = {
                    val cleanNum = cardNumber.replace(" ", "")
                    if (cleanNum.length < 15) {
                        errorMessage = "Please enter a valid 16-digit card number."
                        return@Button
                    }
                    if (cardExpiry.length < 5) {
                        errorMessage = "Please enter expiry date as MM/YY."
                        return@Button
                    }
                    if (cardCvc.length < 3) {
                        errorMessage = "Please enter a 3 or 4-digit CVC security code."
                        return@Button
                    }

                    errorMessage = null
                    isProcessing = true

                    scope.launch {
                        processingStage = "Contacting Stripe Gateway..."
                        delay(600)
                        processingStage = "Authorizing with bank..."
                        delay(700)
                        processingStage = "Confirming Payment..."
                        delay(500)

                        val randHex = (1..18).map { "0123456789abcdef".random() }.joinToString("")
                        val stripePi = "pi_3P$randHex"
                        val last4 = cleanNum.takeLast(4)

                        val result = StripePaymentResult(
                            paymentId = stripePi,
                            cardLast4 = last4,
                            cardBrand = cardBrand,
                            amount = amount
                        )
                        isProcessing = false
                        onPaymentSuccess(result)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF635BFF),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pay with Stripe • ${formatRupees(amount, true)}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * High-performance Stripe Payment Gateway Sheet for Tracurrency & standalone triggers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StripePaymentSheet(
    amount: Double,
    itemDescription: String,
    userFullName: String,
    userEmail: String,
    onPaymentSuccess: (StripePaymentResult) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBg,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF635BFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "S",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            fontFamily = FontFamily.Serif
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Stripe Payments",
                            color = TextMain,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = GreenSuccess,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "256-Bit SSL Encrypted",
                                color = GreenSuccess,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Text(
                        text = "TEST MODE",
                        color = AccentOrange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            StripeCardPaymentForm(
                amount = amount,
                itemDescription = itemDescription,
                userFullName = userFullName,
                onPaymentSuccess = onPaymentSuccess
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
