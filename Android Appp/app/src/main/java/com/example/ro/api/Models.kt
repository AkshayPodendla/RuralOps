package com.example.ro.api

/* =========================
   Requests
   ========================= */

data class CitizenRegistrationRequest(
    val fullName: String,
    val fatherName: String,
    val aadhaarNumber: String,
    val rationCardNumber: String,
    val phoneNumber: String,
    val email: String,
    val villageId: String
)

data class StatusCheckRequest(
    val phoneNumber: String
)

data class ActivationRequest(
    val accountType: String,
    val accountId: String
)

data class CitizenActivationRequest(
    val citizenId: String,
    val activationKey: String,
    val password: String,
    val confirmPassword: String
)

data class LoginRequest(
    val phoneNumber: String,
    val password: String
)

data class RoleSwitchRequest(
    val role: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class WorkerProvisionRequest(
    val name: String,
    val email: String,
    val phoneNumber: String,
    val areaId: Long,
)

data class WorkerActivationRequest(
    val workerId: String,
    val activationKey: String,
    val password: String,
    val confirmPassword: String
)

data class MaoProvisionRequest(
    val mandalId: String,
    val email: String,
    val phoneNumber: String
)

data class MaoActivationRequest(
    val maoId: String,
    val activationKey: String,
    val password: String,
    val confirmPassword: String
)

data class VaoProvisionRequest(
    val villageId: String,
    val name: String,
    val email: String,
    val phoneNumber: String
)

data class VaoActivationRequest(
    val vaoId: String,
    val activationKey: String,
    val password: String,
    val confirmPassword: String
)

data class WorkerCompleteRequest(
    val complaintId: String,
    val afterImageUrl: String,
    val workerNotes: String? = null,
)

/**
 * Backend: /citizen/profile (POST/PUT)
 * Note: backend validates required fields (firstName, gender, fatherName).
 */
data class CitizenProfileRequest(
    val firstName: String,
    val lastName: String?,
    val gender: String,
    val fatherName: String,
    val motherName: String?,
    val dateOfBirth: String?,
    val age: Int?,
    val houseNumber: String?,
    val street: String?,
    val pincode: String?,
    val profilePhotoUrl: String?
)

data class WorkerProfileRequest(
    val firstName: String,
    val lastName: String? = null,
    val gender: String,
    val dateOfBirth: String? = null,
    val age: Int? = null,
    val fatherName: String,
    val motherName: String? = null,
    val aadhaarNumber: String? = null,
    val houseNumber: String? = null,
    val street: String? = null,
    val pincode: String? = null,
    val workerType: String,
    val skillCategory: String,
    val experience: String? = null,
    val profilePhotoUrl: String? = null
)

data class VaoProfileRequest(
    val fullName: String,
    val dateOfBirth: String,
    val gender: String,
    val qualification: String? = null,
    val alternatePhone: String? = null,
    val officeAddress: String,
    val profilePhotoUrl: String,
    val signaturePhotoUrl: String,
    val idProofUrl: String? = null
)

data class CreateAreaRequest(
    val name: String
)

data class VaoCloseRequest(
    val reviewNote: String? = null
)

/* =========================
   Responses
   ========================= */

data class VillagePublicResponse(
    val id: String,
    val name: String
)

data class StatusCheckResponse(
    val accountType: String,
    val accountId: String?,
    val status: String,
    val canActivate: Boolean,
    val nextAction: String,
    val activationKey: String? = null
)

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String?,
    val activeRole: String,
    val roles: List<String>?,
    val accountId: String,
    val villageId: String?
)

data class RefreshTokenResponse(
    val accessToken: String,
    val refreshToken: String?
)

data class ProfileStatusResponse(
    val profileCompleted: Boolean? = null,
    val completed: Boolean? = null,
    val status: String? = null,
    val nextAction: String? = null
)

data class CitizenDashboardResponse(
    val citizenId: String,
    val citizenName: String,
    val villageName: String,
    val profilePhoto: String?,
    val profileCompleted: Boolean,
    val complaintsEnabled: Boolean,
    val grievancesEnabled: Boolean,
    val schemesEnabled: Boolean,
    val totalComplaints: Int,
    val pendingComplaints: Int,
    val latestNews: String?,
    val weatherSummary: String?
)

data class CitizenProfileResponse(
    val citizenId: String,
    val firstName: String?,
    val lastName: String?,
    val gender: String?,
    val dateOfBirth: String?,
    val age: Int?,
    val fatherName: String?,
    val motherName: String?,
    val phoneNumber: String?,
    val email: String?,
    val villageName: String?,
    val aadhaarNumber: String?,
    val rationCardNumber: String?,
    val houseNumber: String?,
    val street: String?,
    val pincode: String?,
    val profilePhotoUrl: String?,
    val profileCompleted: Boolean
)

/* =========================
   VAO: Citizen approvals
   ========================= */

data class VaoCitizenSummaryResponse(
    val citizenInternalId: String,
    val citizenId: String?,
    val fullName: String,
    val fatherName: String,
    val phoneNumber: String,
    val email: String,
    val aadhaarMasked: String?,
    val addressText: String?,
    val villageId: String,
    val villageName: String,
    val mandalId: String,
    val mandalName: String,
    val approvedByVaoId: String?,
    val status: String,
    val canActivate: Boolean,
    val nextAction: String,
    val profilePhotoUrl: String? = null
)

enum class VaoCitizenDecision {
    APPROVE,
    REJECT
}

data class VaoCitizenDecisionRequest(
    val citizenInternalId: String,
    val decision: VaoCitizenDecision
)

/* =========================
   Complaints + Areas
   ========================= */

data class AreaResponse(
    val id: Long,
    val name: String
)

data class ComplaintResponse(
    val complaintId: String,
    val citizenId: String? = null,
    val villageId: String? = null,
    val villageName: String? = null,
    val areaId: Long? = null,
    val areaName: String?,
    val workerId: String? = null,
    val workerName: String? = null,
    val category: String?,
    val priority: Int? = null,
    val description: String?,
    val beforeImageUrl: String?,
    val beforeImageUrls: List<String>?,
    val afterImageUrl: String?,
    val workerNotes: String? = null,
    val status: String?,
    val createdAt: String?
)


/* =========================
   VAO: Workers
   ========================= */

data class WorkerSummaryResponse(
    val workerId: String,
    val name: String,
    val villageId: String? = null,
    val villageName: String? = null,
    val areaId: Long? = null,
    val areaName: String? = null,
    val status: String? = null,
)

/* =========================
   VAO: Profile
   ========================= */

data class VaoProfileResponse(
    val vaoId: String? = null,
    val fullName: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val qualification: String? = null,
    val phoneNumber: String? = null,
    val email: String? = null,
    val alternatePhone: String? = null,
    val officeAddress: String? = null,
    val villageId: String? = null,
    val villageName: String? = null,
    val profilePhotoUrl: String? = null,
    val signaturePhotoUrl: String? = null,
    val idProofUrl: String? = null,
    val profileCompleted: Boolean? = null,
)

data class VaoSummaryResponse(
    val vaoId: String? = null,
    val villageId: String? = null,
    val villageName: String? = null,
    val mandalId: String? = null,
    val mandalName: String? = null,
    val status: String? = null,
)

data class MaoVillageVaoView(
    val villageId: String? = null,
    val villageName: String? = null,
    val vaoId: String? = null,
    val vaoStatus: String? = null,
)

data class VaoDashboardResponse(
    val vaoId: String? = null,
    val vaoName: String? = null,
    val villageName: String? = null,
    val totalCitizens: Long? = null,
    val pendingCitizenApprovals: Long? = null,
    val workersInVillage: Long? = null,
    val complaintsPending: Long? = null,
)

/* =========================
   Worker: Dashboard + Profile
   ========================= */

data class WorkerDashboardResponse(
    val workerId: String? = null,
    val workerName: String? = null,
    val villageName: String? = null,
    val areaName: String? = null,
    val totalTasks: Long? = null,
    val pendingTasks: Long? = null,
    val inProgressTasks: Long? = null,
    val completedTasks: Long? = null,
    val performanceScore: Int? = null,
)

data class WorkerProfileResponse(
    val workerId: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val gender: String? = null,
    val dateOfBirth: String? = null,
    val age: Int? = null,
    val fatherName: String? = null,
    val motherName: String? = null,
    val phoneNumber: String? = null,
    val email: String? = null,
    val villageName: String? = null,
    val areaName: String? = null,
    val aadhaarNumber: String? = null,
    val houseNumber: String? = null,
    val street: String? = null,
    val pincode: String? = null,
    val workerType: String? = null,
    val skillCategory: String? = null,
    val experience: String? = null,
    val profilePhotoUrl: String? = null,
    val profileCompleted: Boolean? = null,
)

data class CreateComplaintRequest(
    val areaId: Long,
    val category: String,
    val description: String,
    val beforeImageUrl: String,
    val beforeImageUrls: List<String>? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

/* =========================
   Notifications
   ========================= */

data class NotificationResponse(
    val id: String,
    val title: String,
    val message: String,
    val referenceType: String? = null,
    val referenceId: String? = null,
    val referenceStatus: String? = null,
    val read: Boolean,
    val createdAt: String? = null,
)

data class UnreadCountResponse(
    val unreadCount: Long,
)

data class UploadResponse(
    val message: String?,
    val url: String?
)

/* =========================
   Error model
   ========================= */

data class ApiError(
    val error: String? = null,
    val message: String? = null
)
