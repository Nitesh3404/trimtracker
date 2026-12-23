package com.example.ui.screens.barber

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppointmentStatus
import com.example.data.model.ReminderChannel
import com.example.data.util.DateUtils
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.CustomerDueStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GoldBarChart
import com.example.ui.components.GroomingClockLogo
import com.example.ui.components.LuxuryKpiCard
import com.example.ui.components.SectionHeader
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@Composable
fun BarberHomeScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    onOpenAddCustomer: () -> Unit,
    onOpenCreateAppointment: (Boolean) -> Unit,
    onOpenBlockSlot: () -> Unit,
    onOpenServices: () -> Unit
) {
    val s = LocalAppStrings.current
    val today = remember { DateUtils.todayEpochDay() }
    val salon = state.barberSalon
    val salonId = salon?.id ?: -1L
    val firstName = state.currentUser?.fullName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Owner"
    var fabExpanded by remember { mutableStateOf(false) }

    val salonCustomers = state.customers.filter { it.salonId == salonId }
    val salonAppointments = state.appointments.filter { it.salonId == salonId }
    val todaysAppts = salonAppointments
        .filter { it.dateEpochDay == today && it.status != AppointmentStatus.CANCELLED }
        .sortedBy { it.startMinuteOfDay }
    val readyCustomers = salonCustomers.sortedBy { c ->
        val last = c.lastHaircutEpochDay ?: return@sortedBy 999
        c.frequencyDays - DateUtils.daysBetween(last, today)
    }.take(4)

    val dueCount = salonCustomers.count { c ->
        val last = c.lastHaircutEpochDay ?: return@count false
        c.frequencyDays - DateUtils.daysBetween(last, today) <= 3
    }
    val monthlyRevenue = state.payments.filter { it.salonId == salonId && it.status == "PAID" }.sumOf { it.amountInr }
    val todaysRevenue = todaysAppts.filter { it.paymentStatus == "PAID" || it.status == AppointmentStatus.COMPLETED }.sumOf { it.servicePriceInr }
    val returningCount = salonCustomers.count { it.totalVisits > 1 }
    val retentionPct = if (salonCustomers.isEmpty()) 0 else (returningCount * 100 / salonCustomers.size)
    val completedCount = salonAppointments.count { it.status == AppointmentStatus.COMPLETED }
    val weeklyRevenueData = remember(state.payments, salonId, today) {
        val dayBuckets = (6 downTo 0).map { today - it }
        val labels = dayBuckets.map { DateUtils.formatDate(it, "EEE") }
        val totalsByDay = state.payments
            .filter { it.salonId == salonId && it.status == "PAID" }
            .groupBy { java.util.concurrent.TimeUnit.MILLISECONDS.toDays(it.createdAt) }
            .mapValues { (_, list) -> list.sumOf { it.amountInr }.toFloat() }
        labels to dayBuckets.map { totalsByDay[it] ?: 0f }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial Dashboard Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GroomingClockLogo(size = 44.dp, showContainer = true, backgroundColor = DeepForestGreen)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "${s.welcomeBack}, $firstName!",
                                style = MaterialTheme.typography.headlineLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.barberSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${salon?.name ?: "Salon"} · ${DateUtils.formatDate(today, "EEE, d MMM")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { vm.setBarberTab(3) }) {
                            BadgedBox(badge = {
                                if (state.unreadReminderCount > 0) {
                                    Badge(containerColor = ChampagneGold, contentColor = DeepForestGreen) {
                                        Text("${state.unreadReminderCount}")
                                    }
                                }
                            }) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Reminders")
                            }
                        }
                        IconButton(onClick = { vm.setBarberTab(4) }) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings")
                        }
                    }
                }
            }

            // Deep Forest Green Revenue Hero Card
            item {
                Surface(
                    color = DeepForestGreen,
                    shape = RoundedCornerShape(26.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(Brush.linearGradient(listOf(DeepForestGreen, ForestGreenDark)))
                            .padding(20.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("BUSINESS OVERVIEW", style = MaterialTheme.typography.labelSmall, color = ChampagneLight)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                            Column {
                                Text(s.monthlyRevenue, style = MaterialTheme.typography.bodySmall, color = MutedSage)
                                Text(
                                    DateUtils.formatInr(monthlyRevenue),
                                    fontFamily = StatFontFamily,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmIvory
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Today's Revenue", style = MaterialTheme.typography.labelSmall, color = MutedSage)
                                Text(
                                    DateUtils.formatInr(todaysRevenue),
                                    fontFamily = StatFontFamily,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ChampagneLight
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val newCount = (salonCustomers.size - returningCount).coerceAtLeast(0)
                            HeroMiniStat("Retention", "$retentionPct%", Modifier.weight(1f))
                            HeroMiniStat("Returning", "$returningCount", Modifier.weight(1f))
                            HeroMiniStat("New", "$newCount", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Clean KPI Cards (Manrope numerals)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LuxuryKpiCard(
                        title = s.totalCustomers,
                        value = "${salonCustomers.size}",
                        subtitle = "$returningCount returning",
                        icon = Icons.Filled.Groups,
                        accent = DeepForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                    LuxuryKpiCard(
                        title = s.todaysAppointments,
                        value = "${todaysAppts.size}",
                        subtitle = "Live schedule",
                        icon = Icons.Filled.CalendarMonth,
                        accent = StatusVisitedGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LuxuryKpiCard(
                        title = s.dueForCut,
                        value = "$dueCount",
                        subtitle = "Next 3 days / due",
                        icon = Icons.Filled.Schedule,
                        accent = StatusDueTodayAmber,
                        modifier = Modifier.weight(1f)
                    )
                    LuxuryKpiCard(
                        title = "Completed Cuts",
                        value = "$completedCount",
                        subtitle = if (salonAppointments.isEmpty()) "No visits yet" else "All-time completed",
                        icon = Icons.Filled.TrendingUp,
                        accent = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // PROMINENT SECTION: Customers Ready for a Fresh Cut
            item {
                SectionHeader(
                    title = s.readyForFreshCut,
                    actionText = "All",
                    onActionClick = { vm.setBarberTab(1) }
                )
            }
            item {
                if (readyCustomers.isEmpty()) {
                    EmptyStateCard(
                        title = "No customers yet",
                        description = "Add your first customer or walk-in using the + button to track haircut cycles and reminders."
                    )
                } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    readyCustomers.forEach { c ->
                        val last = c.lastHaircutEpochDay
                        val daysSince = last?.let { DateUtils.daysBetween(it, today) } ?: 0
                        val daysLeft = last?.let { c.frequencyDays - daysSince }
                        val nextDay = last?.let { DateUtils.nextRecommendedEpochDay(it, c.frequencyDays) }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(
                                1.dp,
                                if (daysLeft != null && daysLeft < 0) StatusOverdueRed.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(46.dp).background(SageSoft, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(c.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge, color = DeepForestGreen)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (last != null) "Last: ${DateUtils.formatDate(last, "d MMM")} (${daysSince}d ago) · Next: ${nextDay?.let { DateUtils.formatDate(it, "d MMM") }}"
                                            else "New customer · Ready for 1st cut",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        CustomerDueStatusPill(daysLeft)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            vm.sendManualReminder(
                                                c,
                                                "Time for a fresh look!",
                                                "Hey ${c.name.split(" ").first()}, it's been $daysSince days since your last cut. Book with ${c.preferredBarber} today!",
                                                ReminderChannel.WHATSAPP
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Remind", style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenCreateAppointment(false) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Quick Book", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's Vertical Appointment Timeline
            item {
                SectionHeader(
                    title = s.todayTimeline,
                    actionText = s.navCalendar,
                    onActionClick = { vm.setBarberTab(2) }
                )
            }
            if (todaysAppts.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No appointments today",
                        description = "Bookings and walk-ins scheduled for today will appear on your live timeline."
                    )
                }
            }
            itemsIndexed(todaysAppts, key = { _, appt -> appt.id }) { idx, appt ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(62.dp)) {
                        Text(
                            DateUtils.formatTime(appt.startMinuteOfDay).replace(" ", "\n"),
                            fontFamily = StatFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepForestGreen,
                            lineHeight = 13.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(
                                    if (appt.status == AppointmentStatus.IN_PROGRESS) ChampagneGold else DeepForestGreen,
                                    CircleShape
                                )
                        )
                        if (idx < todaysAppts.lastIndex) {
                            Box(modifier = Modifier.width(2.dp).height(86.dp).background(MutedSage.copy(alpha = 0.6f)))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (appt.status == AppointmentStatus.IN_PROGRESS) ChampagneGold else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(appt.customerName, style = MaterialTheme.typography.titleMedium)
                                AppointmentStatusPill(appt.status)
                            }
                            Text(
                                "${appt.serviceName} · ${appt.serviceDurationMin} min · ${appt.barberName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${DateUtils.formatInr(appt.servicePriceInr)} · ${appt.paymentStatus}",
                                    fontFamily = StatFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepForestGreen
                                )
                                when (appt.status) {
                                    AppointmentStatus.CONFIRMED -> Button(
                                        onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.IN_PROGRESS) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(38.dp)
                                    ) { Text("Start", style = MaterialTheme.typography.labelSmall) }
                                    AppointmentStatus.IN_PROGRESS -> Button(
                                        onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.COMPLETED) },
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusVisitedGreen, contentColor = WarmIvory),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(38.dp)
                                    ) { Text("Complete", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }
            }

            // Business Performance Chart
            item {
                SectionHeader(title = s.analytics, actionText = "Analytics", onActionClick = { vm.setBarberTab(4) })
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Weekly Revenue (₹)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        if (weeklyRevenueData.second.all { it == 0f }) {
                            Text(
                                "Revenue from completed payments over the last 7 days will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            GoldBarChart(
                                labels = weeklyRevenueData.first,
                                values = weeklyRevenueData.second,
                                barColor = DeepForestGreen
                            )
                        }
                    }
                }
            }
        }

        // Expanding Speed-Dial Quick Actions FAB
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = fabExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FabSpeedItem(s.updatePrices, Icons.Filled.ContentCut) { fabExpanded = false; onOpenServices() }
                    FabSpeedItem(s.blockSlot, Icons.Filled.Block) { fabExpanded = false; onOpenBlockSlot() }
                    FabSpeedItem(s.sendReminder, Icons.Filled.NotificationsActive) { fabExpanded = false; vm.setBarberTab(3) }
                    FabSpeedItem(s.addWalkIn, Icons.Filled.DirectionsWalk) { fabExpanded = false; onOpenCreateAppointment(true) }
                    FabSpeedItem(s.createAppointment, Icons.Filled.AddCircleOutline) { fabExpanded = false; onOpenCreateAppointment(false) }
                    FabSpeedItem(s.addCustomer, Icons.Filled.PersonAdd) { fabExpanded = false; onOpenAddCustomer() }
                }
            }
            FloatingActionButton(
                onClick = { fabExpanded = !fabExpanded },
                containerColor = DeepForestGreen,
                contentColor = WarmIvory,
                shape = CircleShape,
                modifier = Modifier.testTag("barber_quick_fab")
            ) {
                Icon(if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add, contentDescription = "Quick actions")
            }
        }
    }
}

@Composable
private fun HeroMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = WarmIvory.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(value, fontFamily = StatFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = WarmIvory)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSage)
        }
    }
}

@Composable
private fun FabSpeedItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(10.dp), shadowElevation = 3.dp, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = SageSoft,
            contentColor = DeepForestGreen,
            shape = CircleShape
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
        }
    }
}
