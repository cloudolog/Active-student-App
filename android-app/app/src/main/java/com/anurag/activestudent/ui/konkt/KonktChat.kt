package com.anurag.activestudent.ui.konkt

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.Notifications
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.openWhatsApp
import com.anurag.activestudent.data.safeString
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query

/** Who the chat is with. */
data class ChatTarget(val chatId: String, val postTitle: String, val otherUid: String, val otherName: String)

private data class ChatMessage(val id: String, val senderId: String, val text: String, val atMillis: Long)

/**
 * Full-screen 1-to-1 chat (chats/{id}/messages). Each message shows its time; your own show
 * "Sent" or "Seen" from the other person's lastRead on the chat doc. Opening the chat marks it read.
 */
@Composable
fun KonktChatDialog(
    target: ChatTarget,
    me: UserProfile,
    blockedByMe: Boolean,
    onBlock: () -> Unit,
    onReport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val chatRef = remember(target.chatId) { FirebaseRepo.db.collection("chats").document(target.chatId) }
    val messagesRef = remember(target.chatId) { chatRef.collection("messages") }
    var messages by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var otherReadAt by remember { mutableLongStateOf(0L) }
    var error by remember { mutableStateOf<String?>(null) }
    var sendError by remember { mutableStateOf<String?>(null) } // kept apart: every snapshot resets `error`
    var draft by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }
    var confirmBlock by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    // Their WhatsApp, if they've added one; readable only because we share this chat.
    var otherPhone by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(target.otherUid) {
        FirebaseRepo.db.collection("contacts").document(target.otherUid).get()
            .addOnSuccessListener { otherPhone = it.getString("phone")?.takeIf(String::isNotBlank) }
    }

    DisposableEffect(target.chatId) {
        val msgReg = messagesRef.orderBy("createdAt", Query.Direction.ASCENDING).limitToLast(200).addSnapshotListener { snap, err ->
            // The author's side creates the chat; until then the applicant can't read it yet.
            error = err?.let { "Chat isn't open yet — it opens once ${target.otherName} opens it from their post." }
            messages = snap?.documents.orEmpty().map {
                ChatMessage(it.id, it.safeString("senderId"), it.safeString("text"), it.getTimestamp("createdAt", ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: System.currentTimeMillis())
            }
        }
        val chatReg = chatRef.addSnapshotListener { snap, _ ->
            otherReadAt = ((snap?.get("lastRead", ServerTimestampBehavior.ESTIMATE) as? Map<*, *>)?.get(target.otherUid) as? Timestamp)?.toDate()?.time ?: 0L
        }
        onDispose { msgReg.remove(); chatReg.remove() }
    }
    LaunchedEffect(messages.size) {
        if (messages.isEmpty()) return@LaunchedEffect
        listState.animateScrollToItem(messages.lastIndex)
        // Mark read whenever the newest message is theirs.
        if (messages.last().senderId != me.uid) chatRef.update("lastRead.${me.uid}", FieldValue.serverTimestamp())
    }

    fun send() {
        val text = draft.trim().take(1000)
        if (text.isEmpty()) return
        draft = ""
        sendError = null
        val now = FieldValue.serverTimestamp()
        val batch = FirebaseRepo.db.batch()
        batch.set(messagesRef.document(), mapOf("senderId" to me.uid, "text" to text, "createdAt" to now))
        batch.update(chatRef, mapOf("lastMessage" to text.take(120), "lastSenderId" to me.uid, "lastAt" to now, "lastRead.${me.uid}" to now))
        batch.commit()
            .addOnSuccessListener { Notifications.send(target.otherUid, me.uid, "message", me.fullName, text) }
            .addOnFailureListener { sendError = "“${text.take(40)}” wasn't sent. ${target.otherName} may not be accepting messages." }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Column(Modifier.weight(1f)) {
                        Text(target.otherName, style = MaterialTheme.typography.titleMedium)
                        Text(target.postTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (otherPhone != null && !blockedByMe) {
                        TextButton(onClick = { context.openWhatsApp(otherPhone!!) }) { Text("WhatsApp", color = WhatsAppGreen) }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Report ${target.otherName}") }, onClick = { menu = false; reporting = true })
                            if (!blockedByMe) DropdownMenuItem(text = { Text("Block", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirmBlock = true })
                        }
                    }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (messages.isEmpty()) item {
                        Text(
                            error ?: "Say hi to ${target.otherName} — plan the next steps here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    itemsIndexed(messages, key = { _, m -> m.id }) { i, m ->
                        val mine = m.senderId == me.uid
                        val lastOfMine = mine && messages.subList(i + 1, messages.size).none { it.senderId == me.uid }
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                            Text(
                                m.text,
                                color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .widthIn(max = 300.dp)
                                    .background(
                                        if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                            val time = messageTime(context, m.atMillis)
                            // "Seen" only under your latest message, like most messengers.
                            val status = when {
                                !lastOfMine -> ""
                                otherReadAt >= m.atMillis -> " · Seen ✓✓"
                                else -> " · Sent ✓"
                            }
                            Text(
                                time + status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status.contains("Seen")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                (sendError ?: error?.takeIf { messages.isNotEmpty() })?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
                }
                if (blockedByMe) {
                    Text(
                        "You blocked ${target.otherName}. Unblock them in Account → Blocked students to chat again.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it.take(1000) },
                            placeholder = { Text("Message") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4
                        )
                        IconButton(onClick = ::send, enabled = draft.isNotBlank()) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (reporting) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reporting = false },
            title = { Text("Report ${target.otherName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("The super admin will see your reason and their recent messages in this chat.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(value = reason, onValueChange = { reason = it.take(500) }, placeholder = { Text("What happened?") }, minLines = 3)
                }
            },
            confirmButton = { TextButton(onClick = { onReport(reason); reporting = false }, enabled = reason.isNotBlank()) { Text("Send report") } },
            dismissButton = { TextButton(onClick = { reporting = false }) { Text("Cancel") } }
        )
    }
    if (confirmBlock) {
        AlertDialog(
            onDismissRequest = { confirmBlock = false },
            title = { Text("Block ${target.otherName}?") },
            text = { Text("They won't be able to message, follow or notify you, and you'll stop following each other. You can unblock them later in Account.") },
            confirmButton = { TextButton(onClick = { confirmBlock = false; onBlock(); onDismiss() }) { Text("Block", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmBlock = false }) { Text("Cancel") } }
        )
    }
}

private val WhatsAppGreen = androidx.compose.ui.graphics.Color(0xFF25D366)

/** "4:05 PM" today, "Yesterday 4:05 PM", otherwise "12 Dec, 4:05 PM". */
private fun messageTime(context: android.content.Context, millis: Long): String {
    val clock = DateFormat.getTimeFormat(context).format(millis)
    return when {
        DateUtils.isToday(millis) -> clock
        DateUtils.isToday(millis + DateUtils.DAY_IN_MILLIS) -> "Yesterday $clock"
        else -> DateUtils.formatDateTime(context, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH) + ", " + clock
    }
}
