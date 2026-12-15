package com.anurag.activestudent.ui.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.anurag.activestudent.R
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.MessageBanner
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes

/** Google "G" mark (brand colors are required by Google's sign-in guidelines). */
@Composable
private fun GoogleLogo(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.17f
        val r = size.minDimension * 0.45f - stroke / 2f
        val topLeft = Offset(center.x - r, center.y - r)
        val arc = Size(r * 2, r * 2)
        fun seg(color: Long, start: Float, sweep: Float) =
            drawArc(Color(color), start, sweep, useCenter = false, topLeft = topLeft, size = arc, style = Stroke(stroke))
        seg(0xFFEA4335, 180f, 105f)
        seg(0xFFFBBC05, 120f, 60f)
        seg(0xFF34A853, 30f, 90f)
        seg(0xFF4285F4, -45f, 75f)
        drawLine(Color(0xFF4285F4), center, Offset(center.x + r + stroke / 2f, center.y), stroke)
    }
}

@Composable
private fun rememberGoogleSignInLauncher(
    onTokenReceived: (idToken: String, displayName: String?, email: String?) -> Unit,
    onError: (String) -> Unit
): (Activity) -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_CANCELED && result.data == null) return@rememberLauncherForActivityResult
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (!idToken.isNullOrBlank()) onTokenReceived(idToken, account.displayName, account.email)
            else onError("Google Sign-In did not return a valid authentication token.")
        } catch (e: ApiException) {
            when (e.statusCode) {
                CommonStatusCodes.CANCELED, 12501 -> Unit // user dismissed
                CommonStatusCodes.NETWORK_ERROR -> onError("Network error connecting to Google. Check your internet connection.")
                CommonStatusCodes.DEVELOPER_ERROR -> onError("Google Sign-In configuration error (Code 10). Verify the app SHA-1 in Firebase Console.")
                12500 -> onError("Google Sign-In failed (Code 12500). Make sure Google Play Services is updated.")
                else -> onError("Google Sign-In error (${e.statusCode}): ${e.localizedMessage ?: "Authentication failed."}")
            }
        } catch (t: Throwable) {
            onError(t.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    return { act ->
        if (GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(act) != ConnectionResult.SUCCESS) {
            onError("Google Play Services is not available or needs to be updated on this device.")
        } else {
            try {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(FirebaseRepo.GOOGLE_WEB_CLIENT_ID)
                    .requestEmail()
                    .build()
                val client = GoogleSignIn.getClient(act, gso)
                // Clear any cached session so the account chooser always shows.
                client.signOut().addOnCompleteListener {
                    try {
                        launcher.launch(client.signInIntent)
                    } catch (t: Throwable) {
                        onError("Could not open Google account picker: ${t.localizedMessage}")
                    }
                }
            } catch (t: Throwable) {
                onError("Could not initialize Google Sign-In: ${t.localizedMessage}")
            }
        }
    }
}

/** Shared frame for login/register: logo, title, form, Google button, footer link. */
@Composable
private fun AuthLayout(
    title: String,
    subtitle: String,
    uiState: AuthUiState,
    googleLabel: String,
    onGoogleToken: (String, String?, String?) -> Unit,
    onGoogleError: (String) -> Unit,
    onDismissError: () -> Unit,
    footerText: String,
    footerAction: String,
    onFooter: () -> Unit,
    form: @Composable ColumnScope.() -> Unit
) {
    val activity = LocalContext.current as? Activity
    val launchGoogle = rememberGoogleSignInLauncher(onGoogleToken, onGoogleError)

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                painterResource(R.drawable.ic_logo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))

            MessageBanner(uiState.errorMessage, onDismiss = onDismissError)
            MessageBanner(uiState.infoMessage, isError = false)

            form()

            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f))
                Text("or", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp))
                HorizontalDivider(Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = {
                    onDismissError()
                    if (activity != null) launchGoogle(activity) else onGoogleError("Unable to open Google sign-in window.")
                },
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                GoogleLogo(Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(googleLabel)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(footerText, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { onDismissError(); onFooter() }, enabled = !uiState.isLoading) { Text(footerAction) }
            }
        }
    }
}

@Composable
private fun SubmitButton(label: String, loading: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !loading, modifier = Modifier.fillMaxWidth().height(48.dp)) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text(label)
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggle: (() -> Unit)?,
    imeAction: ImeAction
) {
    AppTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        trailingIcon = onToggle?.let {
            {
                IconButton(onClick = it) {
                    Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle password visibility")
                }
            }
        }
    )
}

private val EmailKeyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)

@Composable
fun LoginScreen(
    uiState: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onGoogleSignInToken: (String, String?, String?) -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onNavigateToRegister: () -> Unit,
    onDismissError: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    AuthLayout(
        title = "Welcome back",
        subtitle = "Sign in to Active Student — Anurag University",
        uiState = uiState,
        googleLabel = "Continue with Google",
        onGoogleToken = onGoogleSignInToken,
        onGoogleError = onGoogleSignInError,
        onDismissError = onDismissError,
        footerText = "Don't have an account?",
        footerAction = "Sign up",
        onFooter = onNavigateToRegister
    ) {
        AppTextField(
            value = email,
            onValueChange = { email = it; if (uiState.errorMessage != null) onDismissError() },
            label = "Email",
            placeholder = "you@anurag.edu.in",
            keyboardOptions = EmailKeyboard
        )
        PasswordField(password, { password = it }, "Password", showPassword, { showPassword = !showPassword }, ImeAction.Done)
        TextButton(
            onClick = { onForgotPassword(email) },
            enabled = !uiState.isLoading,
            modifier = Modifier.align(Alignment.End)
        ) { Text("Forgot password?") }
        SubmitButton("Sign in", uiState.isLoading) { onSignIn(email, password) }
    }
}

@Composable
fun RegisterScreen(
    uiState: AuthUiState,
    onRegister: (String, String, String, String, String) -> Unit,
    onGoogleSignInToken: (String, String?, String?) -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
    onDismissError: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var rollNo by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    AuthLayout(
        title = "Create account",
        subtitle = "Join with your Google or university account",
        uiState = uiState,
        googleLabel = "Sign up with Google",
        onGoogleToken = onGoogleSignInToken,
        onGoogleError = onGoogleSignInError,
        onDismissError = onDismissError,
        footerText = "Already have an account?",
        footerAction = "Sign in",
        onFooter = onNavigateToLogin
    ) {
        AppTextField(
            value = fullName,
            onValueChange = { fullName = it; if (uiState.errorMessage != null) onDismissError() },
            label = "Full name",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        )
        AppTextField(
            value = rollNo,
            onValueChange = { rollNo = it },
            label = "Roll no. (optional for Gmail)",
            placeholder = "24EG105R65",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next)
        )
        AppTextField(value = email, onValueChange = { email = it }, label = "Email", placeholder = "you@anurag.edu.in", keyboardOptions = EmailKeyboard)
        PasswordField(password, { password = it }, "Password (6+ characters)", showPassword, { showPassword = !showPassword }, ImeAction.Next)
        PasswordField(confirm, { confirm = it }, "Confirm password", showPassword, null, ImeAction.Done)
        Spacer(Modifier.height(4.dp))
        SubmitButton("Create account", uiState.isLoading) { onRegister(fullName, rollNo, email, password, confirm) }
    }
}
