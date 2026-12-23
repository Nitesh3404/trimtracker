package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

object UserRole {
    const val BARBER = "BARBER"
    const val CUSTOMER = "CUSTOMER"
    const val ADMIN = "ADMIN"
}

object AppointmentStatus {
    const val PENDING = "PENDING"
    const val CONFIRMED = "CONFIRMED"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val COMPLETED = "COMPLETED"
    const val CANCELLED = "CANCELLED"
    const val NO_SHOW = "NO_SHOW"
}

object PaymentMethod {
    const val UPI = "UPI"
    const val CASH = "Cash"
    const val CARD = "Debit / Credit Card"
    const val RAZORPAY = "Razorpay (Simulated)"
    const val PAY_AT_SALON = "Pay at Salon"
}

object ReminderChannel {
    const val IN_APP = "IN_APP"
    const val PUSH = "PUSH"
    const val WHATSAPP = "WHATSAPP"
    const val SMS = "SMS"
}

object ReminderTrigger {
    const val THREE_DAYS_BEFORE = "THREE_DAYS_BEFORE"
    const val DUE_TODAY = "DUE_TODAY"
    const val OVERDUE_7_DAYS = "OVERDUE_7_DAYS"
    const val MANUAL = "MANUAL"
    const val BOOKING_CONFIRM = "BOOKING_CONFIRM"
    const val QUEUE_NEXT = "QUEUE_NEXT"
}

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String,
    val role: String,
    val location: String = "",
    val preferredFrequencyDays: Int = 30,
    val preferredSalonId: Long? = null,
    val avatarUri: String? = null,
    val isVerified: Boolean = true,
    val isSuspended: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salons")
data class SalonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerUserId: Long,
    val name: String,
    val tagline: String,
    val address: String,
    val area: String,
    val distanceKm: Double,
    val openingHours: String,
    val openMinute: Int = 9 * 60,
    val closeMinute: Int = 21 * 60,
    val rating: Double,
    val reviewCount: Int,
    val isVerified: Boolean = true,
    val isSuspended: Boolean = false,
    val imageKey: String = "hero",
    val logoUri: String? = null,
    val subscriptionPlan: String = "Standard",
    val barberNamesCsv: String = "",
    val activeOffer: String = ""
) {
    fun barberList(): List<String> =
        barberNamesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val name: String,
    val description: String,
    val priceInr: Int,
    val durationMinutes: Int,
    val category: String = "Grooming",
    val imageKey: String = "fade",
    val isActive: Boolean = true
)

@Entity(tableName = "customer_profiles")
data class CustomerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long? = null,
    val salonId: Long,
    val name: String,
    val phone: String,
    val preferredStyle: String = "",
    val preferredBarber: String = "",
    val frequencyDays: Int = 30,
    val notes: String = "",
    val lastHaircutEpochDay: Long? = null,
    val totalVisits: Int = 0,
    val totalSpentInr: Int = 0,
    val loyaltyPoints: Int = 0,
    val stylePhotoUri: String? = null,
    val isLinked: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingCode: String,
    val salonId: Long,
    val salonName: String,
    val customerUserId: Long? = null,
    val customerProfileId: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val serviceId: Long,
    val serviceName: String,
    val servicePriceInr: Int,
    val serviceDurationMin: Int,
    val barberName: String,
    val dateEpochDay: Long,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val status: String = AppointmentStatus.CONFIRMED,
    val paymentMethod: String = PaymentMethod.UPI,
    val paymentStatus: String = "PAID",
    val advancePaidInr: Int = 0,
    val isWalkIn: Boolean = false,
    val queuePosition: Int = 0,
    val estimatedWaitMin: Int = 0,
    val notes: String = "",
    val stylePhotoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "haircut_history")
data class HaircutHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerProfileId: Long,
    val customerUserId: Long? = null,
    val salonId: Long,
    val salonName: String,
    val barberName: String,
    val serviceName: String,
    val amountPaidInr: Int,
    val haircutEpochDay: Long,
    val nextRecommendedEpochDay: Long,
    val styleNote: String = "",
    val stylePhotoUri: String? = null,
    val imageKey: String = "fade",
    val rating: Int? = null,
    val reviewText: String? = null,
    val paymentMethod: String = PaymentMethod.UPI,
    val receiptCode: String = ""
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val customerProfileId: Long? = null,
    val customerUserId: Long? = null,
    val customerName: String,
    val customerPhone: String,
    val title: String,
    val message: String,
    val channel: String = ReminderChannel.IN_APP,
    val triggerType: String = ReminderTrigger.MANUAL,
    val isSimulated: Boolean = true,
    val isRead: Boolean = false,
    val bookingActionSalonId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receiptCode: String,
    val appointmentId: Long,
    val salonId: Long,
    val salonName: String,
    val customerProfileId: Long? = null,
    val customerUserId: Long? = null,
    val customerName: String,
    val serviceName: String,
    val amountInr: Int,
    val method: String,
    val status: String = "PAID",
    val isSimulated: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val appointmentId: Long,
    val customerUserId: Long,
    val customerName: String,
    val barberName: String,
    val rating: Int,
    val comment: String,
    val barberReply: String? = null,
    val stylePhotoUri: String? = null,
    val isVerified: Boolean = true,
    val isReported: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_slots")
data class BlockedSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val barberName: String,
    val dateEpochDay: Long,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val reason: String
)

@Entity(tableName = "reward_offers")
data class RewardOfferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val title: String,
    val description: String,
    val pointsRequired: Int,
    val discountLabel: String,
    val category: String = "Offer"
)

@Entity(tableName = "notification_prefs")
data class NotificationPrefsEntity(
    @PrimaryKey val userId: Long,
    val inAppEnabled: Boolean = true,
    val pushEnabled: Boolean = true,
    val whatsappEnabled: Boolean = false,
    val smsEnabled: Boolean = false,
    val marketingOptIn: Boolean = false
)

@Entity(tableName = "favorite_salons", primaryKeys = ["userId", "salonId"])
data class FavoriteSalonEntity(
    val userId: Long,
    val salonId: Long
)

@Entity(tableName = "complaints")
data class ComplaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reporterName: String,
    val salonName: String,
    val subject: String,
    val status: String = "Open",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_logs")
data class AdminLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val adminName: String,
    val action: String,
    val target: String,
    val createdAt: Long = System.currentTimeMillis()
)
