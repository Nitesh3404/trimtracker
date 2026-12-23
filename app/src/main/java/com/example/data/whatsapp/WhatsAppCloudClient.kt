package com.example.data.whatsapp

import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.model.CustomerProfileEntity
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppTargetSegment
import com.example.data.model.WhatsAppTemplateCategory
import com.example.data.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

const val WA_NOT_CONNECTED_BANNER =
    "WhatsApp Business is not connected. Complete setup to enable automatic messaging."

sealed class WhatsAppApiResult {
    data class Success(val metaMessageId: String? = null, val info: String = "Accepted by backend") : WhatsAppApiResult()
    data class NotConnected(val message: String = WA_NOT_CONNECTED_BANNER) : WhatsAppApiResult()
    data class Failed(val message: String) : WhatsAppApiResult()
}

object WhatsAppTemplateEngine {
    val availableVariables: List<Pair<String, String>> = listOf(
        "{{customer_name}}" to "Customer Name",
        "{{salon_name}}" to "Salon Name",
        "{{barber_name}}" to "Barber Name",
        "{{last_haircut_date}}" to "Last Haircut Date",
        "{{next_haircut_date}}" to "Next Haircut Date",
        "{{appointment_date}}" to "Appointment Date",
        "{{appointment_time}}" to "Appointment Time",
        "{{service_name}}" to "Service Name",
        "{{service_price}}" to "Service Price",
        "{{discount_amount}}" to "Discount Amount",
        "{{coupon_code}}" to "Coupon Code",
        "{{offer_expiry_date}}" to "Offer Expiry Date",
        "{{booking_link}}" to "Booking Link",
        "{{salon_contact}}" to "Salon Contact"
    )

    fun render(templateBody: String, vars: Map<String, String>): String {
        var result = templateBody
        vars.forEach { (key, value) ->
            result = result.replace(key, value)
        }
        return result
    }

    fun sampleVars(salonName: String, salonContact: String = ""): Map<String, String> {
        val today = DateUtils.todayEpochDay()
        return mapOf(
            "{{customer_name}}" to "Customer Name",
            "{{salon_name}}" to salonName.ifBlank { "Your Salon" },
            "{{barber_name}}" to "Barber Name",
            "{{last_haircut_date}}" to DateUtils.formatDate(today - 25, "d MMMM"),
            "{{next_haircut_date}}" to DateUtils.formatDate(today + 5, "d MMMM"),
            "{{appointment_date}}" to DateUtils.formatDate(today + 2, "d MMMM"),
            "{{appointment_time}}" to "11:30 AM",
            "{{service_name}}" to "Haircut",
            "{{service_price}}" to "₹0",
            "{{discount_amount}}" to "Discount",
            "{{coupon_code}}" to "CODE",
            "{{offer_expiry_date}}" to DateUtils.formatDate(today + 10, "d MMMM"),
            "{{booking_link}}" to "https://trimtrack.app/book",
            "{{salon_contact}}" to salonContact.ifBlank { "Salon Phone" }
        )
    }

    fun isWithinQuietHours(epochMillis: Long, timezoneId: String, startHour: Int, endHour: Int): Boolean {
        val tz = try { TimeZone.getTimeZone(timezoneId.ifBlank { "Asia/Kolkata" }) } catch (_: Exception) { TimeZone.getTimeZone("Asia/Kolkata") }
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return if (startHour == endHour) {
            false
        } else if (startHour > endHour) {
            // Wraps midnight, e.g. 21:00 -> 09:00
            hour >= startHour || hour < endHour
        } else {
            hour in startHour until endHour
        }
    }
}

object WhatsAppTargetingEngine {
    fun filterEligibleCustomers(
        customers: List<CustomerProfileEntity>,
        consents: List<WhatsAppConsentEntity>,
        appointments: List<AppointmentEntity>,
        segment: String,
        category: String,
        serviceFilterName: String = "",
        selectedCustomerIds: Set<Long> = emptySet(),
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): List<CustomerProfileEntity> {
        val consentByPhone = consents.associateBy { it.phone }
        val upcomingConfirmedPhones = appointments
            .filter {
                it.dateEpochDay >= todayEpochDay &&
                    it.status in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING, AppointmentStatus.IN_PROGRESS)
            }
            .map { it.customerPhone }
            .toSet()
        val servicePhones = if (serviceFilterName.isBlank()) {
            emptySet()
        } else {
            appointments
                .filter { it.serviceName.contains(serviceFilterName, ignoreCase = true) }
                .map { it.customerPhone }
                .toSet()
        }

        return customers.filter { customer ->
            // 1. Strict consent & STOP opt-out check
            val consent = consentByPhone[customer.phone]
            if (consent?.unsubscribedAll == true) return@filter false
            val hasRequiredConsent = when {
                segment == WhatsAppTargetSegment.UPCOMING_BIRTHDAY -> consent?.waBirthdayFestival == true
                category == WhatsAppTemplateCategory.MARKETING -> consent?.waPromotionalOffers == true
                else -> (consent?.waHaircutReminders == true || consent?.waAppointmentUpdates == true)
            }
            if (!hasRequiredConsent) return@filter false

            // 2. Segment matching
            val lastDay = customer.lastHaircutEpochDay
            val daysSince = lastDay?.let { DateUtils.daysBetween(it, todayEpochDay) }
            val daysLeft = daysSince?.let { customer.frequencyDays - it }

            when (segment) {
                WhatsAppTargetSegment.ALL_ELIGIBLE -> true
                WhatsAppTargetSegment.NEW_CUSTOMERS -> customer.totalVisits <= 1
                WhatsAppTargetSegment.REGULAR -> customer.totalVisits in 3..5
                WhatsAppTargetSegment.LOYAL -> customer.totalVisits >= 6
                WhatsAppTargetSegment.DUE_FOR_CUT ->
                    daysLeft != null && daysLeft in 0..7 && !upcomingConfirmedPhones.contains(customer.phone)
                WhatsAppTargetSegment.OVERDUE ->
                    daysLeft != null && daysLeft < 0 && !upcomingConfirmedPhones.contains(customer.phone)
                WhatsAppTargetSegment.INACTIVE_30 -> daysSince != null && daysSince >= 30
                WhatsAppTargetSegment.INACTIVE_60 -> daysSince != null && daysSince >= 60
                WhatsAppTargetSegment.INACTIVE_90 -> daysSince != null && daysSince >= 90
                WhatsAppTargetSegment.UPCOMING_BIRTHDAY -> isBirthdaySoon(consent?.birthdayDayMonth.orEmpty(), 14)
                WhatsAppTargetSegment.MEMBERSHIP -> customer.loyaltyPoints >= 300
                WhatsAppTargetSegment.SPECIFIC_SERVICE -> servicePhones.contains(customer.phone)
                WhatsAppTargetSegment.SELECTED_INDIVIDUALS -> selectedCustomerIds.contains(customer.id)
                else -> false
            }
        }
    }

    private fun isBirthdaySoon(ddMm: String, withinDays: Int): Boolean {
        val parts = ddMm.split("/", "-")
        if (parts.size < 2) return false
        val day = parts[0].toIntOrNull() ?: return false
        val month = parts[1].toIntOrNull() ?: return false
        if (day !in 1..31 || month !in 1..12) return false

        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis < now.timeInMillis - 86_400_000L) {
                add(Calendar.YEAR, 1)
            }
        }
        val diffDays = (candidate.timeInMillis - now.timeInMillis) / 86_400_000L
        return diffDays in 0..withinDays
    }
}

/**
 * Lightweight HTTPS client for the salon's Firebase Cloud Functions backend.
 * Zero Meta access tokens, App Secrets, or webhook verify tokens ever touch the Android app.
 */
class WhatsAppCloudClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private fun isSafePublicHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { java.net.URI(rawUrl) }.getOrNull() ?: return false
        if (!"https".equals(uri.scheme, ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) return false
        val ipv4 = host.split(".")
        if (ipv4.size == 4 && ipv4.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4[0].toInt()
            val b = ipv4[1].toInt()
            if (a == 10 || a == 127 || a == 0) return false
            if (a == 169 && b == 254) return false
            if (a == 192 && b == 168) return false
            if (a == 172 && b in 16..31) return false
        }
        return true
    }

    suspend fun sendViaBackend(
        backendBaseUrl: String,
        salonId: Long,
        phoneNumberId: String,
        toPhone: String,
        templateName: String,
        languageCode: String,
        bodyPreview: String,
        category: String,
        dedupKey: String,
        authToken: String? = null
    ): WhatsAppApiResult = withContext(Dispatchers.IO) {
        val cleanUrl = backendBaseUrl.trim().trimEnd('/')
        if (cleanUrl.isBlank() || phoneNumberId.isBlank()) {
            return@withContext WhatsAppApiResult.NotConnected()
        }
        if (!isSafePublicHttpsUrl(cleanUrl)) {
            return@withContext WhatsAppApiResult.Failed("Backend URL must be a public HTTPS endpoint.")
        }

        val payload = JSONObject().apply {
            put("salonId", salonId)
            put("phoneNumberId", phoneNumberId)
            put("to", normalizeE164India(toPhone))
            put("templateName", templateName)
            put("languageCode", languageCode)
            put("body", bodyPreview)
            put("category", category)
            put("dedupKey", dedupKey)
        }

        val reqBuilder = Request.Builder()
            .url("$cleanUrl/sendWhatsAppMessage")
            .post(payload.toString().toRequestBody(jsonMediaType))
        if (!authToken.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $authToken")
        }

        runCatching {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val err = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                    return@withContext WhatsAppApiResult.Failed(
                        err.ifBlank { "Backend returned HTTP ${resp.code}. Verify Meta credentials & Cloud Function deployment." }
                    )
                }
                val parsed = runCatching { JSONObject(body) }.getOrNull()
                WhatsAppApiResult.Success(
                    metaMessageId = parsed?.optString("messageId")?.takeIf { it.isNotBlank() },
                    info = parsed?.optString("status")?.ifBlank { "QUEUED" } ?: "QUEUED"
                )
            }
        }.getOrElse { ex ->
            WhatsAppApiResult.Failed("Could not reach backend: ${ex.localizedMessage ?: "Network error"}")
        }
    }

    suspend fun verifyConnection(
        backendBaseUrl: String,
        salonId: Long,
        phoneNumberId: String,
        wabaId: String,
        authToken: String? = null
    ): WhatsAppApiResult = withContext(Dispatchers.IO) {
        val cleanUrl = backendBaseUrl.trim().trimEnd('/')
        if (cleanUrl.isBlank() || phoneNumberId.isBlank() || wabaId.isBlank()) {
            return@withContext WhatsAppApiResult.NotConnected("Enter Backend URL, Phone Number ID, and WABA ID to verify.")
        }
        if (!isSafePublicHttpsUrl(cleanUrl)) {
            return@withContext WhatsAppApiResult.Failed("Backend URL must be a public HTTPS endpoint.")
        }

        val payload = JSONObject().apply {
            put("salonId", salonId)
            put("phoneNumberId", phoneNumberId)
            put("wabaId", wabaId)
        }

        val reqBuilder = Request.Builder()
            .url("$cleanUrl/connectWhatsApp")
            .post(payload.toString().toRequestBody(jsonMediaType))
        if (!authToken.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $authToken")
        }

        runCatching {
            http.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val err = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                    return@withContext WhatsAppApiResult.Failed(
                        err.ifBlank { "Verification failed (HTTP ${resp.code}). Confirm Meta token secret is set on Firebase Functions." }
                    )
                }
                WhatsAppApiResult.Success(info = "Connected & verified via backend")
            }
        }.getOrElse { ex ->
            WhatsAppApiResult.Failed("Backend unreachable: ${ex.localizedMessage ?: "Network error"}")
        }
    }

    private fun normalizeE164India(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length == 10) "91$digits" else digits
    }
}
