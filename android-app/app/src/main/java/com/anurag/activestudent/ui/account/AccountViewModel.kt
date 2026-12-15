package com.anurag.activestudent.ui.account

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.safeString
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode { System, Light, Dark }

/** Someone in the follow graph, shown as "name / roll · year". */
data class FollowContact(val uid: String, val name: String, val roll: String, val year: String)

/** Profile visibility, stored on users/{uid} so other students can respect it. */
data class Privacy(
    val isPublic: Boolean = false,
    val showFullName: Boolean = false,
    val showGender: Boolean = false,
    val showRollNo: Boolean = true
)

data class AccountUiState(
    // Device preferences (SharedPreferences): theme must apply before Firestore loads.
    val themeMode: ThemeMode = ThemeMode.Dark,
    val calendarSync: Boolean = true,
    val privacy: Privacy = Privacy(),
    val followers: List<FollowContact> = emptyList(),
    val following: List<FollowContact> = emptyList(),
    val errorMessage: String? = null
)

class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val db = FirebaseRepo.db
    private val prefs = app.getSharedPreferences("account_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        AccountUiState(
            // Default Dark: the app's design is OLED-black first; students can switch to System/Light.
            themeMode = runCatching { ThemeMode.valueOf(prefs.getString("themeMode", null)!!) }.getOrDefault(ThemeMode.Dark),
            calendarSync = prefs.getBoolean("calendarSync", true)
        )
    )
    val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

    private val listeners = mutableListOf<ListenerRegistration>()
    private var uid: String? = null

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit { putString("themeMode", mode.name) }
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setCalendarSync(on: Boolean) {
        prefs.edit { putBoolean("calendarSync", on) }
        _uiState.update { it.copy(calendarSync = on) }
    }

    fun bindUser(user: UserProfile) {
        if (uid == user.uid) return
        clearListeners()
        uid = user.uid
        val me = user.uid

        listeners += db.collection("users").document(me).addSnapshotListener { snap, _ ->
            if (snap == null || !snap.exists()) return@addSnapshotListener
            _uiState.update {
                it.copy(
                    privacy = Privacy(
                        isPublic = snap.getBoolean("isPublic") ?: false,
                        showFullName = snap.getBoolean("showFullName") ?: false,
                        showGender = snap.getBoolean("showGender") ?: false,
                        showRollNo = snap.getBoolean("showRollNo") ?: true
                    )
                )
            }
        }
        listeners += db.collection("follows").whereEqualTo("followeeId", me).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener _uiState.update { it.copy(errorMessage = err.message) }
            val list = snap?.documents.orEmpty().map {
                FollowContact(it.safeString("followerId"), it.safeString("followerName"), it.safeString("followerRoll"), it.safeString("followerYear"))
            }
            _uiState.update { it.copy(followers = list.sortedBy(FollowContact::name)) }
        }
        listeners += db.collection("follows").whereEqualTo("followerId", me).addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener _uiState.update { it.copy(errorMessage = err.message) }
            val list = snap?.documents.orEmpty().map {
                FollowContact(it.safeString("followeeId"), it.safeString("followeeName"), it.safeString("followeeRoll"), it.safeString("followeeYear"))
            }
            _uiState.update { it.copy(following = list.sortedBy(FollowContact::name)) }
        }
    }

    fun setPrivacy(privacy: Privacy) {
        val me = uid ?: return
        val old = _uiState.value.privacy
        _uiState.update { it.copy(privacy = privacy) } // optimistic; reverted on failure
        val fields = mapOf(
            "isPublic" to privacy.isPublic,
            "showFullName" to privacy.showFullName,
            "showGender" to privacy.showGender,
            "showRollNo" to privacy.showRollNo
        )
        db.collection("users").document(me).set(fields, SetOptions.merge())
            .addOnFailureListener { ex -> _uiState.update { it.copy(privacy = old, errorMessage = ex.message ?: "Couldn't save privacy settings.") } }
    }

    /** Remove a follower: delete their {them}_{me} edge. */
    fun removeFollower(them: String) = deleteEdge("${them}_$uid")

    /** Stop following: delete my {me}_{them} edge. */
    fun unfollow(them: String) = deleteEdge("${uid}_$them")

    private fun deleteEdge(docId: String) {
        if (uid == null) return
        db.collection("follows").document(docId).delete()
            .addOnFailureListener { ex -> _uiState.update { it.copy(errorMessage = ex.message ?: "Couldn't update.") } }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null) }

    fun clearListeners() {
        listeners.forEach { it.remove() }
        listeners.clear()
        uid = null
        _uiState.update { it.copy(privacy = Privacy(), followers = emptyList(), following = emptyList()) }
    }

    override fun onCleared() = clearListeners()
}
