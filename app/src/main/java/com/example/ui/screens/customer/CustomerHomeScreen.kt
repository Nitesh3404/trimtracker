package com.example.ui.screens.customer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.util.DateUtils
import com.example.ui.components.AppointmentStatusPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HaircutCountdownGauge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.drawableResForKey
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
fun CustomerHomeScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val s = LocalAppStrings.current
    val today = remember { DateUtils.todayEpochDay() }
    val user = state.currentUser
    val firstName = user?.fullName?.split(" ")?.firstOrNull() ?: "Friend"
    val profile = state.currentCustomerProfile
    val freq = profile?.frequencyDays ?: user?.preferredFrequencyDays ?: 30
    val lastCutDay = profile?.lastHaircutEpochDay ?: state.customerHistory.firstOrNull()?.haircutEpochDay
    val daysSince = lastCutDay?.let { DateUtils.daysBetween(it, today) } ?: 0
    val nextCutDay = lastCutDay?.let { DateUtils.nextRecommendedEpochDay(it, freq) }
    val daysLeft = if (lastCutDay != null) freq - daysSince else freq
    val upcoming = state.customerUpcomingAppointment
    val lastHistory = state.customerHistory.firstOrNull()
    val myNotifications = state.reminders.filter { it.customerUserId == user?.id || it.customerPhone == user?.phone }
    var showNotifications by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Personal Greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${s.welcomeBack}, $firstName!",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = s.customerSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(onClick = { showNotifications = true }) {
                        BadgedBox(
                            badge = {
                                if (state.unreadReminderCount > 0) {
                                    Badge(containerColor = ChampagneGold, contentColor = DeepForestGreen) {
                                        Text("${state.unreadReminderCount}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Signature Forest Green Haircut Countdown Hero Card
        item {
            Surface(
                color = DeepForestGreen,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(DeepForestGreen, ForestGreenDark)))
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        HaircutCountdownGauge(
                            daysSinceLast = daysSince,
                            frequencyDays = freq,
                            daysRemaining = daysLeft,
                            darkSurface = true
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = ChampagneGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = when {
                                        lastCutDay == null -> "NEW ROUTINE"
                                        daysLeft < 0 -> "HAIRCUT OVERDUE"
                                        daysLeft == 0 -> "DUE TODAY"
                                        daysLeft <= 3 -> "DUE SOON"
                                        else -> "${freq}-DAY CYCLE"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = when {
                                    lastCutDay == null -> "Start your grooming rhythm with TrimTrack."
                                    daysLeft > 0 -> "Your next fresh look is just $daysLeft days away."
                                    daysLeft == 0 -> "Today is the perfect day for a fresh cut."
                                    else -> "It's been $daysSince days — time to refresh your look."
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                            if (lastCutDay != null && nextCutDay != null) {
                                Text(
                                    "Last: ${DateUtils.formatDate(lastCutDay, "d MMM")}  ·  Next: ${DateUtils.formatDate(nextCutDay, "d MMM")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSage
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { vm.openBooking(salonId = profile?.salonId ?: state.salons.firstOrNull()?.id) },
                            modifier = Modifier.weight(1.35f).height(50.dp).testTag("customer_book_cta"),
                            colors = ButtonDefaults.buttonColors(containerColor = WarmIvory, contentColor = DeepForestGreen),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.bookAppointment, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        if (lastHistory != null) {
                            OutlinedButton(
                                onClick = {
                                    val matchingSvc = state.services.firstOrNull { it.salonId == lastHistory.salonId && it.name == lastHistory.serviceName }
                                    vm.openBooking(lastHistory.salonId, matchingSvc?.id, lastHistory.barberName)
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneLight),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Repeat", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Appointment + Queue ETA
        if (upcoming != null) {
            item {
                SectionHeader(title = s.upcomingAppointment, actionText = "Bookings", onActionClick = { vm.setCustomerTab(2) })
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(upcoming.bookingCode, style = MaterialTheme.typography.labelLarge, color = ChampagneGold, fontFamily = StatFontFamily)
                            AppointmentStatusPill(upcoming.status)
                        }
                        Text("${upcoming.serviceName} · ${upcoming.salonName}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${DateUtils.formatShortDate(upcoming.dateEpochDay)} at ${DateUtils.formatTime(upcoming.startMinuteOfDay)} with ${upcoming.barberName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (upcoming.dateEpochDay == today && upcoming.queuePosition > 0) {
                            Surface(
                                color = SageSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(StatusVisitedGreen, CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (upcoming.estimatedWaitMin <= 10)
                                            "You're next (#${upcoming.queuePosition}) · Estimated wait: ~${upcoming.estimatedWaitMin} mins"
                                        else
                                            "Queue #${upcoming.queuePosition} · Estimated wait: ~${upcoming.estimatedWaitMin} mins",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepForestGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favourite Barber + Loyalty Snapshot
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).clickable { vm.openBooking(profile?.salonId, null, profile?.preferredBarber) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(modifier = Modifier.size(34.dp).background(SageSoft, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.ContentCut, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Favourite Barber", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(profile?.preferredBarber?.ifBlank { "Not selected" } ?: "Not selected", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).clickable { vm.setCustomerTab(4) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(modifier = Modifier.size(34.dp).background(ChampagneGold.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Reward Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${profile?.loyaltyPoints ?: 0} pts", fontFamily = StatFontFamily, style = MaterialTheme.typography.titleMedium, color = DeepForestGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Nearby & Recommended Salons (Airbnb-inspired horizontal editorial cards)
        item {
            SectionHeader(title = "Recommended Salons", actionText = "Explore", onActionClick = { vm.setCustomerTab(1) })
            Spacer(Modifier.height(8.dp))
            if (state.salons.isEmpty()) {
                EmptyStateCard(
                    title = "No salons registered yet",
                    description = "Once barbers or salon owners register on TrimTrack, their salons will appear here."
                )
            } else LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(state.salons, key = { it.id }) { salon ->
                    val isFav = state.favoriteSalonIds.contains(salon.id)
                    val heartScale by animateFloatAsState(if (isFav) 1.18f else 1f, label = "heart")
                    Surface(
                        onClick = { vm.openBooking(salon.id) },
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.width(248.dp)
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                                Image(
                                    painter = painterResource(drawableResForKey(salon.imageKey)),
                                    contentDescription = salon.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { vm.toggleFavorite(salon.id) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier.size(34.dp).background(WarmIvory.copy(alpha = 0.88f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Favorite salon",
                                            tint = if (isFav) StatusOverdueRed else DeepForestGreen,
                                            modifier = Modifier.size(18.dp).scale(heartScale)
                                        )
                                    }
                                }
                                Surface(
                                    color = DeepForestGreen.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                                ) {
                                    Text("${salon.distanceKm} km · ${salon.area}", color = WarmIvory, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(salon.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (salon.isVerified) Icon(Icons.Filled.Verified, contentDescription = null, tint = StatusVisitedGreen, modifier = Modifier.size(16.dp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                                    Text(" ${salon.rating} (${salon.reviewCount}) · ${salon.openingHours}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(salon.activeOffer, style = MaterialTheme.typography.labelSmall, color = DeepForestGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Grooming Inspiration Editorial Strip
        item {
            SectionHeader(title = "Grooming Inspiration")
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item { InspirationCard("Textured Crop Fade", "Every 21–30 days", R.drawable.img_onboarding_grooming) { vm.openBooking() } }
                item { InspirationCard("Low Skin Fade", "Sharp matte finish", R.drawable.img_style_fade) { vm.openBooking() } }
                item { InspirationCard("Sculpted Beard", "Hot towel & oil", R.drawable.img_style_beard) { vm.openBooking() } }
            }
        }

        // Exclusive Offers Strip
        if (state.rewards.isNotEmpty()) {
            item {
                SectionHeader(title = "Exclusive Offers", actionText = "Rewards", onActionClick = { vm.setCustomerTab(4) })
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.rewards.take(4), key = { it.id }) { offer ->
                        Surface(
                            onClick = { vm.setCustomerTab(4) },
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                            modifier = Modifier.width(214.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                StatusPill(offer.discountLabel, DeepForestGreen)
                                Text(offer.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(offer.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // Recent Haircut History Preview
        if (state.customerHistory.isNotEmpty()) {
            item {
                SectionHeader(title = "Recent Haircut", actionText = "Diary", onActionClick = { vm.setCustomerTab(3) })
                Spacer(Modifier.height(6.dp))
                val h = state.customerHistory.first()
                Surface(
                    onClick = { vm.setCustomerTab(3) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(drawableResForKey(h.imageKey)),
                            contentDescription = h.serviceName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(h.serviceName, style = MaterialTheme.typography.titleMedium)
                            Text("${DateUtils.formatDate(h.haircutEpochDay)} · ${h.barberName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateUtils.formatInr(h.amountPaidInr), fontFamily = StatFontFamily, style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    if (showNotifications) {
        Dialog(onDismissRequest = { showNotifications = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notifications", style = MaterialTheme.typography.titleLarge)
                        Button(
                            onClick = { vm.markAllRemindersRead() },
                            colors = ButtonDefaults.buttonColors(containerColor = SageSoft, contentColor = DeepForestGreen),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.height(40.dp)
                        ) { Text("Mark Read", style = MaterialTheme.typography.labelSmall) }
                    }
                    if (myNotifications.isEmpty()) {
                        Text("You're all caught up!", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        myNotifications.take(5).forEach { rem ->
                            Surface(
                                color = if (!rem.isRead) SageSoft.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(rem.title, style = MaterialTheme.typography.labelLarge)
                                    Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("${rem.channel} · Simulated", style = MaterialTheme.typography.labelSmall, color = StatusDueTodayAmber)
                                        if (rem.bookingActionSalonId != null) {
                                            Text(
                                                "Book Now →",
                                                color = DeepForestGreen,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable {
                                                    vm.markReminderRead(rem.id)
                                                    showNotifications = false
                                                    vm.openBooking(rem.bookingActionSalonId)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspirationCard(title: String, subtitle: String, imageRes: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.width(156.dp).height(186.dp)
    ) {
        Box {
            Image(
                painter = painterResource(imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to DeepForestGreen.copy(alpha = 0.9f)))
            )
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = WarmIvory, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ChampagneLight)
            }
        }
    }
}
