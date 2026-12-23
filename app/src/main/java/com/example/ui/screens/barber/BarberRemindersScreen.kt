package com.example.ui.screens.barber

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppointmentStatus
import com.example.data.model.ReminderChannel
import com.example.data.util.DateUtils
import com.example.ui.components.SectionHeader
import com.example.ui.components.SimulatedBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.RubyAlert
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarberRemindersScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val today = remember { DateUtils.todayEpochDay() }
    val salonId = state.barberSalon?.id ?: -1L
    val customers = state.customers.filter { it.salonId == salonId }
    val activeApptsPhones = state.appointments
        .filter { it.salonId == salonId && it.dateEpochDay >= today && it.status in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS) }
        .map { it.customerPhone }
        .toSet()

    val dueTargets = customers.filter { c ->
        val last = c.lastHaircutEpochDay ?: return@filter false
        val daysLeft = c.frequencyDays - DateUtils.daysBetween(last, today)
        daysLeft <= 3 && !activeApptsPhones.contains(c.phone)
    }

    var selectedChannel by remember { mutableStateOf(ReminderChannel.WHATSAPP) }
    var selectedCustomerId by remember { mutableStateOf(dueTargets.firstOrNull()?.id ?: customers.firstOrNull()?.id) }
    var messageText by remember { mutableStateOf("Time for a fresh look! Your favourite barber is ready to welcome you back. Book now to skip the wait!") }

    val targetCustomer = customers.firstOrNull { it.id == selectedCustomerId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Reminders", style = MaterialTheme.typography.headlineLarge)
                    Text("Auto-stops when a confirmed booking exists", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SimulatedBadge("SIMULATED")
            }
        }

        // Automation Rule Cards
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Automated Cadence Rules", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                    Text("• 3 days before recommended haircut date (Push / In-App)", style = MaterialTheme.typography.bodySmall)
                    Text("• On recommended haircut date (WhatsApp Business API)", style = MaterialTheme.typography.bodySmall)
                    Text("• 7 days overdue if unbooked (SMS + Special Offer)", style = MaterialTheme.typography.bodySmall)
                    Text("• Respects opt-outs & pauses automatically after booking", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
                }
            }
        }

        // Due & Overdue Quick Trigger
        item {
            SectionHeader(title = "Eligible Now (${dueTargets.size})")
            Spacer(Modifier.height(6.dp))
            if (dueTargets.isEmpty()) {
                Text("All due customers already have upcoming confirmed bookings!", style = MaterialTheme.typography.bodySmall, color = EmeraldGreen)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dueTargets.forEach { c ->
                        val daysSince = c.lastHaircutEpochDay?.let { DateUtils.daysBetween(it, today) } ?: 0
                        val overdue = daysSince - c.frequencyDays
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (overdue > 0) RubyAlert.copy(alpha = 0.45f) else AmberWarn.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Last cut ${daysSince}d ago · Cycle ${c.frequencyDays}d", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusPill(
                                        if (overdue > 0) "Overdue +${overdue}d" else "Due in ${-overdue}d",
                                        if (overdue > 0) RubyAlert else AmberWarn
                                    )
                                }
                                Button(
                                    onClick = {
                                        vm.sendManualReminder(
                                            c,
                                            "Time for a fresh look!",
                                            "Hey ${c.name.split(" ").first()}, it's been $daysSince days since your last haircut. ${c.preferredBarber} is ready to welcome you back!",
                                            selectedChannel
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = MatteBlack),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Send, contentDescription = "Send", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Send", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual Composer
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Send Personalized Reminder", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ReminderChannel.WHATSAPP, ReminderChannel.SMS, ReminderChannel.PUSH, ReminderChannel.IN_APP).forEach { ch ->
                            FilterChip(selected = selectedChannel == ch, onClick = { selectedChannel = ch }, label = { Text(ch) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        customers.take(6).forEach { c ->
                            FilterChip(selected = selectedCustomerId == c.id, onClick = { selectedCustomerId = c.id }, label = { Text(c.name.split(" ").first()) })
                        }
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Message Body") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            targetCustomer?.let { vm.sendManualReminder(it, "Personal Note from ${state.barberSalon?.name}", messageText, selectedChannel) }
                        },
                        enabled = targetCustomer != null && messageText.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send via $selectedChannel (Simulated)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Delivery Log
        item { SectionHeader(title = "Reminder Activity Log") }
        items(state.reminders.filter { it.salonId == salonId }, key = { it.id }) { r ->
            val chColor = when (r.channel) {
                ReminderChannel.WHATSAPP -> WhatsAppGreen
                ReminderChannel.SMS -> InfoBlue
                ReminderChannel.PUSH -> PremiumGold
                else -> EmeraldGreen
            }
            val chIcon = when (r.channel) {
                ReminderChannel.WHATSAPP -> Icons.Filled.Chat
                ReminderChannel.SMS -> Icons.Filled.Sms
                else -> Icons.Filled.NotificationsActive
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(chIcon, contentDescription = null, tint = chColor, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.customerName} · ${r.title}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            StatusPill(r.channel, chColor)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(r.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${DateUtils.formatTimestamp(r.createdAt)} · Simulated delivery", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                    }
                }
            }
        }
    }
}
