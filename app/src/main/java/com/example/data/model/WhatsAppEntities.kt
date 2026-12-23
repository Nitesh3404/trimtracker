package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object WhatsAppConnectionStatus {
    const val NOT_CONNECTED = "NOT_CONNECTED"
    const val PENDING_VERIFICATION = "PENDING_VERIFICATION"
    const val CONNECTED = "CONNECTED"
    const val DISCONNECTED = "DISCONNECTED"
}

object WhatsAppTemplateCategory {
    const val UTILITY = "UTILITY"
    const val MARKETING = "MARKETING"
    const val AUTHENTICATION = "AUTHENTICATION"
}

object WhatsAppTemplateApproval {
    const val DRAFT = "DRAFT"
    const val PENDING_APPROVAL = "PENDING_APPROVAL"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object WhatsAppMessageStatus {
    const val SCHEDULED = "SCHEDULED"
    const val BLOCKED_NOT_CONNECTED = "BLOCKED_NOT_CONNECTED"
    const val BLOCKED_NO_CONSENT = "BLOCKED_NO_CONSENT"
    const val BLOCKED_UNAPPROVED_TEMPLATE = "BLOCKED_UNAPPROVED_TEMPLATE"
    const val BLOCKED_BUDGET = "BLOCKED_BUDGET"
    const val BLOCKED_QUIET_HOURS = "BLOCKED_QUIET_HOURS"
    const val SENT = "SENT"
    const val DELIVERED = "DELIVERED"
    const val READ = "READ"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
}

object WhatsAppCampaignStatus {
    const val DRAFT = "DRAFT"
    const val SCHEDULED = "SCHEDULED"
    const val PAUSED = "PAUSED"
    const val CANCELLED = "CANCELLED"
    const val BLOCKED_NOT_CONNECTED = "BLOCKED_NOT_CONNECTED"
    const val SENT = "SENT"
}

object WhatsAppTargetSegment {
    const val ALL_ELIGIBLE = "ALL_ELIGIBLE"
    const val NEW_CUSTOMERS = "NEW_CUSTOMERS"
    const val REGULAR = "REGULAR"
    const val LOYAL = "LOYAL"
    const val DUE_FOR_CUT = "DUE_FOR_CUT"
    const val OVERDUE = "OVERDUE"
    const val INACTIVE_30 = "INACTIVE_30"
    const val INACTIVE_60 = "INACTIVE_60"
    const val INACTIVE_90 = "INACTIVE_90"
    const val UPCOMING_BIRTHDAY = "UPCOMING_BIRTHDAY"
    const val MEMBERSHIP = "MEMBERSHIP"
    const val SPECIFIC_SERVICE = "SPECIFIC_SERVICE"
    const val SELECTED_INDIVIDUALS = "SELECTED_INDIVIDUALS"

    fun label(code: String): String = when (code) {
        ALL_ELIGIBLE -> "All Eligible"
        NEW_CUSTOMERS -> "New Customers"
        REGULAR -> "Regular (3+ visits)"
        LOYAL -> "Loyal (6+ visits)"
        DUE_FOR_CUT -> "Due for Haircut"
        OVERDUE -> "Overdue"
        INACTIVE_30 -> "Inactive 30+ Days"
        INACTIVE_60 -> "Inactive 60+ Days"
        INACTIVE_90 -> "Inactive 90+ Days"
        UPCOMING_BIRTHDAY -> "Upcoming Birthdays"
        MEMBERSHIP -> "Membership / VIP"
        SPECIFIC_SERVICE -> "Service Interest"
        SELECTED_INDIVIDUALS -> "Selected Customers"
        else -> code
    }

    val all: List<String> = listOf(
        ALL_ELIGIBLE, NEW_CUSTOMERS, REGULAR, LOYAL, DUE_FOR_CUT, OVERDUE,
        INACTIVE_30, INACTIVE_60, INACTIVE_90, UPCOMING_BIRTHDAY, MEMBERSHIP,
        SPECIFIC_SERVICE, SELECTED_INDIVIDUALS
    )
}

object WhatsAppCampaignType {
    const val HAIRCUT_DISCOUNT = "Haircut Discount"
    const val FESTIVAL_OFFER = "Festival Offer"
    const val NEW_CUSTOMER = "New Customer Discount"
    const val COMBO_OFFER = "Haircut & Beard Combo"
    const val BIRTHDAY = "Birthday Discount"
    const val WEEKEND_SPECIAL = "Weekend Special"
    const val MEMBERSHIP = "Membership Plan"
    const val LOYALTY_REWARD = "Loyalty Reward"
    const val REFERRAL = "Referral Offer"
    const val NEW_SERVICE = "New Service Launch"
    const val LIMITED_TIME = "Limited-Time Offer"
    const val WIN_BACK = "Inactive Win-Back"
    const val ANNOUNCEMENT = "Business Announcement"
}

/**
 * Per-salon non-secret WhatsApp Business Cloud API configuration.
 * API access tokens, App Secrets, and Webhook Verify Tokens are NEVER stored here or in the APK.
 */
@Entity(tableName = "whatsapp_settings")
data class WhatsAppSettingsEntity(
    @PrimaryKey val salonId: Long,
    val connectionStatus: String = WhatsAppConnectionStatus.NOT_CONNECTED,
    val verificationStatus: String = "UNVERIFIED",
    val businessPhoneNumber: String = "",
    val businessDisplayName: String = "",
    val phoneNumberId: String = "",
    val wabaId: String = "",
    val backendBaseUrl: String = "",
    val timezone: String = "Asia/Kolkata",
    val quietHoursStartHour: Int = 21,
    val quietHoursEndHour: Int = 9,
    val monthlyBudgetInr: Double = 2000.0,
    val maxCampaignRecipients: Int = 250,
    val maxMessagesPerCustomerPerWeek: Int = 3,
    val costPerUtilityInr: Double = 0.14,
    val costPerMarketingInr: Double = 0.86,
    val remind7DaysBefore: Boolean = false,
    val remind3DaysBefore: Boolean = true,
    val remindOnDueDate: Boolean = true,
    val remind3DaysAfter: Boolean = false,
    val remind7DaysAfter: Boolean = true,
    val autoBookingEventsEnabled: Boolean = true,
    val autoAppt24hBefore: Boolean = true,
    val autoAppt1hBefore: Boolean = true,
    val retention30Enabled: Boolean = true,
    val retention60Enabled: Boolean = true,
    val retention90Enabled: Boolean = true,
    val birthdayAutomationEnabled: Boolean = false,
    val festivalAutomationEnabled: Boolean = false,
    val enabledFestivalsCsv: String = "Diwali,New Year,Holi,Eid,Christmas,Independence Day",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isConnected: Boolean
        get() = connectionStatus == WhatsAppConnectionStatus.CONNECTED &&
            backendBaseUrl.isNotBlank() &&
            phoneNumberId.isNotBlank()
}

@Entity(tableName = "whatsapp_templates")
data class WhatsAppTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val templateKey: String,
    val displayName: String,
    val purpose: String,
    val category: String = WhatsAppTemplateCategory.UTILITY,
    val languageCode: String = "en",
    val headerText: String = "",
    val bodyText: String,
    val footerText: String = "Reply STOP to opt out",
    val buttonsCsv: String = "Book Appointment",
    val approvalStatus: String = WhatsAppTemplateApproval.DRAFT,
    val metaTemplateId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "whatsapp_campaigns")
data class WhatsAppCampaignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val campaignType: String,
    val category: String = WhatsAppTemplateCategory.MARKETING,
    val title: String,
    val description: String,
    val discountLabel: String = "",
    val couponCode: String = "",
    val promoPhotoUri: String? = null,
    val startEpochDay: Long,
    val expiryEpochDay: Long,
    val eligibleServicesCsv: String = "All Services",
    val targetSegment: String = WhatsAppTargetSegment.ALL_ELIGIBLE,
    val selectedCustomerIdsCsv: String = "",
    val serviceFilterName: String = "",
    val templateId: Long? = null,
    val scheduledAtMillis: Long,
    val isRecurring: Boolean = false,
    val recurrenceRule: String = "NONE",
    val status: String = WhatsAppCampaignStatus.DRAFT,
    val recipientCount: Int = 0,
    val estimatedCostInr: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "whatsapp_message_logs",
    indices = [Index(value = ["dedupKey"], unique = true)]
)
data class WhatsAppMessageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val customerProfileId: Long? = null,
    val customerPhone: String,
    val customerName: String,
    val campaignId: Long? = null,
    val templateName: String,
    val category: String = WhatsAppTemplateCategory.UTILITY,
    val triggerEvent: String,
    val renderedBody: String,
    val status: String,
    val errorReason: String? = null,
    val metaMessageId: String? = null,
    val estimatedCostInr: Double = 0.0,
    val scheduledForMillis: Long = System.currentTimeMillis(),
    val generatedBookingId: Long? = null,
    val dedupKey: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "whatsapp_consents", primaryKeys = ["salonId", "phone"])
data class WhatsAppConsentEntity(
    val salonId: Long,
    val phone: String,
    val userId: Long? = null,
    val customerProfileId: Long? = null,
    val waHaircutReminders: Boolean = false,
    val waAppointmentUpdates: Boolean = false,
    val waPromotionalOffers: Boolean = false,
    val waBirthdayFestival: Boolean = false,
    val inAppEnabled: Boolean = true,
    val smsEnabled: Boolean = false,
    val unsubscribedAll: Boolean = false,
    val birthdayDayMonth: String = "", // Optional DD/MM collected with consent
    val consentSource: String = "PENDING_EXPLICIT_OPT_IN",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "whatsapp_inbox_messages")
data class WhatsAppInboxMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val salonId: Long,
    val customerPhone: String,
    val customerName: String,
    val direction: String, // INCOMING or OUTGOING
    val body: String,
    val actionType: String = "TEXT",
    val createdAt: Long = System.currentTimeMillis()
)
