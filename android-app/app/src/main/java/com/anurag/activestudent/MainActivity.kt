package com.anurag.activestudent

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.ui.text.style.TextOverflow
import com.anurag.activestudent.ui.account.AccountScreen
import com.anurag.activestudent.ui.account.AccountUiState
import com.anurag.activestudent.ui.account.AccountViewModel
import com.anurag.activestudent.ui.account.ThemeMode
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.ui.auth.AuthViewModel
import com.anurag.activestudent.ui.auth.LoginScreen
import com.anurag.activestudent.ui.auth.RegisterScreen
import com.anurag.activestudent.ui.canteen.CanteenScreen
import com.anurag.activestudent.ui.canteen.CanteenViewModel
import com.anurag.activestudent.ui.konkt.KonktScreen
import com.anurag.activestudent.ui.konkt.KonktViewModel
import com.anurag.activestudent.ui.theme.ActiveStudentTheme
import com.anurag.activestudent.ui.tracurrency.TracurrencyScreen
import com.anurag.activestudent.ui.tracurrency.TracurrencyViewModel
import com.anurag.activestudent.ui.voting.VotingScreen
import com.anurag.activestudent.ui.voting.VotingViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val accountVm: AccountViewModel = viewModel()
            val accountState by accountVm.uiState.collectAsState()
            val dark = when (accountState.themeMode) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Status/nav bar icons follow the app's theme, not only the phone's.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            ActiveStudentTheme(dark) {
                Surface(color = MaterialTheme.colorScheme.background) { ActiveStudentRoot(accountVm, accountState) }
            }
        }
    }
}

private data class Tab(val id: Int, val label: String, val selected: ImageVector, val unselected: ImageVector)

private val KonktTab = Tab(0, "KONKT", Icons.Filled.Group, Icons.Outlined.Group)
private val VotingTab = Tab(1, "Poll & Quiz", Icons.Filled.Verified, Icons.Outlined.Verified)
private val MoneyTab = Tab(2, "Tracurrency", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)
private val CanteenTab = Tab(3, "Canteen", Icons.Filled.Restaurant, Icons.Outlined.Restaurant)
private val AccountTab = Tab(4, "Account", Icons.Filled.AccountCircle, Icons.Outlined.AccountCircle)

@Composable
private fun ActiveStudentRoot(accountVm: AccountViewModel, accountState: AccountUiState) {
    val authVm: AuthViewModel = viewModel()
    val konktVm: KonktViewModel = viewModel()
    val votingVm: VotingViewModel = viewModel()
    val tracurrencyVm: TracurrencyViewModel = viewModel()
    val canteenVm: CanteenViewModel = viewModel()

    val authState by authVm.uiState.collectAsState()
    var showRegister by rememberSaveable { mutableStateOf(false) }
    val user = authState.user

    when {
        authState.isInitializing -> Splash()

        user == null -> {
            LaunchedEffect(Unit) {
                konktVm.clearListeners()
                votingVm.clearListeners()
                tracurrencyVm.clearListeners()
                canteenVm.clearListeners()
                accountVm.clearListeners()
            }
            if (showRegister) {
                RegisterScreen(
                    uiState = authState,
                    onRegister = authVm::register,
                    onGoogleSignInToken = authVm::signInWithGoogle,
                    onGoogleSignInError = authVm::onGoogleSignInError,
                    onNavigateToLogin = { showRegister = false },
                    onDismissError = authVm::clearMessages
                )
            } else {
                LoginScreen(
                    uiState = authState,
                    onSignIn = authVm::signIn,
                    onGoogleSignInToken = authVm::signInWithGoogle,
                    onGoogleSignInError = authVm::onGoogleSignInError,
                    onForgotPassword = authVm::sendPasswordReset,
                    onNavigateToRegister = { showRegister = true },
                    onDismissError = authVm::clearMessages
                )
            }
        }

        else -> {
            val isSuper = FirebaseRepo.isSuperAdmin(user.email)
            val canteenAdmin = FirebaseRepo.isCanteenAdmin(user.email, user.role) && !isSuper
            val votingAdmin = FirebaseRepo.isVotingAdmin(user.email, user.role) && !isSuper
            val moneyAdmin = FirebaseRepo.isTracurrencyAdmin(user.email, user.role) && !isSuper

            // Department admins only see their own module (plus KONKT and Account).
            val tabs = when {
                canteenAdmin -> listOf(KonktTab, CanteenTab, AccountTab)
                votingAdmin -> listOf(KonktTab, VotingTab, AccountTab)
                moneyAdmin -> listOf(KonktTab, MoneyTab, AccountTab)
                else -> listOf(KonktTab, VotingTab, MoneyTab, CanteenTab, AccountTab)
            }
            // Admins land on their department tab.
            var selected by remember(user.uid) { mutableIntStateOf(if (tabs.size == 3) tabs[1].id else 0) }

            LaunchedEffect(user.uid, user.email) {
                konktVm.bindUser(user)
                votingVm.bindUser(user)
                tracurrencyVm.bindUser(user)
                canteenVm.bindUser(user)
                accountVm.bindUser(user)
            }

            Scaffold(
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    val cs = MaterialTheme.colorScheme
                    Column {
                        HorizontalDivider(color = cs.outlineVariant)
                        NavigationBar(containerColor = cs.surfaceContainerLow, tonalElevation = 0.dp) {
                            tabs.forEach { tab ->
                                val isSelected = tab.id == selected
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selected = tab.id },
                                    icon = { Icon(if (isSelected) tab.selected else tab.unselected, contentDescription = null) },
                                    label = {
                                        Text(
                                            tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            letterSpacing = 0.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = cs.onPrimaryContainer,
                                        selectedTextColor = cs.onPrimaryContainer,
                                        indicatorColor = cs.primaryContainer,
                                        unselectedIconColor = cs.onSurface,
                                        unselectedTextColor = cs.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        selected == 0 -> KonktScreen(user, konktVm.uiState.collectAsState().value, konktVm, calendarSync = accountState.calendarSync)
                        selected == 1 -> VotingScreen(votingVm.uiState.collectAsState().value, votingVm)
                        selected == 2 -> TracurrencyScreen(tracurrencyVm.uiState.collectAsState().value, tracurrencyVm)
                        selected == 3 -> CanteenScreen(canteenVm.uiState.collectAsState().value, canteenVm)
                        else -> AccountScreen(user, accountState, accountVm, onSignOut = authVm::signOut)
                    }
                }
            }
        }
    }
}

@Composable
private fun Splash() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painterResource(R.drawable.ic_logo),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(24.dp))
        CircularProgressIndicator()
    }
}

