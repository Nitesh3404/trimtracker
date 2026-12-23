package com.example.ui.screens.engagement

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SalonEntity
import com.example.data.model.WhatsAppCampaignEntity
import com.example.data.model.WhatsAppCampaignStatus
import com.example.data.model.WhatsAppCampaignType
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.model.WhatsAppTargetSegment
import com.example.data.model.WhatsAppTemplateCategory
import com.example.data.model.WhatsAppTemplateEntity
import com.example.data.util.DateUtils
import com.example.data.whatsapp.WhatsAppTargetingEngine
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngagementCampaignsTab(
    state: TrimTrackUiState,
    salon: SalonEntity,
    settings: WhatsAppSettingsEntity,
    campaigns: List<WhatsAppCampaignEntity>,
    consents: List<WhatsAppConsentEntity>,
    templates: List<WhatsAppTemplateEntity>,
    monthlySpentInr: Double,
    onSaveCampaign: (WhatsAppCampaignEntity, Boolean) -> Unit,
    onUpdateCampaignStatus: (WhatsAppCampaignEntity, String) -> Unit,
    onDeleteCampaign: (Long) -> Unit,
    onSendTest: (String, String) -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    val salonCustomers = state.customers.filter { it.salonId == salon.id }
    val salonAppts = state.appointments.filter { it.salonId == salon.id }

    var campaignType by remember { mutableStateOf(WhatsAppCampaignType.HAIRCUT_DISCOUNT) }
    var category by remember { mutableStateOf(WhatsAppTemplateCategory.MARKETING) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var discountLabel by remember { mutableStateOf("20% OFF") }
    var couponCode by remember { mutableStateOf("FRESH20") }
    var serviceFilter by remember { mutableStateOf("") }
    var targetSegment by remember { mutableStateOf(WhatsAppTargetSegment.ALL_ELIGIBLE) }
    var promoPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceRule by remember { mutableStateOf("MONTHLY") }
    var scheduleDaysAhead by remember { mutableStateOf("0") }
    var testPhone by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) promoPhotoUri = uri
    }

    val eligibleCount = remember(salonCustomers, consents, salonAppts, targetSegment, category, serviceFilter) {
        WhatsAppTargetingEngine.filterEligibleCustomers(
            customers = salonCustomers,
            consents = consents,
            appointments = salonAppts,
            segment = targetSegment,
            category = category,
            serviceFilterName = serviceFilter
        ).size
    }
    val unitCost = if (category == WhatsAppTemplateCategory.MARKETING) settings.costPerMarketingInr else settings.costPerUtilityInr
    val estCost = eligibleCount * unitCost

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Create Campaign or Announcement", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            WhatsAppCampaignType.HAIRCUT_DISCOUNT,
                            WhatsAppCampaignType.FESTIVAL_OFFER,
                            WhatsAppCampaignType.NEW_CUSTOMER,
                            WhatsAppCampaignType.COMBO_OFFER,
                            WhatsAppCampaignType.BIRTHDAY,
                            WhatsAppCampaignType.WEEKEND_SPECIAL,
                            WhatsAppCampaignType.MEMBERSHIP,
                            WhatsAppCampaignType.LOYALTY_REWARD,
                            WhatsAppCampaignType.REFERRAL,
                            WhatsAppCampaignType.NEW_SERVICE,
                            WhatsAppCampaignType.LIMITED_TIME,
                            WhatsAppCampaignType.WIN_BACK,
                            WhatsAppCampaignType.ANNOUNCEMENT
                        ).forEach { type ->
                            FilterChip(
                                selected = campaignType == type,
                                onClick = {
                                    campaignType = type
                                    category = if (type == WhatsAppCampaignType.ANNOUNCEMENT) {
                                        WhatsAppTemplateCategory.UTILITY
                                    } else {
                                        WhatsAppTemplateCategory.MARKETING
                                    }
                                },
                                label = { Text(type) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Offer / Announcement Title *") },
                        modifier = Modifier.fillMaxWidth().testTag("wa_campaign_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Message Description *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountLabel,
                            onValueChange = { discountLabel = it },
                            label = { Text("Discount") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = couponCode,
                            onValueChange = { couponCode = it.uppercase() },
                            label = { Text("Coupon Code") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Smart Customer Targeting (all 13 segments)
                    Text("Target Customer Group", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WhatsAppTargetSegment.all.forEach { seg ->
                            FilterChip(
                                selected = targetSegment == seg,
                                onClick = { targetSegment = seg },
                                label = { Text(WhatsAppTargetSegment.label(seg)) }
                            )
                        }
                    }
                    if (targetSegment == WhatsAppTargetSegment.SPECIFIC_SERVICE) {
                        OutlinedTextField(
                            value = serviceFilter,
                            onValueChange = { serviceFilter = it },
                            label = { Text("Service keyword (e.g. Beard, Fade)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // Honest Recipient & Cost Summary
                    Surface(
                        color = SageSoft.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Eligible Consented Recipients: $eligibleCount / ${salonCustomers.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepForestGreen
                            )
                            Text(
                                "Category: $category · Est. Cost: ₹${"%.2f".format(estCost)} · Budget Remaining: ₹${"%.0f".format((settings.monthlyBudgetInr - monthlySpentInr).coerceAtLeast(0.0))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepForestGreen
                            )
                            Text(
                                "Excludes unsubscribed customers & accounts without explicit consent.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Promo Photo + Recurring + Schedule
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Pick promo photo", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (promoPhotoUri != null) "Photo Attached" else "Promo Photo")
                        }
                        OutlinedTextField(
                            value = scheduleDaysAhead,
                            onValueChange = { scheduleDaysAhead = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Send in (days)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recurring campaign ($recurrenceRule)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isRecurring, onCheckedChange = { isRecurring = it })
                    }

                    // WhatsApp-style Live Preview Bubble
                    Surface(
                        color = WarmIvory,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("LIVE WHATSAPP PREVIEW", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(title.ifBlank { "Your campaign title" }, style = MaterialTheme.typography.titleSmall, color = DeepForestGreen)
                            Text(description.ifBlank { "Write your message above to preview it here." }, style = MaterialTheme.typography.bodySmall, color = DeepForestGreen)
                            if (couponCode.isNotBlank()) {
                                Text("Use code: $couponCode ($discountLabel)", style = MaterialTheme.typography.labelMedium, color = DeepForestGreen)
                            }
                            if (category == WhatsAppTemplateCategory.MARKETING) {
                                Text("Reply STOP to unsubscribe from promotional messages.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val daysAhead = scheduleDaysAhead.toLongOrNull() ?: 0L
                                val camp = WhatsAppCampaignEntity(
                                    salonId = salon.id,
                                    campaignType = campaignType,
                                    category = category,
                                    title = title.trim(),
                                    description = description.trim(),
                                    discountLabel = discountLabel.trim(),
                                    couponCode = couponCode.trim(),
                                    promoPhotoUri = promoPhotoUri?.toString(),
                                    startEpochDay = today + daysAhead,
                                    expiryEpochDay = today + daysAhead + 7,
                                    targetSegment = targetSegment,
                                    serviceFilterName = serviceFilter.trim(),
                                    templateId = templates.firstOrNull()?.id,
                                    scheduledAtMillis = System.currentTimeMillis() + (daysAhead * 86_400_000L),
                                    isRecurring = isRecurring,
                                    recurrenceRule = if (isRecurring) recurrenceRule else "NONE"
                                )
                                onSaveCampaign(camp, daysAhead == 0L)
                                title = ""
                                description = ""
                            },
                            enabled = title.isNotBlank() && description.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wa_save_campaign_btn")
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if ((scheduleDaysAhead.toLongOrNull() ?: 0L) == 0L) "Queue Campaign" else "Schedule", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Authorized Test Send
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = testPhone,
                            onValueChange = { testPhone = it.filter { ch -> ch.isDigit() }.take(12) },
                            label = { Text("Authorized test number") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedButton(
                            onClick = { onSendTest(testPhone, "${title.ifBlank { "Test" }}\n\n${description.ifBlank { "TrimTrack WhatsApp connection test." }}") },
                            enabled = testPhone.length >= 10,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Test")
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Saved & Scheduled Campaigns (${campaigns.size})") }
        if (campaigns.isEmpty()) {
            item {
                Text(
                    "No campaigns yet. Create one above to target consented customers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(campaigns, key = { it.id }) { camp ->
                val pillColor = when (camp.status) {
                    WhatsAppCampaignStatus.SENT -> StatusVisitedGreen
                    WhatsAppCampaignStatus.BLOCKED_NOT_CONNECTED, WhatsAppCampaignStatus.CANCELLED -> StatusOverdueRed
                    WhatsAppCampaignStatus.PAUSED -> StatusDueTodayAmber
                    else -> DeepForestGreen
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(camp.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(camp.status.replace("_", " "), pillColor)
                        }
                        Text("${camp.campaignType} · ${WhatsAppTargetSegment.label(camp.targetSegment)} · ${camp.recipientCount} recipients · Est. ₹${"%.2f".format(camp.estimatedCostInr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (camp.status == WhatsAppCampaignStatus.SCHEDULED) {
                                IconButton(onClick = { onUpdateCampaignStatus(camp, WhatsAppCampaignStatus.PAUSED) }) {
                                    Icon(Icons.Filled.Pause, contentDescription = "Pause campaign")
                                }
                            } else if (camp.status == WhatsAppCampaignStatus.PAUSED) {
                                IconButton(onClick = { onUpdateCampaignStatus(camp, WhatsAppCampaignStatus.SCHEDULED) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Resume campaign")
                                }
                            }
                            if (camp.status != WhatsAppCampaignStatus.CANCELLED && camp.status != WhatsAppCampaignStatus.SENT) {
                                IconButton(onClick = { onUpdateCampaignStatus(camp, WhatsAppCampaignStatus.CANCELLED) }) {
                                    Icon(Icons.Filled.Cancel, contentDescription = "Cancel campaign", tint = StatusDueTodayAmber)
                                }
                            }
                            IconButton(onClick = { onDeleteCampaign(camp.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete campaign", tint = StatusOverdueRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
