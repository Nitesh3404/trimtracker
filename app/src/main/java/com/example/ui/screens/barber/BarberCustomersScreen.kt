package com.example.ui.screens.barber

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.model.CustomerProfileEntity
import com.example.data.model.ReminderChannel
import com.example.data.util.DateUtils
import com.example.ui.components.EmptyStateCard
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
fun BarberCustomersScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    showAddDialogExternal: Boolean,
    onDismissAddDialogExternal: () -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    val salonId = state.barberSalon?.id ?: -1L
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var selectedCustomer by remember { mutableStateOf<CustomerProfileEntity?>(null) }
    var showAddLocal by remember { mutableStateOf(false) }

    val salonCustomers = state.customers.filter { it.salonId == salonId }
    val filtered = salonCustomers.filter { c ->
        val matchesQuery = query.isBlank() || c.name.contains(query, true) || c.phone.contains(query)
        val daysSince = c.lastHaircutEpochDay?.let { DateUtils.daysBetween(it, today) } ?: 0
        val daysLeft = c.frequencyDays - daysSince
        val matchesFilter = when (filter) {
            "Due" -> c.lastHaircutEpochDay != null && daysLeft in 0..3
            "Overdue" -> c.lastHaircutEpochDay != null && daysLeft < 0
            "Unlinked" -> !c.isLinked
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Customers", style = MaterialTheme.typography.headlineLarge)
                    Text("${salonCustomers.size} profiles · Duplicate phone guard active", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showAddLocal = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("add_customer_btn")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add")
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search by name or mobile number...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("customer_search_input")
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Due", "Overdue", "Unlinked").forEach { f ->
                    FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(title = "No matching customers", description = "Try clearing your search or add a new walk-in profile.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { c ->
                    val lastDay = c.lastHaircutEpochDay
                    val daysSince = lastDay?.let { DateUtils.daysBetween(it, today) }
                    val daysLeft = daysSince?.let { c.frequencyDays - it }
                    val (badgeText, badgeColor) = when {
                        daysLeft == null -> "New" to PremiumGold
                        daysLeft < 0 -> "Overdue ${-daysLeft}d" to RubyAlert
                        daysLeft <= 3 -> "Due in ${daysLeft}d" to AmberWarn
                        else -> "In ${daysLeft}d" to EmeraldGreen
                    }
                    Surface(
                        onClick = { selectedCustomer = c },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(46.dp).background(PremiumGold.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(c.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = PremiumGold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (!c.isLinked) {
                                        Icon(Icons.Filled.LinkOff, contentDescription = "Walk-in unlinked", tint = AmberWarn, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text("+91 ${c.phone} · ${c.totalVisits} visits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Style: ${c.preferredStyle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(badgeText, badgeColor)
                                Text(DateUtils.formatInr(c.totalSpentInr), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLocal || showAddDialogExternal) {
        AddCustomerDialog(
            barberOptions = state.barberSalon?.barberList() ?: emptyList(),
            onDismiss = { showAddLocal = false; onDismissAddDialogExternal() },
            onSave = { name, phone, style, barber, freq, notes, uri ->
                vm.addCustomer(name, phone, style, barber, freq, notes, uri)
                showAddLocal = false
                onDismissAddDialogExternal()
            }
        )
    }

    selectedCustomer?.let { c ->
        CustomerDetailDialog(
            customer = c,
            payments = state.payments.filter { it.customerProfileId == c.id },
            history = state.history.filter { it.customerProfileId == c.id },
            onDismiss = { selectedCustomer = null },
            onSendReminder = { msg ->
                vm.sendManualReminder(c, "Time for a fresh look!", msg, ReminderChannel.WHATSAPP)
                selectedCustomer = null
            },
            onUpdatePhoto = { uri ->
                vm.updateCustomer(c.copy(stylePhotoUri = uri))
                selectedCustomer = c.copy(stylePhotoUri = uri)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomerDialog(
    barberOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var style by remember { mutableStateOf("") }
    var barber by remember { mutableStateOf(barberOptions.firstOrNull() ?: "") }
    var freq by remember { mutableIntStateOf(30) }
    var notes by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photoUri = it }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Add Customer / Walk-In", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Mobile (+91) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(style, { style = it }, label = { Text("Preferred Hairstyle") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Text("Preferred Barber", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    barberOptions.forEach { b ->
                        FilterChip(selected = barber == b, onClick = { barber = b }, label = { Text(b) })
                    }
                }
                Text("Haircut Cycle", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 21, 30, 45).forEach { d ->
                        FilterChip(selected = freq == d, onClick = { freq = d }, label = { Text("${d}d") })
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("Special Preferences / Notes") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri != null) "Reference Photo Selected ✓" else "Attach Hairstyle Photo")
                }
                Button(
                    onClick = { onSave(name, phone, style, barber, freq, notes, photoUri?.toString()) },
                    enabled = name.isNotBlank() && phone.length == 10,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Save Customer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CustomerDetailDialog(
    customer: CustomerProfileEntity,
    payments: List<com.example.data.model.PaymentEntity>,
    history: List<com.example.data.model.HaircutHistoryEntity>,
    onDismiss: () -> Unit,
    onSendReminder: (String) -> Unit,
    onUpdatePhoto: (String) -> Unit
) {
    val today = remember { DateUtils.todayEpochDay() }
    val nextCutDay = customer.lastHaircutEpochDay?.let { DateUtils.nextRecommendedEpochDay(it, customer.frequencyDays) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdatePhoto(uri.toString())
    }
    var customMsg by remember {
        mutableStateOf("Hey ${customer.name.split(" ").first()}, it's time for your fresh cut with ${customer.preferredBarber}. Tap to book your slot!")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.45f))) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(customer.name, style = MaterialTheme.typography.headlineMedium)
                        Text("+91 ${customer.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                if (!customer.isLinked) {
                    StatusPill("Walk-in · Pending Mobile Link", AmberWarn)
                }

                if (customer.stylePhotoUri != null) {
                    AsyncImage(
                        model = customer.stylePhotoUri,
                        contentDescription = "Style reference",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))
                    )
                }
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update Style Reference Photo")
                }

                DetailRow("Preferred Style", customer.preferredStyle)
                DetailRow("Preferred Barber", customer.preferredBarber)
                DetailRow("Haircut Cycle", "Every ${customer.frequencyDays} days")
                DetailRow("Total Visits", "${customer.totalVisits} · ${DateUtils.formatInr(customer.totalSpentInr)}")
                DetailRow("Loyalty Points", "${customer.loyaltyPoints} pts")
                DetailRow("Last Cut", customer.lastHaircutEpochDay?.let { "${DateUtils.formatDate(it)} (${DateUtils.daysBetween(it, today)}d ago)" } ?: "No visits yet")
                DetailRow("Next Recommended", nextCutDay?.let { DateUtils.formatDate(it) } ?: "Set after 1st visit")
                if (customer.notes.isNotBlank()) {
                    DetailRow("Notes", customer.notes)
                }

                if (history.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text("Previous Services (${history.size})", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                    history.take(3).forEach { h ->
                        Text("• ${DateUtils.formatDate(h.haircutEpochDay)}: ${h.serviceName} (${DateUtils.formatInr(h.amountPaidInr)})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (payments.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text("Recent Payments", style = MaterialTheme.typography.labelLarge, color = EmeraldGreen)
                    payments.take(3).forEach { p ->
                        Text("• ${p.receiptCode}: ${DateUtils.formatInr(p.amountInr)} via ${p.method}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                OutlinedTextField(
                    value = customMsg,
                    onValueChange = { customMsg = it },
                    label = { Text("Personalized Reminder (WhatsApp Sim)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = { onSendReminder(customMsg) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen, contentColor = MatteBlack),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Reminder (Simulated)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
