package com.anurag.activestudent.data

data class UserProfile(
    val uid: String = "",
    val fullName: String = "Student",
    val email: String = "",
    val rollNo: String = "",
    val role: String = "student",
    val yearOfStudy: String = "",
    val section: String = "",
    val batch: String = "",
    val branch: String = "",
    val photoUrl: String = ""
)

data class ElectionRoom(
    val id: String = "",
    val title: String = "Untitled",
    val status: String = "not_started", // not_started, active, ended
    val roomType: String = "public",    // public, private
    val secretKey: String = "",
    val noticeMessage: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val createdAtMillis: Long = 0L
)

data class Candidate(
    val id: String = "",
    val electionId: String = "",
    val name: String = "",
    val position: String = "",
    val motto: String = "",
    val img: String = "",
    val voteCount: Int = 0
)

data class UserVote(
    val electionId: String = "",
    val candidateId: String = "",
    val candidateName: String = "",
    val votedAtMillis: Long = 0L
)

data class TracurrencyEvent(
    val id: String = "",
    val fundTitle: String = "",
    val fundsGiven: Double = 0.0,
    val minContribution: Double = 0.0,
    val fixedContribution: Double = 0.0,
    val createdBy: String = "",
    val createdAtMillis: Long = 0L
)

data class LedgerTx(
    val id: String = "",
    val collection: String = "ledger", // ledger or expenditures
    val eventId: String = "",
    val amount: Double = 0.0,
    val desc: String = "",
    val type: String = "credit", // credit or debit
    val dateStr: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val timestampMillis: Long = 0L,
    val paymentMethod: String = "",
    val stripePaymentId: String = "",
    val status: String = "Completed" // student credits start "Pending" until the admin confirms
)

data class CanteenItem(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val stock: Int = 20,
    val category: String = "Veg", // Veg, Non-Veg, Essentials
    val desc: String = "",
    val img: String = ""
)

data class CartItem(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val qty: Int = 1,
    val maxStock: Int = 20
)

data class CanteenOrder(
    val docId: String = "",
    val orderId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val items: List<CartItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val status: String = "pending", // pending, ready, picked_up
    val timestampMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val barcodeUrl: String = "",
    val paymentMethod: String = "Stripe",
    val stripePaymentId: String = ""
)

data class AnuragEmailMeta(
    val batch: String = "",
    val section: String = "",
    val yearOfStudy: String = "Unknown",
    val shortRoll: String = "",
    val branch: String = ""
)

data class KonktApplicant(
    val applicantId: String = "",
    val applicantName: String = "",
    val applicantEmail: String = "",
    val applicantRoll: String = "",
    val note: String = "",
    val appliedAtMillis: Long = 0L,
    val status: String = "pending" // pending, accepted, rejected
)

data class KonktPost(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val authorRoll: String = "",
    val authorYear: String = "",
    val authorBranch: String = "",
    val category: String = "Project", // Project, Event, Doubt Session, Alumni Connect
    val roleTitle: String = "",
    val description: String = "",
    val requiredSkills: List<String> = emptyList(),
    val compensation: String = "",
    val urgency: String = "Flexible", // Urgent, This Week, Flexible
    val contactMethod: String = "Email", // Email, WhatsApp, Phone, Campus
    val contactInfo: String = "",
    val status: String = "open", // open, closed
    val applicantCount: Int = 0,
    val applicants: List<KonktApplicant> = emptyList(),
    val spots: Int = 0, // people needed; 0 = no limit. The post closes when this many are accepted.
    val deadlineMillis: Long = 0L, // applications close after this; 0 = derive from urgency (older posts)
    val createdAtMillis: Long = 0L
)

data class AlumniProfile(
    val id: String = "",
    val name: String = "",
    val batch: String = "",
    val company: String = "",
    val role: String = "",
    val domain: String = "",
    val skills: List<String> = emptyList(),
    val bio: String = "",
    val email: String = "",
    val linkedinUrl: String = "",
    val availableServices: List<String> = emptyList()
)

data class AlumniConnectRequest(
    val id: String = "",
    val alumniId: String = "",
    val alumniName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentRoll: String = "",
    val serviceType: String = "Doubt Session",
    val topic: String = "",
    val message: String = "",
    val status: String = "pending", // pending, accepted
    val createdAtMillis: Long = 0L
)

