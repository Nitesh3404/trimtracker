package com.example.ui.screens.engagement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppInboxMessageEntity
import com.example.data.model.WhatsAppMessageLogEntity
import com.example.data.model.WhatsAppMessageStatus
import com.example.data.util.DateUtils
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen

@Composable
fun EngagementReportsTab(
    logs: List<WhatsAppMessageLogEntity>,
    inbox: List<WhatsAppInboxMessageEntity>,
    consents: List<WhatsAppConsentEntity>
) {
    var subView by remember { mutableIntStateOf(0) } // 0=Delivery Logs, 1=Inbox, 2=Consent Audit

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subView == 0, onClick = { subView = 0 }, label = { Text("Delivery & Queue (${logs.size})") })
                FilterChip(selected = subView == 1, onClick = { subView = 1 }, label = { Text("Inbox (${inbox.size})") })
                FilterChip(selected = subView == 2, onClick = { subView = 2 }, label = { Text("Consents (${consents.size})") })
            }
        }

        when (subView) {
            0 -> {
                item { SectionHeader(title = "Message Queue & Audit Log") }
                if (logs.isEmpty()) {
                    item {
                        Text(
                            "No WhatsApp message logs yet. Real delivery reports will appear here after booking events or campaigns run via your connected Firebase backend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        val color = when (log.status) {
                            WhatsAppMessageStatus.DELIVERED, WhatsAppMessageStatus.READ -> StatusVisitedGreen
                            WhatsAppMessageStatus.SENT -> DeepForestGreen
                            WhatsAppMessageStatus.SCHEDULED -> StatusDueTodayAmber
                            else -> StatusOverdueRed
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${log.customerName} (+91 ${log.customerPhone})", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    StatusPill(log.status.replace("_", " "), color)
                                }
                                Text("${log.triggerEvent} · ${log.category} · ${DateUtils.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(log.renderedBody, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                if (!log.errorReason.isNullOrBlank()) {
                                    Text("Reason: ${log.errorReason}", style = MaterialTheme.typography.labelSmall, color = StatusOverdueRed)
                                }
                                if (!log.metaMessageId.isNullOrBlank()) {
                                    Text("Meta ID: ${log.metaMessageId}", style = MaterialTheme.typography.labelSmall, color = StatusVisitedGreen)
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                item { SectionHeader(title = "Customer Conversation Inbox") }
                if (inbox.isEmpty()) {
                    item {
                        Text(
                            "No incoming WhatsApp replies yet. Configure your Meta webhook URL in Firebase Cloud Functions to receive live replies (Confirm, Reschedule, Cancel, Claim Offer, STOP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(inbox, key = { it.id }) { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${msg.customerName} · ${msg.actionType}", style = MaterialTheme.typography.labelLarge)
                                    StatusPill(msg.direction, if (msg.direction == "INCOMING") DeepForestGreen else StatusVisitedGreen)
                                }
                                Text(msg.body, style = MaterialTheme.typography.bodySmall)
                                Text(DateUtils.formatTimestamp(msg.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            2 -> {
                item { SectionHeader(title = "Customer Consent & STOP Audit Log") }
                if (consents.isEmpty()) {
                    item {
                        Text(
                            "No customer WhatsApp consent records yet. Marketing consent defaults to OFF and is only saved when a customer explicitly opts in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(consents, key = { "${it.salonId}-${it.phone}" }) { c ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("+91 ${c.phone}", style = MaterialTheme.typography.labelLarge)
                                    StatusPill(
                                        if (c.unsubscribedAll) "UNSUBSCRIBED" else "ACTIVE",
                                        if (c.unsubscribedAll) StatusOverdueRed else StatusVisitedGreen
                                    )
                                }
                                Text(
                                    "Haircut: ${if (c.waHaircutReminders) "Yes" else "No"} · Appts: ${if (c.waAppointmentUpdates) "Yes" else "No"} · Offers: ${if (c.waPromotionalOffers) "Yes" else "No"} · Birthday: ${if (c.waBirthdayFestival) "Yes" else "No"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Source: ${c.consentSource} · ${DateUtils.formatTimestamp(c.updatedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
