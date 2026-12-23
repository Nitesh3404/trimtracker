package com.example.ui.screens.customer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.SalonEntity
import com.example.data.util.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GroomingClockLogo
import com.example.ui.components.StatusPill
import com.example.ui.components.drawableResForKey
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreSalonsScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Nearest") }
    var mapView by remember { mutableStateOf(false) }
    var selectedSalon by remember { mutableStateOf<SalonEntity?>(null) }

    val salons = state.salons.filter { !it.isSuspended }.filter { salon ->
        val matchesQuery = query.isBlank() ||
            salon.name.contains(query, true) ||
            salon.area.contains(query, true) ||
            state.services.any { it.salonId == salon.id && it.name.contains(query, true) }
        val matchesFav = filter != "Favourites" || state.favoriteSalonIds.contains(salon.id)
        matchesQuery && matchesFav
    }.let { list ->
        when (filter) {
            "Top Rated" -> list.sortedByDescending { it.rating }
            "Lowest Price" -> list.sortedBy { s -> state.services.filter { it.salonId == s.id }.minOfOrNull { it.priceInr } ?: 9999 }
            "Available Today" -> list.sortedBy { it.distanceKm }
            else -> list.sortedBy { it.distanceKm }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Explore Salons", style = MaterialTheme.typography.displayMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(state.currentUser?.location?.ifBlank { "Location not set" } ?: "Location not set", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    onClick = { mapView = !mapView },
                    color = DeepForestGreen,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (mapView) Icons.Filled.ViewList else Icons.Filled.Map, contentDescription = "Toggle map", tint = WarmIvory, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (mapView) "List" else "Map", color = WarmIvory, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search salon, area, or service...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Nearest", "Top Rated", "Lowest Price", "Available Today", "Favourites").forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DeepForestGreen,
                            selectedLabelColor = WarmIvory
                        )
                    )
                }
            }
        }

        if (mapView) {
            // Editorial Stylized Map Discovery Card (no API key required)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SageSoft)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = DeepForestGreen.copy(alpha = 0.08f)
                    for (x in 1..6) drawLine(gridColor, Offset(size.width * x / 7f, 0f), Offset(size.width * x / 7f, size.height), strokeWidth = 2f)
                    for (y in 1..4) drawLine(gridColor, Offset(0f, size.height * y / 5f), Offset(size.width, size.height * y / 5f), strokeWidth = 2f)
                }
                salons.forEachIndexed { idx, salon ->
                    val align = when (idx % 3) {
                        0 -> Alignment.Center
                        1 -> Alignment.TopEnd
                        else -> Alignment.BottomStart
                    }
                    Surface(
                        onClick = { selectedSalon = salon },
                        color = DeepForestGreen,
                        shape = RoundedCornerShape(50),
                        shadowElevation = 4.dp,
                        modifier = Modifier.align(align).padding(22.dp)
                    ) {
                        Text(
                            "${salon.area} · ${salon.rating}★",
                            color = WarmIvory,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Text(
                    "Interactive Area Preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepForestGreen.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (salons.isEmpty()) {
                item { EmptyStateCard(title = "No salons matched", description = "Try changing your search or filter selection.") }
            }
            items(salons, key = { it.id }) { salon ->
                val salonServices = state.services.filter { it.salonId == salon.id }
                val minPrice = salonServices.minOfOrNull { it.priceInr } ?: 450
                val isFav = state.favoriteSalonIds.contains(salon.id)
                val heartScale by animateFloatAsState(if (isFav) 1.18f else 1f, label = "explore_heart")
                Surface(
                    onClick = { selectedSalon = salon },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                            Image(
                                painter = painterResource(drawableResForKey(salon.imageKey)),
                                contentDescription = salon.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(onClick = { vm.toggleFavorite(salon.id) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Box(modifier = Modifier.size(36.dp).background(WarmIvory.copy(alpha = 0.9f), CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Save salon",
                                        tint = if (isFav) StatusOverdueRed else DeepForestGreen,
                                        modifier = Modifier.size(18.dp).scale(heartScale)
                                    )
                                }
                            }
                            Surface(
                                color = DeepForestGreen.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                            ) {
                                Text("From ${DateUtils.formatInr(minPrice)} · ${salon.distanceKm} km", color = WarmIvory, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(salon.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                if (salon.isVerified) Icon(Icons.Filled.Verified, contentDescription = "Verified salon", tint = StatusVisitedGreen, modifier = Modifier.size(18.dp))
                            }
                            Text(salon.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Text(" ${salon.rating} (${salon.reviewCount})", fontFamily = StatFontFamily, style = MaterialTheme.typography.labelLarge)
                                }
                                Text("· ${salon.openingHours}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(salon.activeOffer, DeepForestGreen)
                                Button(
                                    onClick = { vm.openBooking(salon.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Book", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Premium Salon Storefront Profile Modal with sticky bottom Book CTA
    selectedSalon?.let { salon ->
        val salonServices = state.services.filter { it.salonId == salon.id }
        val salonReviews = state.reviews.filter { it.salonId == salon.id }
        Dialog(
            onDismissRequest = { selectedSalon = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        Box(modifier = Modifier.fillMaxWidth().height(190.dp)) {
                            Image(
                                painter = painterResource(drawableResForKey(salon.imageKey)),
                                contentDescription = salon.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DeepForestGreen.copy(0.25f), Color.Transparent, DeepForestGreen.copy(0.75f)))))
                            IconButton(
                                onClick = { selectedSalon = null },
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                            ) {
                                Box(modifier = Modifier.size(36.dp).background(WarmIvory, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = DeepForestGreen)
                                }
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GroomingClockLogo(size = 44.dp, showContainer = true, backgroundColor = DeepForestGreen)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(salon.name, style = MaterialTheme.typography.headlineLarge, color = WarmIvory)
                                        if (salon.isVerified) Icon(Icons.Filled.Verified, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    }
                                    Text("${salon.rating} ★ (${salon.reviewCount} reviews) · ${salon.area}", style = MaterialTheme.typography.labelMedium, color = WarmIvory.copy(alpha = 0.85f))
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${salon.address}\nHours: ${salon.openingHours}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Master Barbers", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(salon.barberList()) { barber ->
                                    Surface(color = SageSoft, shape = RoundedCornerShape(14.dp)) {
                                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(28.dp).background(DeepForestGreen, CircleShape), contentAlignment = Alignment.Center) {
                                                Text(barber.take(1), color = WarmIvory, style = MaterialTheme.typography.labelMedium)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(barber, style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                                        }
                                    }
                                }
                            }

                            Text("Hairstyle Gallery", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(R.drawable.img_onboarding_grooming, R.drawable.img_style_fade, R.drawable.img_style_beard).forEach { img ->
                                    item {
                                        Image(
                                            painter = painterResource(img),
                                            contentDescription = "Hairstyle gallery",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(width = 112.dp, height = 84.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Text("Services & Live Pricing", style = MaterialTheme.typography.titleMedium)
                            salonServices.forEach { svc ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(svc.name, style = MaterialTheme.typography.labelLarge)
                                        Text("${svc.durationMinutes} min · ${svc.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(DateUtils.formatInr(svc.priceInr), fontFamily = StatFontFamily, style = MaterialTheme.typography.titleMedium, color = DeepForestGreen, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (salonReviews.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Text("Verified Reviews", style = MaterialTheme.typography.titleMedium)
                                salonReviews.take(3).forEach { r ->
                                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text("${r.customerName} · ${"★".repeat(r.rating)}", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                                            Text(r.comment, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Sticky bottom Book CTA
                    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                        Button(
                            onClick = { val id = salon.id; selectedSalon = null; vm.openBooking(id) },
                            modifier = Modifier.fillMaxWidth().padding(16.dp).height(54.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Book Appointment", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
