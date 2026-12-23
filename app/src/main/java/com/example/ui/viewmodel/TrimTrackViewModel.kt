package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.TrimTrackDatabase
import com.example.data.model.AdminLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.BlockedSlotEntity
import com.example.data.model.ComplaintEntity
import com.example.data.model.CustomerProfileEntity
import com.example.data.model.FavoriteSalonEntity
import com.example.data.model.HaircutHistoryEntity
import com.example.data.model.NotificationPrefsEntity
import com.example.data.model.PaymentEntity
import com.example.data.model.ReminderChannel
import com.example.data.model.ReminderEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.RewardOfferEntity
import com.example.data.model.SalonEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.auth.OtpAuthClient
import com.example.data.auth.OtpChannel
import com.example.data.auth.OtpRequestResult
import com.example.data.auth.OtpVerifyResult
import com.example.data.prefs.SessionPreferences
import com.example.data.prefs.UserSessionPrefs
import com.example.data.repository.RepoResult
import com.example.data.repository.TrimTrackRepository
import com.example.data.repository.WhatsAppRepository
import com.example.data.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppAuthScreen {
    SPLASH, ONBOARDING, WELCOME, LOGIN, REGISTER_ROLE, REGISTER_BARBER, REGISTER_CUSTOMER
}

data class BookingRequest(
    val salonId: Long? = null,
    val serviceId: Long? = null,
    val barberName: String? = null
)

data class TrimTrackUiState(
    val isReady: Boolean = false,
    val isLoading: Boolean = false,
    val authScreen: AppAuthScreen = AppAuthScreen.SPLASH,
    val session: UserSessionPrefs = UserSessionPrefs(),
    val currentUser: UserEntity? = null,
    val users: List<UserEntity> = emptyList(),
    val salons: List<SalonEntity> = emptyList(),
    val services: List<ServiceEntity> = emptyList(),
    val customers: List<CustomerProfileEntity> = emptyList(),
    val appointments: List<AppointmentEntity> = emptyList(),
    val blockedSlots: List<BlockedSlotEntity> = emptyList(),
    val history: List<HaircutHistoryEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val reviews: List<ReviewEntity> = emptyList(),
    val rewards: List<RewardOfferEntity> = emptyList(),
    val complaints: List<ComplaintEntity> = emptyList(),
    val adminLogs: List<AdminLogEntity> = emptyList(),
    val favoriteSalonIds: Set<Long> = emptySet(),
    val notificationPrefs: NotificationPrefsEntity? = null,
    val barberTab: Int = 0,
    val customerTab: Int = 0,
    val bookingRequest: BookingRequest? = null,
    val activeReceipt: PaymentEntity? = null,
    val snackbarMessage: String? = null,
    val authError: String? = null,
    val otpConfigured: Boolean = OtpAuthClient.isConfigured(),
    val otpSent: Boolean = false,
    val otpChannel: OtpChannel = OtpChannel.PHONE,
    val otpIdentifierPending: String = "",
    val otpResendSeconds: Int = 0,
    val loginLockoutSeconds: Int = 0,
    val verifiedEmailPrefill: String = "",
    val verifiedPhonePrefill: String = ""
) {
    val barberSalon: SalonEntity?
        get() {
            val user = currentUser ?: return null
            return salons.firstOrNull { it.ownerUserId == user.id } ?: salons.firstOrNull()
        }

    val currentCustomerProfile: CustomerProfileEntity?
        get() {
            val user = currentUser ?: return null
            return customers.firstOrNull { it.userId == user.id }
                ?: customers.firstOrNull { it.phone == user.phone }
        }

    val customerHistory: List<HaircutHistoryEntity>
        get() {
            val user = currentUser ?: return emptyList()
            val profileId = currentCustomerProfile?.id
            return history.filter { it.customerUserId == user.id || (profileId != null && it.customerProfileId == profileId) }
                .sortedByDescending { it.haircutEpochDay }
        }

    val customerAppointments: List<AppointmentEntity>
        get() {
            val user = currentUser ?: return emptyList()
            return appointments.filter { it.customerUserId == user.id || it.customerPhone == user.phone }
                .sortedWith(compareByDescending<AppointmentEntity> { it.dateEpochDay }.thenBy { it.startMinuteOfDay })
        }

    val customerUpcomingAppointment: AppointmentEntity?
        get() {
            val today = DateUtils.todayEpochDay()
            return customerAppointments
                .filter {
                    it.dateEpochDay >= today &&
                        it.status in setOf(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS)
                }
                .minWithOrNull(compareBy<AppointmentEntity> { it.dateEpochDay }.thenBy { it.startMinuteOfDay })
        }

    val unreadReminderCount: Int
        get() {
            val user = currentUser ?: return 0
            return if (user.role == UserRole.BARBER) {
                val salonId = barberSalon?.id
                reminders.count { it.salonId == salonId && !it.isRead }
            } else {
                reminders.count { (it.customerUserId == user.id || it.customerPhone == user.phone) && !it.isRead }
            }
        }
}

private data class LocalUiFlags(
    val isReady: Boolean = false,
    val isLoading: Boolean = false,
    val authScreen: AppAuthScreen = AppAuthScreen.SPLASH,
    val barberTab: Int = 0,
    val customerTab: Int = 0,
    val bookingRequest: BookingRequest? = null,
    val activeReceipt: PaymentEntity? = null,
    val snackbarMessage: String? = null,
    val authError: String? = null,
    val otpSent: Boolean = false,
    val otpChannel: OtpChannel = OtpChannel.PHONE,
    val otpIdentifierPending: String = "",
    val otpResendSeconds: Int = 0,
    val loginLockoutSeconds: Int = 0,
    val verifiedEmailPrefill: String = "",
    val verifiedPhonePrefill: String = ""
)

class TrimTrackViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrimTrackDatabase.getInstance(application)
    val repo = TrimTrackRepository(db.dao())
    val waRepo = WhatsAppRepository(db.whatsAppDao())
    private val prefs = SessionPreferences(application)

    private val localFlags = MutableStateFlow(LocalUiFlags())
    private var otpTimerJob: Job? = null
    private var lockoutTimerJob: Job? = null
    private var failedLoginAttempts: Int = 0
    private val _selectedCustomerId = MutableStateFlow<Long?>(null)
    val selectedCustomerId: StateFlow<Long?> = _selectedCustomerId.asStateFlow()

    private val favFlow = MutableStateFlow<List<FavoriteSalonEntity>>(emptyList())
    private val notifPrefsFlow = MutableStateFlow<NotificationPrefsEntity?>(null)

    private val coreDataFlow = combine(
        repo.users,
        repo.salons,
        repo.services,
        repo.customers,
        repo.appointments
    ) { users, salons, services, customers, appointments ->
        CoreData(users, salons, services, customers, appointments)
    }

    private val secondaryDataFlow = combine(
        repo.blockedSlots,
        repo.history,
        repo.reminders,
        repo.payments,
        repo.reviews
    ) { blocked, history, reminders, payments, reviews ->
        SecondaryData(blocked, history, reminders, payments, reviews)
    }

    private val extraDataFlow = combine(
        repo.rewards,
        repo.complaints,
        repo.adminLogs,
        favFlow,
        notifPrefsFlow
    ) { rewards, complaints, logs, favs, nPrefs ->
        ExtraData(rewards, complaints, logs, favs, nPrefs)
    }

    val uiState: StateFlow<TrimTrackUiState> = combine(
        coreDataFlow,
        secondaryDataFlow,
        extraDataFlow,
        prefs.prefsFlow,
        localFlags
    ) { core, sec, extra, session, flags ->
        val currentUser = session.loggedInUserId?.let { id -> core.users.firstOrNull { it.id == id } }
        TrimTrackUiState(
            isReady = flags.isReady,
            isLoading = flags.isLoading,
            authScreen = flags.authScreen,
            session = session,
            currentUser = currentUser,
            users = core.users,
            salons = core.salons,
            services = core.services,
            customers = core.customers,
            appointments = core.appointments,
            blockedSlots = sec.blocked,
            history = sec.history,
            reminders = sec.reminders,
            payments = sec.payments,
            reviews = sec.reviews,
            rewards = extra.rewards,
            complaints = extra.complaints,
            adminLogs = extra.logs,
            favoriteSalonIds = extra.favs.map { it.salonId }.toSet(),
            notificationPrefs = extra.nPrefs,
            barberTab = flags.barberTab,
            customerTab = flags.customerTab,
            bookingRequest = flags.bookingRequest,
            activeReceipt = flags.activeReceipt,
            snackbarMessage = flags.snackbarMessage,
            authError = flags.authError,
            otpConfigured = OtpAuthClient.isConfigured(),
            otpSent = flags.otpSent,
            otpChannel = flags.otpChannel,
            otpIdentifierPending = flags.otpIdentifierPending,
            otpResendSeconds = flags.otpResendSeconds,
            loginLockoutSeconds = flags.loginLockoutSeconds,
            verifiedEmailPrefill = flags.verifiedEmailPrefill,
            verifiedPhonePrefill = flags.verifiedPhonePrefill
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrimTrackUiState()
    )

    init {
        viewModelScope.launch {
            delay(2000) // Animated Grooming Clock splash reveal
            localFlags.value = localFlags.value.copy(isReady = true, authScreen = AppAuthScreen.ONBOARDING)
        }
        viewModelScope.launch {
            prefs.prefsFlow.collect { session ->
                val uid = session.loggedInUserId
                if (uid != null) {
                    launch {
                        repo.observeFavorites(uid).collect { favFlow.value = it }
                    }
                    launch {
                        repo.observeNotificationPrefs(uid).collect { notifPrefsFlow.value = it }
                    }
                } else {
                    favFlow.value = emptyList()
                    notifPrefsFlow.value = null
                }
            }
        }
    }

    // Navigation
    fun setAuthScreen(screen: AppAuthScreen) {
        otpTimerJob?.cancel()
        localFlags.value = localFlags.value.copy(
            authScreen = screen,
            authError = null,
            otpSent = false,
            otpResendSeconds = 0
        )
    }

    fun setBarberTab(tab: Int) {
        localFlags.value = localFlags.value.copy(barberTab = tab)
    }

    fun setCustomerTab(tab: Int) {
        localFlags.value = localFlags.value.copy(customerTab = tab)
    }

    fun openBooking(salonId: Long? = null, serviceId: Long? = null, barberName: String? = null) {
        localFlags.value = localFlags.value.copy(
            bookingRequest = BookingRequest(salonId, serviceId, barberName)
        )
    }

    fun closeBooking() {
        localFlags.value = localFlags.value.copy(bookingRequest = null)
    }

    fun openReceipt(payment: PaymentEntity) {
        localFlags.value = localFlags.value.copy(activeReceipt = payment)
    }

    fun closeReceipt() {
        localFlags.value = localFlags.value.copy(activeReceipt = null)
    }

    fun clearSnackbar() {
        localFlags.value = localFlags.value.copy(snackbarMessage = null)
    }

    fun showMessage(msg: String) {
        localFlags.value = localFlags.value.copy(snackbarMessage = msg)
    }

    // Theme & Language
    fun toggleDarkMode(dark: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(dark) }
    }

    fun toggleLanguage(code: String) {
        viewModelScope.launch { prefs.setLanguage(code) }
    }

    // Auth Actions
    fun loginWithEmail(email: String, password: String) {
        if (localFlags.value.loginLockoutSeconds > 0) {
            localFlags.value = localFlags.value.copy(
                authError = "Too many failed attempts. Try again in ${localFlags.value.loginLockoutSeconds}s."
            )
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = repo.loginWithEmail(email, password)) {
                is RepoResult.Success -> {
                    failedLoginAttempts = 0
                    lockoutTimerJob?.cancel()
                    prefs.setLoggedInUserId(res.data.id)
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        loginLockoutSeconds = 0,
                        barberTab = 0,
                        customerTab = 0,
                        snackbarMessage = "Welcome back, ${res.data.fullName}!"
                    )
                }
                is RepoResult.Error -> {
                    failedLoginAttempts += 1
                    if (failedLoginAttempts >= 5) {
                        startLoginLockout(30)
                        localFlags.value = localFlags.value.copy(
                            isLoading = false,
                            authError = "Too many failed attempts. Sign-in paused for 30s."
                        )
                    } else {
                        localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                    }
                }
            }
        }
    }

    fun loginWithPhonePassword(phone: String, password: String) {
        if (localFlags.value.loginLockoutSeconds > 0) {
            localFlags.value = localFlags.value.copy(
                authError = "Too many failed attempts. Try again in ${localFlags.value.loginLockoutSeconds}s."
            )
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = repo.loginWithPhoneAndPassword(phone, password)) {
                is RepoResult.Success -> {
                    failedLoginAttempts = 0
                    lockoutTimerJob?.cancel()
                    prefs.setLoggedInUserId(res.data.id)
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        loginLockoutSeconds = 0,
                        barberTab = 0,
                        customerTab = 0,
                        snackbarMessage = "Welcome back, ${res.data.fullName}!"
                    )
                }
                is RepoResult.Error -> {
                    failedLoginAttempts += 1
                    if (failedLoginAttempts >= 5) {
                        startLoginLockout(30)
                        localFlags.value = localFlags.value.copy(
                            isLoading = false,
                            authError = "Too many failed attempts. Sign-in paused for 30s."
                        )
                    } else {
                        localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                    }
                }
            }
        }
    }

    private fun startLoginLockout(seconds: Int) {
        lockoutTimerJob?.cancel()
        lockoutTimerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                localFlags.value = localFlags.value.copy(loginLockoutSeconds = remaining)
                delay(1000)
                remaining -= 1
            }
            failedLoginAttempts = 0
            localFlags.value = localFlags.value.copy(loginLockoutSeconds = 0, authError = null)
        }
    }

    private fun startOtpResendTimer(seconds: Int) {
        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            var remaining = seconds.coerceAtLeast(1)
            while (remaining > 0) {
                localFlags.value = localFlags.value.copy(otpResendSeconds = remaining)
                delay(1000)
                remaining -= 1
            }
            localFlags.value = localFlags.value.copy(otpResendSeconds = 0)
        }
    }

    fun resetOtpChallenge() {
        otpTimerJob?.cancel()
        localFlags.value = localFlags.value.copy(
            otpSent = false,
            otpIdentifierPending = "",
            otpResendSeconds = 0,
            authError = null
        )
    }

    fun requestAuthOtp(channel: OtpChannel, identifier: String) {
        val clean = identifier.trim()
        val valid = if (channel == OtpChannel.EMAIL) {
            repo.isValidEmail(clean)
        } else {
            clean.filter { it.isDigit() }.length in 10..15
        }
        if (!valid) {
            localFlags.value = localFlags.value.copy(
                authError = if (channel == OtpChannel.EMAIL) "Enter a valid email address." else "Enter a valid mobile number with country code."
            )
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = OtpAuthClient.requestOtp(channel, clean)) {
                is OtpRequestResult.Sent -> {
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        otpSent = true,
                        otpChannel = channel,
                        otpIdentifierPending = clean,
                        snackbarMessage = if (channel == OtpChannel.EMAIL) "6-digit code sent to your email." else "6-digit code sent via SMS."
                    )
                    startOtpResendTimer(res.resendAfterSeconds)
                }
                is OtpRequestResult.NotConfigured -> {
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        otpSent = false,
                        authError = res.message
                    )
                }
                is OtpRequestResult.Error -> {
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        authError = res.message
                    )
                }
            }
        }
    }

    fun verifyAuthOtp(channel: OtpChannel, identifier: String, code: String) {
        val cleanCode = code.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            localFlags.value = localFlags.value.copy(authError = "Enter the 6-digit verification code.")
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = OtpAuthClient.verifyOtp(channel, identifier.trim(), cleanCode)) {
                is OtpVerifyResult.Verified -> {
                    otpTimerJob?.cancel()
                    val loginRes = if (channel == OtpChannel.EMAIL) {
                        repo.loginWithVerifiedEmail(res.identifier)
                    } else {
                        repo.loginWithPhone(res.identifier)
                    }
                    when (loginRes) {
                        is RepoResult.Success -> {
                            prefs.setLoggedInUserId(loginRes.data.id)
                            localFlags.value = localFlags.value.copy(
                                isLoading = false,
                                otpSent = false,
                                otpResendSeconds = 0,
                                otpIdentifierPending = "",
                                barberTab = 0,
                                customerTab = 0,
                                snackbarMessage = "Verified! Welcome back, ${loginRes.data.fullName}."
                            )
                        }
                        is RepoResult.Error -> {
                            localFlags.value = localFlags.value.copy(
                                isLoading = false,
                                otpSent = false,
                                otpResendSeconds = 0,
                                authScreen = AppAuthScreen.REGISTER_ROLE,
                                verifiedEmailPrefill = if (channel == OtpChannel.EMAIL) res.identifier else "",
                                verifiedPhonePrefill = if (channel == OtpChannel.PHONE) res.identifier.filter { it.isDigit() }.takeLast(10) else "",
                                snackbarMessage = "Verified! Choose your role to finish creating your account."
                            )
                        }
                    }
                }
                is OtpVerifyResult.NotConfigured -> {
                    localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                }
                is OtpVerifyResult.Error -> {
                    localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                }
            }
        }
    }

    fun registerCustomer(
        fullName: String,
        phone: String,
        email: String,
        password: String,
        location: String,
        frequencyDays: Int,
        preferredSalonId: Long?,
        avatarUri: String?
    ) {
        if (fullName.isBlank() || phone.filter { it.isDigit() }.length < 10 || !repo.isValidEmail(email) || password.length < 8) {
            localFlags.value = localFlags.value.copy(authError = "Enter your name, 10-digit phone, valid email, and a password of at least 8 characters.")
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = repo.registerCustomer(fullName, phone, email, password, location, frequencyDays, preferredSalonId, avatarUri)) {
                is RepoResult.Success -> {
                    prefs.setLoggedInUserId(res.data.id)
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        customerTab = 0,
                        snackbarMessage = "Account created! +50 Welcome Points awarded."
                    )
                }
                is RepoResult.Error -> {
                    localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                }
            }
        }
    }

    fun registerBarber(
        fullName: String,
        salonName: String,
        phone: String,
        email: String,
        password: String,
        address: String,
        openingHours: String,
        logoUri: String?,
        serviceName: String,
        servicePrice: Int
    ) {
        if (fullName.isBlank() || salonName.isBlank() || phone.filter { it.isDigit() }.length < 10 || !repo.isValidEmail(email) || password.length < 8) {
            localFlags.value = localFlags.value.copy(authError = "Enter owner name, salon name, 10-digit phone, valid email, and a password of at least 8 characters.")
            return
        }
        viewModelScope.launch {
            localFlags.value = localFlags.value.copy(isLoading = true, authError = null)
            when (val res = repo.registerBarber(fullName, salonName, phone, email, password, address, openingHours, logoUri, serviceName, servicePrice)) {
                is RepoResult.Success -> {
                    prefs.setLoggedInUserId(res.data.id)
                    localFlags.value = localFlags.value.copy(
                        isLoading = false,
                        barberTab = 0,
                        snackbarMessage = "Salon '$salonName' launched on TrimTrack!"
                    )
                }
                is RepoResult.Error -> {
                    localFlags.value = localFlags.value.copy(isLoading = false, authError = res.message)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.setLoggedInUserId(null)
            localFlags.value = localFlags.value.copy(
                authScreen = AppAuthScreen.WELCOME,
                barberTab = 0,
                customerTab = 0,
                bookingRequest = null,
                activeReceipt = null,
                snackbarMessage = "Signed out securely."
            )
        }
    }

    fun deleteMyAccount() {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val deletedSalonId = repo.deleteAccountAndData(user)
            waRepo.deleteDataForPhone(user.phone)
            if (deletedSalonId != null) {
                waRepo.deleteDataForSalon(deletedSalonId)
            }
            prefs.setLoggedInUserId(null)
            localFlags.value = localFlags.value.copy(
                authScreen = AppAuthScreen.WELCOME,
                barberTab = 0,
                customerTab = 0,
                bookingRequest = null,
                activeReceipt = null,
                snackbarMessage = "Your account and all personal data have been permanently deleted."
            )
        }
    }

    // Domain Actions
    fun addCustomer(
        name: String,
        phone: String,
        preferredStyle: String,
        preferredBarber: String,
        frequencyDays: Int,
        notes: String,
        stylePhotoUri: String? = null
    ) {
        val salon = uiState.value.barberSalon ?: return
        viewModelScope.launch {
            when (val res = repo.addOrUpdateCustomer(salon.id, name, phone, preferredStyle, preferredBarber, frequencyDays, notes, stylePhotoUri)) {
                is RepoResult.Success -> showMessage("Customer '$name' added.")
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun updateCustomer(profile: CustomerProfileEntity) {
        viewModelScope.launch {
            repo.updateCustomerProfile(profile)
            showMessage("Customer profile updated.")
        }
    }

    fun linkWalkInByPhone(phone: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            val count = repo.linkWalkInProfilesForUser(user.id, phone)
            if (count > 0) showMessage("Linked $count walk-in visit profile(s) to your account!")
            else showMessage("No unlinked walk-in history found for this number.")
        }
    }

    fun updateHaircutFrequency(days: Int) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repo.updateUserFrequency(user.id, days)
            val profile = uiState.value.currentCustomerProfile
            val salonId = profile?.salonId ?: user.preferredSalonId
            val salon = uiState.value.salons.firstOrNull { it.id == salonId }
            val lastCut = profile?.lastHaircutEpochDay
            if (profile != null && salon != null && lastCut != null) {
                waRepo.cancelPendingHaircutRemindersForBooking(salon.id, profile.phone)
                waRepo.scheduleHaircutRemindersForCustomer(salon, profile.copy(frequencyDays = days), lastCut)
            }
            showMessage("Haircut cycle updated to every $days days.")
        }
    }

    fun updateCustomerStylePhoto(uri: String) {
        val profile = uiState.value.currentCustomerProfile ?: return
        viewModelScope.launch {
            repo.updateCustomerProfile(profile.copy(stylePhotoUri = uri))
            showMessage("Style reference photo saved for your next visit.")
        }
    }

    suspend fun checkSlotAvailable(
        salonId: Long,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        durationMin: Int
    ): Boolean = repo.isSlotAvailable(salonId, barberName, dateEpochDay, startMin, durationMin)

    fun bookAppointment(
        salon: SalonEntity,
        service: ServiceEntity,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        paymentMethod: String,
        advancePaidInr: Int = 0,
        customerNameOverride: String? = null,
        customerPhoneOverride: String? = null,
        isWalkIn: Boolean = false,
        notes: String = "",
        stylePhotoUri: String? = null,
        onSuccess: (AppointmentEntity) -> Unit = {}
    ) {
        val user = uiState.value.currentUser
        val cName = customerNameOverride ?: user?.fullName ?: "Guest"
        val cPhone = customerPhoneOverride ?: user?.phone ?: ""
        val cUserId = if (customerNameOverride == null && user?.role == UserRole.CUSTOMER) user.id else null
        val cProfileId = if (cUserId != null) uiState.value.currentCustomerProfile?.id else null

        viewModelScope.launch {
            when (
                val res = repo.bookAppointment(
                    salon = salon,
                    service = service,
                    barberName = barberName,
                    dateEpochDay = dateEpochDay,
                    startMin = startMin,
                    customerUserId = cUserId,
                    customerProfileId = cProfileId,
                    customerName = cName,
                    customerPhone = cPhone,
                    paymentMethod = paymentMethod,
                    advancePaidInr = advancePaidInr,
                    isWalkIn = isWalkIn,
                    notes = notes,
                    stylePhotoUri = stylePhotoUri
                )
            ) {
                is RepoResult.Success -> {
                    val appt = res.data
                    waRepo.cancelPendingHaircutRemindersForBooking(salon.id, appt.customerPhone)
                    waRepo.enqueueAppointmentEvent(
                        salon = salon,
                        appointment = appt,
                        triggerEvent = "APPOINTMENT_CONFIRMED",
                        bodyText = "Hi ${appt.customerName.split(" ").first()}! Your appointment at ${salon.name} is confirmed.\n\nService: ${appt.serviceName}\nDate: ${DateUtils.formatDate(appt.dateEpochDay, "d MMMM")}\nTime: ${DateUtils.formatTime(appt.startMinuteOfDay)}\nBarber: ${appt.barberName}\nTotal: ${DateUtils.formatInr(appt.servicePriceInr)}",
                        templateName = "appointment_confirmed"
                    )
                    showMessage("Booking confirmed! ID: ${appt.bookingCode}")
                    onSuccess(appt)
                }
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    fun updateAppointmentStatus(appointment: AppointmentEntity, newStatus: String) {
        viewModelScope.launch {
            repo.updateAppointmentStatus(appointment, newStatus)
            val salon = uiState.value.salons.firstOrNull { it.id == appointment.salonId }
            if (salon != null) {
                when (newStatus) {
                    AppointmentStatus.IN_PROGRESS -> waRepo.enqueueAppointmentEvent(
                        salon = salon,
                        appointment = appointment,
                        triggerEvent = "TURN_APPROACHING",
                        bodyText = "Hi ${appointment.customerName.split(" ").first()}, it's your turn with ${appointment.barberName} at ${salon.name} for ${appointment.serviceName}.",
                        templateName = "appointment_confirmed"
                    )
                    AppointmentStatus.COMPLETED -> {
                        waRepo.enqueueAppointmentEvent(
                            salon = salon,
                            appointment = appointment,
                            triggerEvent = "APPOINTMENT_COMPLETED_RECEIPT",
                            bodyText = "Thank you for visiting ${salon.name}, ${appointment.customerName.split(" ").first()}! ${appointment.serviceName} (${DateUtils.formatInr(appointment.servicePriceInr)}) is complete. Please share your feedback on TrimTrack.",
                            templateName = "appointment_completed_receipt"
                        )
                        val profile = uiState.value.customers.firstOrNull {
                            it.id == appointment.customerProfileId || (it.salonId == salon.id && it.phone == appointment.customerPhone)
                        }
                        if (profile != null) {
                            waRepo.scheduleHaircutRemindersForCustomer(salon, profile, DateUtils.todayEpochDay())
                        }
                    }
                    AppointmentStatus.CANCELLED -> waRepo.enqueueAppointmentEvent(
                        salon = salon,
                        appointment = appointment,
                        triggerEvent = "APPOINTMENT_CANCELLED",
                        bodyText = "Your appointment (${appointment.bookingCode}) at ${salon.name} has been cancelled. You can rebook anytime on TrimTrack.",
                        templateName = "appointment_confirmed"
                    )
                }
            }
            val label = when (newStatus) {
                AppointmentStatus.COMPLETED -> "Marked completed! Haircut history, receipt & next cut date updated."
                AppointmentStatus.IN_PROGRESS -> "Moved to chair. Customer notified!"
                AppointmentStatus.CANCELLED -> "Appointment cancelled. Reminders resumed."
                else -> "Status updated to $newStatus."
            }
            showMessage(label)
        }
    }

    fun sendManualReminder(customer: CustomerProfileEntity, title: String, message: String, channel: String = ReminderChannel.WHATSAPP) {
        val salon = uiState.value.barberSalon ?: return
        viewModelScope.launch {
            repo.sendManualReminder(salon.id, customer, title, message, channel)
            showMessage("Simulated $channel reminder sent to ${customer.name}!")
        }
    }

    fun markReminderRead(id: Long) {
        viewModelScope.launch { repo.markReminderRead(id) }
    }

    fun markAllRemindersRead() {
        val uid = uiState.value.currentUser?.id ?: return
        viewModelScope.launch { repo.markAllRemindersRead(uid) }
    }

    fun blockTimeSlot(barberName: String, dateEpochDay: Long, startMin: Int, endMin: Int, reason: String) {
        val salon = uiState.value.barberSalon ?: return
        viewModelScope.launch {
            repo.blockTimeSlot(salon.id, barberName, dateEpochDay, startMin, endMin, reason)
            showMessage("Time slot blocked for $barberName.")
        }
    }

    fun deleteBlockedSlot(id: Long) {
        viewModelScope.launch {
            repo.deleteBlockedSlot(id)
            showMessage("Blocked slot removed.")
        }
    }

    fun saveService(service: ServiceEntity) {
        viewModelScope.launch {
            repo.saveService(service)
            showMessage("Service '${service.name}' saved.")
        }
    }

    fun deleteService(serviceId: Long) {
        viewModelScope.launch {
            repo.deleteService(serviceId)
            showMessage("Service removed.")
        }
    }

    fun updateSalon(salon: SalonEntity) {
        viewModelScope.launch {
            repo.updateSalon(salon)
            showMessage("Salon profile updated.")
        }
    }

    fun toggleFavorite(salonId: Long) {
        val user = uiState.value.currentUser ?: return
        val isFav = uiState.value.favoriteSalonIds.contains(salonId)
        viewModelScope.launch {
            repo.toggleFavorite(user.id, salonId, isFav)
            showMessage(if (isFav) "Removed from favourites." else "Saved to favourites!")
        }
    }

    fun submitReview(appointment: AppointmentEntity, rating: Int, comment: String) {
        val user = uiState.value.currentUser ?: return
        viewModelScope.launch {
            repo.submitReview(
                salonId = appointment.salonId,
                appointmentId = appointment.id,
                customerUserId = user.id,
                customerName = user.fullName,
                barberName = appointment.barberName,
                rating = rating,
                comment = comment
            )
            showMessage("Verified review published! Thank you.")
        }
    }

    fun replyToReview(review: ReviewEntity, reply: String) {
        viewModelScope.launch {
            repo.replyToReview(review, reply)
            showMessage("Reply posted to review.")
        }
    }

    fun updateNotificationPrefs(prefsEntity: NotificationPrefsEntity) {
        viewModelScope.launch {
            repo.updateNotificationPrefs(prefsEntity)
            showMessage("Notification preferences saved.")
        }
    }

    fun redeemReward(offer: RewardOfferEntity) {
        val profile = uiState.value.currentCustomerProfile ?: return
        viewModelScope.launch {
            when (val res = repo.redeemReward(profile, offer)) {
                is RepoResult.Success -> showMessage("Redeemed '${offer.title}'! Show code at checkout.")
                is RepoResult.Error -> showMessage(res.message)
            }
        }
    }

    // Admin actions
    fun toggleSalonVerified(salon: SalonEntity) {
        val admin = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.toggleSalonVerified(salon, admin)
            showMessage("${salon.name} verification updated.")
        }
    }

    fun toggleUserSuspended(user: UserEntity) {
        val admin = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.toggleUserSuspended(user, admin)
            showMessage("${user.fullName} status updated.")
        }
    }

    fun updateSalonPlan(salon: SalonEntity, plan: String) {
        val admin = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.updateSalonPlan(salon, plan, admin)
            showMessage("${salon.name} switched to $plan.")
        }
    }

    fun resolveComplaint(complaint: ComplaintEntity) {
        val admin = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.resolveComplaint(complaint, admin)
            showMessage("Complaint status updated.")
        }
    }

    fun removeReportedReview(reviewId: Long) {
        val admin = uiState.value.currentUser?.fullName ?: "Admin"
        viewModelScope.launch {
            repo.removeReview(reviewId, admin)
            showMessage("Reported review removed.")
        }
    }
}

private data class CoreData(
    val users: List<UserEntity>,
    val salons: List<SalonEntity>,
    val services: List<ServiceEntity>,
    val customers: List<CustomerProfileEntity>,
    val appointments: List<AppointmentEntity>
)

private data class SecondaryData(
    val blocked: List<BlockedSlotEntity>,
    val history: List<HaircutHistoryEntity>,
    val reminders: List<ReminderEntity>,
    val payments: List<PaymentEntity>,
    val reviews: List<ReviewEntity>
)

private data class ExtraData(
    val rewards: List<RewardOfferEntity>,
    val complaints: List<ComplaintEntity>,
    val logs: List<AdminLogEntity>,
    val favs: List<FavoriteSalonEntity>,
    val nPrefs: NotificationPrefsEntity?
)
