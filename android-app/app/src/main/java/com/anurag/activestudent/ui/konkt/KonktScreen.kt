package com.anurag.activestudent.ui.konkt

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.anurag.activestudent.data.AlumniConnectRequest
import com.anurag.activestudent.data.AlumniProfile
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.KonktPost
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.formatDateTime
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.DoneButton
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.InfoBanner
import com.anurag.activestudent.ui.components.SearchField
import com.anurag.activestudent.ui.components.StatusDot
import com.anurag.activestudent.ui.components.Tag
import com.anurag.activestudent.ui.theme.muted
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.AvatarOrImage
import com.anurag.activestudent.ui.components.ChoiceChips
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.theme.success

private val FeedCategories = listOf("All", "Project", "Event", "Doubt Session", "Alumni Connect")
private val PostCategories = FeedCategories.drop(1)
private val Urgencies = listOf("Urgent", "This Week", "Flexible")
private val ContactMethods = listOf("Email", "WhatsApp", "Phone", "Campus Meet")
private val AlumniDomains = listOf("All", "Software Engineering", "Cloud & DevOps", "AI & ML", "Higher Studies", "Core Tech")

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KonktScreen(
    user: UserProfile,
    state: KonktUiState,
    viewModel: KonktViewModel,
    calendarSync: Boolean
) {
    val context = LocalContext.current

    AppScaffold(
        title = "KONKT",
        subtitle = "Hire Peers • Solve Doubts • Alumni",
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages
    ) {
        AppTabs(listOf("General Feed", "Create & History", "Alumni Connect"), state.selectedSection, viewModel::setSection)
        when (state.selectedSection) {
            0 -> FeedSection(state, viewModel, user)
            1 -> PostSection(state, viewModel, user)
            else -> AlumniSection(state, viewModel)
        }
    }

    state.selectedPostForDetail?.let { post ->
        PostDetailDialog(
            post = post,
            currentUser = user,
            onDismiss = { viewModel.selectPostForDetail(null) },
            onApply = { note ->
                viewModel.applyToPost(post.id, note)
                if (calendarSync && post.category.equals("Event", ignoreCase = true)) context.addToCalendar(post)
            },
            onEmail = { context.email(post.contactInfo.ifBlank { post.authorEmail }, "Regarding KONKT: ${post.roleTitle}") }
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
private fun FeedSection(state: KonktUiState, viewModel: KonktViewModel, user: UserProfile) {
    val q = state.searchQuery.trim()
    val posts = state.posts.filter { post ->
        (state.selectedCategory == "All" || post.category.equals(state.selectedCategory, ignoreCase = true)) &&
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
        item { SearchField(state.searchQuery, viewModel::setSearchQuery, "e.g. Flutter, Anchor, Calculus tutor…") }
        item { ChoiceChips(FeedCategories, state.selectedCategory, viewModel::setCategory, bleed = 16.dp) }
        item { DotLegend(urgent = "Urgent", open = "Open", done = "Applied") }

        when {
            state.isLoading -> item { LoadingBox("Loading openings…") }
            posts.isEmpty() -> item {
                EmptyState(Icons.Default.Work, "No openings found", "Post a role or change your filters.") {
                    Button(onClick = { viewModel.setSection(1); viewModel.setSubTabHistory(0) }) { Text("Create a post") }
                }
            }
            else -> items(posts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    uid = user.uid,
                    onOpen = { viewModel.selectPostForDetail(post) },
                    onManage = { viewModel.setSection(1); viewModel.setSubTabHistory(1) }
                )
            }
        }
    }
}

private fun KonktPost.dot(uid: String) = when {
    applicants.any { it.applicantId == uid } -> DotStatus.Done
    status != "open" -> DotStatus.Closed
    urgency == "Urgent" -> DotStatus.Urgent
    else -> DotStatus.Open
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
private fun PostCard(post: KonktPost, uid: String, onOpen: () -> Unit, onManage: () -> Unit) {
    val dot = post.dot(uid)
    AppCard(onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardTitleRow(post.roleTitle, dot)
            val tags = post.requiredSkills.ifEmpty { listOf(post.category) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { Tag(it) }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    MetaLine("Posted by", listOf(post.authorName, post.authorYear).filter(String::isNotBlank).joinToString(" • "))
                    MetaLine("Bounty:", post.compensation.ifBlank { "Collaboration" })
                }
                Spacer(Modifier.width(12.dp))
                when {
                    post.authorId == uid -> OutlinedButton(onClick = onManage) { Text("Manage (${post.applicantCount})") }
                    dot == DotStatus.Done -> DoneButton("Applied ✓", onClick = onOpen)
                    dot != DotStatus.Closed -> Button(onClick = onOpen) { Text(if (post.category == "Doubt Session") "Connect →" else "Apply →") }
                }
            }
        }
    }
}

// ---------- Create & history ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostSection(state: KonktUiState, viewModel: KonktViewModel, user: UserProfile) {
    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            listOf("New post", "My posts (${state.myPosts.size})").forEachIndexed { i, label ->
                SegmentedButton(
                    selected = state.selectedSubTabHistory == i,
                    onClick = { viewModel.setSubTabHistory(i) },
                    shape = SegmentedButtonDefaults.itemShape(i, 2)
                ) { Text(label) }
            }
        }
        if (state.selectedSubTabHistory == 0) {
            CreatePostForm(state.isPublishing, user, viewModel::createPost)
        } else if (state.myPosts.isEmpty()) {
            EmptyState(Icons.Default.History, "No posts yet", "Roles you publish show up here with their applicants.", Modifier.padding(horizontal = 16.dp))
        } else {
            LazyColumn(contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                items(state.myPosts, key = { it.id }) { post ->
                    MyPostCard(
                        post = post,
                        onToggle = { viewModel.togglePostStatus(post.id, post.status) },
                        onDelete = { viewModel.deletePost(post.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatePostForm(
    isPublishing: Boolean,
    user: UserProfile,
    onSubmit: (String, String, String, String, String, String, String, String) -> Unit
) {
    var category by remember { mutableStateOf("Project") }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }
    var compensation by remember { mutableStateOf("₹500 / Bounty") }
    var urgency by remember { mutableStateOf("This Week") }
    var contactMethod by remember { mutableStateOf("Email") }
    var contactInfo by remember { mutableStateOf(user.email) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        FieldLabel("Category")
        ChoiceChips(PostCategories, category, { category = it })
        AppTextField(
            value = title,
            onValueChange = { title = it },
            label = "Role title *",
            placeholder = when (category) {
                "Project" -> "Flutter dev for Smart India Hackathon"
                "Event" -> "Anchor for TechFest"
                "Doubt Session" -> "Tutor for Math-II doubts"
                else -> "Alumni mentor for SDE mock interview"
            }
        )
        AppTextField(
            value = description,
            onValueChange = { description = it },
            label = "Scope & requirements *",
            placeholder = "What you need, timelines, what you offer",
            singleLine = false,
            minLines = 3
        )
        AppTextField(value = skills, onValueChange = { skills = it }, label = "Skills (comma-separated)", placeholder = "Kotlin, Figma, Python")
        AppTextField(value = compensation, onValueChange = { compensation = it }, label = "Perks / bounty")
        FieldLabel("Urgency")
        ChoiceChips(Urgencies, urgency, { urgency = it })
        FieldLabel("Contact via")
        ChoiceChips(ContactMethods, contactMethod, { contactMethod = it })
        AppTextField(value = contactInfo, onValueChange = { contactInfo = it }, label = "Contact detail")
        Button(
            onClick = { onSubmit(category, title, description, skills, compensation, urgency, contactMethod, contactInfo) },
            enabled = !isPublishing && title.isNotBlank() && description.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (isPublishing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Publish to General Feed")
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun MyPostCard(post: KonktPost, onToggle: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val isOpen = post.status == "open"

    AppCard {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) {
                CardTitleRow(post.roleTitle, if (!isOpen) DotStatus.Closed else if (post.urgency == "Urgent") DotStatus.Urgent else DotStatus.Open)
            }
            IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "${post.category} • ${formatShortDate(post.createdAtMillis)} • Bounty: ${post.compensation.ifBlank { "Collaboration" }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.muted
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onToggle) { Text(if (isOpen) "Mark filled" else "Reopen") }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { expanded = !expanded }) {
                Text("${post.applicantCount} applicants")
                Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
            }
        }
        if (expanded) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            if (post.applicants.isEmpty()) {
                Text("No applicants yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            post.applicants.forEach { app ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${app.applicantName} · ${app.applicantRoll}", style = MaterialTheme.typography.titleSmall)
                        if (app.note.isNotBlank()) Text("“${app.note}”", style = MaterialTheme.typography.bodyMedium)
                        Text(app.applicantEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { context.email(app.applicantEmail, "Regarding your application for ${post.roleTitle}") }) {
                        Text("Email")
                    }
                }
            }
        }
    }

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlumniSection(state: KonktUiState, viewModel: KonktViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            listOf("Mentors", "My requests (${state.myAlumniRequests.size})").forEachIndexed { i, label ->
                SegmentedButton(selected = subTab == i, onClick = { subTab = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }
        if (subTab == 0) {
            val alumni = state.alumniList.filter { state.selectedAlumniDomain == "All" || it.domain.equals(state.selectedAlumniDomain, ignoreCase = true) }
            val requested = state.myAlumniRequests.mapTo(HashSet()) { it.alumniId }
            LazyColumn(contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                item {
                    InfoBanner(
                        Icons.Default.School,
                        "Anurag University Alumni Network",
                        "Connect with verified graduates for mock interviews, referrals, and project guidance."
                    )
                }
                item { ChoiceChips(AlumniDomains, state.selectedAlumniDomain, viewModel::setAlumniDomain, bleed = 16.dp) }
                items(alumni, key = { it.id }) { AlumniCard(it, it.id in requested) { viewModel.selectAlumniForRequest(it) } }
            }
        } else if (state.myAlumniRequests.isEmpty()) {
            EmptyState(Icons.Default.School, "No requests yet", "Ask an alumnus for a doubt session or career review.", Modifier.padding(horizontal = 16.dp))
        } else {
            LazyColumn(contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                items(state.myAlumniRequests, key = { it.id }) { RequestCard(it) }
            }
        }
    }
}

@Composable
private fun AlumniCard(alumni: AlumniProfile, requested: Boolean, onRequest: () -> Unit) {
    val context = LocalContext.current
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarOrImage(url = "", name = alumni.name, modifier = Modifier.size(44.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(alumni.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Verified, contentDescription = "Verified alumnus", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "${alumni.role} at ${alumni.company} • ${alumni.batch}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.muted
                    )
                }
                Spacer(Modifier.width(12.dp))
                StatusDot(if (requested) DotStatus.Done else DotStatus.Open)
            }
            if (alumni.bio.isNotBlank()) {
                Text(alumni.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (alumni.linkedinUrl.isNotBlank()) {
                    TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, alumni.linkedinUrl.toUri())) } }) {
                        Text("LinkedIn")
                    }
                }
                Spacer(Modifier.weight(1f))
                if (requested) DoneButton("Requested ✓", onClick = onRequest) else Button(onClick = onRequest) { Text("Connect") }
            }
        }
    }
}

@Composable
private fun RequestCard(req: AlumniConnectRequest) {
    val accepted = req.status == "accepted"
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CardTitleRow(req.alumniName, if (accepted) DotStatus.Done else DotStatus.Open)
            Text("${req.serviceType} • ${req.topic}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (req.message.isNotBlank()) Text("“${req.message}”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${if (accepted) "Accepted" else "Pending"} • Sent ${formatShortDate(req.createdAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.muted
            )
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
    onEmail: () -> Unit
) {
    val isAuthor = post.authorId == currentUser.uid
    val canApply = !isAuthor && post.status == "open"
    var note by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf(post.applicants.any { it.applicantId == currentUser.uid }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(post.roleTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusPill(post.category, categoryColor(post.category))
                Text("${post.authorName} (${post.authorRoll}) · ${post.authorYear}", style = MaterialTheme.typography.labelLarge)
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
            if (canApply) {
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
