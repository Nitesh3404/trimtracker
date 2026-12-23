package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.TrimTrackDatabase
import com.example.data.model.SalonEntity
import com.example.data.model.WhatsAppCampaignEntity
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppInboxMessageEntity
import com.example.data.model.WhatsAppMessageLogEntity
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.model.WhatsAppTemplateEntity
import com.example.data.repository.RepoResult
import com.example.data.repository.WhatsAppRepository
import com.example.data.whatsapp.WhatsAppApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EngagementUiState(
    val settingsList: List<WhatsAppSettingsEntity> = emptyList(),
    val templates: List<WhatsAppTemplateEntity> = emptyList(),
    val campaigns: List<WhatsAppCampaignEntity> = emptyList(),
    val messageLogs: List<WhatsAppMessageLogEntity> = emptyList(),
    val consents: List<WhatsAppConsentEntity> = emptyList(),
    val inboxMessages: List<WhatsAppInboxMessageEntity> = emptyList(),
    val isBusy: Boolean = false,
    val statusBanner: String? = null
) {
    fun settingsFor(salonId: Long): WhatsAppSettingsEntity =
        settingsList.firstOrNull { it.salonId == salonId } ?: WhatsAppSettingsEntity(salonId = salonId)

    fun templatesFor(salonId: Long): List<WhatsAppTemplateEntity> =
        templates.filter { it.salonId == salonId }

    fun campaignsFor(salonId: Long): List<WhatsAppCampaignEntity> =
        campaigns.filter { it.salonId == salonId }

    fun logsFor(salonId: Long): List<WhatsAppMessageLogEntity> =
        messageLogs.filter { it.salonId == salonId }

    fun consentsFor(salonId: Long): List<WhatsAppConsentEntity> =
        consents.filter { it.salonId == salonId }

    fun inboxFor(salonId: Long): List<WhatsAppInboxMessageEntity> =
        inboxMessages.filter { it.salonId == salonId }

    fun monthlyEstimatedCostInr(salonId: Long): Double {
        val monthAgo = System.currentTimeMillis() - (30L * 86_400_000L)
        return logsFor(salonId)
            .filter { it.createdAt >= monthAgo && it.status in setOf("SENT", "DELIVERED", "READ", "SCHEDULED") }
            .sumOf { it.estimatedCostInr }
    }
}

class WhatsAppEngagementViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TrimTrackDatabase.getInstance(application)
    val waRepo = WhatsAppRepository(db.whatsAppDao())

    private val busyFlow = MutableStateFlow(false)
    private val bannerFlow = MutableStateFlow<String?>(null)

    private val dataPart1 = combine(
        waRepo.allSettings,
        waRepo.allTemplates,
        waRepo.allCampaigns
    ) { s, t, c -> Triple(s, t, c) }

    private val dataPart2 = combine(
        waRepo.allMessageLogs,
        waRepo.allConsents,
        waRepo.allInboxMessages
    ) { l, con, i -> Triple(l, con, i) }

    val uiState: StateFlow<EngagementUiState> = combine(
        dataPart1,
        dataPart2,
        busyFlow,
        bannerFlow
    ) { p1, p2, busy, banner ->
        EngagementUiState(
            settingsList = p1.first,
            templates = p1.second,
            campaigns = p1.third,
            messageLogs = p2.first,
            consents = p2.second,
            inboxMessages = p2.third,
            isBusy = busy,
            statusBanner = banner
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EngagementUiState())

    fun ensureDefaults(salonId: Long, salonName: String) {
        viewModelScope.launch {
            waRepo.ensureDefaultsForSalon(salonId, salonName)
        }
    }

    fun clearBanner() {
        bannerFlow.value = null
    }

    fun saveSettings(settings: WhatsAppSettingsEntity, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.saveSettings(settings)
            val msg = "WhatsApp automation settings saved."
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun connectWhatsApp(settings: WhatsAppSettingsEntity, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            busyFlow.value = true
            val res = waRepo.connectWhatsApp(settings)
            val msg = when (res) {
                is WhatsAppApiResult.Success -> "WhatsApp Business connected and verified."
                is WhatsAppApiResult.NotConnected -> res.message
                is WhatsAppApiResult.Failed -> res.message
            }
            busyFlow.value = false
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun disconnectWhatsApp(salonId: Long, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.disconnectWhatsApp(salonId)
            val msg = "WhatsApp Business disconnected. Automatic sending paused."
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun saveTemplate(template: WhatsAppTemplateEntity, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.saveTemplate(template)
            val msg = "Template '${template.displayName}' saved as ${template.approvalStatus}."
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun submitTemplate(template: WhatsAppTemplateEntity, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            val msg = when (val res = waRepo.markTemplateSubmitted(template)) {
                is WhatsAppApiResult.Success -> res.info
                is WhatsAppApiResult.NotConnected -> res.message
                is WhatsAppApiResult.Failed -> res.message
            }
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { waRepo.deleteTemplate(id) }
    }

    fun saveCampaign(
        campaign: WhatsAppCampaignEntity,
        salon: SalonEntity,
        mainState: TrimTrackUiState,
        sendNow: Boolean,
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            busyFlow.value = true
            val salonCustomers = mainState.customers.filter { it.salonId == salon.id }
            val salonConsents = uiState.value.consentsFor(salon.id)
            val salonAppts = mainState.appointments.filter { it.salonId == salon.id }
            val spent = uiState.value.monthlyEstimatedCostInr(salon.id)

            val res = waRepo.createOrSendCampaign(
                campaign = campaign,
                salon = salon,
                customers = salonCustomers,
                consents = salonConsents,
                appointments = salonAppts,
                sendNow = sendNow,
                monthlySpentInr = spent
            )
            val msg = when (res) {
                is RepoResult.Success -> res.data
                is RepoResult.Error -> res.message
            }
            busyFlow.value = false
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun updateCampaignStatus(campaign: WhatsAppCampaignEntity, status: String, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.updateCampaignStatus(campaign, status)
            val msg = "Campaign '${campaign.title}' marked $status."
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun deleteCampaign(id: Long) {
        viewModelScope.launch { waRepo.deleteCampaign(id) }
    }

    fun sendTestMessage(salon: SalonEntity, testPhone: String, body: String, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            busyFlow.value = true
            val msg = when (val res = waRepo.sendTestMessage(salon, testPhone, body)) {
                is WhatsAppApiResult.Success -> "Test message accepted by backend (${res.metaMessageId ?: res.info})."
                is WhatsAppApiResult.NotConnected -> res.message
                is WhatsAppApiResult.Failed -> res.message
            }
            busyFlow.value = false
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun saveConsent(consent: WhatsAppConsentEntity, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.saveConsent(consent)
            val msg = "Communication preferences saved."
            bannerFlow.value = msg
            onDone(msg)
        }
    }

    fun optOutByPhone(phone: String, source: String = "CUSTOMER_STOP_REQUEST", onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            waRepo.processStopOptOut(phone, source)
            val msg = "Unsubscribed from promotional & automated WhatsApp messages."
            bannerFlow.value = msg
            onDone(msg)
        }
    }
}
