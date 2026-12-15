package com.example.linksaveai.data.repository

import com.example.linksaveai.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LinkSafeRepository(
    private val apiServiceProvider: () -> ApiService = { RetrofitClient.apiService }
) {
    constructor(apiService: ApiService) : this({ apiService })

    // Resolved inside withContext(Dispatchers.IO) so OkHttp/Retrofit reflection never runs on the main thread
    private val apiService: ApiService
        get() = apiServiceProvider()

    suspend fun getDashboard(): Resource<DashboardDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getDashboard()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to fetch dashboard data (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun scanUrl(url: String, source: String = "Manual"): Resource<LinkItem> = withContext(Dispatchers.IO) {
        try {
            val userId = com.example.linksaveai.data.SessionManager.getUserId().let { if (it > 0) it else null }
            val response = apiService.scanUrl(ScanRequest(url = url, source = source, userId = userId))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.toLinkItem())
            } else {
                Resource.Error(response.body()?.message ?: "Scan failed (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Backend connection failed"}", e)
        }
    }

    suspend fun scanMessage(message: String, saveUrlScans: Boolean = true): Resource<MessageScanResponseDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.scanMessage(MessageScanRequest(message = message, saveUrlScans = saveUrlScans))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Message scan failed (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Backend connection failed"}", e)
        }
    }

    private fun parseErrorBodyMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val json = org.json.JSONObject(raw)
            json.optString("message").ifBlank { json.optString("error").ifBlank { null } }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getScans(filter: String? = null, search: String? = null): Resource<List<LinkItem>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getScans(filter = filter, search = search)
            if (response.isSuccessful && response.body()?.data != null) {
                val items = response.body()!!.data!!.map { it.toLinkItem() }
                Resource.Success(items)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to fetch scan history (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getScanDetails(id: String): Resource<LinkItem> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getScanDetails(id)
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.toLinkItem())
            } else {
                Resource.Error(response.body()?.message ?: "Scan details not found (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun deleteScan(id: String): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteScan(id)
            if (response.isSuccessful) {
                Resource.Success(true)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to delete scan record")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun clearHistory(): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.clearHistory()
            if (response.isSuccessful) {
                Resource.Success(true)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to clear history")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getSavedLinks(): Resource<List<LinkItem>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getSavedLinks()
            if (response.isSuccessful && response.body()?.data != null) {
                val items = response.body()!!.data!!.map { it.toLinkItem() }
                Resource.Success(items)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load saved links (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun toggleSaveLink(scanId: Int): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.toggleSaveLink(SaveLinkRequest(scanId = scanId))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.isSaved)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to update bookmark")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun removeSavedLink(scanId: String): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.removeSavedLink(scanId)
            if (response.isSuccessful) {
                Resource.Success(true)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to remove bookmark")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getProfile(): Resource<ProfileDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getProfile()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load profile")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun updateProfile(name: String, email: String): Resource<UserDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateProfile(ProfileUpdateRequest(name, email))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to update profile")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getSettings(): Resource<SettingsDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getSettings()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load settings")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun updateSettings(settings: SettingsDto): Resource<SettingsDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.updateSettings(settings)
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to update settings")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun login(email: String, password: String): Resource<AuthResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.login(LoginRequest(email, password))
            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()!!.data!!
                RetrofitClient.setAuthToken(data.token)
                Resource.Success(data)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Invalid email address or password (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun register(name: String, email: String, password: String): Resource<AuthResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.register(RegisterRequest(name, email, password))
            if (response.isSuccessful && response.body()?.data != null) {
                val data = response.body()!!.data!!
                RetrofitClient.setAuthToken(data.token)
                Resource.Success(data)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Registration failed (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun logout(authToken: String? = null): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val bearerHeader = authToken?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
            val response = apiService.logout(authToken = authToken, authHeader = bearerHeader)
            if (response.isSuccessful) {
                Resource.Success(true)
            } else {
                Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Logout failed (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun forgotPassword(email: String): Resource<ForgotPasswordDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.forgotPassword(ForgotPasswordRequest(email))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                val serverMsg = try {
                    response.errorBody()?.string()?.let {
                        val json = org.json.JSONObject(it)
                        json.optString("message").ifBlank { json.optString("error") }
                    }
                } catch (_: Exception) {
                    null
                }
                Resource.Error(serverMsg ?: response.body()?.message ?: "Failed to process password reset request (${response.code()})")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun verifyOtp(email: String, otp: String): Resource<VerifyOtpDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.verifyOtp(VerifyOtpRequest(email = email.trim(), otp = otp.trim()))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "OTP verification failed (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun resetPassword(
        email: String,
        resetGrant: String,
        newPassword: String
    ): Resource<ResetPasswordDto> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.resetPassword(
                ResetPasswordRequest(
                    email = email.trim(),
                    resetGrant = resetGrant.trim(),
                    newPassword = newPassword
                )
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to reset password (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun submitReport(
        url: String,
        type: String,
        description: String,
        scanId: Int? = null
    ): Resource<ReportResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.submitReport(ReportRequest(url, type, description, scanId))
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to submit report (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getMyReports(): Resource<List<SecurityReportItemDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getMyReports()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.reports)
            } else {
                val errMsg = parseErrorBodyMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to load reports (${response.code()})"
                Resource.Error(errMsg)
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getNotifications(): Resource<List<NotificationDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getNotifications()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.notifications)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load notifications")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun clearNotifications(): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.clearNotifications()
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error(response.body()?.message ?: "Failed to clear notifications")
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun markNotificationAsRead(notificationId: Int): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.markNotificationAsRead(notificationId)
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error(response.body()?.message ?: "Failed to update notification")
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun markAllNotificationsAsRead(): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.markAllNotificationsAsRead()
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error(response.body()?.message ?: "Failed to update notifications")
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getSecurityTips(): Resource<List<SecurityTipDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getSecurityTips()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.tips)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load security tips")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getLearningArticles(category: String? = null): Resource<LearningResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getLearningArticles(category)
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load learning articles")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getFaqs(): Resource<List<FaqDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getFaqs()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.faqs)
            } else {
                Resource.Error(response.body()?.message ?: "Failed to load FAQs")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    // Incoming Links (Notification Monitoring Queue)
    suspend fun getIncomingLinks(status: String? = null, search: String? = null): Resource<IncomingLinksResponseData> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getIncomingLinks(status = status, search = search)
                if (response.isSuccessful && response.body()?.data != null) {
                    Resource.Success(response.body()!!.data!!)
                } else {
                    Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to load incoming links")
                }
            } catch (e: Exception) {
                Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
            }
        }

    suspend fun createIncomingLink(
        url: String,
        sourceApp: String,
        packageName: String? = null
    ): Resource<CreateIncomingLinkResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.createIncomingLink(
                CreateIncomingLinkRequest(url = url, sourceApp = sourceApp, packageName = packageName)
            )
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to queue incoming link")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun scanIncomingLink(id: Int): Resource<ScanIncomingLinkResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.scanIncomingLink(id)
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to scan incoming link")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun toggleSaveIncomingLink(id: Int): Resource<SaveIncomingLinkResponseData> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.saveIncomingLink(id)
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!)
            } else {
                Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to update saved incoming link")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun deleteIncomingLink(id: Int): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.deleteIncomingLink(id)
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to delete incoming link")
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun clearIncomingLinks(): Resource<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.clearIncomingLinks()
            if (response.isSuccessful) Resource.Success(true)
            else Resource.Error(parseErrorBodyMessage(response.errorBody()?.string()) ?: "Failed to clear incoming links")
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }

    suspend fun getIntelStatus(): Resource<Map<String, IntelEngineStatusDto>> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getIntelStatus()
            if (response.isSuccessful && response.body()?.data != null) {
                Resource.Success(response.body()!!.data!!.engines)
            } else {
                Resource.Error("Failed to fetch intel status")
            }
        } catch (e: Exception) {
            Resource.Error("Network error: ${e.localizedMessage ?: "Could not connect to server"}", e)
        }
    }
}
