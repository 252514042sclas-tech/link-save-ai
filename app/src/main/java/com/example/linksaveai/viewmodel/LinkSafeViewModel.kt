package com.example.linksaveai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.linksaveai.data.*
import com.example.linksaveai.data.repository.LinkSafeRepository
import com.example.linksaveai.data.repository.Resource
import com.example.linksaveai.service.NotificationAlertManager
import com.example.linksaveai.service.SharedLinkHolder
import com.example.linksaveai.util.NotificationPermissionHelper
import com.example.linksaveai.util.UrlExtractor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LinkSafeViewModel(
    private val repository: LinkSafeRepository = LinkSafeRepository()
) : ViewModel() {

    // ─── Auth State ──────────────────────────────────────────────────────────
    private val _isAuthenticated = MutableStateFlow(SessionManager.isLoggedIn())
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    // ─── Scanner ─────────────────────────────────────────────────────────────
    private val _currentUrl = MutableStateFlow("")
    val currentUrl: StateFlow<String> = _currentUrl.asStateFlow()

    private val _scannerInitialMode = MutableStateFlow("url") // "url" or "message"
    val scannerInitialMode: StateFlow<String> = _scannerInitialMode.asStateFlow()

    private val _messageScanResult = MutableStateFlow<MessageScanResponseDto?>(null)
    val messageScanResult: StateFlow<MessageScanResponseDto?> = _messageScanResult.asStateFlow()

    private val _isMessageScanning = MutableStateFlow(false)
    val isMessageScanning: StateFlow<Boolean> = _isMessageScanning.asStateFlow()

    private val _messageScanError = MutableStateFlow<String?>(null)
    val messageScanError: StateFlow<String?> = _messageScanError.asStateFlow()

    private val _selectedScanResult = MutableStateFlow<LinkItem?>(null)
    val selectedScanResult: StateFlow<LinkItem?> = _selectedScanResult.asStateFlow()

    private val _pendingAlertScanResult = MutableStateFlow<LinkItem?>(null)
    val pendingAlertScanResult: StateFlow<LinkItem?> = _pendingAlertScanResult.asStateFlow()

    // ─── Reports ──────────────────────────────────────────────────────────────
    private val _myReports = MutableStateFlow<List<SecurityReportItemDto>>(emptyList())
    val myReports: StateFlow<List<SecurityReportItemDto>> = _myReports.asStateFlow()

    private val _isReportsLoading = MutableStateFlow(false)
    val isReportsLoading: StateFlow<Boolean> = _isReportsLoading.asStateFlow()

    private val _prefillReportUrl = MutableStateFlow("")
    val prefillReportUrl: StateFlow<String> = _prefillReportUrl.asStateFlow()

    private val _prefillReportScanId = MutableStateFlow<Int?>(null)
    val prefillReportScanId: StateFlow<Int?> = _prefillReportScanId.asStateFlow()

    // ─── Real-time Data Streams ───────────────────────────────────────────────
    private val _scanHistory = MutableStateFlow<List<LinkItem>>(emptyList())
    val scanHistory: StateFlow<List<LinkItem>> = _scanHistory.asStateFlow()

    private val _spamHistory = MutableStateFlow<List<SpamRecord>>(emptyList())
    val spamHistory: StateFlow<List<SpamRecord>> = _spamHistory.asStateFlow()

    private val _securityAlerts = MutableStateFlow<List<SecurityAlert>>(emptyList())
    val securityAlerts: StateFlow<List<SecurityAlert>> = _securityAlerts.asStateFlow()

    val unreadAlertsCount: StateFlow<Int> = _securityAlerts.map { list ->
        list.count { !it.isRead }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val _savedLinks = MutableStateFlow<List<LinkItem>>(emptyList())
    val savedLinks: StateFlow<List<LinkItem>> = _savedLinks.asStateFlow()

    private val _dashboardData = MutableStateFlow<DashboardDto?>(null)
    val dashboardData: StateFlow<DashboardDto?> = _dashboardData.asStateFlow()

    private val _userProfile = MutableStateFlow<ProfileDto?>(null)
    val userProfile: StateFlow<ProfileDto?> = _userProfile.asStateFlow()

    private val _userSettings = MutableStateFlow(
        SettingsDto(
            notificationsEnabled = true,
            autoScanClipboard = false,
            darkModeEnabled = ThemePreferences.isDark(false)
        )
    )
    val userSettings: StateFlow<SettingsDto> = _userSettings.asStateFlow()

    val themeMode: StateFlow<AppThemeMode> = ThemePreferences.themeMode

    // ─── Main Tab Navigation ──────────────────────────────────────────────────
    private val _targetMainTab = MutableStateFlow<Int?>(null)
    val targetMainTab: StateFlow<Int?> = _targetMainTab.asStateFlow()

    fun selectMainTab(pageIndex: Int) {
        _targetMainTab.value = pageIndex
    }

    fun clearTargetMainTab() {
        _targetMainTab.value = null
    }

    // ─── Notifications ────────────────────────────────────────────────────────
    private val _notifications = MutableStateFlow<List<NotificationDto>>(emptyList())
    val notifications: StateFlow<List<NotificationDto>> = _notifications.asStateFlow()

    // ─── Security Tips ────────────────────────────────────────────────────────
    private val _securityTips = MutableStateFlow<List<SecurityTipDto>>(emptyList())
    val securityTips: StateFlow<List<SecurityTipDto>> = _securityTips.asStateFlow()

    // ─── Learning Center ──────────────────────────────────────────────────────
    private val _learningArticles = MutableStateFlow<List<LearningArticleDto>>(emptyList())
    val learningArticles: StateFlow<List<LearningArticleDto>> = _learningArticles.asStateFlow()

    private val _learningCategories = MutableStateFlow<List<String>>(emptyList())
    val learningCategories: StateFlow<List<String>> = _learningCategories.asStateFlow()

    // ─── FAQs ─────────────────────────────────────────────────────────────────
    private val _faqs = MutableStateFlow<List<FaqDto>>(emptyList())
    val faqs: StateFlow<List<FaqDto>> = _faqs.asStateFlow()

    // ─── UI State ─────────────────────────────────────────────────────────────
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // ─── Notification Link Interception ─────────────────────────────────────────
    private val _latestDetectedNotificationLink = MutableStateFlow<CapturedLinkItem?>(null)
    val latestDetectedNotificationLink: StateFlow<CapturedLinkItem?> = _latestDetectedNotificationLink.asStateFlow()

    private val _detectedNotificationLinks = MutableStateFlow<List<CapturedLinkItem>>(emptyList())
    val detectedNotificationLinks: StateFlow<List<CapturedLinkItem>> = _detectedNotificationLinks.asStateFlow()

    private val _isNotificationAccessEnabled = MutableStateFlow(false)
    val isNotificationAccessEnabled: StateFlow<Boolean> = _isNotificationAccessEnabled.asStateFlow()

    private val _isUserMonitoringEnabled = MutableStateFlow(MonitoringPreferences.isMonitoringEnabled())
    val isUserMonitoringEnabled: StateFlow<Boolean> = _isUserMonitoringEnabled.asStateFlow()

    private val _lastMonitoringActivity = MutableStateFlow<String?>(MonitoringPreferences.getLastActivitySummary())
    val lastMonitoringActivity: StateFlow<String?> = _lastMonitoringActivity.asStateFlow()

    private val _isRadarInspecting = MutableStateFlow(false)
    val isRadarInspecting: StateFlow<Boolean> = _isRadarInspecting.asStateFlow()

    val radarMonitoringStatus: StateFlow<String> = kotlinx.coroutines.flow.combine(
        _isNotificationAccessEnabled,
        _isUserMonitoringEnabled,
        _isRadarInspecting,
        _isLoading
    ) { hasAccess, userEnabled, inspecting, loading ->
        when {
            !hasAccess -> "Permission Required"
            !userEnabled -> "Paused"
            inspecting || loading -> "Monitoring"
            else -> "Active"
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "Permission Required")

    private var syncJob: Job? = null

    init {
        // Load persisted captured links & spam history
        val savedCaptured = CapturedLinkStorage.getCapturedLinks()
        _detectedNotificationLinks.value = savedCaptured
        _latestDetectedNotificationLink.value = savedCaptured.firstOrNull { !it.isAnalysed } ?: savedCaptured.firstOrNull()
        _spamHistory.value = SpamHistoryStorage.getSpamRecords()
        fetchSecurityAlerts()

        // Register listener for notifications and sharesheet
        SharedLinkHolder.listener = { url, source ->
            handleSharedOrCapturedUrl(url, source)
        }
        // Register listener for automatically analyzed URLs from background ML notification service
        SharedLinkHolder.analysisListener = { item, source ->
            handleAnalyzedUrl(item, source)
        }
        // Register listener for opening suspicious result when user clicks notification
        SharedLinkHolder.openScanResultListener = { item ->
            openScanResultFromAlert(item)
        }
        // Handle pending result if app was launched via notification click
        SharedLinkHolder.pendingOpenResult?.let { pending ->
            openScanResultFromAlert(pending)
            SharedLinkHolder.pendingOpenResult = null
        }
        // Fetch live real-time data immediately on app launch
        refreshAll()
        // Start continuous real-time sync loop
        startRealTimeSync()
    }

    fun startRealTimeSync() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            while (isActive) {
                delay(10_000L) // Poll real-time updates every 10 seconds
                try {
                    if (SessionManager.isLoggedIn()) {
                        fetchDashboard()
                        fetchNotifications()
                    }
                } catch (_: Exception) {}
            }
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────
    fun updateCurrentUrl(url: String) { _currentUrl.value = url }
    fun setScannerMode(mode: String) { _scannerInitialMode.value = mode }
    fun selectScanItem(item: LinkItem) { _selectedScanResult.value = item }
    fun clearError() { _errorMessage.value = null }
    fun clearMessageScan() {
        _messageScanResult.value = null
        _messageScanError.value = null
    }
    fun prepareReportForUrl(url: String, scanId: String? = null) {
        _prefillReportUrl.value = url
        _prefillReportScanId.value = scanId?.toIntOrNull()
        _errorMessage.value = null
    }
    fun clearReportPrefill() {
        _prefillReportUrl.value = ""
        _prefillReportScanId.value = null
    }

    fun clearPendingAlertScanResult() {
        _pendingAlertScanResult.value = null
    }

    fun openScanResultFromAlert(item: LinkItem) {
        _selectedScanResult.value = item
        _pendingAlertScanResult.value = item
    }

    fun handleAnalyzedUrl(item: LinkItem, source: String) {
        viewModelScope.launch {
            _scanHistory.update { existing ->
                listOf(item) + existing.filter { it.url != item.url }
            }
            _currentUrl.value = item.url
            if (item.isSuspicious) {
                recordSpamDetection(item, sourceApp = source)
                _latestDetectedNotificationLink.value = CapturedLinkItem(
                    url = item.url,
                    sourceApp = source,
                    packageName = "",
                    timestamp = System.currentTimeMillis(),
                    isAnalysed = true
                )
            }
            fetchDashboard()
        }
    }

    fun refreshAll() {
        fetchDashboard()
        fetchScanHistory()
        fetchSecurityTips()
        fetchLearningArticles()
        fetchFaqs()
        if (SessionManager.isLoggedIn()) {
            fetchSavedLinks()
            fetchProfile()
            fetchSettings()
            fetchNotifications()
            fetchMyReports()
        }
    }

    // ─── 1. Dashboard ─────────────────────────────────────────────────────────
    fun fetchDashboard() {
        viewModelScope.launch {
            when (val res = repository.getDashboard()) {
                is Resource.Success -> { _dashboardData.value = res.data }
                is Resource.Error -> { /* Silently fallback */ }
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 2. Scan History & Spam History ───────────────────────────────────────
    fun fetchScanHistory(filter: String = "All") {
        viewModelScope.launch {
            _isLoading.value = true
            when (val res = repository.getScans(filter = if (filter == "All") null else filter)) {
                is Resource.Success -> {
                    _scanHistory.value = res.data
                    // Sync suspicious/phishing detections into permanent Spam History
                    syncSuspiciousItemsToSpamHistory(res.data)
                }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    fun fetchSpamHistory() {
        _spamHistory.value = SpamHistoryStorage.getSpamRecords()
        fetchSecurityAlerts()
        viewModelScope.launch {
            when (val res = repository.getScans(filter = "Suspicious")) {
                is Resource.Success -> {
                    syncSuspiciousItemsToSpamHistory(res.data)
                }
                is Resource.Error -> { /* Local permanent records remain available */ }
                is Resource.Loading -> {}
            }
        }
    }

    private fun syncSuspiciousItemsToSpamHistory(items: List<LinkItem>) {
        var updated = false
        for (item in items) {
            if (!item.isSafe && item.isSuspicious) {
                val record = SpamRecord.fromLinkItem(item)
                if (record != null) {
                    SpamHistoryStorage.saveSpamRecord(record)
                    updated = true
                }
            }
        }
        if (updated || _spamHistory.value.isEmpty()) {
            _spamHistory.value = SpamHistoryStorage.getSpamRecords()
        fetchSecurityAlerts()
        }
    }

    private fun recordSpamDetection(item: LinkItem, originalMessage: String = "", sourceApp: String = "Scanner") {
        val record = SpamRecord.fromLinkItem(item, originalMessage = originalMessage, sourceApp = sourceApp) ?: return
        SpamHistoryStorage.saveSpamRecord(record)
        _spamHistory.value = SpamHistoryStorage.getSpamRecords()
        recordSecurityAlert(item, sourceApp, originalMessage)
    }

    // ─── 2b. Security Alerts ──────────────────────────────────────────────────
    fun fetchSecurityAlerts() {
        var alerts = SecurityAlertStorage.getAlerts()
        // If security alerts storage is freshly initialized, seed from existing authentic spam detections
        if (alerts.isEmpty()) {
            val existingSpam = SpamHistoryStorage.getSpamRecords()
            if (existingSpam.isNotEmpty()) {
                existingSpam.forEach { record ->
                    val alert = SecurityAlert.fromSpamRecord(record, isRead = false)
                    SecurityAlertStorage.saveAlert(alert)
                }
                alerts = SecurityAlertStorage.getAlerts()
            }
        }
        _securityAlerts.value = alerts
    }

    fun recordSecurityAlert(item: LinkItem, sourceApp: String = "Scanner", originalMessage: String = "") {
        val alert = SecurityAlert.fromLinkItem(
            item = item,
            sourceApp = sourceApp,
            originalMessage = originalMessage,
            isRead = false
        ) ?: return
        SecurityAlertStorage.saveAlert(alert)
        _securityAlerts.value = SecurityAlertStorage.getAlerts()
    }

    fun markAlertAsRead(alertId: String) {
        SecurityAlertStorage.markAsRead(alertId)
        _securityAlerts.value = SecurityAlertStorage.getAlerts()
    }

    fun markAllAlertsAsRead() {
        SecurityAlertStorage.markAllAsRead()
        _securityAlerts.value = SecurityAlertStorage.getAlerts()
    }

    fun deleteSecurityAlert(alertId: String) {
        SecurityAlertStorage.deleteAlert(alertId)
        _securityAlerts.value = SecurityAlertStorage.getAlerts()
    }

    fun clearAllSecurityAlerts() {
        SecurityAlertStorage.clearAll()
        _securityAlerts.value = emptyList()
    }

    fun clearSpamHistory() {
        SpamHistoryStorage.clearAll()
        _spamHistory.value = emptyList()
    }

    // ─── 3. Saved Links ───────────────────────────────────────────────────────
    fun fetchSavedLinks() {
        viewModelScope.launch {
            when (val res = repository.getSavedLinks()) {
                is Resource.Success -> { _savedLinks.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 4. URL Scanner ───────────────────────────────────────────────────────
    fun scanUrl(url: String, source: String = "Manual", onResult: (LinkItem) -> Unit) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return

        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            when (val res = repository.scanUrl(trimmed, source)) {
                is Resource.Success -> {
                    val resultItem = res.data
                    _selectedScanResult.value = resultItem
                    _scanHistory.update { listOf(resultItem) + it.filter { item -> item.id != resultItem.id } }
                    fetchDashboard()
                    fetchScanHistory()
                    fetchProfile()

                    // Trigger immediate phone notification & vibration and log to Spam History when threat is confirmed
                    if (resultItem.isSuspicious || resultItem.prediction.equals("phishing", ignoreCase = true)) {
                        recordSpamDetection(resultItem, sourceApp = source)
                        NotificationAlertManager.showPhishingAlert(
                            context = null,
                            url = resultItem.url,
                            sourceApp = source,
                            scanItem = resultItem,
                            force = true
                        )
                    }

                    onResult(resultItem)
                }
                is Resource.Error -> {
                    _errorMessage.value = res.message
                    val fallback = LinkItem(
                        id = System.currentTimeMillis().toString(),
                        url = trimmed,
                        domain = try { android.net.Uri.parse(trimmed).host ?: trimmed } catch (e: Exception) { trimmed },
                        status = "Unable to Verify",
                        timestamp = "Just now",
                        isSaved = false,
                        details = "Analysis failed or backend unreachable: ${res.message}"
                    )
                    _selectedScanResult.value = fallback
                    onResult(fallback)
                }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    // ─── 4b. Message Scanner ──────────────────────────────────────────────────
    fun scanMessage(messageText: String, saveUrlScans: Boolean = true) {
        val trimmed = messageText.trim()
        if (trimmed.isBlank()) {
            _messageScanError.value = "Please paste a message to analyze."
            return
        }

        _isMessageScanning.value = true
        _messageScanError.value = null

        viewModelScope.launch {
            when (val res = repository.scanMessage(trimmed, saveUrlScans)) {
                is Resource.Success -> {
                    _messageScanResult.value = res.data
                    if (res.data.urlResults.isNotEmpty() && saveUrlScans) {
                        fetchDashboard()
                        fetchScanHistory()
                    }
                }
                is Resource.Error -> {
                    _messageScanError.value = res.message
                }
                is Resource.Loading -> {}
            }
            _isMessageScanning.value = false
        }
    }

    // ─── 5. Toggle Bookmark ───────────────────────────────────────────────────
    fun toggleSaveLink(item: LinkItem) {
        val scanIdInt = item.id.toIntOrNull() ?: return
        viewModelScope.launch {
            when (val res = repository.toggleSaveLink(scanIdInt)) {
                is Resource.Success -> {
                    val newSavedState = res.data
                    _scanHistory.update { list ->
                        list.map { if (it.id == item.id) it.copy(isSaved = newSavedState) else it }
                    }
                    if (_selectedScanResult.value?.id == item.id) {
                        _selectedScanResult.value = _selectedScanResult.value?.copy(isSaved = newSavedState)
                    }
                    fetchSavedLinks()
                    fetchDashboard()
                }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 6. Delete Scan ───────────────────────────────────────────────────────
    fun deleteScan(id: String) {
        viewModelScope.launch {
            when (val res = repository.deleteScan(id)) {
                is Resource.Success -> {
                    _scanHistory.update { it.filter { item -> item.id != id } }
                    _savedLinks.update { it.filter { item -> item.id != id } }
                    fetchDashboard()
                }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 7. Clear History ─────────────────────────────────────────────────────
    fun clearHistory() {
        viewModelScope.launch {
            when (val res = repository.clearHistory()) {
                is Resource.Success -> {
                    _scanHistory.value = emptyList()
                    _savedLinks.value = emptyList()
                    fetchDashboard()
                }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 8. Profile ───────────────────────────────────────────────────────────
    fun fetchProfile() {
        viewModelScope.launch {
            when (val res = repository.getProfile()) {
                is Resource.Success -> { _userProfile.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    fun updateProfile(name: String, email: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            when (val res = repository.updateProfile(name, email)) {
                is Resource.Success -> {
                    // Also update session cache
                    val token = SessionManager.getToken() ?: ""
                    SessionManager.saveSession(token, res.data.id, res.data.name, res.data.email)
                    fetchProfile()
                    onSuccess()
                }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    // ─── 9. Settings ──────────────────────────────────────────────────────────
    fun fetchSettings() {
        viewModelScope.launch {
            when (val res = repository.getSettings()) {
                is Resource.Success -> {
                    _userSettings.value = res.data
                    if (!ThemePreferences.hasUserSetTheme()) {
                        ThemePreferences.setCyberDark(res.data.darkModeEnabled)
                    }
                }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    fun updateSettings(notifications: Boolean, autoScan: Boolean, darkMode: Boolean = false) {
        val newSettings = SettingsDto(notifications, autoScan, darkMode)
        _userSettings.value = newSettings
        viewModelScope.launch {
            repository.updateSettings(newSettings)
        }
    }

    fun setCyberDarkTheme(enabled: Boolean) {
        setThemeMode(if (enabled) AppThemeMode.DARK else AppThemeMode.LIGHT)
    }

    fun setThemeMode(mode: AppThemeMode) {
        ThemePreferences.setThemeMode(mode)
        val isDark = when (mode) {
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
            AppThemeMode.SYSTEM -> ThemePreferences.isSystemDark()
        }
        val newSettings = SettingsDto(
            notificationsEnabled = _userSettings.value.notificationsEnabled,
            autoScanClipboard = _userSettings.value.autoScanClipboard,
            darkModeEnabled = isDark
        )
        _userSettings.value = newSettings
        viewModelScope.launch {
            repository.updateSettings(newSettings)
        }
    }

    // ─── 10. Authentication ───────────────────────────────────────────────────
    fun login(email: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val res = repository.login(email.trim(), pass)) {
                is Resource.Success -> {
                    val data = res.data
                    // Persist session so user stays logged in across restarts
                    SessionManager.saveSession(
                        token = data.token,
                        userId = data.user.id,
                        name = data.user.name,
                        email = data.user.email
                    )
                    _isAuthenticated.value = true
                    refreshAll()
                    onSuccess()
                }
                is Resource.Error -> { onError(res.message) }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    fun register(name: String, email: String, pass: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val res = repository.register(name.trim(), email.trim(), pass)) {
                is Resource.Success -> {
                    val data = res.data
                    // Persist session immediately after registration
                    SessionManager.saveSession(
                        token = data.token,
                        userId = data.user.id,
                        name = data.user.name,
                        email = data.user.email
                    )
                    _isAuthenticated.value = true
                    refreshAll()
                    onSuccess()
                }
                is Resource.Error -> { onError(res.message) }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    fun forgotPassword(email: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            when (val res = repository.forgotPassword(email.trim())) {
                is Resource.Success -> {
                    onSuccess(res.data.message ?: "Password reset instructions have been sent.")
                }
                is Resource.Error -> {
                    onError(res.message)
                }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    fun logout() {
        val previousToken = SessionManager.getToken()
        // Clear local session and in-memory state immediately so re-login cannot race
        SessionManager.clearSession()
        _isAuthenticated.value = false
        _errorMessage.value = null
        _scanHistory.value = emptyList()
        _savedLinks.value = emptyList()
        _myReports.value = emptyList()
        _dashboardData.value = null
        _userProfile.value = null
        _notifications.value = emptyList()
        _selectedScanResult.value = null
        _messageScanResult.value = null

        if (!previousToken.isNullOrBlank()) {
            viewModelScope.launch {
                try { repository.logout(previousToken) } catch (_: Exception) {}
            }
        }
    }

    // ─── 11. Report Suspicious Link & My Reports ──────────────────────────────
    fun fetchMyReports() {
        if (!SessionManager.isLoggedIn()) return
        viewModelScope.launch {
            _isReportsLoading.value = true
            when (val res = repository.getMyReports()) {
                is Resource.Success -> { _myReports.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
            _isReportsLoading.value = false
        }
    }

    fun submitReport(
        url: String,
        type: String,
        description: String,
        scanId: Int? = null,
        onSuccess: (ReportResponseData) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            when (val res = repository.submitReport(url, type, description, scanId)) {
                is Resource.Success -> {
                    fetchMyReports()
                    fetchDashboard()
                    onSuccess(res.data)
                }
                is Resource.Error -> {
                    _errorMessage.value = res.message
                }
                is Resource.Loading -> {}
            }
            _isLoading.value = false
        }
    }

    // ─── 12. Notifications ────────────────────────────────────────────────────
    fun fetchNotifications() {
        viewModelScope.launch {
            when (val res = repository.getNotifications()) {
                is Resource.Success -> { _notifications.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    fun clearNotifications() {
        viewModelScope.launch {
            when (val res = repository.clearNotifications()) {
                is Resource.Success -> { _notifications.value = emptyList() }
                is Resource.Error -> { _errorMessage.value = res.message }
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 13. Security Tips ────────────────────────────────────────────────────
    fun fetchSecurityTips() {
        viewModelScope.launch {
            when (val res = repository.getSecurityTips()) {
                is Resource.Success -> { _securityTips.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 14. Learning Center ──────────────────────────────────────────────────
    fun fetchLearningArticles(category: String? = null) {
        viewModelScope.launch {
            when (val res = repository.getLearningArticles(category)) {
                is Resource.Success -> {
                    _learningArticles.value = res.data.articles
                    _learningCategories.value = res.data.categories
                }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 15. FAQs ─────────────────────────────────────────────────────────────
    fun fetchFaqs() {
        viewModelScope.launch {
            when (val res = repository.getFaqs()) {
                is Resource.Success -> { _faqs.value = res.data }
                is Resource.Error -> {}
                is Resource.Loading -> {}
            }
        }
    }

    // ─── 16. Shared / Captured Links from Notifications ──────────────────────
    fun handleSharedOrCapturedUrl(url: String, source: String = "Notification") {
        val trimmed = UrlExtractor.normalizeUrl(url)
        if (trimmed.isBlank() || !UrlExtractor.isValidWebUrl(trimmed)) return

        val capturedItem = CapturedLinkItem(
            url = trimmed,
            sourceApp = source,
            packageName = "",
            timestamp = System.currentTimeMillis()
        )
        CapturedLinkStorage.saveCapturedLink(capturedItem)
        _detectedNotificationLinks.value = CapturedLinkStorage.getCapturedLinks()
        _latestDetectedNotificationLink.value = capturedItem

        // Add URL to scan history with initial status "Not Analysed" (per requirements)
        val pendingHistoryItem = LinkItem(
            id = "notif_${System.currentTimeMillis()}_${(100..999).random()}",
            url = trimmed,
            domain = extractDomain(trimmed),
            status = "Not Analysed",
            timestamp = "Just now",
            details = "Captured automatically from $source notification. Linear SVM ONNX analysis pending.",
            confidence = 0f,
            prediction = "Not Analysed"
        )
        _scanHistory.update { listOf(pendingHistoryItem) + it.filter { existing -> existing.url != trimmed } }
        _currentUrl.value = trimmed
    }

    fun dismissLatestDetectedLink() {
        _latestDetectedNotificationLink.value = null
    }

    fun clearCapturedLinks() {
        CapturedLinkStorage.clearCapturedLinks()
        MonitoringPreferences.clearActivity()
        _detectedNotificationLinks.value = emptyList()
        _latestDetectedNotificationLink.value = null
        _lastMonitoringActivity.value = null
    }

    fun checkNotificationAccess(context: android.content.Context) {
        MonitoringPreferences.init(context)
        _isNotificationAccessEnabled.value = NotificationPermissionHelper.isNotificationAccessGranted(context)
        _isUserMonitoringEnabled.value = MonitoringPreferences.isMonitoringEnabled(context)
        _lastMonitoringActivity.value = MonitoringPreferences.getLastActivitySummary(context)
    }

    fun toggleUserMonitoring(context: android.content.Context, enabled: Boolean) {
        MonitoringPreferences.setMonitoringEnabled(enabled, context)
        _isUserMonitoringEnabled.value = enabled
    }

    fun analyseCapturedLink(url: String, onResult: (LinkItem) -> Unit) {
        CapturedLinkStorage.markAnalysed(url)
        _latestDetectedNotificationLink.value = null
        _isRadarInspecting.value = true
        scanUrl(url, source = "Notification") { item ->
            _isRadarInspecting.value = false
            onResult(item)
        }
    }

    fun simulateRadarNotificationDetection(
        context: android.content.Context,
        testUrl: String = "https://secure-account-verification-alert.xyz/auth",
        sourceApp: String = "WhatsApp"
    ) {
        viewModelScope.launch {
            _isRadarInspecting.value = true
            val capturedItem = CapturedLinkItem(
                url = testUrl,
                sourceApp = sourceApp,
                packageName = "com.whatsapp",
                timestamp = System.currentTimeMillis()
            )
            CapturedLinkStorage.saveCapturedLink(capturedItem, context)
            _detectedNotificationLinks.value = CapturedLinkStorage.getCapturedLinks(context)
            _latestDetectedNotificationLink.value = capturedItem

            scanUrl(testUrl, source = sourceApp) { resultItem ->
                _isRadarInspecting.value = false
            }
        }
    }

    private fun extractDomain(url: String): String {
        return try {
            val uri = java.net.URI(if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url")
            val host = uri.host ?: url
            if (host.startsWith("www.")) host.substring(4) else host
        } catch (_: Exception) {
            url.substringAfter("://").substringBefore("/").substringBefore("?")
        }
    }
}
