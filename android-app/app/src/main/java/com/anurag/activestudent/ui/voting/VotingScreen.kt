package com.anurag.activestudent.ui.voting

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anurag.activestudent.data.Candidate
import com.anurag.activestudent.data.ElectionRoom
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppSheet
import com.anurag.activestudent.ui.components.AppSwitch
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.AvatarOrImage
import com.anurag.activestudent.ui.components.BlueButton
import com.anurag.activestudent.ui.components.BtnSize
import com.anurag.activestudent.ui.components.CardBottom
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.InfoBanner
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.MetaText
import com.anurag.activestudent.ui.components.Metric
import com.anurag.activestudent.ui.components.TallyRow
import com.anurag.activestudent.ui.theme.primaryBright
import com.anurag.activestudent.ui.theme.success
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
private fun statusColor(status: String): Color = when (status) {
    "active" -> MaterialTheme.colorScheme.success
    "ended" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiary
}

private fun statusLabel(status: String) = status.replace('_', ' ').replaceFirstChar { it.uppercase() }

/** Admins type end times as "2026-11-15 17:00"; null when blank or unparseable. */
private fun ElectionRoom.endMillis(): Long? =
    endTime.trim().takeIf { it.isNotEmpty() }?.let { runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(it)?.time }.getOrNull() }

private fun ElectionRoom.daysLeft(): Int? = endMillis()?.let { ceil((it - System.currentTimeMillis()) / 86_400_000.0).toInt() }

private fun count(n: Int) = NumberFormat.getIntegerInstance(Locale("en", "IN")).format(n)

@Composable
fun VotingScreen(state: VotingUiState, viewModel: VotingViewModel, roll: String) {
    var unlockRoom by remember { mutableStateOf<ElectionRoom?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    val room = state.selectedRoom
    val adminRoom = room?.takeIf { state.isAdmin }

    AppScaffold(
        title = adminRoom?.title ?: "Campus Poll & Quiz",
        subtitle = when {
            adminRoom != null -> null
            state.isAdmin -> "Admin • Manage election rooms"
            else -> "Transparent digital polls & quizzes"
        },
        onBack = adminRoom?.let { { viewModel.exitRoom() } },
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
        actionIcon = if (adminRoom == null) Icons.Outlined.VerifiedUser else null,
        actionLabel = "Verification status",
        floatingActionButton = {
            if (state.isAdmin && room == null) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("New room") }
                )
            }
        }
    ) {
        if (adminRoom != null) {
            AdminRoomView(adminRoom, state.candidates, state.isActionBusy, viewModel)
            return@AppScaffold
        }
        if (!state.isAdmin) {
            AppTabs(listOf("Active Polls & Quizzes", "Past Results"), state.selectedTab, viewModel::setTab)
        }
        val past = !state.isAdmin && state.selectedTab == 1
        val rooms = when {
            state.isAdmin -> state.allRooms
            past -> state.allRooms.filter { it.status == "ended" }
            else -> state.allRooms.filter { it.status == "active" }
        }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = ListPadding,
            verticalArrangement = if (past) Arrangement.spacedBy(12.dp) else ListSpacing
        ) {
            if (!past) {
                item {
                    InfoBanner(
                        Icons.Default.HowToVote,
                        "Participate & Make Your Voice Heard",
                        "Encrypted elections, candidate manifests, and real-time result tallies."
                    )
                }
                item { DotLegend(done = "Submitted") }
            }
            when {
                state.isLoading -> item { LoadingBox("Loading polls…") }
                rooms.isEmpty() -> item {
                    EmptyState(
                        Icons.Default.HowToVote,
                        when {
                            state.isAdmin -> "No rooms yet"
                            past -> "No past results"
                            else -> "No active polls"
                        },
                        if (state.isAdmin) "Tap New room to create one." else "Check back when a poll opens."
                    )
                }
                past -> items(rooms, key = { it.id }) { TallyCard(it, state.tallies[it.id].orEmpty()) }
                else -> items(rooms, key = { it.id }) { r ->
                    RoomCard(
                        room = r,
                        isAdmin = state.isAdmin,
                        voted = r.id in state.votedRoomIds,
                        onOpen = {
                            if (!state.isAdmin && r.roomType == "private") unlockRoom = r
                            else viewModel.openRoom(r)
                        },
                        onDelete = { viewModel.deleteElectionRoom(r.id) }
                    )
                }
            }
        }
    }

    if (!state.isAdmin && room != null) {
        BallotSheet(room, state.candidates, roll, state.isActionBusy, onDismiss = viewModel::exitRoom) { c ->
            viewModel.castVote(c, room.id)
            viewModel.exitRoom()
        }
    }
    unlockRoom?.let { target ->
        UnlockDialog(target, onDismiss = { unlockRoom = null }) { unlockRoom = null; viewModel.openRoom(target) }
    }
    if (showCreate) {
        CreateRoomDialog(onDismiss = { showCreate = false }) { title, isPrivate, secret ->
            viewModel.createElectionRoom(title, isPrivate, secret)
            showCreate = false
        }
    }
}

@Composable
private fun RoomCard(room: ElectionRoom, isAdmin: Boolean, voted: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val isPrivate = room.roomType == "private"
    val days = room.daysLeft()
    val dot = when {
        voted -> DotStatus.Done
        room.status != "active" -> DotStatus.Closed
        days != null && days <= 1 -> DotStatus.Urgent
        else -> DotStatus.Open
    }
    val due = when {
        room.status != "active" -> statusLabel(room.status)
        days == null -> "Live"
        days <= 1 -> "Due in 1 day"
        else -> "$days days left"
    }
    AppCard {
        CardTitleRow(room.title, dot) {
            Icon(
                if (isPrivate) Icons.Default.Lock else Icons.Default.Language,
                contentDescription = if (isPrivate) "Private" else "Public",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp).size(22.dp)
            )
        }
        Text(
            room.noticeMessage.ifBlank { if (isPrivate) "Private room • secret key required." else "Open to all students." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CardBottom(
            left = {
                MetaText(
                    if (voted) "Submitted • Verified on Campus Ledger"
                    else listOfNotNull(due, room.createdAtMillis.takeIf { it > 0 }?.let { "Created: ${formatShortDate(it)}" }).joinToString(" • ")
                )
            },
            right = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete room", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    when {
                        isAdmin -> BlueButton("Manage", onOpen)
                        voted -> BlueButton("Submitted ✓", {}, completed = true)
                        else -> BlueButton(if (isPrivate) "Unlock & Vote" else "Enter Ballot", onOpen)
                    }
                }
            }
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete room?",
            text = "“${room.title}” and all its candidates will be deleted permanently.",
            confirmLabel = "Delete",
            onConfirm = onDelete,
            onDismiss = { confirmDelete = false },
            destructive = true
        )
    }
}

@Composable
private fun BallotSheet(
    room: ElectionRoom,
    candidates: List<Candidate>,
    roll: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onVote: (Candidate) -> Unit
) {
    var picked by remember(room.id) { mutableStateOf<String?>(null) }
    val selected = candidates.find { it.id == picked } ?: candidates.firstOrNull()
    val cs = MaterialTheme.colorScheme
    AppSheet(onDismiss = onDismiss, header = { Text(room.title, style = MaterialTheme.typography.titleMedium) }) {
        Text(
            "Select one candidate to cast your encrypted ballot as ${roll.ifBlank { "your student ID" }}.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        if (candidates.isEmpty()) {
            MetaText("No candidates yet.", Modifier.padding(bottom = 10.dp))
        }
        candidates.forEach { c ->
            val isSel = c.id == selected?.id
            val shape = RoundedCornerShape(14.dp)
            Row(
                Modifier
                    .padding(bottom = 10.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isSel) cs.primaryContainer else cs.surfaceContainerHigh)
                    .border(1.dp, if (isSel) cs.primary else cs.outlineVariant, shape)
                    .clickable(role = Role.RadioButton) { picked = c.id }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    MetaText(listOfNotNull(c.position.takeIf(String::isNotBlank), c.motto.takeIf(String::isNotBlank)?.let { "Manifest: $it" }).joinToString(" • "))
                }
                Icon(
                    if (isSel) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = cs.primaryBright
                )
            }
        }
        BlueButton(
            "Confirm & Cast Ballot",
            { selected?.let(onVote) },
            Modifier.padding(top = 8.dp),
            size = BtnSize.Full,
            enabled = !isBusy && selected != null
        )
    }
}

@Composable
private fun TallyCard(room: ElectionRoom, candidates: List<Candidate>) {
    val total = candidates.sumOf { it.voteCount }
    AppCard {
        CardTitleRow(room.title, DotStatus.Done)
        candidates.forEachIndexed { i, c ->
            val pct = if (total == 0) 0f else c.voteCount.toFloat() / total
            TallyRow(c.name, "${(pct * 100).roundToInt()}% (${count(c.voteCount)})", pct, leading = i == 0 && c.voteCount > 0)
        }
        val closed = room.endMillis()?.let { "Closed: ${formatShortDate(it)}" } ?: "Closed"
        MetaText("$closed • ${count(total)} verified votes")
    }
}

@Composable
private fun AdminRoomView(room: ElectionRoom, candidates: List<Candidate>, isBusy: Boolean, viewModel: VotingViewModel) {
    var notice by remember(room.id, room.noticeMessage) { mutableStateOf(room.noticeMessage) }
    var title by remember(room.id, room.title) { mutableStateOf(room.title) }
    var start by remember(room.id, room.startTime) { mutableStateOf(room.startTime) }
    var end by remember(room.id, room.endTime) { mutableStateOf(room.endTime) }
    var secret by remember(room.id, room.secretKey) { mutableStateOf(room.secretKey) }
    var editing by remember { mutableStateOf<Candidate?>(null) }
    var showCandidateDialog by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Row {
                    Metric("Status", statusLabel(room.status), Modifier.weight(1f), statusColor(room.status))
                    Metric("Total votes", "${candidates.sumOf { it.voteCount }}", align = Alignment.End)
                }
                val (label, next) = when (room.status) {
                    "not_started" -> "Start election" to "active"
                    "active" -> "End election" to "ended"
                    else -> "Re-open election" to "active"
                }
                BlueButton(label, { viewModel.updateElectionStatus(room.id, next) }, size = BtnSize.Full, completed = next == "ended", enabled = !isBusy)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Candidates (${candidates.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { editing = null; showCandidateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        items(candidates, key = { it.id }) { c ->
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarOrImage(c.img, c.name, Modifier.size(44.dp), isCircle = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, style = MaterialTheme.typography.titleSmall)
                        Text("${c.position} · ${c.voteCount} votes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { editing = c; showCandidateDialog = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { viewModel.deleteCandidate(c.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                }
            }
        }
        item {
            AppCard {
                Text("Notice", style = MaterialTheme.typography.titleMedium)
                AppTextField(value = notice, onValueChange = { notice = it }, label = "Notice message", singleLine = false)
                BlueButton("Update notice", { viewModel.updateNotice(room.id, notice) }, size = BtnSize.Full, enabled = !isBusy)
            }
        }
        item {
            AppCard {
                Text("Settings", style = MaterialTheme.typography.titleMedium)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(value = title, onValueChange = { title = it }, label = "Title")
                    AppTextField(value = start, onValueChange = { start = it }, label = "Start time (optional)", placeholder = "2026-11-15 10:00")
                    AppTextField(value = end, onValueChange = { end = it }, label = "End time (optional)", placeholder = "2026-11-15 17:00")
                    AppTextField(value = secret, onValueChange = { secret = it }, label = "Access code (blank = public)")
                    BlueButton("Save settings", { viewModel.updateRoomSettings(room.id, title, start, end, secret) }, size = BtnSize.Full, enabled = !isBusy)
                }
            }
        }
    }

    if (showCandidateDialog) {
        val c = editing
        var name by remember(c) { mutableStateOf(c?.name.orEmpty()) }
        var position by remember(c) { mutableStateOf(c?.position.orEmpty()) }
        var motto by remember(c) { mutableStateOf(c?.motto.orEmpty()) }
        var img by remember(c) { mutableStateOf(c?.img.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showCandidateDialog = false },
            title = { Text(if (c == null) "Add candidate" else "Edit candidate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = name, onValueChange = { name = it }, label = "Name")
                    AppTextField(value = position, onValueChange = { position = it }, label = "Position")
                    AppTextField(value = motto, onValueChange = { motto = it }, label = "Motto")
                    AppTextField(value = img, onValueChange = { img = it }, label = "Image URL (optional)")
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveCandidate(room.id, c?.id, name, position, motto, img)
                    showCandidateDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCandidateDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun UnlockDialog(room: ElectionRoom, onDismiss: () -> Unit, onUnlocked: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Private room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter the access code for “${room.title}”.")
                AppTextField(value = code, onValueChange = { code = it; wrong = false }, label = "Access code")
                if (wrong) Text("Invalid access code.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (code.trim().equals(room.secretKey.trim(), ignoreCase = true)) onUnlocked() else wrong = true
            }) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateRoomDialog(onDismiss: () -> Unit, onCreate: (String, Boolean, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New election room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTextField(value = title, onValueChange = { title = it }, label = "Name", placeholder = "Class Representative 2026")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Private (access code)", modifier = Modifier.weight(1f))
                    AppSwitch(isPrivate) { isPrivate = it }
                }
                if (isPrivate) AppTextField(value = secret, onValueChange = { secret = it }, label = "Access code")
            }
        },
        confirmButton = { Button(onClick = { onCreate(title, isPrivate, secret) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
