package com.example.ui.screens.engagement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppointmentStatus
import com.example.data.model.WhatsAppMessageStatus
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.util.DateUtils
import com.example.data.whatsapp.WA_NOT_CONNECTED_BANNER
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel
import com.example.ui.viewmodel.WhatsAppEngagementViewModel

@Composable
fun CustomerEngagementScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    engagementVm: WhatsAppEngagementViewModel = viewModel()
) {
    val engState by engagementVm.uiState.collectAsStateWithLifecycle()
    val salon = state.barberSalon ?: return
    val settings = engState.settingsFor(salon.id)
    val logs = engState.logsFor(salon.id)
    val consents = engState.consentsFor(salon.id)
    val campaigns = engState.campaignsFor(salon.id)
    val templates = engState.templatesFor(salon.id)
    val inbox = engState.inboxFor(salon.id)

    LaunchedEffect(salon.id, salon.name) {
        engagementVm.ensureDefaults(salon.id, salon.name)
    }

    LaunchedEffect(engState.statusBanner) {
        val msg = engState.statusBanner
        if (msg != null) {
            vm.showMessage(msg)
            engagementVm.clearBanner()
        }
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Reminders, 1=Campaigns, 2=Templates, 3=Reports, 4=Settings

    // Real DB statistics only — ZERO fictional numbers
    val sentCount = logs.count { it.status in setOf(WhatsAppMessageStatus.SENT, WhatsAppMessageStatus.DELIVERED, WhatsAppMessageStatus.READ) }
    val deliveredCount = logs.count { it.status in setOf(WhatsAppMessageStatus.DELIVERED, WhatsAppMessageStatus.READ) }
    val readCount = logs.count { it.status == WhatsAppMessageStatus.READ }
    val failedCount = logs.count { it.status == WhatsAppMessageStatus.FAILED }
    val scheduledCount = logs.count { it.status == WhatsAppMessageStatus.SCHEDULED }
    val optOutCount = consents.count { it.unsubscribedAll }
    val bookingsFromReminders = logs.count { it.generatedBookingId != null }
    val conversionPct = if (sentCount == 0) 0 else (bookingsFromReminders * 100 / sentCount)
    val estMonthlyCost = engState.monthlyEstimatedCostInr(salon.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customer Engagement",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Official Meta WhatsApp Business Cloud API · ${salon.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = if (settings.isConnected) "Connected" else "Not Connected",
                    color = if (settings.isConnected) StatusVisitedGreen else StatusOverdueRed
                )
            }

            // Honest Disconnected Banner
            if (!settings.isConnected) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = StatusOverdueRed.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StatusOverdueRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("wa_not_connected_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Not connected",
                            tint = StatusOverdueRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = WA_NOT_CONNECTED_BANNER,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { activeTab = 4 }) {
                            Text("Setup", fontWeight = FontWeight.Bold, color = DeepForestGreen)
                        }
                    }
                }
            }

            // Scrollable section tabs
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Reminders",
                    "Campaigns",
                    "Templates",
                    "Reports & Inbox",
                    "WhatsApp Settings"
                ).forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepForestGreen,
                            selectedLabelColor = WarmIvory
                        ),
                        modifier = Modifier.testTag("engagement_tab_$idx")
                    )
                }
            }
        }

        // Real Analytics Summary Strip (only on Reminders & Reports tabs)
        if (activeTab == 0 || activeTab == 3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RealStatChip("Sent", "$sentCount")
                RealStatChip("Delivered", "$deliveredCount")
                RealStatChip("Read", "$readCount")
                RealStatChip("Failed", "$failedCount")
                RealStatChip("Scheduled", "$scheduledCount")
                RealStatChip("Opt-Outs", "$optOutCount")
                RealStatChip("Bookings", "$bookingsFromReminders")
                RealStatChip("Conv.", "$conversionPct%")
                RealStatChip("Est. Spend", "₹${"%.2f".format(estMonthlyCost)}")
            }
        }

        // Tab Content
        when (activeTab) {
            0 -> AutomatedRemindersTab(
                state = state,
                salonId = salon.id,
                settings = settings,
                onSaveSettings = { engagementVm.saveSettings(it) },
                onOpenSettings = { activeTab = 4 },
                onOpenCampaigns = { activeTab = 1 }
            )
            1 -> EngagementCampaignsTab(
                state = state,
                salon = salon,
                settings = settings,
                campaigns = campaigns,
                consents = consents,
                templates = templates,
                monthlySpentInr = estMonthlyCost,
                onSaveCampaign = { camp, sendNow ->
                    engagementVm.saveCampaign(camp, salon, state, sendNow)
                },
                onUpdateCampaignStatus = { camp, status ->
                    engagementVm.updateCampaignStatus(camp, status)
                },
                onDeleteCampaign = { engagementVm.deleteCampaign(it) },
                onSendTest = { phone, body -> engagementVm.sendTestMessage(salon, phone, body) }
            )
            2 -> EngagementTemplatesTab(
                salon = salon,
                templates = templates,
                isConnected = settings.isConnected,
                onSaveTemplate = { engagementVm.saveTemplate(it) },
                onSubmitTemplate = { engagementVm.submitTemplate(it) },
                onDeleteTemplate = { engagementVm.deleteTemplate(it) }
            )
            3 -> EngagementReportsTab(
                logs = logs,
                inbox = inbox,
                consents = consents
            )
            4 -> EngagementSettingsTab(
                settings = settings,
                monthlySpentInr = estMonthlyCost,
                isBusy = engState.isBusy,
                onSave = { engagementVm.saveSettings(it) },
                onConnect = { engagementVm.connectWhatsApp(it) },
                onDisconnect = { engagementVm.disconnectWhatsApp(salon.id) }
            )
        }
    }
}

@Composable
private fun RealStatChip(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = value,
                fontFamily = StatFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AutomatedRemindersTab(
    state: TrimTrackUiState,
    salonId: Long,
    settings: WhatsAppSettingsEntity,
    onSaveSettings: (WhatsAppSettingsEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCampaigns: () -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    val customers = state.customers.filter { it.salonId == salonId }
    val activeBookedPhones = state.appointments
        .filter {
            it.salonId == salonId &&
                it.dateEpochDay >= today &&
                it.status in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING, AppointmentStatus.IN_PROGRESS)
        }
        .map { it.customerPhone }
        .toSet()

    val dueCustomers = customers.filter { c ->
        val last = c.lastHaircutEpochDay ?: return@filter false
        val daysLeft = c.frequencyDays - DateUtils.daysBetween(last, today)
        daysLeft <= 7 && !activeBookedPhones.contains(c.phone)
    }.sortedBy { c ->
        val last = c.lastHaircutEpochDay ?: today
        c.frequencyDays - DateUtils.daysBetween(last, today)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Haircut Reminder Cadence
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = DeepForestGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Automatic Haircut Reminders", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Calculated from each customer's last haircut and preferred frequency. Automatically stops once they confirm a booking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CadenceSwitch("7 days before due date (optional)", settings.remind7DaysBefore) {
                        onSaveSettings(settings.copy(remind7DaysBefore = it))
                    }
                    CadenceSwitch("3 days before due date", settings.remind3DaysBefore) {
                        onSaveSettings(settings.copy(remind3DaysBefore = it))
                    }
                    CadenceSwitch("On recommended haircut date", settings.remindOnDueDate) {
                        onSaveSettings(settings.copy(remindOnDueDate = it))
                    }
                    CadenceSwitch("3 days overdue (optional)", settings.remind3DaysAfter) {
                        onSaveSettings(settings.copy(remind3DaysAfter = it))
                    }
                    CadenceSwitch("7 days overdue if unbooked", settings.remind7DaysAfter) {
                        onSaveSettings(settings.copy(remind7DaysAfter = it))
                    }
                }
            }
        }

        // Appointment Lifecycle Events
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = ChampagneGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Automatic Appointment Messages", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Covers requested, confirmed, rejected, rescheduled, cancelled, turn approaching, completed, payment confirmation, receipt & feedback request.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CadenceSwitch("Booking lifecycle updates", settings.autoBookingEventsEnabled) {
                        onSaveSettings(settings.copy(autoBookingEventsEnabled = it))
                    }
                    CadenceSwitch("24 hours before appointment", settings.autoAppt24hBefore) {
                        onSaveSettings(settings.copy(autoAppt24hBefore = it))
                    }
                    CadenceSwitch("1 hour before appointment", settings.autoAppt1hBefore) {
                        onSaveSettings(settings.copy(autoAppt1hBefore = it))
                    }
                }
            }
        }

        // Retention & Occasion Automation
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = DeepForestGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Retention, Birthdays & Festivals", style = MaterialTheme.typography.titleMedium)
                    }
                    CadenceSwitch("30 days inactive — Friendly reminder", settings.retention30Enabled) {
                        onSaveSettings(settings.copy(retention30Enabled = it))
                    }
                    CadenceSwitch("60 days inactive — Return invitation", settings.retention60Enabled) {
                        onSaveSettings(settings.copy(retention60Enabled = it))
                    }
                    CadenceSwitch("90 days inactive — Special discount", settings.retention90Enabled) {
                        onSaveSettings(settings.copy(retention90Enabled = it))
                    }
                    CadenceSwitch("Customer birthday greetings (consent required)", settings.birthdayAutomationEnabled) {
                        onSaveSettings(settings.copy(birthdayAutomationEnabled = it))
                    }
                    CadenceSwitch("Festival offers (Diwali, Holi, Eid, New Year…)", settings.festivalAutomationEnabled) {
                        onSaveSettings(settings.copy(festivalAutomationEnabled = it))
                    }
                }
            }
        }

        // Upcoming Due Queue (real customer data)
        item {
            SectionHeader(title = "Due & Overdue Without Booking (${dueCustomers.size})")
        }
        if (dueCustomers.isEmpty()) {
            item {
                Text(
                    "All due customers already have an active confirmed appointment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusVisitedGreen
                )
            }
        } else {
            items(dueCustomers, key = { it.id }) { c ->
                val last = c.lastHaircutEpochDay ?: today
                val daysSince = DateUtils.daysBetween(last, today)
                val daysLeft = c.frequencyDays - daysSince
                val nextCut = DateUtils.nextRecommendedEpochDay(last, c.frequencyDays)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (daysLeft < 0) StatusOverdueRed.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Last: ${DateUtils.formatDate(last, "d MMM")} · Next: ${DateUtils.formatDate(nextCut, "d MMM")} (${c.frequencyDays}d cycle)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (daysLeft < 0) "Overdue ${-daysLeft}d" else if (daysLeft == 0) "Due Today" else "In ${daysLeft}d",
                            color = if (daysLeft < 0) StatusOverdueRed else if (daysLeft == 0) StatusDueTodayAmber else DeepForestGreen
                        )
                    }
                }
            }
        }

        // Quick Actions
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onOpenCampaigns,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("New Campaign", fontWeight = FontWeight.SemiBold)
                }
                Surface(
                    onClick = onOpenSettings,
                    color = SageSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WA Settings", color = DeepForestGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CadenceSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
