package com.example.ui.screens.customer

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.AppointmentEntity
import com.example.data.model.AppointmentStatus
import com.example.data.util.DateUtils
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.RubyAlert
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerBookingsScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val today = remember { DateUtils.todayEpochDay() }
    var filter by remember { mutableStateOf("Upcoming") }
    var reviewTarget by remember { mutableStateOf<AppointmentEntity?>(null) }

    val myAppts = state.customerAppointments.filter { appt ->
        when (filter) {
            "Upcoming" -> appt.status in setOf(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS)
            "Completed" -> appt.status == AppointmentStatus.COMPLETED
            "Cancelled" -> appt.status in setOf(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW)
            else -> true
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("My Bookings", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Upcoming", "Completed", "Cancelled", "All").forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (myAppts.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No $filter bookings",
                        description = "Reserve your preferred barber slot with live conflict-free scheduling.",
                        ctaText = "Book Appointment",
                        onCtaClick = { vm.openBooking() }
                    )
                }
            }
            items(myAppts, key = { it.id }) { appt ->
                val receipt = state.payments.firstOrNull { it.appointmentId == appt.id || (it.customerUserId == appt.customerUserId && it.serviceName == appt.serviceName && it.amountInr == appt.servicePriceInr) }
                val alreadyReviewed = state.reviews.any { it.appointmentId == appt.id }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (appt.status == AppointmentStatus.IN_PROGRESS) PremiumGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(appt.bookingCode, style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                            AppointmentStatusPill(appt.status)
                        }
                        Text("${appt.serviceName} · ${appt.salonName}", style = MaterialTheme.typography.titleMedium)
                        Text("${DateUtils.formatShortDate(appt.dateEpochDay)} · ${DateUtils.formatTime(appt.startMinuteOfDay)} with ${appt.barberName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${DateUtils.formatInr(appt.servicePriceInr)} · ${appt.paymentMethod} (${appt.paymentStatus})", style = MaterialTheme.typography.labelMedium, color = EmeraldGreen)

                        if (appt.dateEpochDay == today && appt.queuePosition > 0 && appt.status in setOf(AppointmentStatus.CONFIRMED, AppointmentStatus.IN_PROGRESS)) {
                            Surface(color = EmeraldGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Queue #${appt.queuePosition} · Estimated waiting time: ${appt.estimatedWaitMin} min",
                                    color = EmeraldGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (appt.status in setOf(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED)) {
                                OutlinedButton(
                                    onClick = { vm.openBooking(appt.salonId, appt.serviceId, appt.barberName) },
                                    modifier = Modifier.height(42.dp)
                                ) { Text("Reschedule") }
                                OutlinedButton(
                                    onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.CANCELLED) },
                                    modifier = Modifier.height(42.dp)
                                ) { Text("Cancel", color = RubyAlert) }
                            }
                            if (receipt != null) {
                                OutlinedButton(
                                    onClick = { vm.openReceipt(receipt) },
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Receipt")
                                }
                            }
                            // Only COMPLETED appointments allow verified review submission!
                            if (appt.status == AppointmentStatus.COMPLETED && !alreadyReviewed) {
                                Button(
                                    onClick = { reviewTarget = appt },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rate & Review", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reviewTarget?.let { appt ->
        VerifiedReviewDialog(
            appt = appt,
            onDismiss = { reviewTarget = null },
            onSubmit = { rating, comment ->
                vm.submitReview(appt, rating, comment)
                reviewTarget = null
            }
        )
    }
}

@Composable
private fun VerifiedReviewDialog(
    appt: AppointmentEntity,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.45f))) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Verified Review", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                Text("${appt.salonName} · ${appt.barberName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(Icons.Filled.Star, contentDescription = "$star stars", tint = if (star <= rating) PremiumGold else MaterialTheme.colorScheme.outline, modifier = Modifier.size(32.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Share your haircut experience") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = { onSubmit(rating, comment.ifBlank { "Great fresh cut!" }) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Submit Verified Review", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
