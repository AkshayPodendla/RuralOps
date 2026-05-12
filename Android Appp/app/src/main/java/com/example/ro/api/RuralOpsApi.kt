package com.example.ro.api

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.Part
import retrofit2.http.Query
import retrofit2.http.Path

interface RuralOpsApi {

    // Citizen onboarding
    @POST("citizen/register")
    suspend fun registerCitizen(
        @Body request: CitizenRegistrationRequest
    ): Response<ResponseBody>

    @POST("status/check")
    suspend fun checkStatus(
        @Body request: StatusCheckRequest
    ): Response<List<StatusCheckResponse>>

    @POST("activation/request")
    suspend fun requestActivationKey(
        @Body request: ActivationRequest
    ): Response<ResponseBody>

    @POST("citizen/activate")
    suspend fun activateCitizen(
        @Body request: CitizenActivationRequest
    ): Response<ResponseBody>

    // Auth
    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @POST("auth/switch-role")
    suspend fun switchRole(
        @Header("Authorization") authorization: String,
        @Body request: RoleSwitchRequest
    ): Response<LoginResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): Response<RefreshTokenResponse>

    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>

    @GET("auth/validate")
    suspend fun validateAuth(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>

    // VAO citizen approvals
    @GET("vao/citizens/stats")
    suspend fun getVaoCitizenStats(
        @Header("Authorization") authorization: String
    ): Response<Map<String, Long>>

    @GET("vao/citizens/pending")
    suspend fun getVaoPendingCitizens(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int = 0
    ): Response<List<VaoCitizenSummaryResponse>>

    @GET("vao/citizens/all")
    suspend fun getVaoAllCitizens(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int = 0
    ): Response<List<VaoCitizenSummaryResponse>>

    @GET("vao/citizens/{citizenId}")
    suspend fun getVaoCitizen(
        @Header("Authorization") authorization: String,
        @Path("citizenId") citizenId: String
    ): Response<VaoCitizenSummaryResponse>

    @GET("vao/citizens/approved")
    suspend fun getVaoApprovedCitizens(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int = 0
    ): Response<List<VaoCitizenSummaryResponse>>

    @GET("vao/citizens/rejected")
    suspend fun getVaoRejectedCitizens(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int = 0
    ): Response<List<VaoCitizenSummaryResponse>>

    @POST("vao/citizens/decision")
    suspend fun decideVaoCitizen(
        @Header("Authorization") authorization: String,
        @Body request: VaoCitizenDecisionRequest
    ): Response<ResponseBody>

    // VAO complaints
    @GET("vao/complaints/village")
    suspend fun getVaoVillageComplaints(
        @Header("Authorization") authorization: String
    ): Response<List<ComplaintResponse>>

    @GET("vao/complaints/village/status/{status}")
    suspend fun getVaoVillageComplaintsByStatus(
        @Header("Authorization") authorization: String,
        @Path("status") status: String
    ): Response<List<ComplaintResponse>>

    @GET("vao/complaints/village/unassigned")
    suspend fun getVaoUnassignedComplaints(
        @Header("Authorization") authorization: String
    ): Response<List<ComplaintResponse>>

    @GET("vao/complaints/{complaintId}")
    suspend fun getVaoComplaintDetails(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String
    ): Response<ComplaintResponse>

    @GET("vao/complaints/worker/{workerId}")
    suspend fun getVaoWorkerComplaints(
        @Header("Authorization") authorization: String,
        @Path("workerId") workerId: String
    ): Response<List<ComplaintResponse>>

    @GET("vao/complaints/area/{areaId}")
    suspend fun getVaoAreaComplaints(
        @Header("Authorization") authorization: String,
        @Path("areaId") areaId: Long
    ): Response<List<ComplaintResponse>>

    @POST("vao/complaints/{complaintId}/close")
    suspend fun closeVaoComplaint(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String,
        @Body request: VaoCloseRequest? = null
    ): Response<ResponseBody>

    data class VaoAssignWorkerRequest(val workerId: String)

    @POST("vao/complaints/{complaintId}/assign")
    suspend fun assignVaoComplaintWorker(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String,
        @Body request: VaoAssignWorkerRequest
    ): Response<ResponseBody>

    data class VaoPriorityUpdateRequest(val priority: Int)

    @POST("vao/complaints/{complaintId}/priority")
    suspend fun updateVaoComplaintPriority(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String,
        @Body request: VaoPriorityUpdateRequest
    ): Response<ResponseBody>

    // VAO workers
    @GET("workers/village")
    suspend fun getVaoWorkersForVillage(
        @Header("Authorization") authorization: String
    ): Response<List<WorkerSummaryResponse>>

    @GET("vao/areas")
    suspend fun getVaoAreas(
        @Header("Authorization") authorization: String
    ): Response<List<AreaResponse>>

    @POST("vao/areas")
    suspend fun createVaoArea(
        @Header("Authorization") authorization: String,
        @Body request: CreateAreaRequest
    ): Response<AreaResponse>

    @POST("workers/provision")
    suspend fun provisionWorker(
        @Header("Authorization") authorization: String,
        @Body request: WorkerProvisionRequest
    ): Response<ResponseBody>

    // VAO profile
    @GET("vao/profile")
    suspend fun getVaoProfile(
        @Header("Authorization") authorization: String
    ): Response<VaoProfileResponse>

    @GET("vao/profile/status")
    suspend fun getVaoProfileStatus(
        @Header("Authorization") authorization: String
    ): Response<ProfileStatusResponse>

    @POST("vao/profile/complete")
    suspend fun completeVaoProfile(
        @Header("Authorization") authorization: String,
        @Body request: VaoProfileRequest
    ): Response<ResponseBody>

    @PUT("vao/profile")
    suspend fun updateVaoProfile(
        @Header("Authorization") authorization: String,
        @Body request: VaoProfileRequest
    ): Response<ResponseBody>

    @GET("vao/dashboard")
    suspend fun getVaoDashboard(
        @Header("Authorization") authorization: String
    ): Response<VaoDashboardResponse>

    // Worker dashboard
    @GET("workers/dashboard")
    suspend fun getWorkerDashboard(
        @Header("Authorization") authorization: String
    ): Response<WorkerDashboardResponse>

    @GET("workers/dashboard/profile-summary")
    suspend fun getWorkerDashboardProfileSummary(
        @Header("Authorization") authorization: String
    ): Response<WorkerDashboardResponse>

    @GET("workers/dashboard/refresh")
    suspend fun refreshWorkerDashboard(
        @Header("Authorization") authorization: String
    ): Response<WorkerDashboardResponse>

    // Worker profile
    @POST("worker/profile")
    suspend fun completeWorkerProfile(
        @Header("Authorization") authorization: String,
        @Body request: WorkerProfileRequest
    ): Response<ResponseBody>

    @PUT("worker/profile")
    suspend fun updateWorkerProfile(
        @Header("Authorization") authorization: String,
        @Body request: WorkerProfileRequest
    ): Response<ResponseBody>

    @GET("worker/profile")
    suspend fun getWorkerProfile(
        @Header("Authorization") authorization: String
    ): Response<WorkerProfileResponse>

    @GET("worker/profile/status")
    suspend fun getWorkerProfileStatus(
        @Header("Authorization") authorization: String
    ): Response<ProfileStatusResponse>

    @PATCH("worker/profile/photo")
    suspend fun updateWorkerProfilePhoto(
        @Header("Authorization") authorization: String,
        @Body photo: Map<String, String>
    ): Response<ResponseBody>

    // Worker complaints
    @GET("workers/complaints")
    suspend fun getWorkerComplaints(
        @Header("Authorization") authorization: String
    ): Response<List<ComplaintResponse>>

    @GET("workers/complaints/status/{status}")
    suspend fun getWorkerComplaintsByStatus(
        @Header("Authorization") authorization: String,
        @Path("status") status: String
    ): Response<List<ComplaintResponse>>

    @GET("workers/complaints/{complaintId}")
    suspend fun getWorkerComplaintDetails(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String
    ): Response<ComplaintResponse>

    @PATCH("workers/complaints/{complaintId}/start")
    suspend fun startWorkerComplaint(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String
    ): Response<ResponseBody>

    @PATCH("workers/complaints/{complaintId}/complete")
    suspend fun completeWorkerComplaint(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String,
        @Body request: WorkerCompleteRequest
    ): Response<ResponseBody>

    // Citizen dashboard
    @GET("citizen/dashboard")
    suspend fun getCitizenDashboard(
        @Header("Authorization") authorization: String
    ): Response<CitizenDashboardResponse>

    @GET("citizen/dashboard/refresh")
    suspend fun refreshCitizenDashboard(
        @Header("Authorization") authorization: String
    ): Response<CitizenDashboardResponse>

    // Citizen profile
    @GET("citizen/profile")
    suspend fun getCitizenProfile(
        @Header("Authorization") authorization: String
    ): Response<CitizenProfileResponse>

    @GET("citizen/profile/status")
    suspend fun getCitizenProfileStatus(
        @Header("Authorization") authorization: String
    ): Response<ProfileStatusResponse>

    @POST("citizen/profile")
    suspend fun createCitizenProfile(
        @Header("Authorization") authorization: String,
        @Body request: CitizenProfileRequest
    ): Response<ResponseBody>

    @PUT("citizen/profile")
    suspend fun updateCitizenProfile(
        @Header("Authorization") authorization: String,
        @Body request: CitizenProfileRequest
    ): Response<ResponseBody>

    @PATCH("citizen/profile/photo")
    suspend fun updateCitizenProfilePhoto(
        @Header("Authorization") authorization: String,
        @Body photo: Map<String, String>
    ): Response<ResponseBody>

    // Citizen areas
    @GET("citizen/areas")
    suspend fun getCitizenAreas(
        @Header("Authorization") authorization: String
    ): Response<List<AreaResponse>>

    // Citizen complaints
    @GET("citizen/complaints/my")
    suspend fun getMyComplaints(
        @Header("Authorization") authorization: String
    ): Response<List<ComplaintResponse>>

    @GET("citizen/complaints/my/status/{status}")
    suspend fun getMyComplaintsByStatus(
        @Header("Authorization") authorization: String,
        @Path("status") status: String
    ): Response<List<ComplaintResponse>>

    @GET("citizen/complaints/{complaintId}")
    suspend fun getCitizenComplaintDetails(
        @Header("Authorization") authorization: String,
        @Path("complaintId") complaintId: String
    ): Response<ComplaintResponse>

    @GET("citizen/complaints/village")
    suspend fun getVillageComplaints(
        @Header("Authorization") authorization: String
    ): Response<List<ComplaintResponse>>

    @POST("citizen/complaints")
    suspend fun submitComplaint(
        @Header("Authorization") authorization: String,
        @Body request: CreateComplaintRequest
    ): Response<ResponseBody>

    // Citizen uploads
    @Multipart
    @POST("citizen/files/complaint-file")
    suspend fun uploadCitizenComplaintFile(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("citizen/files/profile-photo")
    suspend fun uploadCitizenProfilePhoto(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("worker/files/profile-photo")
    suspend fun uploadWorkerProfilePhoto(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("worker/files/attachment")
    suspend fun uploadWorkerAttachment(
        @Header("Authorization") authorization: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("complaints/files/before/{citizenId}")
    suspend fun uploadComplaintBeforeFile(
        @Header("Authorization") authorization: String,
        @Path("citizenId") citizenId: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("complaints/files/after/{workerId}")
    suspend fun uploadComplaintAfterFile(
        @Header("Authorization") authorization: String,
        @Path("workerId") workerId: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("vao/{vaoId}/files/profile-photo")
    suspend fun uploadVaoProfilePhoto(
        @Header("Authorization") authorization: String,
        @Path("vaoId") vaoId: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("vao/{vaoId}/files/signature")
    suspend fun uploadVaoSignature(
        @Header("Authorization") authorization: String,
        @Path("vaoId") vaoId: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @Multipart
    @POST("vao/{vaoId}/files/id-proof")
    suspend fun uploadVaoIdProof(
        @Header("Authorization") authorization: String,
        @Path("vaoId") vaoId: String,
        @Part file: MultipartBody.Part
    ): Response<UploadResponse>

    @POST("workers/activate")
    suspend fun activateWorker(
        @Body request: WorkerActivationRequest
    ): Response<ResponseBody>

    @GET("workers/{workerId}/status")
    suspend fun getWorkerStatus(
        @Path("workerId") workerId: String
    ): Response<WorkerSummaryResponse>

    @POST("administration/mao/provision")
    suspend fun provisionMao(
        @Header("Authorization") authorization: String,
        @Body request: MaoProvisionRequest
    ): Response<ResponseBody>

    @POST("administration/mao/activate")
    suspend fun activateMao(
        @Body request: MaoActivationRequest
    ): Response<ResponseBody>

    @GET("administration/mao/{maoId}/villages")
    suspend fun getMaoVillages(
        @Header("Authorization") authorization: String,
        @Path("maoId") maoId: String
    ): Response<List<MaoVillageVaoView>>

    @POST("administration/vao/provision/{maoId}")
    suspend fun provisionVao(
        @Header("Authorization") authorization: String,
        @Path("maoId") maoId: String,
        @Body request: VaoProvisionRequest
    ): Response<ResponseBody>

    @POST("administration/vao/activate")
    suspend fun activateVao(
        @Body request: VaoActivationRequest
    ): Response<ResponseBody>

    @GET("administration/vao/{vaoId}/status")
    suspend fun getVaoStatus(
        @Header("Authorization") authorization: String,
        @Path("vaoId") vaoId: String
    ): Response<VaoSummaryResponse>

    // Notifications
    @GET("notifications")
    suspend fun getNotifications(
        @Header("Authorization") authorization: String
    ): Response<List<NotificationResponse>>

    @GET("notifications/unread-count")
    suspend fun getUnreadNotificationCount(
        @Header("Authorization") authorization: String
    ): Response<UnreadCountResponse>

    @POST("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") authorization: String,
        @Path("id") id: String
    ): Response<ResponseBody>

    @POST("notifications/read-all")
    suspend fun markAllNotificationsRead(
        @Header("Authorization") authorization: String
    ): Response<ResponseBody>
}
