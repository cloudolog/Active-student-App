package com.anurag.activestudent.ui.konkt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.anurag.activestudent.data.AlumniConnectRequest
import com.anurag.activestudent.data.AlumniProfile
import com.anurag.activestudent.data.FirebaseRepo
import com.anurag.activestudent.data.KonktApplicant
import com.anurag.activestudent.data.KonktPost
import com.anurag.activestudent.data.UserProfile
import com.anurag.activestudent.data.safeInt
import com.anurag.activestudent.data.safeString
import com.anurag.activestudent.data.safeTimeMillis
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KonktUiState(
    val posts: List<KonktPost> = emptyList(),
    val myPosts: List<KonktPost> = emptyList(),
    val selectedSection: Int = 0, // 0 = General Feed, 1 = Create & History, 2 = Alumni Connect
    val selectedSubTabHistory: Int = 0, // 0 = Create Post, 1 = My History
    val selectedCategory: String = "All", // "All", "Project", "Event", "Doubt Session", "Alumni Connect"
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val isPublishing: Boolean = false,
    val isSubmittingRequest: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val alumniList: List<AlumniProfile> = emptyList(),
    val myAlumniRequests: List<AlumniConnectRequest> = emptyList(),
    val selectedAlumniDomain: String = "All",
    val selectedPostForDetail: KonktPost? = null,
    val selectedAlumniForRequest: AlumniProfile? = null
)

class KonktViewModel : ViewModel() {
    private val db = FirebaseRepo.db

    private val _uiState = MutableStateFlow(KonktUiState())
    val uiState: StateFlow<KonktUiState> = _uiState.asStateFlow()

    private val listeners = mutableListOf<ListenerRegistration>()
    private var currentUser: UserProfile? = null

    init {
        loadDefaultAlumni()
    }

    fun bindUser(user: UserProfile) {
        val same = currentUser?.uid == user.uid && listeners.isNotEmpty()
        currentUser = user // keep the latest name/photo for new posts
        if (same) return
        clearListeners()
        listenToPosts()
        listenToAlumniRequests(user.uid)
    }

    private fun listenToPosts() {
        _uiState.update { it.copy(isLoading = true) }
        val reg = db.collection("konkt_posts")
            .orderBy("createdAtMillis", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = err.message) }
                    return@addSnapshotListener
                }

                val allPosts = snap?.documents?.mapNotNull { doc ->
                    try {
                        val applicantsRaw = doc.get("applicants") as? List<Map<String, Any>> ?: emptyList()
                        val applicantsList = applicantsRaw.map { m ->
                            KonktApplicant(
                                applicantId = m["applicantId"]?.toString().orEmpty(),
                                applicantName = m["applicantName"]?.toString().orEmpty(),
                                applicantEmail = m["applicantEmail"]?.toString().orEmpty(),
                                applicantRoll = m["applicantRoll"]?.toString().orEmpty(),
                                note = m["note"]?.toString().orEmpty(),
                                appliedAtMillis = (m["appliedAtMillis"] as? Number)?.toLong() ?: 0L,
                                status = m["status"]?.toString() ?: "pending"
                            )
                        }

                        val skillsRaw = doc.get("requiredSkills") as? List<*>
                        val skillsList = skillsRaw?.mapNotNull { it?.toString() } ?: emptyList()

                        KonktPost(
                            id = doc.id,
                            authorId = doc.safeString("authorId"),
                            authorName = doc.safeString("authorName"),
                            authorEmail = doc.safeString("authorEmail"),
                            authorRoll = doc.safeString("authorRoll"),
                            authorYear = doc.safeString("authorYear"),
                            authorBranch = doc.safeString("authorBranch"),
                            category = doc.safeString("category", "Project"),
                            roleTitle = doc.safeString("roleTitle"),
                            description = doc.safeString("description"),
                            requiredSkills = skillsList,
                            compensation = doc.safeString("compensation"),
                            urgency = doc.safeString("urgency", "Flexible"),
                            contactMethod = doc.safeString("contactMethod", "Email"),
                            contactInfo = doc.safeString("contactInfo"),
                            status = doc.safeString("status", "open"),
                            applicantCount = doc.safeInt("applicantCount", applicantsList.size),
                            applicants = applicantsList,
                            spots = doc.safeInt("spots", 0),
                            deadlineMillis = (doc.get("deadlineMillis") as? Number)?.toLong() ?: 0L,
                            createdAtMillis = doc.safeTimeMillis("createdAtMillis", System.currentTimeMillis())
                        )
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()

                val uid = currentUser?.uid.orEmpty()
                val userPosts = allPosts.filter { it.authorId == uid }

                _uiState.update {
                    it.copy(
                        posts = allPosts,
                        myPosts = userPosts,
                        isLoading = false
                    )
                }
            }
        listeners += reg
    }

    private fun listenToAlumniRequests(uid: String) {
        val reg = db.collection("konkt_alumni_requests")
            .whereEqualTo("studentId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val requests = snap.documents.mapNotNull { doc ->
                    try {
                        AlumniConnectRequest(
                            id = doc.id,
                            alumniId = doc.safeString("alumniId"),
                            alumniName = doc.safeString("alumniName"),
                            studentId = doc.safeString("studentId"),
                            studentName = doc.safeString("studentName"),
                            studentEmail = doc.safeString("studentEmail"),
                            studentRoll = doc.safeString("studentRoll"),
                            serviceType = doc.safeString("serviceType", "Doubt Session"),
                            topic = doc.safeString("topic"),
                            message = doc.safeString("message"),
                            status = doc.safeString("status", "pending"),
                            createdAtMillis = doc.safeTimeMillis("createdAtMillis")
                        )
                    } catch (e: Exception) {
                        null
                    }
                }.sortedByDescending { it.createdAtMillis }

                _uiState.update { it.copy(myAlumniRequests = requests) }
            }
        listeners += reg
    }

    private fun loadDefaultAlumni() {
        val seedAlumni = listOf(
            AlumniProfile(
                id = "alm_1",
                name = "Pooja Reddy",
                batch = "Class of 2021",
                company = "Google",
                role = "Software Engineer III",
                domain = "Software Engineering",
                skills = listOf("Android", "Distributed Systems", "Go", "Kotlin"),
                bio = "Anurag alum working on scalable mobile infra at Google. Happy to help current juniors with mock interviews & system design doubts.",
                email = "pooja.reddy.alumni@anurag.edu.in",
                linkedinUrl = "https://linkedin.com/in/pooja-reddy",
                availableServices = listOf("1-on-1 Doubt Session", "Mock Interview", "Resume Review", "Referral Guidance")
            ),
            AlumniProfile(
                id = "alm_2",
                name = "Srikanth Varma",
                batch = "Class of 2020",
                company = "Microsoft",
                role = "Senior Cloud Architect",
                domain = "Cloud & DevOps",
                skills = listOf("Azure", "Kubernetes", "DevOps", "Microservices"),
                bio = "Ex-Anurag ACM Chair. Specialized in Azure cloud solutions and backend architecture. Offering guidance on certifications & interview prep.",
                email = "srikanth.varma.alumni@anurag.edu.in",
                linkedinUrl = "https://linkedin.com/in/srikanth-varma",
                availableServices = listOf("Cloud Doubt Session", "Career Roadmap", "Resume Review")
            ),
            AlumniProfile(
                id = "alm_3",
                name = "Ananya Sharma",
                batch = "Class of 2022",
                company = "Amazon",
                role = "Applied AI / ML Engineer",
                domain = "AI & ML",
                skills = listOf("PyTorch", "LLMs", "Computer Vision", "Python"),
                bio = "Working on foundation models and multimodal AI. Passionate about mentoring students for AI hackathons, research papers & research internships.",
                email = "ananya.sharma.alumni@anurag.edu.in",
                linkedinUrl = "https://linkedin.com/in/ananya-sharma",
                availableServices = listOf("AI/ML Doubt Session", "Project Mentorship", "Paper Review")
            ),
            AlumniProfile(
                id = "alm_4",
                name = "Karthik R.",
                batch = "Class of 2021",
                company = "Carnegie Mellon University",
                role = "MS in CS Researcher",
                domain = "Higher Studies",
                skills = listOf("GRE / TOEFL", "SOP Drafting", "Research Lab Prep", "Scholarships"),
                bio = "Anurag graduate pursuing MS in Computer Science in the USA. Helping AU students with abroad applications, SOP reviews & funding guidance.",
                email = "karthik.r.alumni@anurag.edu.in",
                linkedinUrl = "https://linkedin.com/in/karthik-r",
                availableServices = listOf("Higher Studies Doubt Session", "SOP Review", "University Selection")
            ),
            AlumniProfile(
                id = "alm_5",
                name = "Meghana Rao",
                batch = "Class of 2023",
                company = "Qualcomm",
                role = "Hardware Firmware Engineer",
                domain = "Core Tech",
                skills = listOf("Embedded C", "VLSI", "ARM Architecture", "RTOS"),
                bio = "ECE graduate from Anurag. Helping ECE/EEE students crack core tech placements, gate preparation & semiconductor roles.",
                email = "meghana.rao.alumni@anurag.edu.in",
                linkedinUrl = "https://linkedin.com/in/meghana-rao",
                availableServices = listOf("Core Tech Doubt Session", "VLSI/Embedded Roadmap", "Interview Prep")
            )
        )
        _uiState.update { it.copy(alumniList = seedAlumni) }
    }

    fun setSection(section: Int) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    fun setSubTabHistory(subTab: Int) {
        _uiState.update { it.copy(selectedSubTabHistory = subTab) }
    }

    fun setCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAlumniDomain(domain: String) {
        _uiState.update { it.copy(selectedAlumniDomain = domain) }
    }

    fun selectPostForDetail(post: KonktPost?) {
        _uiState.update { it.copy(selectedPostForDetail = post) }
    }

    fun selectAlumniForRequest(alumni: AlumniProfile?) {
        _uiState.update { it.copy(selectedAlumniForRequest = alumni) }
    }

    fun createPost(
        category: String,
        roleTitle: String,
        description: String,
        requiredSkillsStr: String,
        compensation: String,
        urgency: String,
        contactMethod: String,
        contactInfo: String,
        spotsStr: String = ""
    ) {
        val user = currentUser ?: run {
            _uiState.update { it.copy(errorMessage = "Please sign in to publish a post.") }
            return
        }

        if (roleTitle.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter a role title.") }
            return
        }

        val skills = requiredSkillsStr
            .split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val contactVal = contactInfo.ifBlank { user.email }
        val now = System.currentTimeMillis()

        _uiState.update { it.copy(isPublishing = true, errorMessage = null) }

        viewModelScope.launch {
            val postData = hashMapOf(
                "authorId" to user.uid,
                "authorName" to user.fullName,
                "authorEmail" to user.email,
                "authorRoll" to user.rollNo,
                "authorYear" to (user.yearOfStudy.ifBlank { "Student" }),
                "authorBranch" to user.branch,
                "category" to category,
                "roleTitle" to roleTitle.trim(),
                "description" to description.trim(),
                "requiredSkills" to skills,
                "compensation" to compensation.trim().ifBlank { "Collaboration" },
                "urgency" to urgency,
                "contactMethod" to contactMethod,
                "contactInfo" to contactVal.trim(),
                "status" to "open",
                "applicantCount" to 0,
                "applicants" to emptyList<Map<String, Any>>(),
                "spots" to (spotsStr.trim().toIntOrNull()?.coerceIn(0, 500) ?: 0),
                "deadlineMillis" to deadlineFor(urgency, now),
                "createdAtMillis" to now
            )

            db.collection("konkt_posts")
                .add(postData)
                .addOnSuccessListener {
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            successMessage = "Published opening to General Feed",
                            selectedSection = 0 // Switch to General Feed to view the post
                        )
                    }
                }
                .addOnFailureListener { ex ->
                    _uiState.update {
                        it.copy(
                            isPublishing = false,
                            errorMessage = ex.message ?: "Failed to publish post."
                        )
                    }
                }
        }
    }

    fun togglePostStatus(post: KonktPost) {
        val reopen = !post.isOpen
        // Reopening restarts the deadline clock so the post doesn't instantly close again.
        val changes = if (reopen) mapOf("status" to "open", "deadlineMillis" to deadlineFor(post.urgency, System.currentTimeMillis()))
        else mapOf("status" to "closed")
        val newStatus = if (reopen) "open" else "closed"
        db.collection("konkt_posts").document(post.id)
            .update(changes)
            .addOnSuccessListener {
                _uiState.update {
                    it.copy(
                        successMessage = if (newStatus == "closed") "Post marked as Closed/Filled." else "Post reopened."
                    )
                }
            }
            .addOnFailureListener { ex ->
                _uiState.update { it.copy(errorMessage = ex.message ?: "Failed to update status.") }
            }
    }

    /**
     * Author accepts or rejects an applicant. Accepting opens a 1-to-1 chat (chats/{postId}_{applicantId})
     * and closes the post once [KonktPost.spots] people are accepted. The applicant is notified either way.
     */
    fun decideApplicant(post: KonktPost, applicantId: String, accept: Boolean) {
        val me = currentUser ?: return
        val decision = if (accept) "accepted" else "rejected"
        val applicant = post.applicants.firstOrNull { it.applicantId == applicantId } ?: return
        val postRef = db.collection("konkt_posts").document(post.id)
        // Read-modify-write in a transaction: someone applying at the same moment isn't wiped out.
        db.runTransaction { tx ->
            val snap = tx.get(postRef)
            @Suppress("UNCHECKED_CAST")
            val current = (snap.get("applicants") as? List<Map<String, Any?>>).orEmpty()
            val updated = current.map { if (it["applicantId"] == applicantId) it + ("status" to decision) else it }
            val spots = (snap.get("spots") as? Number)?.toInt() ?: 0
            val full = spots > 0 && updated.count { it["status"] == "accepted" } >= spots
            tx.update(postRef, mapOf("applicants" to updated, "status" to if (full) "closed" else (snap.getString("status") ?: "open")))
            full
        }.addOnSuccessListener { full ->
            if (accept) openChat(post, applicant)
            com.anurag.activestudent.data.Notifications.send(
                applicantId, me.uid, "decision",
                if (accept) "You're in: ${post.roleTitle}" else "Update on ${post.roleTitle}",
                if (accept) "${me.fullName} accepted your application. Open KONKT to chat." else "${me.fullName} went with other applicants this time."
            )
            _uiState.update {
                it.copy(successMessage = if (accept) "Accepted ${applicant.applicantName}" + if (full) " — post is now full and closed." else "" else "Rejected ${applicant.applicantName}")
            }
        }.addOnFailureListener { ex -> _uiState.update { it.copy(errorMessage = ex.message ?: "Couldn't update applicant.") } }
    }

    /** Author side: make sure the pair's chat exists (accepting creates it; older accepts may predate it). */
    fun openChat(post: KonktPost, applicant: KonktApplicant) {
        val me = currentUser ?: return
        db.collection("chats").document(chatId(me.uid, applicant.applicantId)).set(
            mapOf(
                "postId" to post.id, "postTitle" to post.roleTitle, "applicantId" to applicant.applicantId,
                "members" to listOf(me.uid, applicant.applicantId).sorted(),
                "names" to mapOf(me.uid to me.fullName, applicant.applicantId to applicant.applicantName)
            ),
            com.google.firebase.firestore.SetOptions.merge() // keep the last message and read markers
        )
    }

    /** Author edits a published post; changing the urgency restarts its deadline. */
    fun editPost(post: KonktPost, title: String, skillsStr: String, bounty: String, spotsStr: String, urgent: Boolean) {
        if (title.isBlank()) return _uiState.update { it.copy(errorMessage = "Please enter a role title.") }
        val urgency = if (urgent) "Urgent" else "This Week"
        val changes = mutableMapOf<String, Any>(
            "roleTitle" to title.trim(),
            "requiredSkills" to skillsStr.split(",", ";", "\n").map { it.trim() }.filter { it.isNotBlank() },
            "compensation" to bounty.trim().ifBlank { "Collaboration" },
            "spots" to (spotsStr.trim().toIntOrNull()?.coerceIn(0, 500) ?: 0),
            "urgency" to urgency
        )
        if (urgency != post.urgency) changes["deadlineMillis"] = deadlineFor(urgency, System.currentTimeMillis())
        db.collection("konkt_posts").document(post.id).update(changes)
            .addOnSuccessListener { _uiState.update { it.copy(successMessage = "Post updated.") } }
            .addOnFailureListener { ex -> _uiState.update { it.copy(errorMessage = ex.message ?: "Couldn't update post.") } }
    }

    fun deletePost(postId: String) {
        db.collection("konkt_posts").document(postId)
            .delete()
            .addOnSuccessListener {
                _uiState.update { it.copy(successMessage = "Post deleted from KONKT.") }
            }
            .addOnFailureListener { ex ->
                _uiState.update { it.copy(errorMessage = ex.message ?: "Failed to delete post.") }
            }
    }

    fun applyToPost(postId: String, note: String) {
        val user = currentUser ?: run {
            _uiState.update { it.copy(errorMessage = "Please log in to apply.") }
            return
        }

        val applicantMap = hashMapOf(
            "applicantId" to user.uid,
            "applicantName" to user.fullName,
            "applicantEmail" to user.email,
            "applicantRoll" to user.rollNo,
            "note" to note.trim(),
            "appliedAtMillis" to System.currentTimeMillis(),
            "status" to "pending"
        )

        db.collection("konkt_posts").document(postId)
            .update(
                "applicants", FieldValue.arrayUnion(applicantMap),
                "applicantCount", FieldValue.increment(1)
            )
            .addOnSuccessListener {
                _uiState.value.posts.find { p -> p.id == postId }?.let { post ->
                    com.anurag.activestudent.data.Notifications.send(post.authorId, user.uid, "apply",
                        "${user.fullName} applied to your post", "\"${post.roleTitle}\"" + if (note.isNotBlank()) " — ${note.trim()}" else "")
                }
                _uiState.update {
                    it.copy(
                        successMessage = "Enrolled & requested \"${_uiState.value.posts.find { p -> p.id == postId }?.roleTitle.orEmpty()}\"",
                        selectedPostForDetail = null
                    )
                }
            }
            .addOnFailureListener { ex ->
                _uiState.update { it.copy(errorMessage = ex.message ?: "Failed to submit interest.") }
            }
    }

    fun submitAlumniRequest(
        alumni: AlumniProfile,
        serviceType: String,
        topic: String,
        message: String
    ) {
        val user = currentUser ?: run {
            _uiState.update { it.copy(errorMessage = "Please log in to connect with alumni.") }
            return
        }

        if (topic.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please specify a topic or subject.") }
            return
        }

        _uiState.update { it.copy(isSubmittingRequest = true, errorMessage = null) }

        val requestData = hashMapOf(
            "alumniId" to alumni.id,
            "alumniName" to alumni.name,
            "studentId" to user.uid,
            "studentName" to user.fullName,
            "studentEmail" to user.email,
            "studentRoll" to user.rollNo,
            "serviceType" to serviceType,
            "topic" to topic.trim(),
            "message" to message.trim(),
            "status" to "pending",
            "createdAtMillis" to System.currentTimeMillis()
        )

        db.collection("konkt_alumni_requests")
            .add(requestData)
            .addOnSuccessListener {
                _uiState.update {
                    it.copy(
                        isSubmittingRequest = false,
                        successMessage = "Mentorship request sent to ${alumni.name}",
                        selectedAlumniForRequest = null
                    )
                }
            }
            .addOnFailureListener { ex ->
                _uiState.update {
                    it.copy(
                        isSubmittingRequest = false,
                        errorMessage = ex.message ?: "Failed to send request."
                    )
                }
            }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun clearListeners() {
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    override fun onCleared() {
        super.onCleared()
        clearListeners()
    }
}


/** One conversation per pair of students, whichever post connected them: "<smaller uid>_<larger uid>". */
fun chatId(uidA: String, uidB: String) = listOf(uidA, uidB).sorted().joinToString("_")

private const val DAY_MS = 24L * 60 * 60 * 1000

/** Urgent posts close after a day, "This Week" after seven; anything else stays open until closed by hand. */
fun deadlineFor(urgency: String, fromMillis: Long): Long = when (urgency) {
    "Urgent" -> fromMillis + DAY_MS
    "This Week" -> fromMillis + 7 * DAY_MS
    else -> 0L
}

/** When the post stops taking applications (0 = no deadline). Older posts derive it from their urgency. */
val KonktPost.closesAt: Long get() = deadlineMillis.takeIf { it > 0 } ?: deadlineFor(urgency, createdAtMillis)

/** Open = not closed by the author and its deadline hasn't passed. */
val KonktPost.isOpen: Boolean get() = status == "open" && (closesAt == 0L || System.currentTimeMillis() < closesAt)
