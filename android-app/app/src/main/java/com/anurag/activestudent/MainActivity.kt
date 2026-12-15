package com.anurag.activestudent

import android.os.Bundle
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
            ActiveStudentTheme {
                Surface(color = MaterialTheme.colorScheme.background) { ActiveStudentRoot() }
            }
        }
    }
}

private data class Tab(val id: Int, val label: String, val selected: ImageVector, val unselected: ImageVector)

private val KonktTab = Tab(0, "KONKT", Icons.Filled.Handshake, Icons.Outlined.Handshake)
private val VotingTab = Tab(1, "Polls", Icons.Filled.HowToVote, Icons.Outlined.HowToVote)
private val MoneyTab = Tab(2, "Tracurrency", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
private val CanteenTab = Tab(3, "Canteen", Icons.Filled.Fastfood, Icons.Outlined.Fastfood)

@Composable
private fun ActiveStudentRoot() {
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

            // Department admins only see their own module (plus KONKT).
            val tabs = when {
                canteenAdmin -> listOf(KonktTab, CanteenTab)
                votingAdmin -> listOf(KonktTab, VotingTab)
                moneyAdmin -> listOf(KonktTab, MoneyTab)
                else -> listOf(KonktTab, VotingTab, MoneyTab, CanteenTab)
            }
            // Admins land on their department tab.
            var selected by remember(user.uid) { mutableIntStateOf(if (tabs.size == 2) tabs[1].id else 0) }

            LaunchedEffect(user.uid, user.email) {
                konktVm.bindUser(user)
                votingVm.bindUser(user)
                tracurrencyVm.bindUser(user)
                canteenVm.bindUser(user)
            }

            Scaffold(
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    NavigationBar {
                        tabs.forEach { tab ->
                            val isSelected = tab.id == selected
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selected = tab.id },
                                icon = { Icon(if (isSelected) tab.selected else tab.unselected, contentDescription = null) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        selected == 0 -> KonktScreen(user, konktVm.uiState.collectAsState().value, konktVm, onLogout = authVm::signOut)
                        selected == 1 -> VotingScreen(votingVm.uiState.collectAsState().value, votingVm)
                        selected == 2 -> TracurrencyScreen(tracurrencyVm.uiState.collectAsState().value, tracurrencyVm)
                        else -> CanteenScreen(canteenVm.uiState.collectAsState().value, canteenVm)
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

