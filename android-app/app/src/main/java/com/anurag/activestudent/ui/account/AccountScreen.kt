package com.anurag.activestudent.ui.account

import com.anurag.activestudent.ui.inbox.InboxUiState
import com.anurag.activestudent.ui.inbox.InboxViewModel
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Phone
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.anurag.activestudent.data.prettyPhone
import com.google.android.gms.auth.api.identity.GetPhoneNumberHintIntentRequest
import com.google.android.gms.auth.api.identity.Identity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Edit
import com.anurag.activestudent.ui.components.AppTextField
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.Verified
import com.anurag.activestudent.ui.theme.muted
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AvatarOrImage
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.SearchField
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.theme.success

@Composable
fun AccountScreen(
    user: UserProfile,
    state: AccountUiState,
    viewModel: AccountViewModel,
    onSignOut: () -> Unit,
    onRename: (String) -> Unit,
    inbox: InboxUiState = InboxUiState(),
    inboxVm: InboxViewModel? = null
) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    var confirmSignOut by remember { mutableStateOf(false) }

    AppScaffold(
        title = "Account",
        subtitle = "Student Identity • ${user.rollNo.ifBlank { user.email.substringBefore('@').uppercase() }}",
        error = state.errorMessage,
        onClearMessages = viewModel::clearMessages
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
            item { ProfileCard(user, state.privacy.isPublic, onRename) }
            item { Segmented(listOf("General", "Account"), section, { section = it }, Modifier.fillMaxWidth()) }
            if (section == 0) {
                general(state, viewModel)
            } else {
                account(state, viewModel, inbox, inboxVm, FirebaseRepo.isSuperAdmin(user.email))
                item {
                    Button(
                        onClick = { confirmSignOut = true },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out")
                    }
                }
            }
        }
    }

    if (confirmSignOut) {
        ConfirmDialog(
            title = "Sign out?",
            text = "You'll need to sign in again to use campus services.",
            confirmLabel = "Sign out",
            onConfirm = onSignOut,
            onDismiss = { confirmSignOut = false },
            destructive = true
        )
    }
}

@Composable
private fun ProfileCard(user: UserProfile, isPublic: Boolean, onRename: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        var draft by remember { mutableStateOf(user.fullName) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Display name") },
            text = { AppTextField(value = draft, onValueChange = { draft = it.take(40) }, label = "Name other students see") },
            confirmButton = { TextButton(onClick = { onRename(draft); editing = false }, enabled = draft.trim().length >= 2) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }
    val role = when {
        FirebaseRepo.isSuperAdmin(user.email) -> "SUPER ADMIN"
        else -> user.role.ifBlank { "student" }.replace('_', ' ').uppercase()
    }
    val cs = MaterialTheme.colorScheme
    val university = user.email.endsWith("@anurag.edu.in", ignoreCase = true)
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarOrImage(url = user.photoUrl, name = user.fullName, modifier = Modifier.size(52.dp), isCircle = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (university) Icon(Icons.Default.Verified, contentDescription = "Verified student", tint = cs.primary, modifier = Modifier.size(18.dp))
                    IconButton(onClick = { editing = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit name", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    listOf(user.rollNo, role).filter(String::isNotBlank).joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        listOf(user.branch.ifBlank { if (university) "Anurag University" else user.email }, user.yearOfStudy).filter(String::isNotBlank).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text("•", style = MaterialTheme.typography.bodySmall, color = cs.muted)
                    Icon(if (isPublic) Icons.Default.Public else Icons.Default.Lock, contentDescription = null, tint = if (isPublic) cs.success else cs.muted, modifier = Modifier.size(12.dp))
                    Text(if (isPublic) "Public" else "Private", style = MaterialTheme.typography.bodySmall, color = if (isPublic) cs.success else cs.muted)
                }
            }
        }
    }
}

private fun LazyListScope.general(state: AccountUiState, viewModel: AccountViewModel) {
    item { SectionHeader("Appearance") }
    item {
        OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            ListItem(
                headlineContent = { Text("Theme") },
                leadingContent = { Icon(Icons.Default.DarkMode, contentDescription = null) },
                colors = Transparent
            )
            Segmented(
                ThemeMode.entries.map { it.name },
                state.themeMode.ordinal,
                { viewModel.setThemeMode(ThemeMode.entries[it]) },
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
    item { SectionHeader("Integrations") }
    item {
        OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            SwitchRow(
                Icons.Default.EventAvailable, "Calendar sync", "Add KONKT events you apply for to your calendar",
                state.calendarSync, viewModel::setCalendarSync
            )
        }
    }
}

private fun LazyListScope.account(state: AccountUiState, viewModel: AccountViewModel, inbox: InboxUiState, inboxVm: InboxViewModel?, isSuper: Boolean) {
    val p = state.privacy
    item { SectionHeader("Privacy & visibility") }
    item {
        OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            SwitchRow(
                if (p.isPublic) Icons.Default.Public else Icons.Default.Lock, "Public profile",
                if (p.isPublic) "Anyone can find and follow you" else "Hidden from search — only your followers see you",
                p.isPublic
            ) { viewModel.setPrivacy(p.copy(isPublic = it)) }
            HorizontalDivider()
            SwitchRow(Icons.Default.Badge, "Show full name", null, p.showFullName) { viewModel.setPrivacy(p.copy(showFullName = it)) }
            HorizontalDivider()
            SwitchRow(Icons.Default.Person, "Show gender", null, p.showGender) { viewModel.setPrivacy(p.copy(showGender = it)) }
            HorizontalDivider()
            SwitchRow(Icons.Default.Tag, "Show roll number", null, p.showRollNo) { viewModel.setPrivacy(p.copy(showRollNo = it)) }
        }
    }
    item { SectionHeader("Contact") }
    item { WhatsAppCard(state.whatsapp, viewModel::setWhatsApp) }
    val followingIds = state.following.map(FollowContact::uid).toSet()
    item { SectionHeader("Find people") }
    item { SearchField(state.searchQuery, viewModel::search, "Search by name or roll number", Modifier.fillMaxWidth()) }
    if (state.searchQuery.trim().length >= 2) item {
        ContactCard(state.searchResults.filter { it.uid !in inbox.blockedIds }, "No students found") { c ->
            if (c.uid in followingIds) TextButton(onClick = { viewModel.unfollow(c.uid) }) { Text("Following") }
            else Button(onClick = { viewModel.follow(c) }) { Text("Follow") }
        }
    }
    item {
        ContactSection(Icons.Outlined.Group, "Followers", state.followers, "No followers yet") { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (c.uid !in followingIds) Button(onClick = { viewModel.follow(c) }) { Text("Follow back") }
                TextButton(onClick = { viewModel.removeFollower(c.uid) }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Remove") }
            }
        }
    }
    item {
        ContactSection(Icons.Outlined.PersonAdd, "Following", state.following, "You're not following anyone") { c ->
            TextButton(onClick = { viewModel.unfollow(c.uid) }) { Text("Unfollow") }
        }
    }
    item {
        ContactSection(
            Icons.Outlined.Block, "Blocked students",
            inbox.blocked.map { FollowContact(it.uid, it.name, "", "") }, "You haven't blocked anyone"
        ) { c -> TextButton(onClick = { inboxVm?.unblock(c.uid) }) { Text("Unblock") } }
    }
    if (isSuper) {
        item { SectionHeader("Reports (${inbox.reports.size})") }
        item {
            OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                if (inbox.reports.isEmpty()) ListItem(headlineContent = { Text("No reports", color = MaterialTheme.colorScheme.onSurfaceVariant) }, colors = Transparent)
                inbox.reports.forEachIndexed { i, r ->
                    if (i > 0) HorizontalDivider()
                    ListItem(
                        headlineContent = { Text("${r.reporterName} reported ${r.reportedName}") },
                        supportingContent = {
                            Column {
                                Text(r.reason)
                                r.messages.takeLast(5).forEach { m -> Text("“$m”", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Text(com.anurag.activestudent.ui.inbox.relativeTime(r.createdAtMillis), style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        trailingContent = { TextButton(onClick = { inboxVm?.dismissReport(r.id) }) { Text("Dismiss") } },
                        colors = Transparent
                    )
                }
            }
        }
    }
}

/** The student's WhatsApp number: picked from the phone's SIM (Android's number picker) or typed in. */
@Composable
private fun WhatsAppCard(saved: String, onSave: (String) -> Boolean) {
    var editing by remember { mutableStateOf(false) }
    OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        ListItem(
            headlineContent = { Text("WhatsApp number") },
            supportingContent = {
                Text(if (saved.isBlank()) "Add it so students you chat with on KONKT can message you on WhatsApp" else "${prettyPhone(saved)} · visible only to students you chat with")
            },
            leadingContent = { Icon(Icons.Outlined.Phone, contentDescription = null) },
            trailingContent = { TextButton(onClick = { editing = true }) { Text(if (saved.isBlank()) "Add" else "Edit") } },
            colors = Transparent
        )
    }
    if (!editing) return

    val context = LocalContext.current
    var draft by remember { mutableStateOf(if (saved.isBlank()) "" else "+$saved") }
    var problem by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        runCatching { Identity.getSignInClient(context).getPhoneNumberFromIntent(result.data) }
            .onSuccess { draft = it; problem = null }
    }
    // Offer this phone's own number straight away; typing it in still works if there's no SIM number.
    fun pickFromPhone() {
        Identity.getSignInClient(context).getPhoneNumberHintIntent(GetPhoneNumberHintIntentRequest.builder().build())
            .addOnSuccessListener { picker.launch(IntentSenderRequest.Builder(it.intentSender).build()) }
            .addOnFailureListener { problem = "Couldn't read this phone's number. Type it in instead." }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (saved.isBlank()) pickFromPhone() }

    AlertDialog(
        onDismissRequest = { editing = false },
        // The phone-number picker opens on top of this dialog; a tap that lands behind it mustn't close it.
        properties = androidx.compose.ui.window.DialogProperties(dismissOnClickOutside = false),
        title = { Text("WhatsApp number") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = draft, onValueChange = { draft = it.take(20); problem = null }, label = "e.g. +91 98765 43210")
                TextButton(onClick = ::pickFromPhone) { Text("Use this phone's number") }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Text("Only students you share a KONKT chat with can see it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (onSave(draft)) editing = false else problem = "That doesn't look like a phone number. Include the country code, e.g. +91 98765 43210."
            }, enabled = draft.isNotBlank()) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (saved.isNotBlank()) TextButton(onClick = { onSave(""); editing = false }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = { editing = false }) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun ContactSection(
    icon: ImageVector,
    title: String,
    contacts: List<FollowContact>,
    emptyText: String,
    action: @Composable (FollowContact) -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text("$title (${contacts.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = if (expanded) "Collapse" else "Expand")
        }
        if (expanded) ContactCard(contacts, emptyText, action)
    }
}

@Composable
private fun ContactCard(contacts: List<FollowContact>, emptyText: String, action: @Composable (FollowContact) -> Unit) {
            OutlinedCard(Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                if (contacts.isEmpty()) {
                    ListItem(
                        headlineContent = { Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        colors = Transparent
                    )
                }
                contacts.forEachIndexed { i, c ->
                    if (i > 0) HorizontalDivider()
                    ListItem(
                        headlineContent = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(listOf(c.roll, c.year).filter(String::isNotBlank).joinToString(" · ")) },
                        leadingContent = { AvatarOrImage(url = c.photoUrl, name = c.name, modifier = Modifier.size(40.dp), isCircle = true) },
                        trailingContent = { action(c) },
                        colors = Transparent
                    )
                }
            }
}

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = Transparent,
        modifier = Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
    )
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 8.dp, start = 2.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    SingleChoiceSegmentedButtonRow(modifier) {
        labels.forEachIndexed { i, label ->
            SegmentedButton(
                selected = selected == i,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(i, labels.size)
            ) { Text(label, maxLines = 1) }
        }
    }
}

private val Transparent
    @Composable get() = ListItemDefaults.colors(containerColor = Color.Transparent)
