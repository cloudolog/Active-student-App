package com.anurag.activestudent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.ui.auth.AuthViewModel
import com.anurag.activestudent.ui.auth.LoginScreen
import com.anurag.activestudent.ui.auth.RegisterScreen
import com.anurag.activestudent.ui.canteen.CanteenScreen
import com.anurag.activestudent.ui.canteen.CanteenViewModel
import com.anurag.activestudent.R
import com.anurag.activestudent.ui.components.AnimatedSvgView
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.hub.HubScreen
import com.anurag.activestudent.ui.hub.HubViewModel
import com.anurag.activestudent.ui.konkt.KonktScreen
import com.anurag.activestudent.ui.konkt.KonktViewModel
import com.anurag.activestudent.ui.theme.AccentOrange
import com.anurag.activestudent.ui.theme.ActiveStudentTheme
import com.anurag.activestudent.ui.theme.BgDark
import com.anurag.activestudent.ui.theme.CardBg
import com.anurag.activestudent.ui.theme.RedDanger
import com.anurag.activestudent.ui.theme.TextMain
import com.anurag.activestudent.ui.theme.TextMuted
import com.anurag.activestudent.ui.tracurrency.TracurrencyScreen
import com.anurag.activestudent.ui.tracurrency.TracurrencyViewModel
import com.anurag.activestudent.ui.voting.VotingScreen
import com.anurag.activestudent.ui.voting.VotingViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ActiveStudentTheme {
                ActiveStudentRoot()
            }
        }
    }
}

@Composable
private fun ActiveStudentRoot() {
    val authVm: AuthViewModel = viewModel()
    val hubVm: HubViewModel = viewModel()
    val konktVm: KonktViewModel = viewModel()
    val votingVm: VotingViewModel = viewModel()
    val tracurrencyVm: TracurrencyViewModel = viewModel()
    val canteenVm: CanteenViewModel = viewModel()

    val authState by authVm.uiState.collectAsState()
    var showRegister by remember { mutableStateOf(false) }

    when {
        authState.isInitializing -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgDark),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedSvgView(
                        assetName = "aload.svg",
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(200.dp),
                        fallbackDrawableId = R.drawable.logo_aload
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "ACTIVE STUDENT",
                        color = AccentOrange,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Connecting to campus server...",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        authState.user == null -> {
            LaunchedEffect(Unit) {
                hubVm.stopListening()
                konktVm.clearListeners()
                votingVm.clearListeners()
                tracurrencyVm.clearListeners()
                canteenVm.clearListeners()
            }
            if (showRegister) {
                RegisterScreen(
                    uiState = authState,
                    onRegister = { name, roll, email, pass, confirm ->
                        authVm.register(name, roll, email, pass, confirm)
                    },
                    onGoogleSignInToken = { token, name, email ->
                        authVm.signInWithGoogle(token, name, email)
                    },
                    onGoogleSignInError = { err ->
                        authVm.onGoogleSignInError(err)
                    },
                    onNavigateToLogin = { showRegister = false },
                    onDismissError = { authVm.clearMessages() }
                )
            } else {
                LoginScreen(
                    uiState = authState,
                    onSignIn = { email, pass -> authVm.signIn(email, pass) },
                    onGoogleSignInToken = { token, name, email ->
                        authVm.signInWithGoogle(token, name, email)
                    },
                    onGoogleSignInError = { err ->
                        authVm.onGoogleSignInError(err)
                    },
                    onForgotPassword = { email -> authVm.sendPasswordReset(email) },
                    onNavigateToRegister = { showRegister = true },
                    onDismissError = { authVm.clearMessages() }
                )
            }
        }

        else -> {
            val user = authState.user!!
            val isSuperAdmin = FirebaseRepo.isSuperAdmin(user.email)
            val isCanteenAdmin = FirebaseRepo.isCanteenAdmin(user.email, user.role) && !isSuperAdmin
            val isVotingAdmin = FirebaseRepo.isVotingAdmin(user.email, user.role) && !isSuperAdmin
            val isTracurrencyAdmin = FirebaseRepo.isTracurrencyAdmin(user.email, user.role) && !isSuperAdmin

            data class NavigationTab(val id: Int, val label: String, val icon: ImageVector)

            val navTabs = remember(user.role, user.email) {
                when {
                    isCanteenAdmin -> listOf(
                        NavigationTab(0, "KONKT", Icons.Default.Handshake),
                        NavigationTab(3, "Canteen", Icons.Default.Fastfood)
                    )
                    isVotingAdmin -> listOf(
                        NavigationTab(0, "KONKT", Icons.Default.Handshake),
                        NavigationTab(1, "Poll & Quiz", Icons.Default.HowToVote)
                    )
                    isTracurrencyAdmin -> listOf(
                        NavigationTab(0, "KONKT", Icons.Default.Handshake),
                        NavigationTab(2, "Tracurrency", Icons.Default.AccountBalanceWallet)
                    )
                    else -> listOf(
                        NavigationTab(0, "KONKT", Icons.Default.Handshake),
                        NavigationTab(1, "Poll & Quiz", Icons.Default.HowToVote),
                        NavigationTab(2, "Tracurrency", Icons.Default.AccountBalanceWallet),
                        NavigationTab(3, "Canteen", Icons.Default.Fastfood)
                    )
                }
            }

            var selectedTab by remember(user.uid) {
                mutableIntStateOf(
                    when {
                        isVotingAdmin -> 1
                        isTracurrencyAdmin -> 2
                        isCanteenAdmin -> 3
                        else -> 0
                    }
                )
            }

            LaunchedEffect(user.uid, user.email) {
                hubVm.ensureListening(user.uid)
                konktVm.bindUser(user)
                votingVm.bindUser(user)
                tracurrencyVm.bindUser(user)
                canteenVm.bindUser(user)
            }

            val hubState by hubVm.uiState.collectAsState()
            val konktState by konktVm.uiState.collectAsState()
            val votingState by votingVm.uiState.collectAsState()
            val tracurrencyState by tracurrencyVm.uiState.collectAsState()
            val canteenState by canteenVm.uiState.collectAsState()

            Scaffold(
                containerColor = BgDark,
                bottomBar = {
                    NavigationBar(containerColor = CardBg) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentOrange,
                            selectedTextColor = AccentOrange,
                            indicatorColor = AccentOrange.copy(alpha = 0.16f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                        navTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab.id,
                                onClick = { selectedTab = tab.id },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = navColors
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgDark)
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        0 -> KonktScreen(
                            user = user,
                            state = konktState,
                            viewModel = konktVm,
                            onLogout = { authVm.signOut() }
                        )
                        1 -> {
                            if (isCanteenAdmin || isTracurrencyAdmin) {
                                AccessRestrictedScreen(user = user, featureName = "Poll & Quiz") { selectedTab = 0 }
                            } else {
                                VotingScreen(state = votingState, viewModel = votingVm)
                            }
                        }
                        2 -> {
                            if (isCanteenAdmin || isVotingAdmin) {
                                AccessRestrictedScreen(user = user, featureName = "Tracurrency") { selectedTab = 0 }
                            } else {
                                TracurrencyScreen(state = tracurrencyState, viewModel = tracurrencyVm)
                            }
                        }
                        3 -> {
                            if (isVotingAdmin || isTracurrencyAdmin) {
                                AccessRestrictedScreen(user = user, featureName = "Canteen") { selectedTab = 0 }
                            } else {
                                CanteenScreen(state = canteenState, viewModel = canteenVm)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessRestrictedScreen(
    user: UserProfile,
    featureName: String,
    onBackToKonkt: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0xFF2B1616)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Access Restricted",
                tint = RedDanger,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Access Restricted",
            color = TextMain,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Your account is assigned the ${user.role.replace('_', ' ').uppercase()} role, which is restricted to its designated campus department.",
            color = TextMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "You do not have administrative authorization to access $featureName.",
            color = RedDanger,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBackToKonkt,
            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Return to KONKT", fontWeight = FontWeight.Bold)
        }
    }
}

