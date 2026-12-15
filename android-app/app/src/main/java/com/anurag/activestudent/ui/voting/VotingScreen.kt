package com.anurag.activestudent.ui.voting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.anurag.activestudent.data.Candidate
import com.anurag.activestudent.data.ElectionRoom
import com.anurag.activestudent.data.UserVote
import com.anurag.activestudent.data.formatShortDate
import com.anurag.activestudent.ui.components.AppCard
import com.anurag.activestudent.ui.components.AppScaffold
import com.anurag.activestudent.ui.components.AppTabs
import com.anurag.activestudent.ui.components.AppTextField
import com.anurag.activestudent.ui.components.AvatarOrImage
import com.anurag.activestudent.ui.components.ConfirmDialog
import com.anurag.activestudent.ui.components.EmptyState
import com.anurag.activestudent.ui.components.ListPadding
import com.anurag.activestudent.ui.components.ListSpacing
import com.anurag.activestudent.ui.components.LoadingBox
import com.anurag.activestudent.ui.components.Metric
import com.anurag.activestudent.ui.components.StatusPill
import com.anurag.activestudent.ui.theme.success
import com.anurag.activestudent.ui.theme.muted
import com.anurag.activestudent.ui.components.CardTitleRow
import com.anurag.activestudent.ui.components.DotLegend
import com.anurag.activestudent.ui.components.DotStatus
import com.anurag.activestudent.ui.components.InfoBanner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt

@Composable
private fun statusColor(status: String): Color = when (status) {
    "active" -> MaterialTheme.colorScheme.success
    "ended" -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.tertiary
}

private fun statusLabel(status: String) = status.replace('_', ' ').replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VotingScreen(state: VotingUiState, viewModel: VotingViewModel) {
    var unlockRoom by remember { mutableStateOf<ElectionRoom?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    val room = state.selectedRoom

    AppScaffold(
        title = room?.title ?: "Campus Poll & Quiz",
        subtitle = when {
            room != null -> null
            state.isAdmin -> "Admin • Manage election rooms"
            else -> "Transparent digital polls & quizzes"
        },
        onBack = room?.let { { viewModel.exitRoom() } },
        error = state.errorMessage,
        success = state.successMessage,
        onClearMessages = viewModel::clearMessages,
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
        when {
            room == null -> {
                if (!state.isAdmin) {
                    AppTabs(listOf("Active Polls & Quizzes", "Past Results"), state.selectedTab, viewModel::setTab)
                }
                val rooms = when {
                    state.isAdmin -> state.allRooms
                    state.selectedTab == 0 -> state.allRooms.filter { it.status == "active" }
                    else -> state.allRooms.filter { it.status == "ended" }
                }
                LazyColumn(contentPadding = ListPadding, verticalArrangement = ListSpacing) {
                    if (state.selectedTab == 0 || state.isAdmin) item {
                        InfoBanner(
                            Icons.Default.HowToVote,
                            "Participate & Make Your Voice Heard",
                            "Encrypted elections, candidate manifests, and real-time result tallies."
                        )
                    }
                    item { DotLegend(urgent = "Not started", open = "Live", done = "Closed") }
                    when {
                    state.isLoading -> item { LoadingBox("Loading polls…") }
                    rooms.isEmpty() -> item {
                        EmptyState(
                            Icons.Default.HowToVote,
                            when {
                                state.isAdmin -> "No rooms yet"
                                state.selectedTab == 0 -> "No active polls"
                                else -> "No past results"
                            },
                            if (state.isAdmin) "Tap New room to create one." else "Check back when a poll opens."
                        )
                    }
                    else -> items(rooms, key = { it.id }) { r ->
                            RoomCard(
                                room = r,
                                isAdmin = state.isAdmin,
                                onOpen = {
                                    if (!state.isAdmin && r.status == "active" && r.roomType == "private") unlockRoom = r
                                    else viewModel.openRoom(r)
                                },
                                onDelete = { viewModel.deleteElectionRoom(r.id) }
                            )
                        }
                    }
                }
            }
            state.isAdmin -> AdminRoomView(room, state.candidates, state.isActionBusy, viewModel)
            room.status == "ended" -> ResultsView(state.candidates)
            else -> BallotView(room, state.candidates, state.userVote, state.isActionBusy) { viewModel.castVote(it, room.id) }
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
private fun RoomCard(room: ElectionRoom, isAdmin: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val isPrivate = room.roomType == "private"
    val dot = when (room.status) {
        "active" -> DotStatus.Open
        "ended" -> DotStatus.Done
        else -> DotStatus.Urgent
    }
    AppCard(onClick = onOpen) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardTitleRow(room.title, dot) {
                Icon(
                    if (isPrivate) Icons.Default.Lock else Icons.Default.Language,
                    contentDescription = if (isPrivate) "Private" else "Public",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp).size(22.dp)
                )
            }
            Text(
                room.noticeMessage.ifBlank { if (isPrivate) "Private room • secret key required." else "Open to all students." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(statusLabel(room.status), room.createdAtMillis.takeIf { it > 0 }?.let { "Created: ${formatShortDate(it)}" }).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.muted,
                    modifier = Modifier.weight(1f)
                )
                if (isAdmin) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete room", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(onClick = onOpen) {
                    Text(
                        when {
                            isAdmin -> "Manage"
                            room.status == "ended" -> "View results"
                            isPrivate -> "Unlock & Vote"
                            else -> "Enter Ballot"
                        }
                    )
                }
            }
        }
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
private fun BallotView(
    room: ElectionRoom,
    candidates: List<Candidate>,
    userVote: UserVote?,
    isBusy: Boolean,
    onVote: (Candidate) -> Unit
) {
    // Select, then "Confirm & Cast Ballot": the two steps are the confirmation (votes can't be changed).
    var selected by remember(room.id) { mutableStateOf<Candidate?>(null) }
    val cs = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                room.noticeMessage.ifBlank { "Select one candidate to cast your anonymous ballot." },
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
        }
        when {
            userVote != null -> item {
                AppCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = cs.primary, modifier = Modifier.size(40.dp))
                        Text("Submitted ✓", style = MaterialTheme.typography.titleMedium)
                        Text("You voted for ${userVote.candidateName}.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
            candidates.isEmpty() -> item { EmptyState(Icons.Default.HowToVote, "No candidates yet") }
            else -> {
                items(candidates, key = { it.id }) { c ->
                    val isSel = selected?.id == c.id
                    Surface(
                        onClick = { selected = c },
                        shape = MaterialTheme.shapes.small,
                        color = if (isSel) cs.primaryContainer else cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (isSel) cs.primary else cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            AvatarOrImage(c.img, c.name, Modifier.size(40.dp), isCircle = true)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    listOf(c.position, c.motto.takeIf(String::isNotBlank)?.let { "Manifest: $it" }).filterNotNull().joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.muted
                                )
                            }
                            RadioButton(selected = isSel, onClick = { selected = c })
                        }
                    }
                }
                item {
                    Button(
                        onClick = { selected?.let(onVote) },
                        enabled = !isBusy && selected != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(44.dp)
                    ) { Text("Confirm & Cast Ballot") }
                }
            }
        }
    }
}

@Composable
private fun ResultsView(candidates: List<Candidate>) {
    if (candidates.isEmpty()) {
        EmptyState(Icons.Default.HowToVote, "No candidates took part", modifier = Modifier.padding(16.dp))
        return
    }
    val total = candidates.sumOf { it.voteCount }
    val cs = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ListPadding, verticalArrangement = ListSpacing) {
        item {
            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CardTitleRow("Final tally", DotStatus.Done)
                    candidates.forEachIndexed { i, c ->
                        val winner = i == 0 && c.voteCount > 0
                        val pct = if (total == 0) 0f else c.voteCount.toFloat() / total
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row {
                                Text(
                                    c.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (winner) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (winner) cs.onSurface else cs.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${(pct * 100).roundToInt()}% (${c.voteCount})", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            LinearProgressIndicator(
                                progress = { pct },
                                color = if (winner) cs.primary else cs.outline,
                                trackColor = cs.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                gapSize = 0.dp,
                                drawStopIndicator = {},
                                modifier = Modifier.fillMaxWidth().height(8.dp)
                            )
                        }
                    }
                    Text("$total verified votes", style = MaterialTheme.typography.bodySmall, color = cs.muted)
                }
            }
        }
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
                Spacer(Modifier.height(12.dp))
                val (label, next) = when (room.status) {
                    "not_started" -> "Start election" to "active"
                    "active" -> "End election" to "ended"
                    else -> "Re-open election" to "active"
                }
                Button(
                    onClick = { viewModel.updateElectionStatus(room.id, next) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (next == "ended") ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ) else ButtonDefaults.buttonColors()
                ) { Text(label) }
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
                Spacer(Modifier.height(8.dp))
                AppTextField(value = notice, onValueChange = { notice = it }, label = "Notice message", singleLine = false)
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(onClick = { viewModel.updateNotice(room.id, notice) }, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("Update notice")
                }
            }
        }
        item {
            AppCard {
                Text("Settings", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = title, onValueChange = { title = it }, label = "Title")
                    AppTextField(value = start, onValueChange = { start = it }, label = "Start time (optional)", placeholder = "2026-11-15 10:00")
                    AppTextField(value = end, onValueChange = { end = it }, label = "End time (optional)", placeholder = "2026-11-15 17:00")
                    AppTextField(value = secret, onValueChange = { secret = it }, label = "Access code (blank = public)")
                    FilledTonalButton(
                        onClick = { viewModel.updateRoomSettings(room.id, title, start, end, secret) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save settings") }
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
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                if (isPrivate) AppTextField(value = secret, onValueChange = { secret = it }, label = "Access code")
            }
        },
        confirmButton = { Button(onClick = { onCreate(title, isPrivate, secret) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
