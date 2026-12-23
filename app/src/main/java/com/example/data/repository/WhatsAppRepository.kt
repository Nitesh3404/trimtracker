package com.example.data.repository

import com.example.data.db.WhatsAppDao
import com.example.data.model.AppointmentEntity
import com.example.data.model.CustomerProfileEntity
import com.example.data.model.SalonEntity
import com.example.data.model.WhatsAppCampaignEntity
import com.example.data.model.WhatsAppCampaignStatus
import com.example.data.model.WhatsAppConnectionStatus
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppInboxMessageEntity
import com.example.data.model.WhatsAppMessageLogEntity
import com.example.data.model.WhatsAppMessageStatus
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.model.WhatsAppTemplateApproval
import com.example.data.model.WhatsAppTemplateCategory
import com.example.data.model.WhatsAppTemplateEntity
import com.example.data.util.DateUtils
import com.example.data.whatsapp.WA_NOT_CONNECTED_BANNER
import com.example.data.whatsapp.WhatsAppApiResult
import com.example.data.whatsapp.WhatsAppCloudClient
import com.example.data.whatsapp.WhatsAppTargetingEngine
import com.example.data.whatsapp.WhatsAppTemplateEngine
import kotlinx.coroutines.flow.Flow

class WhatsAppRepository(
    private val waDao: WhatsAppDao,
    private val cloudClient: WhatsAppCloudClient = WhatsAppCloudClient()
) {
    val allSettings: Flow<List<WhatsAppSettingsEntity>> = waDao.observeAllSettings()
    val allTemplates: Flow<List<WhatsAppTemplateEntity>> = waDao.observeAllTemplates()
    val allCampaigns: Flow<List<WhatsAppCampaignEntity>> = waDao.observeAllCampaigns()
    val allMessageLogs: Flow<List<WhatsAppMessageLogEntity>> = waDao.observeAllMessageLogs()
    val allConsents: Flow<List<WhatsAppConsentEntity>> = waDao.observeAllConsents()
    val allInboxMessages: Flow<List<WhatsAppInboxMessageEntity>> = waDao.observeAllInboxMessages()

    /**
     * Seeds default DRAFT templates & initial NOT_CONNECTED settings row for a salon.
     * IMPORTANT: Seeds ZERO fake sent/delivered/read messages and keeps marketing consent OFF by default.
     */
    suspend fun ensureDefaultsForSalon(salonId: Long, salonName: String) {
        if (waDao.getSettingsForSalon(salonId) == null) {
            waDao.upsertSettings(
                WhatsAppSettingsEntity(
                    salonId = salonId,
                    connectionStatus = WhatsAppConnectionStatus.NOT_CONNECTED,
                    verificationStatus = "UNVERIFIED",
                    businessDisplayName = salonName
                )
            )
        }
        if (waDao.countTemplatesForSalon(salonId) == 0) {
            val defaults = listOf(
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "haircut_reminder_due",
                    displayName = "Haircut Due Reminder",
                    purpose = "Haircut Reminder",
                    category = WhatsAppTemplateCategory.UTILITY,
                    languageCode = "en",
                    headerText = "Time for a Fresh Cut",
                    bodyText = "Hi {{customer_name}}! It's almost time for your next fresh look.\n\nYour last haircut at {{salon_name}} was on {{last_haircut_date}}, and your next haircut is recommended for {{next_haircut_date}}.\n\nBook your preferred appointment slot today.\n\n{{booking_link}}\n\nSee you soon!\n{{salon_name}} | Powered by TrimTrack",
                    footerText = "Reply STOP to opt out",
                    buttonsCsv = "Book Appointment",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "appointment_confirmed",
                    displayName = "Appointment Confirmed",
                    purpose = "Appointment Confirmation",
                    category = WhatsAppTemplateCategory.UTILITY,
                    languageCode = "en",
                    headerText = "Appointment Confirmed",
                    bodyText = "Hi {{customer_name}}! Your appointment at {{salon_name}} is confirmed.\n\nService: {{service_name}}\nDate: {{appointment_date}}\nTime: {{appointment_time}}\nBarber: {{barber_name}}\nTotal: {{service_price}}\n\nWe look forward to seeing you!",
                    footerText = "{{salon_name}} | {{salon_contact}}",
                    buttonsCsv = "View Booking,Reschedule,Cancel Appointment",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "appointment_reminder_24h",
                    displayName = "24-Hour Appointment Reminder",
                    purpose = "Appointment Reminder",
                    category = WhatsAppTemplateCategory.UTILITY,
                    languageCode = "en",
                    bodyText = "Hi {{customer_name}}, reminder for your {{service_name}} at {{salon_name}} tomorrow ({{appointment_date}}) at {{appointment_time}} with {{barber_name}}.",
                    footerText = "Reply STOP to opt out",
                    buttonsCsv = "Confirm Appointment,Reschedule",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "appointment_completed_receipt",
                    displayName = "Completed Visit & Receipt",
                    purpose = "Payment & Receipt",
                    category = WhatsAppTemplateCategory.UTILITY,
                    languageCode = "en",
                    bodyText = "Thank you for visiting {{salon_name}}, {{customer_name}}! Your {{service_name}} ({{service_price}}) is complete. Next recommended haircut: {{next_haircut_date}}. We'd love your quick feedback!",
                    footerText = "{{salon_name}} | Powered by TrimTrack",
                    buttonsCsv = "Book Appointment,Contact Salon",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "promo_offer_campaign",
                    displayName = "Promotional Offer",
                    purpose = "Offers & Discounts",
                    category = WhatsAppTemplateCategory.MARKETING,
                    languageCode = "en",
                    headerText = "Special Offer at {{salon_name}}",
                    bodyText = "Hi {{customer_name}}! Enjoy {{discount_amount}} on {{service_name}} at {{salon_name}} until {{offer_expiry_date}}.\n\nUse code: {{coupon_code}}\n\nBook now: {{booking_link}}",
                    footerText = "Reply STOP to unsubscribe from promotional messages",
                    buttonsCsv = "Claim Offer,Book Appointment",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "winback_inactive",
                    displayName = "Inactive Customer Win-Back",
                    purpose = "Customer Retention",
                    category = WhatsAppTemplateCategory.MARKETING,
                    languageCode = "en",
                    bodyText = "Hey {{customer_name}}! It's been a while since your last visit to {{salon_name}}.\n\nWe would love to welcome you back. Enjoy {{discount_amount}} on your next haircut with code {{coupon_code}}.\n\n{{booking_link}}",
                    footerText = "Reply STOP to unsubscribe from promotional messages",
                    buttonsCsv = "Book Appointment",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "birthday_greeting",
                    displayName = "Birthday Greeting",
                    purpose = "Birthday & Festival",
                    category = WhatsAppTemplateCategory.MARKETING,
                    languageCode = "en",
                    bodyText = "Happy Birthday, {{customer_name}}! Celebrate with a fresh look at {{salon_name}} — enjoy {{discount_amount}} using code {{coupon_code}} until {{offer_expiry_date}}.",
                    footerText = "Reply STOP to unsubscribe from promotional messages",
                    buttonsCsv = "Claim Offer",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                ),
                WhatsAppTemplateEntity(
                    salonId = salonId,
                    templateKey = "business_announcement",
                    displayName = "Salon Update Announcement",
                    purpose = "Business Announcement",
                    category = WhatsAppTemplateCategory.UTILITY,
                    languageCode = "en",
                    headerText = "Important Update from {{salon_name}}",
                    bodyText = "Hi {{customer_name}}, an update from {{salon_name}}: please check our updated schedule and availability on TrimTrack.\n\n{{booking_link}}\nContact: {{salon_contact}}",
                    footerText = "{{salon_name}}",
                    buttonsCsv = "Book Appointment,Contact Salon",
                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                )
            )
            defaults.forEach { waDao.insertTemplate(it) }
        }
    }

    suspend fun saveSettings(settings: WhatsAppSettingsEntity) {
        waDao.upsertSettings(settings.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun connectWhatsApp(settings: WhatsAppSettingsEntity): WhatsAppApiResult {
        val result = cloudClient.verifyConnection(
            backendBaseUrl = settings.backendBaseUrl,
            salonId = settings.salonId,
            phoneNumberId = settings.phoneNumberId,
            wabaId = settings.wabaId
        )
        when (result) {
            is WhatsAppApiResult.Success -> {
                waDao.upsertSettings(
                    settings.copy(
                        connectionStatus = WhatsAppConnectionStatus.CONNECTED,
                        verificationStatus = "VERIFIED",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            is WhatsAppApiResult.NotConnected, is WhatsAppApiResult.Failed -> {
                waDao.upsertSettings(
                    settings.copy(
                        connectionStatus = WhatsAppConnectionStatus.NOT_CONNECTED,
                        verificationStatus = "UNVERIFIED",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        return result
    }

    suspend fun disconnectWhatsApp(salonId: Long) {
        val existing = waDao.getSettingsForSalon(salonId) ?: WhatsAppSettingsEntity(salonId = salonId)
        waDao.upsertSettings(
            existing.copy(
                connectionStatus = WhatsAppConnectionStatus.DISCONNECTED,
                verificationStatus = "UNVERIFIED",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveTemplate(template: WhatsAppTemplateEntity) {
        if (template.id == 0L) waDao.insertTemplate(template)
        else waDao.updateTemplate(template.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun markTemplateSubmitted(template: WhatsAppTemplateEntity): WhatsAppApiResult {
        val settings = waDao.getSettingsForSalon(template.salonId)
        if (settings == null || !settings.isConnected) {
            return WhatsAppApiResult.NotConnected()
        }
        waDao.updateTemplate(template.copy(approvalStatus = WhatsAppTemplateApproval.PENDING_APPROVAL, updatedAt = System.currentTimeMillis()))
        return WhatsAppApiResult.Success(info = "Template marked Pending Approval — submit/sync via Firebase Cloud Functions.")
    }

    suspend fun deleteTemplate(id: Long) = waDao.deleteTemplate(id)

    suspend fun saveConsent(consent: WhatsAppConsentEntity) {
        waDao.upsertConsent(consent.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun processStopOptOut(phone: String, source: String = "STOP_REPLY") {
        val clean = phone.filter { it.isDigit() }.takeLast(10)
        waDao.optOutAllByPhone(clean, source)
    }

    suspend fun recordIncomingReply(salonId: Long, phone: String, name: String, body: String, actionType: String = "TEXT") {
        val clean = phone.filter { it.isDigit() }.takeLast(10)
        waDao.insertInboxMessage(
            WhatsAppInboxMessageEntity(
                salonId = salonId,
                customerPhone = clean,
                customerName = name,
                direction = "INCOMING",
                body = body,
                actionType = actionType
            )
        )
        if (body.trim().equals("STOP", ignoreCase = true) || body.trim().equals("UNSUBSCRIBE", ignoreCase = true)) {
            processStopOptOut(clean, "WHATSAPP_STOP_REPLY")
        }
    }

    /**
     * Automatically cancels any pending haircut reminders when a confirmed appointment is booked.
     */
    suspend fun cancelPendingHaircutRemindersForBooking(salonId: Long, phone: String) {
        val clean = phone.filter { it.isDigit() }.takeLast(10)
        waDao.cancelPendingHaircutReminders(salonId, clean, "Stopped automatically: customer booked a confirmed appointment.")
    }

    /**
     * Records an appointment lifecycle event in the real audit/queue log.
     * NEVER fakes SENT/DELIVERED when Meta WhatsApp Business API is disconnected.
     */
    suspend fun enqueueAppointmentEvent(
        salon: SalonEntity,
        appointment: AppointmentEntity,
        triggerEvent: String,
        bodyText: String,
        templateName: String = "appointment_confirmed"
    ) {
        val settings = waDao.getSettingsForSalon(salon.id) ?: WhatsAppSettingsEntity(salonId = salon.id)
        if (!settings.autoBookingEventsEnabled) return

        val consent = waDao.getConsent(salon.id, appointment.customerPhone)
        val dedupKey = "appt:${appointment.id}:$triggerEvent:${appointment.dateEpochDay}:${appointment.startMinuteOfDay}"

        val statusAndReason = when {
            consent?.unsubscribedAll == true || consent?.waAppointmentUpdates != true ->
                WhatsAppMessageStatus.BLOCKED_NO_CONSENT to "Customer has not opted in to WhatsApp appointment updates."
            !settings.isConnected ->
                WhatsAppMessageStatus.BLOCKED_NOT_CONNECTED to WA_NOT_CONNECTED_BANNER
            else ->
                WhatsAppMessageStatus.SCHEDULED to "Queued for backend Cloud Function dispatch."
        }

        waDao.insertMessageLog(
            WhatsAppMessageLogEntity(
                salonId = salon.id,
                customerProfileId = appointment.customerProfileId,
                customerPhone = appointment.customerPhone,
                customerName = appointment.customerName,
                templateName = templateName,
                category = WhatsAppTemplateCategory.UTILITY,
                triggerEvent = triggerEvent,
                renderedBody = bodyText,
                status = statusAndReason.first,
                errorReason = statusAndReason.second,
                estimatedCostInr = if (statusAndReason.first == WhatsAppMessageStatus.SCHEDULED) settings.costPerUtilityInr else 0.0,
                scheduledForMillis = System.currentTimeMillis(),
                dedupKey = dedupKey
            )
        )
    }

    /**
     * Recalculates haircut reminders after a completed visit or frequency change.
     */
    suspend fun scheduleHaircutRemindersForCustomer(
        salon: SalonEntity,
        customer: CustomerProfileEntity,
        lastHaircutEpochDay: Long
    ) {
        val settings = waDao.getSettingsForSalon(salon.id) ?: WhatsAppSettingsEntity(salonId = salon.id)
        val nextDue = DateUtils.nextRecommendedEpochDay(lastHaircutEpochDay, customer.frequencyDays)
        val consent = waDao.getConsent(salon.id, customer.phone)

        val offsets = buildList {
            if (settings.remind7DaysBefore) add(-7 to "HAIRCUT_7D_BEFORE")
            if (settings.remind3DaysBefore) add(-3 to "HAIRCUT_3D_BEFORE")
            if (settings.remindOnDueDate) add(0 to "HAIRCUT_DUE_TODAY")
            if (settings.remind3DaysAfter) add(3 to "HAIRCUT_3D_AFTER")
            if (settings.remind7DaysAfter) add(7 to "HAIRCUT_7D_AFTER")
        }

        val now = System.currentTimeMillis()
        offsets.forEach { (offsetDays, trigger) ->
            val targetDay = nextDue + offsetDays
            val scheduledMs = now + ((targetDay - DateUtils.todayEpochDay()).coerceAtLeast(0L) * 86_400_000L)
            val body = WhatsAppTemplateEngine.render(
                "Hi {{customer_name}}! It's almost time for your next fresh look.\n\nYour last haircut at {{salon_name}} was on {{last_haircut_date}}, and your next haircut is recommended for {{next_haircut_date}}.\n\nBook your preferred appointment slot today.",
                mapOf(
                    "{{customer_name}}" to customer.name.split(" ").first(),
                    "{{salon_name}}" to salon.name,
                    "{{last_haircut_date}}" to DateUtils.formatDate(lastHaircutEpochDay, "d MMMM"),
                    "{{next_haircut_date}}" to DateUtils.formatDate(nextDue, "d MMMM")
                )
            )
            val statusAndReason = when {
                consent?.unsubscribedAll == true || consent?.waHaircutReminders != true ->
                    WhatsAppMessageStatus.BLOCKED_NO_CONSENT to "Awaiting explicit WhatsApp haircut reminder consent."
                !settings.isConnected ->
                    WhatsAppMessageStatus.BLOCKED_NOT_CONNECTED to WA_NOT_CONNECTED_BANNER
                else ->
                    WhatsAppMessageStatus.SCHEDULED to "Scheduled via backend Cloud Scheduler."
            }
            waDao.insertMessageLog(
                WhatsAppMessageLogEntity(
                    salonId = salon.id,
                    customerProfileId = customer.id,
                    customerPhone = customer.phone,
                    customerName = customer.name,
                    templateName = "haircut_reminder_due",
                    category = WhatsAppTemplateCategory.UTILITY,
                    triggerEvent = trigger,
                    renderedBody = body,
                    status = statusAndReason.first,
                    errorReason = statusAndReason.second,
                    estimatedCostInr = if (statusAndReason.first == WhatsAppMessageStatus.SCHEDULED) settings.costPerUtilityInr else 0.0,
                    scheduledForMillis = scheduledMs,
                    dedupKey = "hc:${salon.id}:${customer.phone}:$nextDue:$trigger"
                )
            )
        }
    }

    /**
     * Creates or schedules a campaign and enforces consent, recipient cap, budget cap, quiet hours,
     * and honest connection state (never simulates sent messages).
     */
    suspend fun createOrSendCampaign(
        campaign: WhatsAppCampaignEntity,
        salon: SalonEntity,
        customers: List<CustomerProfileEntity>,
        consents: List<WhatsAppConsentEntity>,
        appointments: List<AppointmentEntity>,
        sendNow: Boolean,
        monthlySpentInr: Double
    ): RepoResult<String> {
        val settings = waDao.getSettingsForSalon(salon.id) ?: WhatsAppSettingsEntity(salonId = salon.id)
        val selectedIds = campaign.selectedCustomerIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
        val eligible = WhatsAppTargetingEngine.filterEligibleCustomers(
            customers = customers,
            consents = consents,
            appointments = appointments,
            segment = campaign.targetSegment,
            category = campaign.category,
            serviceFilterName = campaign.serviceFilterName,
            selectedCustomerIds = selectedIds
        )

        val unitCost = if (campaign.category == WhatsAppTemplateCategory.MARKETING) settings.costPerMarketingInr else settings.costPerUtilityInr
        val estCost = eligible.size * unitCost

        if (eligible.size > settings.maxCampaignRecipients) {
            return RepoResult.Error("Eligible recipients (${eligible.size}) exceed your configured limit (${settings.maxCampaignRecipients}). Increase limit in WhatsApp Settings.")
        }
        if (monthlySpentInr + estCost > settings.monthlyBudgetInr) {
            return RepoResult.Error("Estimated cost (₹${"%.2f".format(estCost)}) would exceed your monthly budget (₹${"%.0f".format(settings.monthlyBudgetInr)}).")
        }

        val inQuietHours = sendNow && WhatsAppTemplateEngine.isWithinQuietHours(
            System.currentTimeMillis(), settings.timezone, settings.quietHoursStartHour, settings.quietHoursEndHour
        )

        val finalStatus = when {
            !settings.isConnected -> WhatsAppCampaignStatus.BLOCKED_NOT_CONNECTED
            sendNow -> WhatsAppCampaignStatus.SCHEDULED
            else -> WhatsAppCampaignStatus.SCHEDULED
        }

        val savedId = waDao.insertCampaign(
            campaign.copy(
                status = finalStatus,
                recipientCount = eligible.size,
                estimatedCostInr = estCost
            )
        )

        // Log individual queue entries honestly
        eligible.forEach { cust ->
            val dedupKey = "camp:$savedId:${cust.phone}"
            val logStatus: String
            val reason: String?
            when {
                !settings.isConnected -> {
                    logStatus = WhatsAppMessageStatus.BLOCKED_NOT_CONNECTED
                    reason = WA_NOT_CONNECTED_BANNER
                }
                inQuietHours -> {
                    logStatus = WhatsAppMessageStatus.BLOCKED_QUIET_HOURS
                    reason = "Deferred until after quiet hours (${settings.quietHoursEndHour}:00 ${settings.timezone})."
                }
                else -> {
                    logStatus = WhatsAppMessageStatus.SCHEDULED
                    reason = "Queued for Cloud Function dispatch."
                }
            }
            val body = WhatsAppTemplateEngine.render(
                "${campaign.title}\n\n${campaign.description}\n${if (campaign.couponCode.isNotBlank()) "\nCode: ${campaign.couponCode}" else ""}\n\nReply STOP to unsubscribe.",
                mapOf(
                    "{{customer_name}}" to cust.name.split(" ").first(),
                    "{{salon_name}}" to salon.name,
                    "{{coupon_code}}" to campaign.couponCode,
                    "{{discount_amount}}" to campaign.discountLabel
                )
            )
            waDao.insertMessageLog(
                WhatsAppMessageLogEntity(
                    salonId = salon.id,
                    customerProfileId = cust.id,
                    customerPhone = cust.phone,
                    customerName = cust.name,
                    campaignId = savedId,
                    templateName = "promo_offer_campaign",
                    category = campaign.category,
                    triggerEvent = "CAMPAIGN_${campaign.campaignType.uppercase().replace(" ", "_")}",
                    renderedBody = body,
                    status = logStatus,
                    errorReason = reason,
                    estimatedCostInr = if (logStatus == WhatsAppMessageStatus.SCHEDULED) unitCost else 0.0,
                    scheduledForMillis = campaign.scheduledAtMillis,
                    dedupKey = dedupKey
                )
            )
        }

        return if (!settings.isConnected) {
            RepoResult.Success("Campaign saved as Blocked (Not Connected). $WA_NOT_CONNECTED_BANNER")
        } else if (inQuietHours) {
            RepoResult.Success("Queued for ${eligible.size} recipient(s) — deferred until quiet hours end.")
        } else {
            RepoResult.Success("Queued for ${eligible.size} eligible recipient(s) via backend (est. ₹${"%.2f".format(estCost)}).")
        }
    }

    suspend fun updateCampaignStatus(campaign: WhatsAppCampaignEntity, newStatus: String) {
        waDao.updateCampaign(campaign.copy(status = newStatus))
    }

    suspend fun deleteCampaign(id: Long) = waDao.deleteCampaign(id)

    suspend fun sendTestMessage(salon: SalonEntity, testPhone: String, body: String): WhatsAppApiResult {
        val settings = waDao.getSettingsForSalon(salon.id) ?: return WhatsAppApiResult.NotConnected()
        if (!settings.isConnected) return WhatsAppApiResult.NotConnected()
        return cloudClient.sendViaBackend(
            backendBaseUrl = settings.backendBaseUrl,
            salonId = salon.id,
            phoneNumberId = settings.phoneNumberId,
            toPhone = testPhone,
            templateName = "haircut_reminder_due",
            languageCode = "en",
            bodyPreview = body,
            category = WhatsAppTemplateCategory.UTILITY,
            dedupKey = "test:${salon.id}:${System.currentTimeMillis()}"
        )
    }

    suspend fun deleteDataForPhone(phone: String) {
        val clean = phone.filter { it.isDigit() }.takeLast(10)
        if (clean.isBlank()) return
        waDao.deleteConsentsByPhone(clean)
        waDao.deleteLogsByPhone(clean)
        waDao.deleteInboxByPhone(clean)
    }

    suspend fun deleteDataForSalon(salonId: Long) {
        waDao.deleteSettingsBySalon(salonId)
        waDao.deleteTemplatesBySalon(salonId)
        waDao.deleteCampaignsBySalon(salonId)
        waDao.deleteLogsBySalon(salonId)
        waDao.deleteConsentsBySalon(salonId)
        waDao.deleteInboxBySalon(salonId)
    }
}
