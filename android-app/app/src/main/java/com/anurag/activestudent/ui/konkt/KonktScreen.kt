package com.anurag.activestudent.ui.konkt

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anurag.activestudent.R
import com.anurag.activestudent.data.AlumniConnectRequest
import com.anurag.activestudent.data.AlumniProfile
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.KonktApplicant
import com.anurag.activestudent.data.KonktPost
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.formatDateTime
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AnimatedSvgView
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.GlassCard
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.theme.AccentOrange
import com.anurag.activestudent.ui.theme.BgDark
import com.anurag.activestudent.ui.theme.BlueInfo
import com.anurag.activestudent.ui.theme.CardBg
import com.anurag.activestudent.ui.theme.CardBorder
import com.anurag.activestudent.ui.theme.GreenSuccess
import com.anurag.activestudent.ui.theme.InputBg
import com.anurag.activestudent.ui.theme.RedDanger
import com.anurag.activestudent.ui.theme.TextMain
import com.anurag.activestudent.ui.theme.TextMuted
import com.anurag.activestudent.ui.theme.YellowWarn

@Composable
fun KonktScreen(
    user: UserProfile,
    state: KonktUiState,
    viewModel: KonktViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Dialog for Post Details & Application
    state.selectedPostForDetail?.let { post ->
        PostDetailDialog(
            post = post,
            currentUser = user,
            onDismiss = { viewModel.selectPostForDetail(null) },
            onApply = { note -> viewModel.applyToPost(post.id, note) },
            onContactDirect = { email ->
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$email")
                    putExtra(Intent.EXTRA_SUBJECT, "Regarding KONKT: ${post.roleTitle}")
                }
                context.startActivity(Intent.createChooser(intent, "Contact Student"))
            }
        )
    }

    // Dialog for Alumni Connect Request
    state.selectedAlumniForRequest?.let { alumni ->
        AlumniRequestDialog(
            alumni = alumni,
            isSubmitting = state.isSubmittingRequest,
            onDismiss = { viewModel.selectAlumniForRequest(null) },
            onSubmit = { serviceType, topic, message ->
                viewModel.submitAlumniRequest(alumni, serviceType, topic, message)
            }
        )
    }

    // Success / Error Snackbars or Alerts
    if (state.errorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearMessages() },
            title = { Text("KONKT Notice", color = RedDanger, fontWeight = FontWeight.Bold) },
            text = { Text(state.errorMessage, color = TextMain) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessages() }) {
                    Text("OK", color = AccentOrange)
                }
            },
            containerColor = CardBg
        )
    }

    if (state.successMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearMessages() },
            title = { Text("Success", color = GreenSuccess, fontWeight = FontWeight.Bold) },
            text = { Text(state.successMessage, color = TextMain) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearMessages() }) {
                    Text("Awesome", color = AccentOrange)
                }
            },
            containerColor = CardBg
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Top App Bar & Profile Header
        KonktTopHeader(
            user = user,
            onLogoutClick = { showLogoutDialog = true }
        )

        // Three Main Navigation Sections:
        // 0: General Feed, 1: Create & Post History, 2: Alumni Connect
        TabRow(
            selectedTabIndex = state.selectedSection,
            containerColor = CardBg,
            contentColor = AccentOrange,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedSection]),
                    color = AccentOrange
                )
            }
        ) {
            Tab(
                selected = state.selectedSection == 0,
                onClick = { viewModel.setSection(0) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DynamicFeed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("General Feed", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
            Tab(
                selected = state.selectedSection == 1,
                onClick = { viewModel.setSection(1) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create & History", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
            Tab(
                selected = state.selectedSection == 2,
                onClick = { viewModel.setSection(2) },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alumni Connect", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            )
        }

        // Section Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.selectedSection) {
                0 -> GeneralFeedSection(
                    state = state,
                    viewModel = viewModel,
                    currentUser = user
                )
                1 -> CreateAndHistorySection(
                    state = state,
                    viewModel = viewModel,
                    currentUser = user
                )
                2 -> AlumniConnectSection(
                    state = state,
                    viewModel = viewModel,
                    currentUser = user
                )
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign Out of Active Student?", color = TextMain, fontWeight = FontWeight.Bold) },
            text = { Text("You will need to sign in again to access campus services.", color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) {
                    Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = CardBg
        )
    }
}

// ==========================================
// 1. TOP HEADER COMPONENT
// ==========================================
@Composable
private fun KonktTopHeader(
    user: UserProfile,
    onLogoutClick: () -> Unit
) {
    val isSuper = FirebaseRepo.isSuperAdmin(user.email)
    val roleLabel = when {
        isSuper -> "SUPER ADMIN"
        user.role.isNotBlank() && user.role != "student" -> user.role.replace('_', ' ').uppercase()
        else -> user.rollNo.ifBlank { "STUDENT" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedSvgView(
                    assetName = "knkt.svg",
                    modifier = Modifier.size(36.dp),
                    fallbackDrawableId = R.drawable.anim_konkt
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = TextMain, fontWeight = FontWeight.ExtraBold)) {
                            append("KON")
                        }
                        withStyle(SpanStyle(color = AccentOrange, fontWeight = FontWeight.ExtraBold)) {
                            append("KT")
                        }
                    },
                    fontSize = 22.sp
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = "PEER HIRING",
                    color = AccentOrange,
                    backgroundColor = AccentOrange.copy(alpha = 0.15f)
                )
            }
            Text(
                text = "Hire Peers • Solve Doubts • Alumni",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = user.fullName,
                    color = TextMain,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    text = roleLabel,
                    color = AccentOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(10.dp))
            IconButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(InputBg)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign Out",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ==========================================
// 2. SECTION 0: GENERAL FEED
// ==========================================
@Composable
private fun GeneralFeedSection(
    state: KonktUiState,
    viewModel: KonktViewModel,
    currentUser: UserProfile
) {
    val categories = listOf("All", "Project", "Event", "Doubt Session", "Alumni Connect")

    val filteredPosts = state.posts.filter { post ->
        val matchesCategory = (state.selectedCategory == "All") || post.category.equals(state.selectedCategory, ignoreCase = true)
        val q = state.searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            post.roleTitle.lowercase().contains(q) ||
            post.description.lowercase().contains(q) ||
            post.requiredSkills.any { it.lowercase().contains(q) } ||
            post.authorName.lowercase().contains(q)
        matchesCategory && matchesQuery
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Announcement Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF23160C), Color(0xFF141416))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill("CAMPUS TALENT EXCHANGE", AccentOrange)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Need a teammate, tutor, or event crew?",
                            color = TextMain,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Browse openings posted by Anurag University students or publish your own role requirements in seconds.",
                            color = TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    AnimatedSvgView(
                        assetName = "knkt.svg",
                        modifier = Modifier
                            .size(100.dp, 80.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        fallbackDrawableId = R.drawable.anim_konkt
                    )
                }
            }
        }

        // Search Bar
        item {
            AppTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                label = "Search roles, skills, or subjects",
                placeholder = "e.g. Flutter, Anchor, Calculus tutor...",
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextMuted)
                        }
                    } else {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = TextMuted)
                    }
                }
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = state.selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setCategory(cat) },
                        label = { Text(cat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentOrange,
                            selectedLabelColor = Color.Black,
                            containerColor = CardBg,
                            labelColor = TextMuted
                        ),
                        border = BorderStroke(1.dp, if (selected) AccentOrange else CardBorder)
                    )
                }
            }
        }

        // Posts List
        if (state.isLoading) {
            item {
                LoadingBox("Syncing KONKT openings...")
            }
        } else if (filteredPosts.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Work, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No active roles found", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Be the first to post a role or change your search filters.",
                            color = TextMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.setSection(1) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create a Post", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            items(filteredPosts, key = { it.id }) { post ->
                KonktPostCard(
                    post = post,
                    currentUser = currentUser,
                    onOpenDetail = { viewModel.selectPostForDetail(post) },
                    onManagePost = {
                        viewModel.setSection(1)
                        viewModel.setSubTabHistory(1) // Open My History
                    }
                )
            }
        }
    }
}

// ==========================================
// 3. POST CARD COMPONENT
// ==========================================
@Composable
private fun KonktPostCard(
    post: KonktPost,
    currentUser: UserProfile,
    onOpenDetail: () -> Unit,
    onManagePost: () -> Unit
) {
    val isAuthor = post.authorId == currentUser.uid
    val isOpen = post.status == "open"

    val categoryColor = when (post.category.lowercase()) {
        "project" -> BlueInfo
        "event" -> Color(0xFFA855F7)
        "doubt session" -> GreenSuccess
        "alumni connect" -> YellowWarn
        else -> AccentOrange
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenDetail
    ) {
        // Badges Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusPill(
                    text = post.category.uppercase(),
                    color = categoryColor,
                    backgroundColor = categoryColor.copy(alpha = 0.16f)
                )
                if (post.urgency.isNotBlank() && post.urgency != "Flexible") {
                    StatusPill(
                        text = post.urgency.uppercase(),
                        color = RedDanger,
                        backgroundColor = RedDanger.copy(alpha = 0.16f)
                    )
                }
            }

            StatusPill(
                text = if (isOpen) "OPEN" else "FILLED",
                color = if (isOpen) GreenSuccess else TextMuted
            )
        }

        Spacer(Modifier.height(10.dp))

        // Role Title
        Text(
            text = post.roleTitle,
            color = TextMain,
            fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 22.sp
        )

        Spacer(Modifier.height(6.dp))

        // Author meta
        Text(
            text = "Posted by ${post.authorName} • ${post.authorYear} (${post.authorRoll}) • ${formatDateTime(post.createdAtMillis)}",
            color = TextMuted,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(8.dp))

        // Description
        Text(
            text = post.description,
            color = TextMain.copy(alpha = 0.88f),
            fontSize = 13.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 18.sp
        )

        // Skills Chips
        if (post.requiredSkills.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                post.requiredSkills.forEach { skill ->
                    Surface(
                        color = InputBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = skill,
                            color = TextMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder, thickness = 1.dp)
        Spacer(Modifier.height(10.dp))

        // Footer: Compensation & Apply CTA
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Bounty / Perks", color = TextMuted, fontSize = 10.sp)
                Text(
                    text = post.compensation.ifBlank { "Collaboration" },
                    color = AccentOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            if (isAuthor) {
                OutlinedButton(
                    onClick = onManagePost,
                    border = BorderStroke(1.dp, AccentOrange),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Your Post (${post.applicantCount})", color = AccentOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else if (isOpen) {
                Button(
                    onClick = onOpenDetail,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Apply / Connect →", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            } else {
                Surface(
                    color = InputBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Role Filled", color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }
    }
}

// ==========================================
// 4. SECTION 1: CREATE POST & POST HISTORY
// ==========================================
@Composable
private fun CreateAndHistorySection(
    state: KonktUiState,
    viewModel: KonktViewModel,
    currentUser: UserProfile
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs: 0 = Create New Post, 1 = My History
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardBg)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedSubTabHistory == 0,
                onClick = { viewModel.setSubTabHistory(0) },
                label = { Text("Create New Role Post", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentOrange,
                    selectedLabelColor = Color.Black,
                    containerColor = InputBg,
                    labelColor = TextMuted
                )
            )

            FilterChip(
                selected = state.selectedSubTabHistory == 1,
                onClick = { viewModel.setSubTabHistory(1) },
                label = { Text("My Post History (${state.myPosts.size})", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentOrange,
                    selectedLabelColor = Color.Black,
                    containerColor = InputBg,
                    labelColor = TextMuted
                )
            )
        }

        if (state.selectedSubTabHistory == 0) {
            CreatePostForm(
                isPublishing = state.isPublishing,
                currentUser = currentUser,
                onSubmit = { cat, title, desc, skills, comp, urg, method, contact ->
                    viewModel.createPost(cat, title, desc, skills, comp, urg, method, contact)
                }
            )
        } else {
            MyPostHistoryList(
                myPosts = state.myPosts,
                onToggleStatus = { id, status -> viewModel.togglePostStatus(id, status) },
                onDelete = { id -> viewModel.deletePost(id) }
            )
        }
    }
}

@Composable
private fun CreatePostForm(
    isPublishing: Boolean,
    currentUser: UserProfile,
    onSubmit: (
        category: String,
        roleTitle: String,
        description: String,
        requiredSkills: String,
        compensation: String,
        urgency: String,
        contactMethod: String,
        contactInfo: String
    ) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Project") }
    var roleTitle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var requiredSkills by remember { mutableStateOf("") }
    var compensation by remember { mutableStateOf("₹500 / Bounty") }
    var urgency by remember { mutableStateOf("This Week") }
    var contactMethod by remember { mutableStateOf("Email") }
    var contactInfo by remember { mutableStateOf(currentUser.email) }

    val categories = listOf("Project", "Event", "Doubt Session", "Alumni Connect")
    val urgencyList = listOf("Urgent", "This Week", "Flexible")
    val contactMethods = listOf("Email", "WhatsApp", "Phone", "Campus Meet")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Role Category", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.Black,
                                containerColor = InputBg,
                                labelColor = TextMuted
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                AppTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = "Role Necessity Title *",
                    placeholder = when (selectedCategory) {
                        "Project" -> "e.g. Flutter Dev needed for Smart India Hackathon"
                        "Event" -> "e.g. Stage Host / Anchor for TechFest"
                        "Doubt Session" -> "e.g. Tutor needed for Math-II & Calculus doubts"
                        else -> "e.g. Seeking Alumni mentor for SDE Mock Interview"
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Detailed Scope & Requirements *", color = TextMuted, fontSize = 12.sp) },
                    placeholder = { Text("Explain what you need done, timelines, hours, or what you are offering to collaborate.", color = TextMuted.copy(alpha = 0.5f)) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = InputBg,
                        unfocusedContainerColor = InputBg,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        cursorColor = AccentOrange
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                AppTextField(
                    value = requiredSkills,
                    onValueChange = { requiredSkills = it },
                    label = "Required Skills (comma-separated)",
                    placeholder = "e.g. Kotlin, Figma, Python, Public Speaking",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                AppTextField(
                    value = compensation,
                    onValueChange = { compensation = it },
                    label = "Compensation / Perks / Bounty",
                    placeholder = "e.g. ₹1,000 / Bounty, 50 Tracurrency, Certificate, Food",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))

                Text("Urgency", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    urgencyList.forEach { u ->
                        FilterChip(
                            selected = urgency == u,
                            onClick = { urgency = u },
                            label = { Text(u, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (u == "Urgent") RedDanger else AccentOrange,
                                selectedLabelColor = Color.White,
                                containerColor = InputBg,
                                labelColor = TextMuted
                            )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text("Preferred Contact Channel", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    contactMethods.forEach { cm ->
                        FilterChip(
                            selected = contactMethod == cm,
                            onClick = { contactMethod = cm },
                            label = { Text(cm, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.Black,
                                containerColor = InputBg,
                                labelColor = TextMuted
                            )
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                AppTextField(
                    value = contactInfo,
                    onValueChange = { contactInfo = it },
                    label = "Contact Detail (Email / Phone / Location)",
                    placeholder = "e.g. student@anurag.edu.in or 9876543210",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        onSubmit(
                            selectedCategory,
                            roleTitle,
                            description,
                            requiredSkills,
                            compensation,
                            urgency,
                            contactMethod,
                            contactInfo
                        )
                    },
                    enabled = !isPublishing && roleTitle.isNotBlank() && description.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publishing to Campus...")
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Opening to KONKT", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MyPostHistoryList(
    myPosts: List<KonktPost>,
    onToggleStatus: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    if (myPosts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("No posts published yet", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text("Roles you publish will appear here with applicant responses.", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(myPosts, key = { it.id }) { post ->
            MyPostCard(
                post = post,
                onToggleStatus = { onToggleStatus(post.id, post.status) },
                onDelete = { onDelete(post.id) }
            )
        }
    }
}

@Composable
private fun MyPostCard(
    post: KonktPost,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var expandedApplicants by remember { mutableStateOf(false) }
    val isOpen = post.status == "open"
    val context = LocalContext.current

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                text = post.category.uppercase(),
                color = AccentOrange
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = if (isOpen) "OPEN" else "CLOSED / FILLED",
                    color = if (isOpen) GreenSuccess else TextMuted
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RedDanger, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(post.roleTitle, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(4.dp))
        Text("Created on ${formatShortDate(post.createdAtMillis)} • Bounty: ${post.compensation}", color = TextMuted, fontSize = 11.sp)

        Spacer(Modifier.height(12.dp))

        // Toggle Status Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onToggleStatus,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isOpen) YellowWarn else GreenSuccess)
            ) {
                Text(
                    text = if (isOpen) "Mark as Filled / Close" else "Reopen Role",
                    color = if (isOpen) YellowWarn else GreenSuccess,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(onClick = { expandedApplicants = !expandedApplicants }) {
                Text(
                    text = "${post.applicantCount} Applicant(s) ${if (expandedApplicants) "▲" else "▼"}",
                    color = AccentOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Expanded Applicants List
        if (expandedApplicants) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = CardBorder, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))

            if (post.applicants.isEmpty()) {
                Text("No peers have applied to this role yet.", color = TextMuted, fontSize = 12.sp)
            } else {
                Text("Interested Candidates:", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(6.dp))
                post.applicants.forEach { app ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        color = InputBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(app.applicantName, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(app.applicantRoll, color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            if (app.note.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("\"${app.note}\"", color = TextMuted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.applicantEmail, color = TextMuted, fontSize = 11.sp)
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                                            data = Uri.parse("mailto:${app.applicantEmail}")
                                            putExtra(Intent.EXTRA_SUBJECT, "Regarding your application for ${post.roleTitle}")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Email Applicant"))
                                    }
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Contact", color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Opening?", color = TextMain, fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove this role posting and all applicant records.", color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedDanger)
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            containerColor = CardBg
        )
    }
}

// ==========================================
// 5. SECTION 2: ALUMNI CONNECT
// ==========================================
@Composable
private fun AlumniConnectSection(
    state: KonktUiState,
    viewModel: KonktViewModel,
    currentUser: UserProfile
) {
    var alumniSubTab by remember { mutableIntStateOf(0) } // 0 = Mentors Directory, 1 = My Requests
    val domains = listOf("All", "Software Engineering", "Cloud & DevOps", "AI & ML", "Higher Studies", "Core Tech")

    val filteredAlumni = state.alumniList.filter { alum ->
        state.selectedAlumniDomain == "All" || alum.domain.equals(state.selectedAlumniDomain, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardBg)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = alumniSubTab == 0,
                onClick = { alumniSubTab = 0 },
                label = { Text("Alumni Mentors", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.School, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentOrange,
                    selectedLabelColor = Color.Black,
                    containerColor = InputBg,
                    labelColor = TextMuted
                )
            )

            FilterChip(
                selected = alumniSubTab == 1,
                onClick = { alumniSubTab = 1 },
                label = { Text("My Connect Requests (${state.myAlumniRequests.size})", fontWeight = FontWeight.Bold) },
                leadingIcon = { Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentOrange,
                    selectedLabelColor = Color.Black,
                    containerColor = InputBg,
                    labelColor = TextMuted
                )
            )
        }

        if (alumniSubTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Alumni Hero Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1B192E), Color(0xFF141416))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            StatusPill("ALUMNI MENTORSHIP NETWORK", Color(0xFFA855F7))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Learn from Anurag University Graduates",
                                color = TextMain,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Connect with alumni working at Google, Microsoft, Amazon, and top universities for 1-on-1 doubt sessions, mock interviews, and career roadmaps.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // Domain Filter
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        domains.forEach { dom ->
                            val selected = state.selectedAlumniDomain == dom
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setAlumniDomain(dom) },
                                label = { Text(dom, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentOrange,
                                    selectedLabelColor = Color.Black,
                                    containerColor = CardBg,
                                    labelColor = TextMuted
                                )
                            )
                        }
                    }
                }

                // Mentors List
                items(filteredAlumni, key = { it.id }) { alumni ->
                    AlumniCard(
                        alumni = alumni,
                        onRequestConnect = { viewModel.selectAlumniForRequest(alumni) }
                    )
                }
            }
        } else {
            MyAlumniRequestsList(requests = state.myAlumniRequests)
        }
    }
}

@Composable
private fun AlumniCard(
    alumni: AlumniProfile,
    onRequestConnect: () -> Unit
) {
    val context = LocalContext.current

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(AccentOrange.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = alumni.name.split(" ").mapNotNull { it.firstOrNull()?.toString() }.take(2).joinToString(""),
                        color = AccentOrange,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(alumni.name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.CheckCircle, contentDescription = "Verified Alum", tint = AccentOrange, modifier = Modifier.size(14.dp))
                    }
                    Text(alumni.batch, color = TextMuted, fontSize = 11.sp)
                }
            }

            StatusPill(alumni.domain, BlueInfo)
        }

        Spacer(Modifier.height(10.dp))

        // Role & Company
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Business, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${alumni.role} at ${alumni.company}",
                color = TextMain,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(alumni.bio, color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)

        // Skills chips
        if (alumni.skills.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                alumni.skills.forEach { skill ->
                    Surface(
                        color = InputBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(skill, color = TextMuted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder, thickness = 1.dp)
        Spacer(Modifier.height(10.dp))

        // Footer Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(alumni.linkedinUrl))
                    context.startActivity(intent)
                }
            ) {
                Text("LinkedIn Profile ↗", color = AccentOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onRequestConnect,
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Request Doubt Session", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun MyAlumniRequestsList(requests: List<AlumniConnectRequest>) {
    if (requests.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.School, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("No mentorship requests sent", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text("Request 1-on-1 doubt sessions or career reviews with alumni to get started.", color = TextMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(requests, key = { it.id }) { req ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mentor: ${req.alumniName}", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    StatusPill(
                        text = req.status.uppercase(),
                        color = if (req.status == "accepted") GreenSuccess else YellowWarn
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text("Type: ${req.serviceType} • Topic: ${req.topic}", color = AccentOrange, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)

                if (req.message.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("\"${req.message}\"", color = TextMuted, fontSize = 12.sp)
                }

                Spacer(Modifier.height(6.dp))
                Text("Submitted ${formatShortDate(req.createdAtMillis)}", color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

// ==========================================
// 6. DIALOGS (POST DETAIL & ALUMNI REQUEST)
// ==========================================
@Composable
private fun PostDetailDialog(
    post: KonktPost,
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onApply: (note: String) -> Unit,
    onContactDirect: (email: String) -> Unit
) {
    val isAuthor = post.authorId == currentUser.uid
    var applicationNote by remember { mutableStateOf("") }
    var hasApplied by remember {
        mutableStateOf(post.applicants.any { it.applicantId == currentUser.uid })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                StatusPill(post.category.uppercase(), AccentOrange)
                Spacer(Modifier.height(6.dp))
                Text(post.roleTitle, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(
                        text = "Posted by ${post.authorName} (${post.authorRoll}) • ${post.authorYear}",
                        color = AccentOrange,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
                item {
                    Text("Scope & Responsibilities:", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(post.description, color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
                }
                if (post.requiredSkills.isNotEmpty()) {
                    item {
                        Text("Required Skills:", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(post.requiredSkills.joinToString(", "), color = TextMuted, fontSize = 12.sp)
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Bounty / Perks", color = TextMuted, fontSize = 10.sp)
                            Text(post.compensation.ifBlank { "Collaboration" }, color = GreenSuccess, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Preferred Contact", color = TextMuted, fontSize = 10.sp)
                            Text("${post.contactMethod}: ${post.contactInfo}", color = AccentOrange, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }

                if (!isAuthor && post.status == "open") {
                    item {
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider(color = CardBorder, thickness = 1.dp)
                        Spacer(Modifier.height(6.dp))
                        Text("Apply / Express Interest:", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = applicationNote,
                            onValueChange = { applicationNote = it },
                            placeholder = { Text("Short pitch: why you're a great fit or how you can assist...", color = TextMuted.copy(alpha = 0.5f), fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentOrange,
                                unfocusedBorderColor = CardBorder,
                                focusedContainerColor = InputBg,
                                unfocusedContainerColor = InputBg,
                                focusedTextColor = TextMain,
                                unfocusedTextColor = TextMain
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!isAuthor && post.status == "open") {
                Button(
                    onClick = {
                        onApply(applicationNote)
                        hasApplied = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(if (hasApplied) "Applied ✓" else "Send Interest", fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = TextMuted)
                }
            }
        },
        dismissButton = {
            if (!isAuthor) {
                OutlinedButton(
                    onClick = { onContactDirect(post.contactInfo.ifBlank { post.authorEmail }) },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text("Direct Email", color = TextMain, fontSize = 12.sp)
                }
            }
        },
        containerColor = CardBg
    )
}

@Composable
private fun AlumniRequestDialog(
    alumni: AlumniProfile,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (serviceType: String, topic: String, message: String) -> Unit
) {
    var selectedService by remember { mutableStateOf(alumni.availableServices.firstOrNull() ?: "Doubt Session") }
    var topic by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Connect with ${alumni.name}", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${alumni.role} @ ${alumni.company} (${alumni.batch})", color = AccentOrange, fontSize = 12.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Select Mentorship Offering:", color = TextMuted, fontSize = 12.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    alumni.availableServices.forEach { service ->
                        FilterChip(
                            selected = selectedService == service,
                            onClick = { selectedService = service },
                            label = { Text(service, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentOrange,
                                selectedLabelColor = Color.Black,
                                containerColor = InputBg,
                                labelColor = TextMuted
                            )
                        )
                    }
                }

                AppTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = "Subject / Doubt Topic *",
                    placeholder = "e.g. Distributed Systems doubt or SDE Mock Interview",
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Questions & Availability", color = TextMuted, fontSize = 12.sp) },
                    placeholder = { Text("Share what specific guidance you are looking for...", color = TextMuted.copy(alpha = 0.5f), fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentOrange,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = InputBg,
                        unfocusedContainerColor = InputBg,
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedService, topic, message) },
                enabled = !isSubmitting && topic.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentOrange, contentColor = Color.Black),
                shape = RoundedCornerShape(8.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp))
                } else {
                    Text("Send Request", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = CardBg
    )
}

