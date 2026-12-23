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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentMethod
import com.example.data.util.DateUtils
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.RubyAlert
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarberAppointmentsScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    externalCreateWalkIn: Boolean?,
    onDismissExternalCreate: () -> Unit,
    externalShowBlock: Boolean,
    onDismissExternalBlock: () -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    val salon = state.barberSalon
    val salonId = salon?.id ?: -1L

    var dayFilter by remember { mutableStateOf("All") }
    var showCreateLocal by remember { mutableStateOf<Boolean?>(null) }
    var showBlockLocal by remember { mutableStateOf(false) }

    val salonAppts = state.appointments.filter { it.salonId == salonId }.filter { appt ->
        when (dayFilter) {
            "Today" -> appt.dateEpochDay == today
            "Upcoming" -> appt.dateEpochDay > today && appt.status in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.PENDING)
            "Completed" -> appt.status == AppointmentStatus.COMPLETED
            "Cancelled" -> appt.status in setOf(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW)
            else -> true
        }
    }.sortedWith(compareByDescending<com.example.data.model.AppointmentEntity> { it.dateEpochDay }.thenBy { it.startMinuteOfDay })

    val salonBlocked = state.blockedSlots.filter { it.salonId == salonId }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Appointments & Queue", style = MaterialTheme.typography.headlineLarge)
                    Text("Overlap conflict protection active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { showBlockLocal = true }) {
                        Icon(Icons.Filled.Block, contentDescription = "Block time slot", tint = RubyAlert)
                    }
                    Button(
                        onClick = { showCreateLocal = false },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("barber_new_appt_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Today", "Upcoming", "Completed", "Cancelled").forEach { f ->
                    FilterChip(selected = dayFilter == f, onClick = { dayFilter = f }, label = { Text(f) })
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (salonAppts.isEmpty()) {
                item {
                    EmptyStateCard(title = "No appointments in this view", description = "Create a booking or add a walk-in customer.")
                }
            } else {
                items(salonAppts, key = { it.id }) { appt ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            if (appt.status == AppointmentStatus.IN_PROGRESS) PremiumGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(appt.bookingCode, style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                                    if (appt.isWalkIn) StatusPill("Walk-In", AmberWarn)
                                }
                                AppointmentStatusPill(appt.status)
                            }
                            Text("${appt.customerName} (+91 ${appt.customerPhone})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${appt.serviceName} · ${appt.serviceDurationMin} min · ${DateUtils.formatInr(appt.servicePriceInr)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${DateUtils.formatShortDate(appt.dateEpochDay)} · ${DateUtils.formatTime(appt.startMinuteOfDay)} – ${DateUtils.formatTime(appt.endMinuteOfDay)} · ${appt.barberName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldGreen
                            )
                            if (appt.notes.isNotBlank()) {
                                Text("Note: ${appt.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (appt.status in setOf(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS)) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (appt.status == AppointmentStatus.PENDING) {
                                        Button(
                                            onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.CONFIRMED) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = MatteBlack),
                                            modifier = Modifier.height(40.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) { Text("Confirm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    }
                                    if (appt.status == AppointmentStatus.CONFIRMED) {
                                        Button(
                                            onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.IN_PROGRESS) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                            modifier = Modifier.height(40.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) { Text("Start Cut", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    }
                                    if (appt.status == AppointmentStatus.IN_PROGRESS || appt.status == AppointmentStatus.CONFIRMED) {
                                        Button(
                                            onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.COMPLETED) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = MatteBlack),
                                            modifier = Modifier.height(40.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) { Text("Complete & Bill", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                                    }
                                    OutlinedButton(
                                        onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.NO_SHOW) },
                                        modifier = Modifier.height(40.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) { Text("No-Show", style = MaterialTheme.typography.labelMedium) }
                                    OutlinedButton(
                                        onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.CANCELLED) },
                                        modifier = Modifier.height(40.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp)
                                    ) { Text("Cancel", color = RubyAlert, style = MaterialTheme.typography.labelMedium) }
                                }
                            }
                        }
                    }
                }
            }

            if (salonBlocked.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(title = "Blocked Time Slots")
                }
                items(salonBlocked, key = { it.id }) { block ->
                    Surface(
                        color = RubyAlert.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RubyAlert.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Block, contentDescription = null, tint = RubyAlert, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${block.barberName} · ${DateUtils.formatShortDate(block.dateEpochDay)}", style = MaterialTheme.typography.labelLarge)
                                Text("${DateUtils.formatTime(block.startMinuteOfDay)} – ${DateUtils.formatTime(block.endMinuteOfDay)} · ${block.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { vm.deleteBlockedSlot(block.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Unblock slot", tint = RubyAlert)
                            }
                        }
                    }
                }
            }
        }
    }

    val createWalkIn = showCreateLocal ?: externalCreateWalkIn
    if (createWalkIn != null && salon != null) {
        CreateBarberAppointmentDialog(
            salon = salon,
            services = state.services.filter { it.salonId == salon.id },
            defaultWalkIn = createWalkIn,
            onDismiss = { showCreateLocal = null; onDismissExternalCreate() },
            onSubmit = { name, phone, service, barber, day, startMin, method, isWalkIn, notes ->
                vm.bookAppointment(
                    salon = salon,
                    service = service,
                    barberName = barber,
                    dateEpochDay = day,
                    startMin = startMin,
                    paymentMethod = method,
                    customerNameOverride = name,
                    customerPhoneOverride = phone,
                    isWalkIn = isWalkIn,
                    notes = notes
                ) {
                    showCreateLocal = null
                    onDismissExternalCreate()
                }
            }
        )
    }

    if (showBlockLocal || externalShowBlock) {
        BlockSlotDialog(
            barberNames = listOf("All Barbers") + (salon?.barberList() ?: emptyList()),
            onDismiss = { showBlockLocal = false; onDismissExternalBlock() },
            onConfirm = { barber, day, start, end, reason ->
                vm.blockTimeSlot(barber, day, start, end, reason)
                showBlockLocal = false
                onDismissExternalBlock()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateBarberAppointmentDialog(
    salon: com.example.data.model.SalonEntity,
    services: List<com.example.data.model.ServiceEntity>,
    defaultWalkIn: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, com.example.data.model.ServiceEntity, String, Long, Int, String, Boolean, String) -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedService by remember { mutableStateOf(services.firstOrNull()) }
    var selectedBarber by remember { mutableStateOf(salon.barberList().firstOrNull() ?: "") }
    var selectedDay by remember { mutableStateOf(today) }
    var selectedStart by remember { mutableIntStateOf(16 * 60) }
    var isWalkIn by remember { mutableStateOf(defaultWalkIn) }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isWalkIn) "Add Walk-In Customer" else "Create Appointment", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isWalkIn, onClick = { isWalkIn = false }, label = { Text("Appointment") })
                    FilterChip(selected = isWalkIn, onClick = { isWalkIn = true }, label = { Text("Walk-In") })
                }
                OutlinedTextField(name, { name = it }, label = { Text("Customer Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Mobile Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Text("Service", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    services.forEach { svc ->
                        FilterChip(selected = selectedService?.id == svc.id, onClick = { selectedService = svc }, label = { Text("${svc.name} (${DateUtils.formatInr(svc.priceInr)})") })
                    }
                }
                Text("Barber", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    salon.barberList().forEach { b ->
                        FilterChip(selected = selectedBarber == b, onClick = { selectedBarber = b }, label = { Text(b) })
                    }
                }
                Text("Date", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..2).forEach { offset ->
                        val d = today + offset
                        FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(DateUtils.formatShortDate(d)) })
                    }
                }
                Text("Start Time", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10 * 60, 11 * 60, 12 * 60 + 30, 15 * 60, 16 * 60, 17 * 60, 18 * 60, 19 * 60).forEach { m ->
                        FilterChip(selected = selectedStart == m, onClick = { selectedStart = m }, label = { Text(DateUtils.formatTime(m)) })
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Hairstyle Notes") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(
                    onClick = {
                        selectedService?.let { svc ->
                            onSubmit(name, phone, svc, selectedBarber, selectedDay, selectedStart, if (isWalkIn) PaymentMethod.CASH else PaymentMethod.PAY_AT_SALON, isWalkIn, notes)
                        }
                    },
                    enabled = name.isNotBlank() && phone.length == 10 && selectedService != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumGold, contentColor = MatteBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirm Slot", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockSlotDialog(
    barberNames: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, Int, Int, String) -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    var barber by remember { mutableStateOf(barberNames.first()) }
    var day by remember { mutableStateOf(today) }
    var startMin by remember { mutableIntStateOf(13 * 60) }
    var duration by remember { mutableIntStateOf(60) }
    var reason by remember { mutableStateOf("Break / Sanitization") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, RubyAlert.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Block Time Slot", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    barberNames.forEach { b -> FilterChip(selected = barber == b, onClick = { barber = b }, label = { Text(b) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..2).forEach { offset -> FilterChip(selected = day == today + offset, onClick = { day = today + offset }, label = { Text(DateUtils.formatShortDate(today + offset)) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10 * 60, 12 * 60, 13 * 60, 15 * 60, 17 * 60, 19 * 60).forEach { m ->
                        FilterChip(selected = startMin == m, onClick = { startMin = m }, label = { Text(DateUtils.formatTime(m)) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60, 90, 120).forEach { d -> FilterChip(selected = duration == d, onClick = { duration = d }, label = { Text("${d}m") }) }
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Button(
                    onClick = { onConfirm(barber, day, startMin, startMin + duration, reason) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RubyAlert),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Block Slot", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
