package com.anurag.activestudent.ui.konkt

import com.anurag.activestudent.ui.inbox.BadgedIconButton
import com.anurag.activestudent.ui.inbox.InboxUiState
import com.anurag.activestudent.ui.inbox.InboxViewModel
import com.anurag.activestudent.ui.inbox.MessagesListDialog
import com.anurag.activestudent.ui.inbox.NotificationsDialog
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.anurag.activestudent.data.AlumniProfile
import com.anurag.activestudent.data.KonktApplicant
import com.anurag.activestudent.data.KonktPost
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppChip
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.BlueButton
import com.anurag.activestudent.ui.components.BtnSize
import com.anurag.activestudent.ui.components.CardBottom
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.CardTop
import com.anurag.activestudent.ui.components.ChoiceChips
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.FieldLabel
import com.anurag.activestudent.ui.components.InfoBanner
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.MetaText
import com.anurag.activestudent.ui.components.MonoIconBox
import com.anurag.activestudent.ui.components.SearchField
import com.anurag.activestudent.ui.components.StatusDot
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.components.Tag
import com.anurag.activestudent.ui.theme.muted
import com.anurag.activestudent.ui.theme.primaryBright
import com.anurag.activestudent.ui.theme.success

private val FeedCategories = listOf("All", "Following", "Project", "Event", "Doubt Session")
private val PostCategories = FeedCategories.drop(1)

private fun Context.email(to: String, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:$to".toUri()).putExtra(Intent.EXTRA_SUBJECT, subject)
    runCatching { startActivity(Intent.createChooser(intent, "Send email")) }
}

/** Opens the calendar app's "new event" screen pre-filled; the student taps Save. No calendar permission needed. */
private fun Context.addToCalendar(post: KonktPost) {
    // ponytail: posts have no date/time yet, so the calendar app picks its default slot.
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, post.roleTitle)
        .putExtra(CalendarContract.Events.DESCRIPTION, "${post.description}\n\nKONKT · posted by ${post.authorName}")
    runCatching { startActivity(intent) }
}

@Composable
private fun categoryColor(category: String): Color = with(MaterialTheme.colorScheme) {
    when (category.lowercase()) {
        "project" -> primary
        "event" -> tertiary
        "doubt session" -> success
        else -> secondary
    }
}

@Composable
fun KonktScreen(
    user: UserProfile,
    state: KonktUiState,
    viewModel: KonktViewModel,
    calendarSync: Boolean,
    followingIds: Set<String> = emptySet(),
    inbox: InboxUiState = InboxUiState(),
    inboxVm: InboxViewModel? = null
) {
    val context = LocalContext.current
    var chat by remember { mutableStateOf<ChatTarget?>(null) }
    var showMessages by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    // Author chats with an applicant; an applicant chats with the post's author. Same pair = same conversation.
    val openChat: (KonktPost, KonktApplicant) -> Unit = { post, app ->
        chat = if (post.authorId == user.uid) {
            viewModel.openChat(post, app)
            ChatTarget(chatId(user.uid, app.applicantId), post.roleTitle, app.applicantId, app.applicantName)
        } else ChatTarget(chatId(user.uid, post.authorId), post.roleTitle, post.authorId, post.authorName)
    }
    val apply: (KonktPost, String) -> Unit = { post, note ->
        viewModel.applyToPost(post.id, note)
        if (calendarSync && post.category.equals("Event", ignoreCase = true)) context.addToCalendar(post)
    }

    AppScaffold(
        title = "KONKT",
        subtitle = "Hire Peers • Solve Doubts • Alumni",
        error = state.errorMessage,
        success = state.successMessage ?: inbox.message,
        onClearMessages = { viewModel.clearMessages(); inboxVm?.clearMessage() },
        actions = {
            BadgedIconButton(Icons.Outlined.ChatBubbleOutline, "Messages", inbox.unreadChats) { showMessages = true }
            BadgedIconButton(Icons.Outlined.Notifications, "Notifications", inbox.unreadNotifications) { showNotifications = true }
        }
    ) {
        AppTabs(listOf("General Feed", "Create & History", "Alumni Connect"), state.selectedSection, viewModel::setSection)
        when (state.selectedSection) {
            0 -> FeedSection(state, viewModel, user, apply, followingIds, openChat, inbox.blockedIds)
            1 -> CreateSection(state, viewModel, user, openChat)
            else -> AlumniSection(state, viewModel)
        }
    }

    state.selectedPostForDetail?.let { post ->
        PostDetailDialog(
            post = post,
            currentUser = user,
            onDismiss = { viewModel.selectPostForDetail(null) },
            onApply = { note -> apply(post, note) },
            onChat = { app -> viewModel.selectPostForDetail(null); openChat(post, app) },
            onEmail = { context.email(post.contactInfo.ifBlank { post.authorEmail }, "Regarding KONKT: ${post.roleTitle}") }
        )
    }
    if (showMessages) {
        MessagesListDialog(
            inbox.visibleChats,
            onOpen = { c -> showMessages = false; chat = ChatTarget(c.id, c.postTitle, c.otherUid, c.otherName) },
            onDismiss = { showMessages = false }
        )
    }
    if (showNotifications) {
        NotificationsDialog(inbox.inbox, onOpened = { inboxVm?.markNotificationsRead() }, onDismiss = { showNotifications = false })
    }
    chat?.let { target ->
        KonktChatDialog(
            target, user,
            blockedByMe = target.otherUid in inbox.blockedIds,
            onBlock = { inboxVm?.block(target.otherUid, target.otherName) },
            onReport = { reason -> inboxVm?.report(target.otherUid, target.otherName, reason, target.chatId) },
            onDismiss = { chat = null }
        )
    }
    state.selectedAlumniForRequest?.let { alumni ->
        AlumniRequestDialog(
            alumni = alumni,
            isSubmitting = state.isSubmittingRequest,
            onDismiss = { viewModel.selectAlumniForRequest(null) },
            onSubmit = { service, topic, message -> viewModel.submitAlumniRequest(alumni, service, topic, message) }
        )
    }
}

// ---------- Feed ----------

@Composable
private fun FeedSection(
    state: KonktUiState,
    viewModel: KonktViewModel,
    user: UserProfile,
    onApply: (KonktPost, String) -> Unit,
    followingIds: Set<String>,
    onChat: (KonktPost, KonktApplicant) -> Unit,
    blockedIds: Set<String>
) {
    val q = state.searchQuery.trim()
    val following = state.selectedCategory == "Following"
    val posts = state.posts.filter { post ->
        post.authorId !in blockedIds &&
        (state.selectedCategory == "All" || (following && post.authorId in followingIds) ||
            post.category.equals(state.selectedCategory, ignoreCase = true)) &&
            (q.isEmpty() || listOf(post.roleTitle, post.description, post.authorName).any { it.contains(q, ignoreCase = true) } ||
                post.requiredSkills.any { it.contains(q, ignoreCase = true) })
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            InfoBanner(
                Icons.Default.Diversity3,
                "Need a teammate, tutor, or event crew?",
                "Browse openings posted by Anurag University students or publish your own role requirements in seconds."
            )
        }
        item { SearchField(state.searchQuery, viewModel::setSearchQuery, "e.g. Flutter, Anchor, Calculus tutor...") }
        item { ChoiceChips(FeedCategories, state.selectedCategory, viewModel::setCategory) }
        item { DotLegend(done = "Paid / Enrolled") }

        when {
            state.isLoading -> item { LoadingBox("Loading openings…") }
            posts.isEmpty() && following -> item {
                EmptyState(Icons.Default.SearchOff, "Nothing from people you follow yet", "Follow students from Account → Find people to see their posts here.")
            }
            posts.isEmpty() -> item {
                EmptyState(Icons.Default.SearchOff, "No matching openings", "Try adjusting your search or switching category filters.")
            }
            else -> items(posts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    uid = user.uid,
                    onOpen = { viewModel.selectPostForDetail(post) },
                    onApply = { onApply(post, "") },
                    onManage = { viewModel.setSection(1) },
                    onChat = { app -> onChat(post, app) }
                )
            }
        }
    }
}

private fun KonktPost.dot(uid: String) = when {
    applicants.any { it.applicantId == uid } -> DotStatus.Done
    !isOpen -> DotStatus.Closed
    urgency == "Urgent" -> DotStatus.Urgent
    else -> DotStatus.Open
}

private val KonktPost.deadlineText
    get() = when {
        status != "open" -> "Filled"
        closesAt == 0L -> "Flexible"
        !isOpen -> "Closed"
        else -> timeLeft(closesAt - System.currentTimeMillis())
    }

/** "Posted by Name • Year" / "Bounty: …" meta line with the value highlighted. */
@Composable
private fun MetaLine(label: String, value: String) {
    Text(
        buildAnnotatedString {
            append("$label ")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)) { append(value) }
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.muted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostCard(post: KonktPost, uid: String, onOpen: () -> Unit, onApply: () -> Unit, onManage: () -> Unit, onChat: (KonktApplicant) -> Unit) {
    val dot = post.dot(uid)
    val mine = post.applicants.firstOrNull { it.applicantId == uid }
    AppCard(onClick = onOpen) {
        CardTitleRow(post.roleTitle, dot)
        val tags = post.requiredSkills.ifEmpty { listOf(post.category) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.forEach { Tag(it) }
        }
        CardBottom(
            left = {
                MetaLine("Posted by", listOf(post.authorName, post.authorBranch, post.authorYear).filter(String::isNotBlank).joinToString(" • "))
                MetaLine("Bounty:", post.compensation.ifBlank { "Collaboration" })
            },
            right = {
                when {
                    post.authorId == uid -> BlueButton("Manage (${post.applicantCount})", onManage, completed = true)
                    mine?.status == "accepted" -> BlueButton("Chat →", { onChat(mine) })
                    mine?.status == "rejected" -> BlueButton("Not selected", onOpen, completed = true)
                    dot == DotStatus.Done -> BlueButton("Applied ✓", onOpen, completed = true)
                    dot != DotStatus.Closed -> BlueButton(if (post.category == "Doubt Session") "Connect →" else "Apply →", onApply)
                }
            }
        )
    }
}

// ---------- Create & history ----------

@Composable
private fun CreateSection(state: KonktUiState, viewModel: KonktViewModel, user: UserProfile, onChat: (KonktPost, KonktApplicant) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item { CreatePostForm(state.isPublishing, user, viewModel::createPost) }
        item {
            Text("Your Posted History", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 2.dp, top = 4.dp))
        }
        if (state.myPosts.isEmpty()) {
            item {
                AppCard {
                    Text("No openings posted yet. Use the form above to create your first role.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(state.myPosts, key = { it.id }) { post ->
                MyPostCard(
                    post = post,
                    onToggle = { viewModel.togglePostStatus(post) },
                    onEdit = { t, sk, b, sp, u -> viewModel.editPost(post, t, sk, b, sp, u) },
                    onDelete = { viewModel.deletePost(post.id) },
                    onDecide = { app, accept -> viewModel.decideApplicant(post, app.applicantId, accept) },
                    onChat = { app -> onChat(post, app) }
                )
            }
        }
    }
}

@Composable
private fun CreatePostForm(
    isPublishing: Boolean,
    user: UserProfile,
    onSubmit: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    var spots by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Project") }
    var urgent by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var bounty by remember { mutableStateOf("") }

    AppCard {
        Text("Publish New Opening", style = MaterialTheme.typography.titleMedium)
        Text("Post a project role, event crew call, or peer doubt session to the General Feed.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Category")
                ChoiceChips(PostCategories, category, { category = it })
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Timeline Urgency (Status Dot)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppChip("Time left (7d)", !urgent, { urgent = false }) { StatusDot(DotStatus.Open, size = 8.dp) }
                    AppChip("Urgent (≤1d)", urgent, { urgent = true }) { StatusDot(DotStatus.Urgent, size = 8.dp) }
                }
            }
            AppTextField(value = title, onValueChange = { title = it }, label = "Role Title", placeholder = "e.g. Kotlin Compose UI Developer")
            AppTextField(value = skills, onValueChange = { skills = it }, label = "Skills (comma separated)", placeholder = "Kotlin, Material 3, REST API")
            AppTextField(value = bounty, onValueChange = { bounty = it }, label = "Bounty / Perks", placeholder = "₹1,000 bounty + Certificate")
            AppTextField(
                value = spots, onValueChange = { spots = it.filter(Char::isDigit).take(3) },
                label = "People needed (optional)", placeholder = "e.g. 2 — closes when this many are accepted",
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
            BlueButton(
                text = if (isPublishing) "Publishing…" else "Publish to General Feed",
                onClick = {
                    onSubmit(category, title, "", skills, bounty, if (urgent) "Urgent" else "This Week", "Email", user.email, spots)
                    title = ""; skills = ""; bounty = ""; spots = ""
                },
                size = BtnSize.Full,
                enabled = !isPublishing && title.isNotBlank()
            )
        }
    }
}

/** Mockup history card; tap to reveal manage actions and applicants. */
@Composable
private fun MyPostCard(
    post: KonktPost,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onDecide: (KonktApplicant, Boolean) -> Unit,
    onChat: (KonktApplicant) -> Unit,
    onEdit: (title: String, skills: String, bounty: String, spots: String, urgent: Boolean) -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val isOpen = post.isOpen

    AppCard(onClick = { expanded = !expanded }) {
        CardTitleRow(post.roleTitle, if (!isOpen) DotStatus.Closed else if (post.urgency == "Urgent") DotStatus.Urgent else DotStatus.Open)
        MetaText("${post.category} • ${post.deadlineText} • Bounty: ${post.compensation.ifBlank { "Collaboration" }}")
        val accepted = post.applicants.count { it.status == "accepted" }
        MetaText(if (post.spots > 0) "$accepted of ${post.spots} accepted · ${post.applicants.size} applied" else "$accepted accepted · ${post.applicants.size} applied")
        if (expanded) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (post.applicants.isEmpty()) {
                Text("No applicants yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            post.applicants.forEach { app ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${app.applicantName} · ${app.applicantRoll}", style = MaterialTheme.typography.titleSmall)
                        if (app.note.isNotBlank()) Text("“${app.note}”", style = MaterialTheme.typography.bodyMedium)
                        MetaText(app.applicantEmail)
                    }
                    when (app.status) {
                        "accepted" -> TextButton(onClick = { onChat(app) }) { Text("Chat") }
                        "rejected" -> Text("Rejected", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                        else -> {
                            TextButton(onClick = { onDecide(app, false) }) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                            TextButton(onClick = { onDecide(app, true) }) { Text("Accept") }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BlueButton(if (isOpen) "Mark filled" else "Reopen", onToggle, size = BtnSize.Compact)
                BlueButton("Edit", { editing = true }, size = BtnSize.Compact, completed = true)
                BlueButton("Delete", { confirmDelete = true }, size = BtnSize.Compact, completed = true)
            }
        }
    }

    if (editing) EditPostDialog(post, onSave = { t, sk, b, sp, u -> onEdit(t, sk, b, sp, u); editing = false }, onDismiss = { editing = false })

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete post?",
            text = "This permanently removes the posting and its applicants.",
            confirmLabel = "Delete",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
            destructive = true
        )
    }
}

// ---------- Alumni ----------

@Composable
private fun AlumniSection(state: KonktUiState, viewModel: KonktViewModel) {
    val requested = state.myAlumniRequests.mapTo(HashSet()) { it.alumniId }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            InfoBanner(
                Icons.Default.School,
                "Anurag University Alumni Network",
                "Connect with verified graduates for mock interviews, referrals, and project guidance."
            )
        }
        items(state.alumniList, key = { it.id }) { AlumniCard(it, it.id in requested) { viewModel.selectAlumniForRequest(it) } }
    }
}

@Composable
private fun AlumniCard(alumni: AlumniProfile, requested: Boolean, onRequest: () -> Unit) {
    AppCard {
        CardTop(if (requested) DotStatus.Done else DotStatus.Open, centered = true) {
            MonoIconBox()
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(alumni.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Icon(Icons.Default.Verified, contentDescription = "Verified alumnus", tint = MaterialTheme.colorScheme.primaryBright, modifier = Modifier.size(16.dp))
                }
                MetaText(listOf("${alumni.role} at ${alumni.company}".trim(), alumni.batch).filter { it.isNotBlank() && it != "at" }.joinToString(" • "))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BlueButton(if (requested) "Connected ✓" else "Connect", { if (!requested) onRequest() }, size = BtnSize.Compact, completed = requested)
        }
    }
}

// ---------- Dialogs ----------

@Composable
private fun PostDetailDialog(
    post: KonktPost,
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
    onChat: (KonktApplicant) -> Unit,
    onEmail: () -> Unit
) {
    val myApplication = post.applicants.firstOrNull { it.applicantId == currentUser.uid }
    val isAuthor = post.authorId == currentUser.uid
    val canApply = !isAuthor && post.isOpen
    var note by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf(post.applicants.any { it.applicantId == currentUser.uid }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(post.roleTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill(post.category, categoryColor(post.category))
                Text(listOf("${post.authorName} (${post.authorRoll})", post.authorBranch, post.authorYear).filter(String::isNotBlank).joinToString(" · "), style = MaterialTheme.typography.labelLarge)
                Text(post.description, style = MaterialTheme.typography.bodyMedium)
                if (post.requiredSkills.isNotEmpty()) DetailRow("Skills", post.requiredSkills.joinToString(", "))
                DetailRow("Perks", post.compensation.ifBlank { "Collaboration" })
                DetailRow("Contact", "${post.contactMethod}: ${post.contactInfo}")
                if (canApply) {
                    AppTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = "Short pitch",
                        placeholder = "Why you're a great fit",
                        singleLine = false,
                        minLines = 2
                    )
                }
            }
        },
        confirmButton = {
            if (myApplication?.status == "accepted") {
                Button(onClick = { onChat(myApplication) }) { Text("Chat with ${post.authorName.substringBefore(' ')}") }
            } else if (canApply) {
                Button(onClick = { onApply(note); applied = true }, enabled = !applied) { Text(if (applied) "Applied" else "Send interest") }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = { if (!isAuthor) TextButton(onClick = onEmail) { Text("Email") } }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AlumniRequestDialog(
    alumni: AlumniProfile,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    var service by remember { mutableStateOf(alumni.availableServices.firstOrNull() ?: "Doubt Session") }
    var topic by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect with ${alumni.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${alumni.role} @ ${alumni.company}", style = MaterialTheme.typography.bodyMedium)
                ChoiceChips(alumni.availableServices, service, { service = it })
                AppTextField(value = topic, onValueChange = { topic = it }, label = "Topic *", placeholder = "Distributed systems, mock interview…")
                AppTextField(value = message, onValueChange = { message = it }, label = "Questions & availability", singleLine = false, minLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(service, topic, message) }, enabled = !isSubmitting && topic.isNotBlank()) {
                if (isSubmitting) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text("Send request")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** "Closes in 5h", "Closes in 3d". */
private fun timeLeft(ms: Long): String {
    val hours = ms / 3_600_000
    return when {
        hours < 1 -> "Closes in ${(ms / 60_000).coerceAtLeast(1)}m"
        hours < 48 -> "Closes in ${hours}h"
        else -> "Closes in ${hours / 24}d"
    }
}

/** Author edits title, skills, perks, people needed and urgency; changing urgency restarts the deadline. */
@Composable
private fun EditPostDialog(
    post: KonktPost,
    onSave: (title: String, skills: String, bounty: String, spots: String, urgent: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(post.roleTitle) }
    var skills by remember { mutableStateOf(post.requiredSkills.joinToString(", ")) }
    var bounty by remember { mutableStateOf(post.compensation) }
    var spots by remember { mutableStateOf(post.spots.takeIf { it > 0 }?.toString().orEmpty()) }
    var urgent by remember { mutableStateOf(post.urgency == "Urgent") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit post") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(value = title, onValueChange = { title = it }, label = "Role Title")
                AppTextField(value = skills, onValueChange = { skills = it }, label = "Skills (comma separated)")
                AppTextField(value = bounty, onValueChange = { bounty = it }, label = "Bounty / Perks")
                AppTextField(
                    value = spots, onValueChange = { spots = it.filter(Char::isDigit).take(3) }, label = "People needed (optional)",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppChip("Time left (7d)", !urgent, { urgent = false }) { StatusDot(DotStatus.Open, size = 8.dp) }
                    AppChip("Urgent (≤1d)", urgent, { urgent = true }) { StatusDot(DotStatus.Urgent, size = 8.dp) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(title, skills, bounty, spots, urgent) }, enabled = title.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
