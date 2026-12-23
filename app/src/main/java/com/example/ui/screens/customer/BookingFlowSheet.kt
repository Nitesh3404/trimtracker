package com.example.ui.screens.customer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppointmentEntity
import com.example.data.model.PaymentMethod
import com.example.data.util.DateUtils
import com.example.ui.components.SimulatedBadge
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.BookingRequest
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookingFlowDialog(
    state: TrimTrackUiState,
    request: BookingRequest,
    vm: TrimTrackViewModel
) {
    val today = remember { DateUtils.todayEpochDay() }
    var step by remember { mutableIntStateOf(1) } // 1..4
    var selectedSalonId by remember { mutableStateOf(request.salonId ?: state.salons.firstOrNull()?.id ?: 1L) }
    val selectedSalon = state.salons.firstOrNull { it.id == selectedSalonId } ?: state.salons.firstOrNull()
    val salonServices = state.services.filter { it.salonId == selectedSalonId }

    var selectedServiceId by remember(selectedSalonId) {
        mutableStateOf(
            if (request.serviceId != null && salonServices.any { it.id == request.serviceId }) request.serviceId
            else salonServices.firstOrNull()?.id
        )
    }
    val selectedService = salonServices.firstOrNull { it.id == selectedServiceId } ?: salonServices.firstOrNull()
    var selectedBarber by remember(selectedSalonId) {
        mutableStateOf(
            request.barberName?.takeIf { selectedSalon?.barberList()?.contains(it) == true }
                ?: selectedSalon?.barberList()?.firstOrNull()
                ?: ""
        )
    }
    var selectedDay by remember { mutableStateOf(today) }
    var selectedSlotMin by remember { mutableIntStateOf(16 * 60) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var payAdvanceOnly by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var slotAvailability by remember { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var confirmedAppt by remember { mutableStateOf<AppointmentEntity?>(null) }

    val candidateSlots = remember {
        listOf(
            9 * 60 + 30, 10 * 60, 11 * 60, 12 * 60, 13 * 60,
            14 * 60, 15 * 60, 16 * 60, 17 * 60, 18 * 60, 19 * 60, 20 * 60
        )
    }

    // Real-time overlap conflict check against Room DB (preserved!)
    LaunchedEffect(selectedSalonId, selectedBarber, selectedDay, selectedService?.durationMinutes, state.appointments, state.blockedSlots) {
        val dur = selectedService?.durationMinutes ?: 30
        val map = mutableMapOf<Int, Boolean>()
        candidateSlots.forEach { slot ->
            map[slot] = vm.checkSlotAvailable(selectedSalonId, selectedBarber, selectedDay, slot, dur)
        }
        slotAvailability = map
        if (map[selectedSlotMin] == false) {
            selectedSlotMin = candidateSlots.firstOrNull { map[it] == true } ?: selectedSlotMin
        }
    }

    val progress by animateFloatAsState(targetValue = step / 4f, label = "booking_progress")

    Dialog(
        onDismissRequest = { vm.closeBooking() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().padding(14.dp)
        ) {
            if (confirmedAppt != null) {
                val appt = confirmedAppt!!
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(72.dp).background(SageSoft, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusVisitedGreen, modifier = Modifier.size(44.dp))
                    }
                    Text("All Set!", style = MaterialTheme.typography.displayMedium, color = DeepForestGreen)
                    Text("Booking ID: ${appt.bookingCode}", fontFamily = StatFontFamily, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(appt.salonName, style = MaterialTheme.typography.titleMedium)
                            Text("${appt.serviceName} with ${appt.barberName}", style = MaterialTheme.typography.bodyMedium)
                            Text("${DateUtils.formatDate(appt.dateEpochDay)} · ${DateUtils.formatTime(appt.startMinuteOfDay)}", style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                            Text("${DateUtils.formatInr(appt.servicePriceInr)} via ${appt.paymentMethod} (${appt.paymentStatus})", fontFamily = StatFontFamily, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(
                        onClick = { vm.showMessage("Added ${appt.bookingCode} to your TrimTrack reminders!") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Add to Calendar")
                    }
                    Button(
                        onClick = { vm.closeBooking(); vm.setCustomerTab(2) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("booking_done_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("View My Bookings", fontWeight = FontWeight.SemiBold) }
                }
            } else {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header + Progress
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (step > 1) {
                                IconButton(onClick = { step -= 1 }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous step") }
                            }
                            Column {
                                Text(
                                    when (step) {
                                        1 -> "Select Service"
                                        2 -> "Choose Barber"
                                        3 -> "Date & Time"
                                        else -> "Confirm Booking"
                                    },
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Text("Step $step of 4 · ${selectedSalon?.name ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { vm.closeBooking() }) { Icon(Icons.Filled.Close, contentDescription = "Close booking") }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = DeepForestGreen,
                        trackColor = MutedSage.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )

                    // Animated Step Body
                    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnimatedContent(targetState = step, label = "booking_step") { currentStep ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                when (currentStep) {
                                    1 -> {
                                        Text("Salon", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            state.salons.filter { !it.isSuspended }.forEach { salon ->
                                                FilterChip(
                                                    selected = selectedSalonId == salon.id,
                                                    onClick = { selectedSalonId = salon.id },
                                                    label = { Text(salon.name) },
                                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DeepForestGreen, selectedLabelColor = WarmIvory)
                                                )
                                            }
                                        }
                                        Text("Available Services", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                        salonServices.forEach { svc ->
                                            val active = selectedService?.id == svc.id
                                            Surface(
                                                onClick = { selectedServiceId = svc.id },
                                                color = if (active) SageSoft else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) DeepForestGreen else MaterialTheme.colorScheme.outline),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(svc.name, style = MaterialTheme.typography.titleMedium, color = DeepForestGreen)
                                                        Text("${svc.durationMinutes} min · ${svc.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Text(DateUtils.formatInr(svc.priceInr), fontFamily = StatFontFamily, style = MaterialTheme.typography.titleMedium, color = DeepForestGreen, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        Text("Select your preferred stylist", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        selectedSalon?.barberList()?.forEach { barber ->
                                            val active = selectedBarber == barber
                                            Surface(
                                                onClick = { selectedBarber = barber },
                                                color = if (active) SageSoft else MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) DeepForestGreen else MaterialTheme.colorScheme.outline),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Box(modifier = Modifier.size(44.dp).background(DeepForestGreen, CircleShape), contentAlignment = Alignment.Center) {
                                                        Text(barber.take(1), color = WarmIvory, style = MaterialTheme.typography.titleMedium)
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(barber, style = MaterialTheme.typography.titleMedium)
                                                        Text("Senior Stylist · Verified", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    if (active) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = DeepForestGreen)
                                                }
                                            }
                                        }
                                    }
                                    3 -> {
                                        Text("Select Date", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items((0..6).toList()) { offset ->
                                                val d = today + offset
                                                val active = selectedDay == d
                                                Surface(
                                                    onClick = { selectedDay = d },
                                                    color = if (active) DeepForestGreen else MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.width(74.dp)
                                                ) {
                                                    Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(DateUtils.formatDate(d, "EEE"), style = MaterialTheme.typography.labelSmall, color = if (active) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant)
                                                        Text(DateUtils.formatDate(d, "d"), fontFamily = StatFontFamily, style = MaterialTheme.typography.titleLarge, color = if (active) WarmIvory else MaterialTheme.colorScheme.onSurface)
                                                    }
                                                }
                                            }
                                        }
                                        Text("Available Slots (Conflicts auto-blocked)", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            candidateSlots.forEach { slot ->
                                                val avail = slotAvailability[slot] ?: true
                                                FilterChip(
                                                    selected = selectedSlotMin == slot && avail,
                                                    enabled = avail,
                                                    onClick = { selectedSlotMin = slot },
                                                    label = { Text(if (avail) DateUtils.formatTime(slot) else "${DateUtils.formatTime(slot)} ✕") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = DeepForestGreen,
                                                        selectedLabelColor = WarmIvory,
                                                        disabledLabelColor = StatusOverdueRed.copy(alpha = 0.5f)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(color = SageSoft, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(selectedSalon?.name ?: "", style = MaterialTheme.typography.titleMedium, color = DeepForestGreen)
                                                Text("${selectedService?.name ?: ""} (${selectedService?.durationMinutes ?: 30} min) · $selectedBarber", style = MaterialTheme.typography.bodySmall, color = DeepForestGreen)
                                                Text("${DateUtils.formatDate(selectedDay)} at ${DateUtils.formatTime(selectedSlotMin)}", style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                                            }
                                        }
                                        SimulatedBadge("SIMULATED CHECKOUT")
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(PaymentMethod.UPI, PaymentMethod.RAZORPAY, PaymentMethod.CARD, PaymentMethod.PAY_AT_SALON, PaymentMethod.CASH).forEach { m ->
                                                FilterChip(selected = paymentMethod == m, onClick = { paymentMethod = m }, label = { Text(m) })
                                            }
                                        }
                                        if (paymentMethod != PaymentMethod.PAY_AT_SALON && paymentMethod != PaymentMethod.CASH) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                FilterChip(selected = !payAdvanceOnly, onClick = { payAdvanceOnly = false }, label = { Text("Full (${DateUtils.formatInr(selectedService?.priceInr ?: 0)})") })
                                                FilterChip(selected = payAdvanceOnly, onClick = { payAdvanceOnly = true }, label = { Text("Advance (₹200)") })
                                            }
                                        }
                                        OutlinedTextField(
                                            value = notes,
                                            onValueChange = { notes = it },
                                            label = { Text("Style notes for barber (optional)") },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Total Price", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.formatInr(selectedService?.priceInr ?: 0), fontFamily = StatFontFamily, style = MaterialTheme.typography.headlineMedium, color = DeepForestGreen)
                        }
                        if (step < 4) {
                            Button(
                                onClick = { step += 1 },
                                enabled = selectedService != null,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(50.dp)
                            ) {
                                Text("Continue", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            val slotValid = slotAvailability[selectedSlotMin] ?: true
                            Button(
                                onClick = {
                                    if (selectedSalon != null && selectedService != null) {
                                        vm.bookAppointment(
                                            salon = selectedSalon,
                                            service = selectedService,
                                            barberName = selectedBarber,
                                            dateEpochDay = selectedDay,
                                            startMin = selectedSlotMin,
                                            paymentMethod = paymentMethod,
                                            advancePaidInr = if (payAdvanceOnly) 200 else 0,
                                            notes = notes
                                        ) { created -> confirmedAppt = created }
                                    }
                                },
                                enabled = selectedSalon != null && selectedService != null && slotValid,
                                modifier = Modifier.height(50.dp).testTag("confirm_booking_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Confirm Booking", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
