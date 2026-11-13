package com.anurag.activestudent.ui.auth

import android.app.Activity
import androidx.lifecycle.ViewModel
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.mapFirebaseAuthError
import com.anurag.activestudent.data.parseAnuragEmail
import com.anurag.activestudent.data.safeString
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class AuthUiState(
    val isInitializing: Boolean = true,
    val isLoading: Boolean = false,
    val user: UserProfile? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class AuthViewModel : ViewModel() {
    private val auth = FirebaseRepo.auth
    private val db = FirebaseRepo.db

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val fbUser = firebaseAuth.currentUser
        if (fbUser == null) {
            _uiState.update {
                it.copy(isInitializing = false, isLoading = false, user = null)
            }
        } else {
            val email = fbUser.email.orEmpty()
            val fallbackName = fbUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "Student" }
            val meta = parseAnuragEmail(email)
            val role = when {
                FirebaseRepo.isSuperAdmin(email) -> "super_admin"
                FirebaseRepo.isVotingAdmin(email) -> "voting_admin"
                FirebaseRepo.isTracurrencyAdmin(email) -> "tracurrency_admin"
                FirebaseRepo.isCanteenAdmin(email) -> "canteen_admin"
                else -> "student"
            }
            val defaultRoll = if (role.contains("admin")) "ADMIN"
            else if (meta.shortRoll.isNotBlank()) email.substringBefore("@").uppercase(Locale.ROOT)
            else email.substringBefore("@").replace(".", "").uppercase(Locale.ROOT).take(12)

            // Immediately set basic profile so navigation never blocks on Firestore
            _uiState.update {
                it.copy(
                    isInitializing = false,
                    isLoading = false,
                    user = UserProfile(
                        uid = fbUser.uid,
                        fullName = fallbackName,
                        email = email,
                        role = role,
                        rollNo = defaultRoll,
                        yearOfStudy = meta.yearOfStudy.ifBlank { "Student" },
                        section = meta.section.ifBlank { "General" },
                        batch = meta.batch.ifBlank { "2026" }
                    )
                )
            }

            // Enrich from Firestore users/{uid}
            db.collection("users").document(fbUser.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val dbName = doc.safeString("fullName")
                            .ifBlank { doc.safeString("name") }
                            .ifBlank { fallbackName }
                        val rollNo = doc.safeString("rollNo")
                            .ifBlank { doc.safeString("collegeId") }
                        val dbRole = doc.safeString("role")
                        val effectiveRole = if (dbRole.isNotBlank()) dbRole else role
                        _uiState.update { state ->
                            val cur = state.user ?: return@update state
                            if (cur.uid != fbUser.uid) return@update state
                            state.copy(
                                user = cur.copy(
                                    fullName = dbName,
                                    rollNo = rollNo,
                                    role = effectiveRole,
                                    yearOfStudy = doc.safeString("yearOfStudy").ifBlank { cur.yearOfStudy },
                                    section = doc.safeString("section").ifBlank { cur.section },
                                    batch = doc.safeString("batch").ifBlank { cur.batch }
                                )
                            )
                        }
                    }
                }
        }
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun signIn(rawEmail: String, password: String) {
        val email = rawEmail.trim().lowercase(Locale.ROOT)
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both email and password.") }
            return
        }
        if (!email.contains("@") || !email.contains(".")) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid email address.")
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user != null) {
                    val role = when {
                        FirebaseRepo.isSuperAdmin(email) -> "super_admin"
                        FirebaseRepo.isVotingAdmin(email) -> "voting_admin"
                        FirebaseRepo.isTracurrencyAdmin(email) -> "tracurrency_admin"
                        FirebaseRepo.isCanteenAdmin(email) -> "canteen_admin"
                        else -> "student"
                    }
                    val userUpdates = mutableMapOf<String, Any>(
                        "email" to email,
                        "lastLogin" to Timestamp.now(),
                        "role" to role
                    )
                    db.collection("users").document(user.uid)
                        .set(userUpdates, SetOptions.merge())
                }
                _uiState.update { it.copy(isLoading = false) }
            }
            .addOnFailureListener { ex ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = mapFirebaseAuthError(ex))
                }
            }
    }

    fun checkPendingAuth() {
        val pending = auth.pendingAuthResult ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        pending
            .addOnSuccessListener { result -> handleGoogleAuthSuccess(result.user) }
            .addOnFailureListener { ex -> handleGoogleAuthFailure(ex) }
    }

    fun signInWithGoogle(activity: Activity) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        val provider = OAuthProvider.newBuilder("google.com")
        provider.addCustomParameters(mapOf("prompt" to "select_account"))

        val pending = auth.pendingAuthResult
        if (pending != null) {
            pending
                .addOnSuccessListener { result -> handleGoogleAuthSuccess(result.user) }
                .addOnFailureListener { ex -> handleGoogleAuthFailure(ex) }
        } else {
            auth.startActivityForSignInWithProvider(activity, provider.build())
                .addOnSuccessListener { result -> handleGoogleAuthSuccess(result.user) }
                .addOnFailureListener { ex -> handleGoogleAuthFailure(ex) }
        }
    }

    private fun handleGoogleAuthSuccess(fbUser: FirebaseUser?) {
        if (fbUser == null) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Google sign-in returned no user.")
            }
            return
        }
        val userEmail = fbUser.email.orEmpty().lowercase(Locale.ROOT)
        if (!userEmail.contains("@") || !userEmail.contains(".")) {
            auth.signOut()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Please sign in with a valid Google account."
                )
            }
            return
        }

        val isAdmin = FirebaseRepo.isAnyAdmin(userEmail)
        val fallbackName = fbUser.displayName?.takeIf { it.isNotBlank() }
            ?: userEmail.substringBefore("@")
                .split(".", "_", "-")
                .joinToString(" ") { part ->
                    part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                }
                .ifBlank { "Student" }

        val meta = parseAnuragEmail(userEmail)
        val role = when {
            FirebaseRepo.isSuperAdmin(userEmail) -> "super_admin"
            FirebaseRepo.isVotingAdmin(userEmail) -> "voting_admin"
            FirebaseRepo.isTracurrencyAdmin(userEmail) -> "tracurrency_admin"
            FirebaseRepo.isCanteenAdmin(userEmail) -> "canteen_admin"
            else -> "student"
        }

        val rawPrefix = userEmail.substringBefore("@").replace(".", "").replace("-", "")
        val derivedRoll = if (meta.shortRoll.isNotBlank()) {
            userEmail.substringBefore("@").uppercase(Locale.ROOT)
        } else if (isAdmin) {
            "ADMIN"
        } else {
            rawPrefix.uppercase(Locale.ROOT).take(12).ifBlank { "STUDENT" }
        }

        val userDoc = mutableMapOf<String, Any>(
            "email" to userEmail,
            "fullName" to fallbackName,
            "name" to fallbackName,
            "role" to role,
            "rollNo" to derivedRoll,
            "collegeId" to derivedRoll,
            "yearOfStudy" to meta.yearOfStudy.ifBlank { "Student" },
            "section" to meta.section.ifBlank { "General" },
            "batch" to meta.batch.ifBlank { "2026" },
            "lastLogin" to Timestamp.now()
        )

        db.collection("users").document(fbUser.uid)
            .set(userDoc, SetOptions.merge())
            .addOnCompleteListener {
                _uiState.update { it.copy(isLoading = false) }
            }
    }

    private fun handleGoogleAuthFailure(ex: Exception) {
        val msg = ex.message.orEmpty()
        val userFriendly = when {
            msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true) -> null
            msg.contains("network", ignoreCase = true) -> "Network error during Google sign in."
            else -> mapFirebaseAuthError(ex)
        }
        _uiState.update {
            it.copy(isLoading = false, errorMessage = userFriendly)
        }
    }

    fun signInWithGoogle(idToken: String, displayName: String?, email: String?) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                handleGoogleAuthSuccess(result.user)
            }
            .addOnFailureListener { ex ->
                handleGoogleAuthFailure(ex)
            }
    }

    fun onGoogleSignInError(error: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = error) }
    }

    fun register(
        rawName: String,
        rawRollNo: String,
        rawEmail: String,
        password: String,
        confirmPassword: String
    ) {
        val fullName = rawName.trim()
        val email = rawEmail.trim().lowercase(Locale.ROOT)
        val isAdmin = FirebaseRepo.isAnyAdmin(email)
        val rollNo = rawRollNo.trim().uppercase(Locale.ROOT)
            .ifBlank {
                if (isAdmin) "ADMIN"
                else email.substringBefore("@").replace(".", "").uppercase(Locale.ROOT).take(12)
            }

        when {
            fullName.length < 2 -> {
                _uiState.update { it.copy(errorMessage = "Please enter your full name.") }
                return
            }
            !email.contains("@") || !email.contains(".") -> {
                _uiState.update {
                    it.copy(errorMessage = "Please enter a valid email address (e.g. name@gmail.com).")
                }
                return
            }
            password.length < 6 -> {
                _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
                return
            }
            password != confirmPassword -> {
                _uiState.update { it.copy(errorMessage = "Passwords do not match.") }
                return
            }
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val fbUser = result.user
                if (fbUser == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Registration failed.") }
                    return@addOnSuccessListener
                }

                val profileReq = UserProfileChangeRequest.Builder()
                    .setDisplayName(fullName)
                    .build()
                fbUser.updateProfile(profileReq)

                val meta = parseAnuragEmail(email)
                val role = when {
                    FirebaseRepo.isSuperAdmin(email) -> "super_admin"
                    FirebaseRepo.isVotingAdmin(email) -> "voting_admin"
                    FirebaseRepo.isTracurrencyAdmin(email) -> "tracurrency_admin"
                    FirebaseRepo.isCanteenAdmin(email) -> "canteen_admin"
                    else -> "student"
                }

                val userDoc = mapOf(
                    "fullName" to fullName,
                    "name" to fullName,
                    "rollNo" to rollNo,
                    "collegeId" to rollNo,
                    "email" to email,
                    "joinedAt" to Timestamp.now(),
                    "lastLogin" to Timestamp.now(),
                    "role" to role,
                    "hasVoted" to false,
                    "batch" to meta.batch.ifBlank { "2026" },
                    "section" to meta.section.ifBlank { "General" },
                    "yearOfStudy" to meta.yearOfStudy.ifBlank { "Student" },
                    "shortRoll" to meta.shortRoll.ifBlank { rollNo.takeLast(4) }
                )

                db.collection("users").document(fbUser.uid)
                    .set(userDoc, SetOptions.merge())
                    .addOnCompleteListener {
                        _uiState.update { state ->
                            state.copy(
                                isLoading = false,
                                user = state.user?.copy(
                                    fullName = fullName,
                                    rollNo = rollNo,
                                    yearOfStudy = meta.yearOfStudy.ifBlank { "Student" },
                                    section = meta.section.ifBlank { "General" },
                                    batch = meta.batch.ifBlank { "2026" }
                                )
                            )
                        }
                    }
            }
            .addOnFailureListener { ex ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = mapFirebaseAuthError(ex))
                }
            }
    }

    fun sendPasswordReset(rawEmail: String) {
        val email = rawEmail.trim().lowercase(Locale.ROOT)
        if (!email.contains("@") || !email.contains(".")) {
            _uiState.update { it.copy(errorMessage = "Please enter your registered email first.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "Password reset link sent to $email"
                    )
                }
            }
            .addOnFailureListener { ex ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = mapFirebaseAuthError(ex))
                }
            }
    }

    fun signOut() {
        auth.signOut()
    }
}

