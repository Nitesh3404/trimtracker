package com.example.data.repository

import com.example.data.db.TrimTrackDao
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
import com.example.data.model.PaymentMethod
import com.example.data.model.ReminderChannel
import com.example.data.model.ReminderEntity
import com.example.data.model.ReminderTrigger
import com.example.data.model.ReviewEntity
import com.example.data.model.RewardOfferEntity
import com.example.data.model.SalonEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.roundToInt

sealed class RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>()
    data class Error(val message: String) : RepoResult<Nothing>()
}

class TrimTrackRepository(private val dao: TrimTrackDao) {

    val users: Flow<List<UserEntity>> = dao.observeAllUsers()
    val salons: Flow<List<SalonEntity>> = dao.observeSalons()
    val services: Flow<List<ServiceEntity>> = dao.observeAllServices()
    val customers: Flow<List<CustomerProfileEntity>> = dao.observeAllCustomers()
    val appointments: Flow<List<AppointmentEntity>> = dao.observeAllAppointments()
    val blockedSlots: Flow<List<BlockedSlotEntity>> = dao.observeAllBlockedSlots()
    val history: Flow<List<HaircutHistoryEntity>> = dao.observeAllHistory()
    val reminders: Flow<List<ReminderEntity>> = dao.observeAllReminders()
    val payments: Flow<List<PaymentEntity>> = dao.observeAllPayments()
    val reviews: Flow<List<ReviewEntity>> = dao.observeAllReviews()
    val rewards: Flow<List<RewardOfferEntity>> = dao.observeAllRewards()
    val complaints: Flow<List<ComplaintEntity>> = dao.observeComplaints()
    val adminLogs: Flow<List<AdminLogEntity>> = dao.observeAdminLogs()

    fun observeNotificationPrefs(userId: Long): Flow<NotificationPrefsEntity?> =
        dao.observeNotificationPrefs(userId)

    fun observeFavorites(userId: Long): Flow<List<FavoriteSalonEntity>> =
        dao.observeFavoriteSalons(userId)

    suspend fun getUserById(id: Long): UserEntity? = dao.getUserById(id)

    private val secureRandom = SecureRandom()
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private fun hashPassword(raw: String): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val iterations = 120_000
        val derived = pbkdf2(raw, salt, iterations)
        val enc = Base64.getEncoder()
        return "pbkdf2:$iterations:${enc.encodeToString(salt)}:${enc.encodeToString(derived)}"
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun legacySha256(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("trimtrack:$raw".toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun verifyPassword(raw: String, stored: String): Pair<Boolean, Boolean> {
        if (stored.startsWith("pbkdf2:")) {
            val parts = stored.split(":")
            if (parts.size != 4) return false to false
            val iterations = parts[1].toIntOrNull() ?: return false to false
            val dec = Base64.getDecoder()
            val salt = runCatching { dec.decode(parts[2]) }.getOrNull() ?: return false to false
            val expected = runCatching { dec.decode(parts[3]) }.getOrNull() ?: return false to false
            val actual = pbkdf2(raw, salt, iterations)
            return MessageDigest.isEqual(actual, expected) to false
        }
        val legacyExpected = legacySha256(raw).toByteArray(Charsets.UTF_8)
        val storedBytes = stored.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(legacyExpected, storedBytes) to true
    }

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    // Auth
    suspend fun loginWithEmail(email: String, password: String): RepoResult<UserEntity> {
        val cleanEmail = email.trim()
        if (!isValidEmail(cleanEmail)) return RepoResult.Error("Enter a valid email address.")
        val user = dao.getUserByEmail(cleanEmail) ?: return RepoResult.Error("Invalid email or password.")
        if (user.isSuspended) return RepoResult.Error("This account has been suspended by admin.")
        val (valid, needsUpgrade) = verifyPassword(password, user.passwordHash)
        if (!valid) return RepoResult.Error("Invalid email or password.")
        if (needsUpgrade) {
            dao.updateUser(user.copy(passwordHash = hashPassword(password)))
        }
        return RepoResult.Success(user)
    }

    suspend fun loginWithPhone(phone: String): RepoResult<UserEntity> {
        val clean = normalizePhone(phone)
        val user = dao.getUserByPhone(clean) ?: return RepoResult.Error("No account registered with +91 $clean.")
        if (user.isSuspended) return RepoResult.Error("This account has been suspended by admin.")
        return RepoResult.Success(user)
    }

    suspend fun loginWithVerifiedEmail(email: String): RepoResult<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail) ?: return RepoResult.Error("No account registered with $cleanEmail.")
        if (user.isSuspended) return RepoResult.Error("This account has been suspended by admin.")
        return RepoResult.Success(user)
    }

    suspend fun loginWithPhoneAndPassword(phone: String, password: String): RepoResult<UserEntity> {
        val clean = normalizePhone(phone)
        if (clean.length < 10) return RepoResult.Error("Enter a valid 10-digit mobile number.")
        val user = dao.getUserByPhone(clean) ?: return RepoResult.Error("Invalid phone number or password.")
        if (user.isSuspended) return RepoResult.Error("This account has been suspended by admin.")
        val (valid, needsUpgrade) = verifyPassword(password, user.passwordHash)
        if (!valid) return RepoResult.Error("Invalid phone number or password.")
        if (needsUpgrade) {
            dao.updateUser(user.copy(passwordHash = hashPassword(password)))
        }
        return RepoResult.Success(user)
    }

    suspend fun registerCustomer(
        fullName: String,
        phone: String,
        email: String,
        password: String,
        location: String,
        frequencyDays: Int,
        preferredSalonId: Long?,
        avatarUri: String?
    ): RepoResult<UserEntity> {
        val cleanPhone = normalizePhone(phone)
        if (dao.getUserByEmail(email.trim()) != null) return RepoResult.Error("Email is already registered.")
        if (dao.getUserByPhone(cleanPhone) != null) return RepoResult.Error("Mobile number is already registered.")
        val userId = dao.insertUser(
            UserEntity(
                fullName = fullName.trim(),
                email = email.trim(),
                phone = cleanPhone,
                passwordHash = hashPassword(password),
                role = UserRole.CUSTOMER,
                location = location.trim(),
                preferredFrequencyDays = frequencyDays,
                preferredSalonId = preferredSalonId,
                avatarUri = avatarUri
            )
        )
        dao.upsertNotificationPrefs(NotificationPrefsEntity(userId = userId))
        // Auto-link any existing unlinked walk-in profiles with matching phone!
        linkWalkInProfilesForUser(userId, cleanPhone)
        val targetSalon = preferredSalonId
        if (targetSalon != null && dao.getSalonById(targetSalon) != null) {
            val existingProfile = dao.getCustomerByPhoneAndSalon(cleanPhone, targetSalon)
            if (existingProfile == null) {
                dao.insertCustomer(
                    CustomerProfileEntity(
                        userId = userId,
                        salonId = targetSalon,
                        name = fullName.trim(),
                        phone = cleanPhone,
                        frequencyDays = frequencyDays,
                        totalVisits = 0,
                        loyaltyPoints = 50, // Welcome bonus
                        isLinked = true
                    )
                )
            }
        }
        return RepoResult.Success(dao.getUserById(userId)!!)
    }

    suspend fun registerBarber(
        fullName: String,
        salonName: String,
        phone: String,
        email: String,
        password: String,
        address: String,
        openingHours: String,
        logoUri: String?,
        starterServiceName: String,
        starterServicePrice: Int
    ): RepoResult<UserEntity> {
        val cleanPhone = normalizePhone(phone)
        if (dao.getUserByEmail(email.trim()) != null) return RepoResult.Error("Email is already registered.")
        if (dao.getUserByPhone(cleanPhone) != null) return RepoResult.Error("Mobile number is already registered.")
        val userId = dao.insertUser(
            UserEntity(
                fullName = fullName.trim(),
                email = email.trim(),
                phone = cleanPhone,
                passwordHash = hashPassword(password),
                role = UserRole.BARBER,
                location = address.trim(),
                avatarUri = logoUri
            )
        )
        val salonId = dao.insertSalon(
            SalonEntity(
                ownerUserId = userId,
                name = salonName.trim(),
                tagline = "Smart grooming powered by TrimTrack",
                address = address.trim(),
                area = address.split(",").firstOrNull()?.trim().orEmpty(),
                distanceKm = 0.0,
                openingHours = openingHours.trim(),
                rating = 0.0,
                reviewCount = 0,
                isVerified = false,
                imageKey = "hero",
                logoUri = logoUri,
                barberNamesCsv = fullName.trim()
            )
        )
        if (starterServiceName.isNotBlank() && starterServicePrice > 0) {
            dao.insertService(
                ServiceEntity(
                    salonId = salonId,
                    name = starterServiceName.trim(),
                    description = "Signature salon service.",
                    priceInr = starterServicePrice,
                    durationMinutes = 35,
                    category = "Haircut",
                    imageKey = "fade"
                )
            )
        }
        dao.upsertNotificationPrefs(NotificationPrefsEntity(userId = userId))
        return RepoResult.Success(dao.getUserById(userId)!!)
    }

    suspend fun linkWalkInProfilesForUser(userId: Long, phone: String): Int {
        val clean = normalizePhone(phone)
        val unlinked = dao.getUnlinkedProfilesByPhone(clean)
        unlinked.forEach { profile ->
            dao.updateCustomer(profile.copy(userId = userId, isLinked = true))
        }
        return unlinked.size
    }

    // Customer management (prevents duplicates per phone + salon)
    suspend fun addOrUpdateCustomer(
        salonId: Long,
        name: String,
        phone: String,
        preferredStyle: String,
        preferredBarber: String,
        frequencyDays: Int,
        notes: String,
        stylePhotoUri: String? = null
    ): RepoResult<Long> {
        val cleanPhone = normalizePhone(phone)
        if (cleanPhone.length < 10) return RepoResult.Error("Enter a valid 10-digit mobile number.")
        val duplicate = dao.getCustomerByPhoneAndSalon(cleanPhone, salonId)
        if (duplicate != null) return RepoResult.Error("Customer with +91 $cleanPhone already exists in your salon.")
        val existingUser = dao.getUserByPhone(cleanPhone)
        val id = dao.insertCustomer(
            CustomerProfileEntity(
                userId = existingUser?.id,
                salonId = salonId,
                name = name.trim(),
                phone = cleanPhone,
                preferredStyle = preferredStyle.trim(),
                preferredBarber = preferredBarber.trim(),
                frequencyDays = frequencyDays.coerceIn(7, 90),
                notes = notes.trim(),
                stylePhotoUri = stylePhotoUri,
                isLinked = existingUser != null
            )
        )
        return RepoResult.Success(id)
    }

    suspend fun updateCustomerProfile(profile: CustomerProfileEntity) {
        dao.updateCustomer(profile)
    }

    suspend fun updateUserFrequency(userId: Long, frequencyDays: Int) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(preferredFrequencyDays = frequencyDays.coerceIn(7, 90)))
        val profile = dao.getCustomerByUserId(userId)
        if (profile != null) {
            dao.updateCustomer(profile.copy(frequencyDays = frequencyDays.coerceIn(7, 90)))
        }
    }

    // Conflict-free Booking
    suspend fun isSlotAvailable(
        salonId: Long,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        durationMin: Int
    ): Boolean {
        val endMin = startMin + durationMin
        val apptConflicts = dao.countOverlappingAppointments(salonId, barberName, dateEpochDay, startMin, endMin)
        val blockedConflicts = dao.countOverlappingBlockedSlots(salonId, barberName, dateEpochDay, startMin, endMin)
        return apptConflicts == 0 && blockedConflicts == 0
    }

    suspend fun bookAppointment(
        salon: SalonEntity,
        service: ServiceEntity,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        customerUserId: Long?,
        customerProfileId: Long?,
        customerName: String,
        customerPhone: String,
        paymentMethod: String,
        advancePaidInr: Int = 0,
        isWalkIn: Boolean = false,
        notes: String = "",
        stylePhotoUri: String? = null
    ): RepoResult<AppointmentEntity> {
        val endMin = startMin + service.durationMinutes
        val cleanPhone = normalizePhone(customerPhone)
        val available = isSlotAvailable(salon.id, barberName, dateEpochDay, startMin, service.durationMinutes)
        if (!available) {
            return RepoResult.Error("This slot overlaps an existing booking or blocked period for $barberName. Please pick another time.")
        }

        // Ensure customer profile exists for salon
        val profileId = customerProfileId ?: run {
            val found = dao.getCustomerByPhoneAndSalon(cleanPhone, salon.id)
            found?.id ?: dao.insertCustomer(
                CustomerProfileEntity(
                    userId = customerUserId,
                    salonId = salon.id,
                    name = customerName.trim(),
                    phone = cleanPhone,
                    preferredBarber = barberName,
                    isLinked = customerUserId != null
                )
            )
        }

        val bookingCode = "TT-${(1000..9999).random()}"
        val paymentStatus = when {
            paymentMethod == PaymentMethod.PAY_AT_SALON || paymentMethod == PaymentMethod.CASH -> "PENDING"
            advancePaidInr in 1 until service.priceInr -> "ADVANCE"
            else -> "PAID"
        }

        val appointment = AppointmentEntity(
            bookingCode = bookingCode,
            salonId = salon.id,
            salonName = salon.name,
            customerUserId = customerUserId,
            customerProfileId = profileId,
            customerName = customerName.trim(),
            customerPhone = cleanPhone,
            serviceId = service.id,
            serviceName = service.name,
            servicePriceInr = service.priceInr,
            serviceDurationMin = service.durationMinutes,
            barberName = barberName,
            dateEpochDay = dateEpochDay,
            startMinuteOfDay = startMin,
            endMinuteOfDay = endMin,
            status = if (isWalkIn) AppointmentStatus.CONFIRMED else AppointmentStatus.CONFIRMED,
            paymentMethod = paymentMethod,
            paymentStatus = paymentStatus,
            advancePaidInr = advancePaidInr,
            isWalkIn = isWalkIn,
            queuePosition = if (dateEpochDay == DateUtils.todayEpochDay()) 2 else 0,
            estimatedWaitMin = if (dateEpochDay == DateUtils.todayEpochDay()) 15 else 0,
            notes = notes.trim(),
            stylePhotoUri = stylePhotoUri
        )
        val apptId = dao.insertAppointment(appointment)

        if (paymentStatus != "PENDING") {
            val amount = if (paymentStatus == "ADVANCE") advancePaidInr else service.priceInr
            dao.insertPayment(
                PaymentEntity(
                    receiptCode = "RCP-${(1000..9999).random()}",
                    appointmentId = apptId,
                    salonId = salon.id,
                    salonName = salon.name,
                    customerProfileId = profileId,
                    customerUserId = customerUserId,
                    customerName = customerName.trim(),
                    serviceName = service.name,
                    amountInr = amount,
                    method = paymentMethod,
                    status = paymentStatus,
                    isSimulated = true
                )
            )
        }

        dao.insertReminder(
            ReminderEntity(
                salonId = salon.id,
                customerProfileId = profileId,
                customerUserId = customerUserId,
                customerName = customerName.trim(),
                customerPhone = cleanPhone,
                title = "Booking Confirmed ($bookingCode)",
                message = "${service.name} with $barberName at ${salon.name} on ${DateUtils.formatShortDate(dateEpochDay)} at ${DateUtils.formatTime(startMin)}.",
                channel = ReminderChannel.IN_APP,
                triggerType = ReminderTrigger.BOOKING_CONFIRM,
                isSimulated = true,
                bookingActionSalonId = salon.id
            )
        )

        return RepoResult.Success(appointment.copy(id = apptId))
    }

    suspend fun updateAppointmentStatus(appointment: AppointmentEntity, newStatus: String) {
        val today = DateUtils.todayEpochDay()
        dao.updateAppointment(
            appointment.copy(
                status = newStatus,
                paymentStatus = if (newStatus == AppointmentStatus.COMPLETED) "PAID" else appointment.paymentStatus,
                queuePosition = if (newStatus == AppointmentStatus.IN_PROGRESS) 1 else if (newStatus == AppointmentStatus.COMPLETED || newStatus == AppointmentStatus.CANCELLED) 0 else appointment.queuePosition,
                estimatedWaitMin = if (newStatus == AppointmentStatus.IN_PROGRESS) 0 else appointment.estimatedWaitMin
            )
        )

        if (newStatus == AppointmentStatus.IN_PROGRESS) {
            dao.insertReminder(
                ReminderEntity(
                    salonId = appointment.salonId,
                    customerProfileId = appointment.customerProfileId,
                    customerUserId = appointment.customerUserId,
                    customerName = appointment.customerName,
                    customerPhone = appointment.customerPhone,
                    title = "You're in the chair!",
                    message = "${appointment.barberName} has started your ${appointment.serviceName} at ${appointment.salonName}.",
                    channel = ReminderChannel.PUSH,
                    triggerType = ReminderTrigger.QUEUE_NEXT,
                    isSimulated = true
                )
            )
        }

        if (newStatus == AppointmentStatus.COMPLETED) {
            val profile = appointment.customerProfileId?.let { dao.getCustomerById(it) }
                ?: dao.getCustomerByPhoneAndSalon(appointment.customerPhone, appointment.salonId)
            val freq = profile?.frequencyDays ?: 30
            val nextCutDay = DateUtils.nextRecommendedEpochDay(today, freq)
            val receiptCode = "RCP-${(1000..9999).random()}"

            if (profile != null) {
                dao.updateCustomer(
                    profile.copy(
                        lastHaircutEpochDay = today,
                        totalVisits = profile.totalVisits + 1,
                        totalSpentInr = profile.totalSpentInr + appointment.servicePriceInr,
                        loyaltyPoints = profile.loyaltyPoints + 50
                    )
                )
                dao.insertHistory(
                    HaircutHistoryEntity(
                        customerProfileId = profile.id,
                        customerUserId = appointment.customerUserId ?: profile.userId,
                        salonId = appointment.salonId,
                        salonName = appointment.salonName,
                        barberName = appointment.barberName,
                        serviceName = appointment.serviceName,
                        amountPaidInr = appointment.servicePriceInr,
                        haircutEpochDay = today,
                        nextRecommendedEpochDay = nextCutDay,
                        styleNote = appointment.notes.ifBlank { profile.preferredStyle },
                        stylePhotoUri = appointment.stylePhotoUri ?: profile.stylePhotoUri,
                        imageKey = if (appointment.serviceName.contains("Beard", true)) "beard" else "fade",
                        paymentMethod = appointment.paymentMethod,
                        receiptCode = receiptCode
                    )
                )
            }

            if (appointment.paymentStatus != "PAID") {
                dao.insertPayment(
                    PaymentEntity(
                        receiptCode = receiptCode,
                        appointmentId = appointment.id,
                        salonId = appointment.salonId,
                        salonName = appointment.salonName,
                        customerProfileId = appointment.customerProfileId,
                        customerUserId = appointment.customerUserId,
                        customerName = appointment.customerName,
                        serviceName = appointment.serviceName,
                        amountInr = appointment.servicePriceInr,
                        method = appointment.paymentMethod,
                        status = "PAID",
                        isSimulated = true
                    )
                )
            }

            dao.insertReminder(
                ReminderEntity(
                    salonId = appointment.salonId,
                    customerProfileId = appointment.customerProfileId,
                    customerUserId = appointment.customerUserId,
                    customerName = appointment.customerName,
                    customerPhone = appointment.customerPhone,
                    title = "Fresh Cut Complete! +50 Points",
                    message = "Receipt $receiptCode (${DateUtils.formatInr(appointment.servicePriceInr)}). Next recommended haircut: ${DateUtils.formatDate(nextCutDay)}.",
                    channel = ReminderChannel.IN_APP,
                    triggerType = ReminderTrigger.MANUAL,
                    isSimulated = true,
                    bookingActionSalonId = appointment.salonId
                )
            )
        }

        if (newStatus == AppointmentStatus.CANCELLED) {
            dao.insertReminder(
                ReminderEntity(
                    salonId = appointment.salonId,
                    customerProfileId = appointment.customerProfileId,
                    customerUserId = appointment.customerUserId,
                    customerName = appointment.customerName,
                    customerPhone = appointment.customerPhone,
                    title = "Appointment Cancelled",
                    message = "Your slot (${appointment.bookingCode}) was cancelled. Haircut reminders have resumed so you never miss a fresh cut.",
                    channel = ReminderChannel.IN_APP,
                    triggerType = ReminderTrigger.MANUAL,
                    isSimulated = true,
                    bookingActionSalonId = appointment.salonId
                )
            )
        }
    }

    suspend fun sendManualReminder(
        salonId: Long,
        customer: CustomerProfileEntity,
        title: String,
        message: String,
        channel: String
    ) {
        dao.insertReminder(
            ReminderEntity(
                salonId = salonId,
                customerProfileId = customer.id,
                customerUserId = customer.userId,
                customerName = customer.name,
                customerPhone = customer.phone,
                title = title.trim(),
                message = message.trim(),
                channel = channel,
                triggerType = ReminderTrigger.MANUAL,
                isSimulated = true,
                bookingActionSalonId = salonId
            )
        )
    }

    suspend fun markReminderRead(id: Long) = dao.markReminderRead(id)
    suspend fun markAllRemindersRead(userId: Long) = dao.markAllUserRemindersRead(userId)

    // Block time slot
    suspend fun blockTimeSlot(salonId: Long, barberName: String, dateEpochDay: Long, startMin: Int, endMin: Int, reason: String) {
        dao.insertBlockedSlot(
            BlockedSlotEntity(
                salonId = salonId,
                barberName = barberName,
                dateEpochDay = dateEpochDay,
                startMinuteOfDay = startMin,
                endMinuteOfDay = endMin,
                reason = reason.ifBlank { "Unavailable" }
            )
        )
    }

    suspend fun deleteBlockedSlot(id: Long) = dao.deleteBlockedSlot(id)

    // Services CRUD
    suspend fun saveService(service: ServiceEntity) {
        if (service.id == 0L) dao.insertService(service) else dao.updateService(service)
    }

    suspend fun deleteService(serviceId: Long) = dao.deleteService(serviceId)

    // Salon update
    suspend fun updateSalon(salon: SalonEntity) = dao.updateSalon(salon)

    // Favorites
    suspend fun toggleFavorite(userId: Long, salonId: Long, currentlyFav: Boolean) {
        if (currentlyFav) dao.removeFavorite(userId, salonId)
        else dao.addFavorite(FavoriteSalonEntity(userId, salonId))
    }

    // Reviews (verified after COMPLETED appointment)
    suspend fun submitReview(
        salonId: Long,
        appointmentId: Long,
        customerUserId: Long,
        customerName: String,
        barberName: String,
        rating: Int,
        comment: String
    ) {
        dao.insertReview(
            ReviewEntity(
                salonId = salonId,
                appointmentId = appointmentId,
                customerUserId = customerUserId,
                customerName = customerName,
                barberName = barberName,
                rating = rating.coerceIn(1, 5),
                comment = comment.trim(),
                isVerified = true
            )
        )
        val salon = dao.getSalonById(salonId)
        if (salon != null) {
            val newCount = salon.reviewCount + 1
            val newRating = ((salon.rating * salon.reviewCount) + rating) / newCount
            dao.updateSalon(salon.copy(rating = (newRating * 10).roundToInt() / 10.0, reviewCount = newCount))
        }
    }

    suspend fun replyToReview(review: ReviewEntity, reply: String) {
        dao.updateReview(review.copy(barberReply = reply.trim()))
    }

    suspend fun removeReview(reviewId: Long, adminName: String) {
        dao.deleteReview(reviewId)
        dao.insertAdminLog(AdminLogEntity(adminName = adminName, action = "Removed Reported Review", target = "Review #$reviewId"))
    }

    suspend fun updateNotificationPrefs(prefs: NotificationPrefsEntity) {
        dao.upsertNotificationPrefs(prefs)
    }

    suspend fun redeemReward(customerProfile: CustomerProfileEntity, offer: RewardOfferEntity): RepoResult<Unit> {
        if (customerProfile.loyaltyPoints < offer.pointsRequired) {
            return RepoResult.Error("You need ${offer.pointsRequired - customerProfile.loyaltyPoints} more points.")
        }
        dao.updateCustomer(customerProfile.copy(loyaltyPoints = customerProfile.loyaltyPoints - offer.pointsRequired))
        return RepoResult.Success(Unit)
    }

    // Admin Actions
    suspend fun toggleSalonVerified(salon: SalonEntity, adminName: String) {
        val next = !salon.isVerified
        dao.updateSalon(salon.copy(isVerified = next))
        dao.insertAdminLog(AdminLogEntity(adminName = adminName, action = if (next) "Verified Salon" else "Revoked Verification", target = salon.name))
    }

    suspend fun toggleUserSuspended(user: UserEntity, adminName: String) {
        val next = !user.isSuspended
        dao.updateUser(user.copy(isSuspended = next))
        dao.insertAdminLog(AdminLogEntity(adminName = adminName, action = if (next) "Suspended Account" else "Restored Account", target = user.fullName))
    }

    suspend fun updateSalonPlan(salon: SalonEntity, newPlan: String, adminName: String) {
        dao.updateSalon(salon.copy(subscriptionPlan = newPlan))
        dao.insertAdminLog(AdminLogEntity(adminName = adminName, action = "Updated Subscription", target = "${salon.name} → $newPlan"))
    }

    suspend fun resolveComplaint(complaint: ComplaintEntity, adminName: String) {
        val next = if (complaint.status == "Resolved") "Open" else "Resolved"
        dao.updateComplaint(complaint.copy(status = next))
        dao.insertAdminLog(AdminLogEntity(adminName = adminName, action = "Complaint $next", target = complaint.subject))
    }

    // Helper: Smart personalized haircut frequency recommendation based on completed visits
    fun suggestFrequencyDays(history: List<HaircutHistoryEntity>, fallback: Int): Int {
        if (history.size < 2) return fallback
        val sortedDays = history.map { it.haircutEpochDay }.sorted()
        val gaps = sortedDays.zipWithNext { a, b -> (b - a).toInt() }.filter { it in 5..90 }
        if (gaps.isEmpty()) return fallback
        return gaps.average().roundToInt()
    }

    suspend fun deleteAccountAndData(user: UserEntity): Long? {
        val cleanPhone = normalizePhone(user.phone)
        val ownedSalon = if (user.role == UserRole.BARBER) dao.getSalonByOwner(user.id) else null
        if (ownedSalon != null) {
            dao.deleteServicesBySalon(ownedSalon.id)
            dao.deleteCustomersBySalon(ownedSalon.id)
            dao.deleteAppointmentsBySalon(ownedSalon.id)
            dao.deleteHistoryBySalon(ownedSalon.id)
            dao.deleteRemindersBySalon(ownedSalon.id)
            dao.deletePaymentsBySalon(ownedSalon.id)
            dao.deleteReviewsBySalon(ownedSalon.id)
            dao.deleteBlockedSlotsBySalon(ownedSalon.id)
            dao.deleteRewardsBySalon(ownedSalon.id)
            dao.deleteFavoritesBySalon(ownedSalon.id)
            dao.deleteSalonById(ownedSalon.id)
        }
        dao.deleteAppointmentsByCustomer(user.id, cleanPhone)
        dao.deleteHistoryByUser(user.id)
        dao.deleteRemindersByCustomer(user.id, cleanPhone)
        dao.deletePaymentsByUser(user.id)
        dao.deleteReviewsByUser(user.id)
        dao.deleteCustomersByUser(user.id, cleanPhone)
        dao.deleteFavoritesByUser(user.id)
        dao.deleteNotificationPrefs(user.id)
        dao.deleteUserById(user.id)
        return ownedSalon?.id
    }

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}
