package com.anurag.activestudent.ui.inbox

import androidx.lifecycle.ViewModel
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.safeString
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One conversation in the Messages list. */
data class ChatSummary(
    val id: String,
    val otherUid: String,
    val otherName: String,
    val otherPhoto: String,
    val postTitle: String,
    val lastMessage: String,
    val lastFromMe: Boolean,
    val lastAtMillis: Long,
    val unread: Boolean
)

data class AppNotification(val id: String, val type: String, val title: String, val body: String, val createdAtMillis: Long, val read: Boolean)

data class BlockedUser(val uid: String, val name: String)

/** A student's report about another student, seen only by the super admin. */
data class UserReport(
    val id: String,
    val reporterName: String,
    val reportedName: String,
    val reason: String,
    val messages: List<String>,
    val createdAtMillis: Long
)

data class InboxUiState(
    val chats: List<ChatSummary> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val blocked: List<BlockedUser> = emptyList(),
    val reports: List<UserReport> = emptyList(),
    val message: String? = null
) {
    val blockedIds: Set<String> get() = blocked.mapTo(HashSet()) { it.uid }
    val visibleChats: List<ChatSummary> get() = chats.filter { it.otherUid !in blockedIds }
    val unreadChats: Int get() = visibleChats.count { it.unread }
    /** Chat messages live in the Messages list, so the bell shows everything else. */
    val inbox: List<AppNotification> get() = notifications.filter { it.type != "message" }
    val unreadNotifications: Int get() = inbox.count { !it.read }
}

/** Messages list, notification inbox, blocks and (super admin) reports for the signed-in student. */
class InboxViewModel : ViewModel() {
    private val db = FirebaseRepo.db
    private val _uiState = MutableStateFlow(InboxUiState())
    val uiState: StateFlow<InboxUiState> = _uiState.asStateFlow()

    private val listeners = mutableListOf<ListenerRegistration>()
    private var me: UserProfile? = null
    private val photos = mutableMapOf<String, String>() // uid -> photo, from directory/ cards
    // chatId -> its newest message. Older app versions don't update the chat's lastMessage, so the
    // Messages list reads the newest message itself. ponytail: one listener per chat; fine for a student's few chats.
    private val newest = mutableMapOf<String, Newest>()
    private val newestListeners = mutableMapOf<String, ListenerRegistration>()
    private var chatDocs: List<DocumentSnapshot> = emptyList()
    private data class Newest(val text: String, val sender: String, val atMillis: Long)

    fun bindUser(user: UserProfile) {
        if (me?.uid == user.uid) { me = user; return }
        clearListeners()
        me = user
        val uid = user.uid

        // ponytail: whole collections per user, sorted on the device; add composite indexes + limits if they grow large.
        listeners += db.collection("chats").whereArrayContains("members", uid).addSnapshotListener { snap, _ ->
            chatDocs = snap?.documents.orEmpty()
                .filter { doc -> doc.id == com.anurag.activestudent.ui.konkt.chatId(uid, doc.otherUid(uid)) } // skip old per-post chats
            val ids = chatDocs.map { it.id }.toSet()
            (newestListeners.keys - ids).forEach { newestListeners.remove(it)?.remove(); newest.remove(it) }
            (ids - newestListeners.keys).forEach(::listenNewest)
            publishChats()
            chatDocs.map { it.otherUid(uid) }.filter { it !in photos }.forEach(::loadPhoto)
        }
        listeners += db.collection("notifications").whereEqualTo("toUid", uid).addSnapshotListener { snap, _ ->
            val list = snap?.documents.orEmpty().map {
                AppNotification(it.id, it.safeString("type"), it.safeString("title"), it.safeString("body"), it.millis("createdAt"), it.getBoolean("read") == true)
            }.sortedByDescending { it.createdAtMillis }
            _uiState.update { it.copy(notifications = list) }
        }
        listeners += db.collection("blocks").whereEqualTo("blocker", uid).addSnapshotListener { snap, _ ->
            _uiState.update { s -> s.copy(blocked = snap?.documents.orEmpty().map { BlockedUser(it.safeString("blocked"), it.safeString("blockedName")) }) }
        }
        if (FirebaseRepo.isSuperAdmin(user.email)) {
            listeners += db.collection("reports").addSnapshotListener { snap, _ ->
                val reports = snap?.documents.orEmpty().map {
                    UserReport(
                        it.id, it.safeString("reporterName"), it.safeString("reportedName"), it.safeString("reason"),
                        (it.get("messages") as? List<*>).orEmpty().map(Any?::toString), it.millis("createdAt")
                    )
                }.sortedByDescending { it.createdAtMillis }
                _uiState.update { it.copy(reports = reports) }
            }
        }
    }

    private fun listenNewest(chatId: String) {
        newestListeners[chatId] = db.collection("chats").document(chatId).collection("messages")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(1)
            .addSnapshotListener { snap, _ ->
                val m = snap?.documents?.firstOrNull() ?: return@addSnapshotListener
                newest[chatId] = Newest(m.safeString("text"), m.safeString("senderId"), m.millis("createdAt"))
                publishChats()
            }
    }

    private fun publishChats() {
        val uid = me?.uid ?: return
        _uiState.update { it.copy(chats = chatDocs.map { d -> d.toChat(uid) }.sortedByDescending(ChatSummary::lastAtMillis)) }
    }

    private fun loadPhoto(uid: String) {
        photos[uid] = ""
        db.collection("directory").document(uid).get().addOnSuccessListener { doc ->
            val url = doc.safeString("photoUrl")
            if (url.isBlank()) return@addOnSuccessListener
            photos[uid] = url
            _uiState.update { s -> s.copy(chats = s.chats.map { if (it.otherUid == uid) it.copy(otherPhoto = url) else it }) }
        }
    }

    private fun DocumentSnapshot.otherUid(uid: String) =
        (get("members") as? List<*>).orEmpty().map(Any?::toString).firstOrNull { it != uid }.orEmpty()

    private fun DocumentSnapshot.toChat(uid: String): ChatSummary {
        val other = otherUid(uid)
        // Whichever is newer: the chat's own preview or its newest message.
        val n = newest[id]?.takeIf { it.atMillis > millis("lastAt") }
        val lastAt = n?.atMillis ?: millis("lastAt")
        val myRead = (get("lastRead", ServerTimestampBehavior.ESTIMATE) as? Map<*, *>)?.get(uid)?.let { (it as? Timestamp)?.toDate()?.time } ?: 0L
        val lastSender = n?.sender ?: safeString("lastSenderId")
        return ChatSummary(
            id = id,
            otherUid = other,
            otherName = (get("names") as? Map<*, *>)?.get(other)?.toString().orEmpty().ifBlank { "Student" },
            otherPhoto = photos[other].orEmpty(),
            postTitle = safeString("postTitle"),
            lastMessage = n?.text ?: safeString("lastMessage"),
            lastFromMe = lastSender == uid,
            lastAtMillis = lastAt,
            unread = lastSender.isNotBlank() && lastSender != uid && lastAt > myRead
        )
    }

    /** Opening the bell marks everything in it as read. */
    fun markNotificationsRead() {
        val unread = _uiState.value.notifications.filter { !it.read }
        if (unread.isEmpty()) return
        val batch = db.batch()
        unread.take(450).forEach { batch.update(db.collection("notifications").document(it.id), "read", true) }
        batch.commit()
    }

    /** Block: they can no longer message, follow or notify you; existing follows both ways are removed. */
    fun block(uid: String, name: String) {
        val my = me ?: return
        db.collection("blocks").document("${my.uid}_$uid")
            .set(mapOf("blocker" to my.uid, "blocked" to uid, "blockedName" to name, "createdAt" to Timestamp.now()))
            .addOnSuccessListener {
                // Either follow edge may not exist; the delete is then refused, which is fine.
                db.collection("follows").document("${my.uid}_$uid").delete()
                db.collection("follows").document("${uid}_${my.uid}").delete()
                _uiState.update { it.copy(message = "Blocked $name") }
            }
            .addOnFailureListener { ex -> _uiState.update { it.copy(message = ex.message ?: "Couldn't block.") } }
    }

    fun unblock(uid: String) {
        val my = me ?: return
        db.collection("blocks").document("${my.uid}_$uid").delete()
    }

    /** Report a student to the super admin, with their recent messages from the chat (if any) as evidence. */
    fun report(uid: String, name: String, reason: String, chatId: String?) {
        val my = me ?: return
        fun send(messages: List<String>) {
            db.collection("reports").add(
                mapOf(
                    "reporterId" to my.uid, "reporterName" to my.fullName, "reportedId" to uid, "reportedName" to name,
                    "reason" to reason.trim().take(500), "chatId" to chatId.orEmpty(), "messages" to messages,
                    "createdAt" to Timestamp.now()
                )
            ).addOnSuccessListener { _uiState.update { it.copy(message = "Report sent to the admin. Thank you.") } }
                .addOnFailureListener { ex -> _uiState.update { it.copy(message = ex.message ?: "Couldn't send report.") } }
        }
        if (chatId == null) return send(emptyList())
        db.collection("chats").document(chatId).collection("messages").get()
            .addOnSuccessListener { snap ->
                send(
                    snap.documents.filter { it.safeString("senderId") == uid }.sortedBy { it.millis("createdAt") }
                        .takeLast(10).map { it.safeString("text") }
                )
            }
            .addOnFailureListener { send(emptyList()) }
    }

    fun dismissReport(id: String) {
        db.collection("reports").document(id).delete()
    }

    fun clearMessage() = _uiState.update { it.copy(message = null) }

    fun clearListeners() {
        listeners.forEach { it.remove() }
        listeners.clear()
        newestListeners.values.forEach { it.remove() }
        newestListeners.clear()
        newest.clear()
        chatDocs = emptyList()
        me = null
        _uiState.value = InboxUiState()
    }

    override fun onCleared() = clearListeners()
}

private fun DocumentSnapshot.millis(field: String): Long =
    (get(field, ServerTimestampBehavior.ESTIMATE) as? Timestamp)?.toDate()?.time ?: 0L
