package com.example.linksaveai.data

import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    // Auth
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthResponseData>>

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthResponseData>>

    @POST("api/auth/logout")
    suspend fun logout(
        @Query("auth_token") authToken: String? = null,
        @Header("Authorization") authHeader: String? = null
    ): Response<ApiResponse<Unit>>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ApiResponse<ForgotPasswordDto>>

    @POST("api/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<ApiResponse<VerifyOtpDto>>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<ApiResponse<ResetPasswordDto>>

    @GET("api/auth/me")
    suspend fun getMe(): Response<ApiResponse<UserDto>>

    // Dashboard
    @GET("api/dashboard")
    suspend fun getDashboard(): Response<ApiResponse<DashboardDto>>

    // Scans
    @POST("api/scans")
    suspend fun scanUrl(@Body request: ScanRequest): Response<ApiResponse<ScanDto>>

    @POST("api/scans/message")
    suspend fun scanMessage(@Body request: MessageScanRequest): Response<ApiResponse<MessageScanResponseDto>>

    @GET("api/scans")
    suspend fun getScans(
        @Query("filter") filter: String? = null,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<ScanDto>>>

    @GET("api/scans/{id}")
    suspend fun getScanDetails(@Path("id") id: String): Response<ApiResponse<ScanDto>>

    @DELETE("api/scans/{id}")
    suspend fun deleteScan(@Path("id") id: String): Response<ApiResponse<Map<String, String>>>

    @DELETE("api/scans")
    suspend fun clearHistory(): Response<ApiResponse<Unit>>

    // Saved Links (Bookmarks)
    @GET("api/saved")
    suspend fun getSavedLinks(): Response<ApiResponse<List<ScanDto>>>

    @POST("api/saved")
    suspend fun toggleSaveLink(@Body request: SaveLinkRequest): Response<ApiResponse<SaveLinkResponseData>>

    @DELETE("api/saved/{id}")
    suspend fun removeSavedLink(@Path("id") id: String): Response<ApiResponse<Map<String, Any>>>

    // Profile
    @GET("api/profile")
    suspend fun getProfile(): Response<ApiResponse<ProfileDto>>

    @PUT("api/profile")
    suspend fun updateProfile(@Body request: ProfileUpdateRequest): Response<ApiResponse<UserDto>>

    // Settings
    @GET("api/settings")
    suspend fun getSettings(): Response<ApiResponse<SettingsDto>>

    @PUT("api/settings")
    suspend fun updateSettings(@Body request: SettingsDto): Response<ApiResponse<SettingsDto>>

    // Reports
    @POST("api/reports")
    suspend fun submitReport(@Body request: ReportRequest): Response<ApiResponse<ReportResponseData>>

    @GET("api/reports")
    suspend fun getMyReports(): Response<ApiResponse<MyReportsResponseData>>

    // Notifications
    @GET("api/notifications")
    suspend fun getNotifications(): Response<ApiResponse<NotificationsResponseData>>

    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationAsRead(@Path("id") id: Int): Response<ApiResponse<Map<String, Any>>>

    @PUT("api/notifications/read-all")
    suspend fun markAllNotificationsAsRead(): Response<ApiResponse<Unit>>

    @DELETE("api/notifications")
    suspend fun clearNotifications(): Response<ApiResponse<Unit>>

    // Security Tips
    @GET("api/tips")
    suspend fun getSecurityTips(): Response<ApiResponse<TipsResponseData>>

    @GET("api/tips/{id}")
    suspend fun getSecurityTipById(@Path("id") id: Int): Response<ApiResponse<SecurityTipDto>>

    // Learning Center
    @GET("api/learning")
    suspend fun getLearningArticles(
        @Query("category") category: String? = null
    ): Response<ApiResponse<LearningResponseData>>

    @GET("api/learning/{id}")
    suspend fun getLearningArticleById(@Path("id") id: Int): Response<ApiResponse<LearningArticleDto>>

    // FAQs
    @GET("api/faqs")
    suspend fun getFaqs(): Response<ApiResponse<FaqsResponseData>>

    // Incoming Links (Notification Monitoring Queue)
    @GET("api/incoming-links")
    suspend fun getIncomingLinks(
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("limit") limit: Int = 150
    ): Response<ApiResponse<IncomingLinksResponseData>>

    @POST("api/incoming-links")
    suspend fun createIncomingLink(
        @Body request: CreateIncomingLinkRequest
    ): Response<ApiResponse<CreateIncomingLinkResponseData>>

    @POST("api/incoming-links/{id}/scan")
    suspend fun scanIncomingLink(
        @Path("id") id: Int
    ): Response<ApiResponse<ScanIncomingLinkResponseData>>

    @POST("api/incoming-links/{id}/save")
    suspend fun saveIncomingLink(
        @Path("id") id: Int,
        @Body request: Map<String, String> = emptyMap()
    ): Response<ApiResponse<SaveIncomingLinkResponseData>>

    @DELETE("api/incoming-links/{id}")
    suspend fun deleteIncomingLink(
        @Path("id") id: Int
    ): Response<ApiResponse<Map<String, Int>>>

    @DELETE("api/incoming-links")
    suspend fun clearIncomingLinks(): Response<ApiResponse<Map<String, Int>>>

    @GET("api/intel/status")
    suspend fun getIntelStatus(): Response<ApiResponse<IntelStatusResponseData>>
}
