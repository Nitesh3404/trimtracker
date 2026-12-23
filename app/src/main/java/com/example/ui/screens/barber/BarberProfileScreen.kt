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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.Switch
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
import com.example.data.model.ServiceEntity
import com.example.data.util.DateUtils
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldBarChart
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.LuxuryKpiCard
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.StatusPill
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.languageForCode
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.RubyAlert
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarberProfileScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    initialSubTab: Int = 0
) {
    val s = LocalAppStrings.current
    val salon = state.barberSalon
    val salonId = salon?.id ?: -1L
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) } // 0=Services, 1=Analytics, 2=Reviews, 3=Earnings, 4=Settings
    var editingService by remember { mutableStateOf<ServiceEntity?>(null) }
    var showAddService by remember { mutableStateOf(false) }
    var replyTargetId by remember { mutableStateOf<Long?>(null) }
    var replyText by remember { mutableStateOf("") }
    val activeLang = languageForCode(state.session.languageCode)
    var showLangPicker by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val salonServices = state.services.filter { it.salonId == salonId }
    val salonPayments = state.payments.filter { it.salonId == salonId }
    val salonReviews = state.reviews.filter { it.salonId == salonId }
    val salonAppts = state.appointments.filter { it.salonId == salonId }
    val salonCustomers = state.customers.filter { it.salonId == salonId }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(salon?.name ?: "My Salon", style = MaterialTheme.typography.headlineLarge)
                        if (salon?.isVerified == true) Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = EmeraldGreen, modifier = Modifier.size(20.dp))
                    }
                    Text("${salon?.address ?: ""} · ${salon?.subscriptionPlan ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Services", "Analytics", "Reviews", "Earnings", "Settings").forEachIndexed { idx, label ->
                    FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(label) })
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                0 -> { // Services & Pricing CRUD
                    item {
                        Button(
                            onClick = { showAddService = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add New Service", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (salonServices.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No services added",
                                description = "Tap Add New Service above to set up your salon menu and pricing."
                            )
                        }
                    }
                    items(salonServices, key = { it.id }) { svc ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(svc.name, style = MaterialTheme.typography.titleMedium)
                                    Text(svc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${DateUtils.formatInr(svc.priceInr)} · ${svc.durationMinutes} min · ${svc.category}", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                                }
                                IconButton(onClick = { editingService = svc }) { Icon(Icons.Filled.Edit, contentDescription = "Edit service") }
                                IconButton(onClick = { vm.deleteService(svc.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete service", tint = RubyAlert) }
                            }
                        }
                    }
                }
                1 -> { // Business Analytics computed from real DB records
                    val today = DateUtils.todayEpochDay()
                    val completedCount = salonAppts.count { it.status == AppointmentStatus.COMPLETED }
                    val cancelledCount = salonAppts.count { it.status in setOf(AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW) }
                    val totalRev = salonPayments.filter { it.status == "PAID" }.sumOf { it.amountInr }
                    val returningPct = if (salonCustomers.isEmpty()) 0 else (salonCustomers.count { it.totalVisits > 1 } * 100 / salonCustomers.size)
                    val avgFreqLabel = if (salonCustomers.isEmpty()) "—" else "${salonCustomers.map { it.frequencyDays }.average().toInt()}d"
                    val dayBuckets = (6 downTo 0).map { today - it }
                    val weekLabels = dayBuckets.map { DateUtils.formatDate(it, "EEE") }
                    val revByDay = salonPayments
                        .filter { it.status == "PAID" }
                        .groupBy { java.util.concurrent.TimeUnit.MILLISECONDS.toDays(it.createdAt) }
                        .mapValues { (_, list) -> list.sumOf { it.amountInr }.toFloat() }
                    val weekValues = dayBuckets.map { revByDay[it] ?: 0f }
                    val hourBuckets = listOf(10, 12, 14, 16, 18, 20)
                    val hourLabels = listOf("10a", "12p", "2p", "4p", "6p", "8p")
                    val hourValues = hourBuckets.map { bucketHour ->
                        salonAppts.count { (it.startMinuteOfDay / 60) in bucketHour until (bucketHour + 2) }.toFloat()
                    }
                    val popularText = if (salonAppts.isEmpty()) {
                        "Most Popular: No bookings yet"
                    } else {
                        val total = salonAppts.size
                        val top = salonAppts.groupBy { it.serviceName }
                            .entries.sortedByDescending { it.value.size }
                            .take(2)
                            .joinToString(", ") { (name, list) -> "$name (${list.size * 100 / total}%)" }
                        "Most Popular: $top"
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LuxuryKpiCard("Revenue", DateUtils.formatInr(totalRev), "Total Paid", Icons.Filled.Analytics, PremiumGold, Modifier.weight(1f))
                            LuxuryKpiCard("Retention", "$returningPct%", "${salonCustomers.count { it.totalVisits > 1 }} returning", Icons.Filled.Verified, EmeraldGreen, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LuxuryKpiCard("Completed", "$completedCount", "$cancelledCount missed/cancel", Icons.Filled.Star, InfoBlue, Modifier.weight(1f))
                            LuxuryKpiCard("Avg Cycle", avgFreqLabel, if (salonCustomers.isEmpty()) "No customers yet" else "${salonCustomers.size} customer(s)", Icons.Filled.Settings, AmberWarn, Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Weekly Earnings Trend (₹)", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                                Spacer(Modifier.height(10.dp))
                                if (weekValues.all { it == 0f }) {
                                    Text("No paid transactions recorded in the last 7 days.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    GoldBarChart(labels = weekLabels, values = weekValues)
                                }
                            }
                        }
                    }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Peak Business Hours", style = MaterialTheme.typography.titleMedium, color = EmeraldGreen)
                                Spacer(Modifier.height(10.dp))
                                if (hourValues.all { it == 0f }) {
                                    Text("Peak hour trends will appear once appointments are scheduled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    GoldBarChart(labels = hourLabels, values = hourValues, barColor = EmeraldGreen)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(popularText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Inactive (>45d): ${salonCustomers.count { val last = it.lastHaircutEpochDay; last != null && last < today - 45 }} customers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                2 -> { // Verified Reviews & Barber Replies
                    if (salonReviews.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No reviews yet",
                                description = "Customer reviews from completed visits will appear here."
                            )
                        }
                    }
                    items(salonReviews, key = { it.id }) { rev ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${rev.customerName} · ${"★".repeat(rev.rating)}", style = MaterialTheme.typography.titleMedium, color = PremiumGold)
                                    if (rev.isVerified) StatusPill("Verified", EmeraldGreen)
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
                                if (rev.barberReply != null) {
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Text("Reply: ${rev.barberReply}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                    }
                                } else if (replyTargetId == rev.id) {
                                    OutlinedTextField(replyText, { replyText = it }, label = { Text("Write reply...") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { vm.replyToReview(rev, replyText); replyTargetId = null; replyText = "" }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)) { Text("Post") }
                                        OutlinedButton(onClick = { replyTargetId = null }) { Text("Cancel") }
                                    }
                                } else {
                                    OutlinedButton(onClick = { replyTargetId = rev.id; replyText = "" }, modifier = Modifier.height(40.dp)) {
                                        Text("Reply to Review")
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> { // Earnings & Digital Receipts
                    if (salonPayments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No payments recorded",
                                description = "Digital receipts and earnings from completed bookings will show here."
                            )
                        }
                    }
                    items(salonPayments, key = { it.id }) { p ->
                        Surface(
                            onClick = { vm.openReceipt(p) },
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = EmeraldGreen)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.customerName} · ${p.serviceName}", style = MaterialTheme.typography.titleMedium)
                                    Text("${p.receiptCode} · ${p.method} · ${DateUtils.formatTimestamp(p.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(DateUtils.formatInr(p.amountInr), style = MaterialTheme.typography.titleMedium, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                4 -> { // Settings, Theme, Language, API Credentials Guide & Logout
                    item {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(s.darkMode, style = MaterialTheme.typography.titleMedium)
                                    Switch(checked = state.session.isDarkMode, onCheckedChange = { vm.toggleDarkMode(it) })
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Surface(
                                    onClick = { showLangPicker = true },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("barber_language_picker_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                Icons.Filled.Language,
                                                contentDescription = s.chooseLanguage,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(s.language, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "${activeLang.nativeName} · ${activeLang.englishName}" + if (activeLang.isRtl) " · RTL" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.Filled.ChevronRight,
                                            contentDescription = s.chooseLanguage,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Surface(
                                    onClick = { showPrivacy = true },
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("barber_privacy_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                Icons.Filled.PrivacyTip,
                                                contentDescription = "Privacy & Data Safety",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text("Privacy & Data Safety", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "Minimal data · No ads · Local-first storage",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.Filled.ChevronRight,
                                            contentDescription = "Open privacy policy",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Integrations & Backend", style = MaterialTheme.typography.titleMedium)
                                Text("Data is stored locally on this device. Connect optional cloud services for live messaging and sync:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("• WhatsApp Business Cloud API (configure in Engagement → Settings)", style = MaterialTheme.typography.bodySmall)
                                Text("• Payment Gateway & Cloud Auth (for online payments & multi-device sync)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { vm.logout() },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RubyAlert),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(s.logout, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("barber_delete_account_btn"),
                                border = BorderStroke(1.dp, RubyAlert.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RubyAlert),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    Icons.Filled.DeleteForever,
                                    contentDescription = "Delete account and salon data",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Delete My Account & Salon Data", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }

    if (showDeleteConfirm) {
        DeleteAccountConfirmDialog(
            isBarber = true,
            onConfirm = {
                showDeleteConfirm = false
                vm.deleteMyAccount()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showLangPicker) {
        LanguagePickerDialog(
            selectedCode = state.session.languageCode,
            onSelect = { vm.toggleLanguage(it) },
            onDismiss = { showLangPicker = false }
        )
    }

    if (showAddService || editingService != null) {
        ServiceEditorDialog(
            salonId = salonId,
            existing = editingService,
            onDismiss = { showAddService = false; editingService = null },
            onSave = { svc ->
                vm.saveService(svc)
                showAddService = false
                editingService = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServiceEditorDialog(
    salonId: Long,
    existing: ServiceEntity?,
    onDismiss: () -> Unit,
    onSave: (ServiceEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var price by remember { mutableStateOf(existing?.priceInr?.toString() ?: "") }
    var duration by remember { mutableStateOf(existing?.durationMinutes?.toString() ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Haircut") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.4f))) {
            Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (existing == null) "Add Service" else "Edit Service", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                OutlinedTextField(name, { name = it }, label = { Text("Service Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(price, { price = it.filter { c -> c.isDigit() } }, label = { Text("Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(duration, { duration = it.filter { c -> c.isDigit() } }, label = { Text("Duration (m)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Haircut", "Beard", "Combo", "Colour", "Spa", "Facial", "Massage").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            ServiceEntity(
                                id = existing?.id ?: 0L,
                                salonId = salonId,
                                name = name.trim(),
                                description = desc.trim(),
                                priceInr = price.toIntOrNull() ?: 0,
                                durationMinutes = duration.toIntOrNull() ?: 30,
                                category = category,
                                imageKey = if (category == "Beard") "beard" else "fade"
                            )
                        )
                    },
                    enabled = name.isNotBlank() && (price.toIntOrNull() ?: 0) > 0,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PremiumGold, contentColor = MatteBlack),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Save Service", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
