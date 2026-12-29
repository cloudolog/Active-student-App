package com.anurag.activestudent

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
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.anurag.activestudent.ui.theme.navBorder
import com.anurag.activestudent.ui.theme.primaryBright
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
import androidx.compose.ui.graphics.Color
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
                val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { dark }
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
    val inboxVm: com.anurag.activestudent.ui.inbox.InboxViewModel = viewModel()
    val inbox by inboxVm.uiState.collectAsState()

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
                inboxVm.clearListeners()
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

            LaunchedEffect(user) { // also re-runs on a name/photo change so new posts and chats use it
                konktVm.bindUser(user)
                votingVm.bindUser(user)
                tracurrencyVm.bindUser(user)
                canteenVm.bindUser(user)
                inboxVm.bindUser(user)
            }
            // Show this student's new notifications (follows, applications, orders ready) while the app runs.
            val appContext = androidx.compose.ui.platform.LocalContext.current
            androidx.compose.runtime.DisposableEffect(user.uid) {
                val reg = com.anurag.activestudent.data.Notifications.listen(appContext, user.uid)
                onDispose { reg.remove() }
            }
            val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= 33) askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            // Every profile change (name edit, photo) refreshes the student's search card.
            LaunchedEffect(user) { accountVm.bindUser(user) }

            Scaffold(
                contentWindowInsets = WindowInsets(0),
                // KONKT shows unread chats + unread notifications.
                bottomBar = { AppNavBar(tabs, selected, mapOf(KonktTab.id to inbox.unreadChats + inbox.unreadNotifications)) { selected = it } }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    when {
                        selected == 0 -> KonktScreen(user, konktVm.uiState.collectAsState().value, konktVm, calendarSync = accountState.calendarSync, followingIds = accountState.following.map { it.uid }.toSet(), inbox = inbox, inboxVm = inboxVm)
                        selected == 1 -> VotingScreen(votingVm.uiState.collectAsState().value, votingVm, user.rollNo)
                        selected == 2 -> TracurrencyScreen(tracurrencyVm.uiState.collectAsState().value, tracurrencyVm)
                        selected == 3 -> CanteenScreen(canteenVm.uiState.collectAsState().value, canteenVm)
                        else -> AccountScreen(user, accountState, accountVm, onSignOut = authVm::signOut, onRename = authVm::updateName, inbox = inbox, inboxVm = inboxVm)
                    }
                }
            }
        }
    }
}

/** 80dp docked bar: #0D0D0D, #222 top border, 56x32 pill, bright-blue active item. */
@Composable
private fun AppNavBar(tabs: List<Tab>, selected: Int, badges: Map<Int, Int> = emptyMap(), onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.background(cs.surfaceContainerLow).navigationBarsPadding()) {
        HorizontalDivider(color = cs.navBorder)
        Row(Modifier.fillMaxWidth().height(79.dp).padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 12.dp)) {
            tabs.forEach { tab ->
                val on = tab.id == selected
                val source = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(on, interactionSource = source, indication = null, role = Role.Tab) { onSelect(tab.id) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Box(
                        Modifier
                            .size(56.dp, 32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (on) cs.primaryContainer else Color.Transparent)
                            .indication(source, ripple()),
                        contentAlignment = Alignment.Center
                    ) {
                        val count = badges[tab.id] ?: 0
                        androidx.compose.material3.BadgedBox(badge = { if (count > 0) androidx.compose.material3.Badge { Text(if (count > 99) "99+" else "$count") } }) {
                            Icon(if (on) tab.selected else tab.unselected, contentDescription = if (count > 0) "$count unread" else null, tint = if (on) cs.primaryBright else cs.onSurface)
                        }
                    }
                    Text(
                        tab.label,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (on) cs.primaryBright else cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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

