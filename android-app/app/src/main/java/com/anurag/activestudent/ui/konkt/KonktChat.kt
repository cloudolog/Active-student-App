package com.anurag.activestudent.ui.konkt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.Notifications
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.safeString
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query

/** Who the chat is with; opened from an accepted application. */
data class ChatTarget(val chatId: String, val postTitle: String, val otherUid: String, val otherName: String)

private data class ChatMessage(val id: String, val senderId: String, val text: String)

/** Full-screen 1-to-1 chat between a post author and an accepted applicant (chats/{id}/messages). */
@Composable
fun KonktChatDialog(target: ChatTarget, me: UserProfile, onDismiss: () -> Unit) {
    val messagesRef = remember(target.chatId) { FirebaseRepo.db.collection("chats").document(target.chatId).collection("messages") }
    var messages by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(target.chatId) {
        val reg = messagesRef.orderBy("createdAt", Query.Direction.ASCENDING).limitToLast(200).addSnapshotListener { snap, err ->
            // The author's side creates the chat; until then the applicant can't read it yet.
            error = err?.let { "Chat isn't open yet — it opens once ${target.otherName} opens it from their post." }
            messages = snap?.documents.orEmpty().map { ChatMessage(it.id, it.safeString("senderId"), it.safeString("text")) }
        }
        onDispose { reg.remove() }
    }
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex) }

    fun send() {
        val text = draft.trim().take(1000)
        if (text.isEmpty()) return
        draft = ""
        messagesRef.add(mapOf("senderId" to me.uid, "text" to text, "createdAt" to Timestamp.now()))
            .addOnSuccessListener { Notifications.send(target.otherUid, me.uid, "message", me.fullName, text) }
            .addOnFailureListener { error = "Message not sent." }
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
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (messages.isEmpty()) item {
                        Text(
                            error ?: "Say hi to ${target.otherName} — plan the next steps here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    items(messages, key = { it.id }) { m ->
                        val mine = m.senderId == me.uid
                        Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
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
                        }
                    }
                }
                if (error != null && messages.isNotEmpty()) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
                }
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
