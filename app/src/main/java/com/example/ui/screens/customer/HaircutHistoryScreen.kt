package com.example.ui.screens.customer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.util.DateUtils
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.drawableResForKey
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageSoft
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HaircutHistoryScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val profile = state.currentCustomerProfile
    val history = state.customerHistory
    val currentFreq = profile?.frequencyDays ?: state.currentUser?.preferredFrequencyDays ?: 30
    val suggestedFreq = remember(history, currentFreq) { vm.repo.suggestFrequencyDays(history, currentFreq) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customDaysInput by remember { mutableStateOf(currentFreq.toString()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.updateCustomerStylePhoto(uri.toString())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Grooming Diary", style = MaterialTheme.typography.displayMedium)
            Text("Your personal timeline of fresh cuts, references & smart timing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Smart Haircut Cycle Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Haircut Rhythm", style = MaterialTheme.typography.titleMedium, color = DeepForestGreen)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 15, 21, 30, 45).forEach { days ->
                            FilterChip(
                                selected = currentFreq == days,
                                onClick = { vm.updateHaircutFrequency(days) },
                                label = { Text("${days}d") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DeepForestGreen, selectedLabelColor = WarmIvory)
                            )
                        }
                        FilterChip(
                            selected = currentFreq !in listOf(7, 15, 21, 30, 45),
                            onClick = { customDaysInput = currentFreq.toString(); showCustomDialog = true },
                            label = { Text("Custom (${currentFreq}d)") }
                        )
                    }
                    if (history.size >= 2) {
                        Surface(color = SageSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Suggested cycle based on your visits: every $suggestedFreq days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepForestGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                if (suggestedFreq != currentFreq) {
                                    TextButton(onClick = { vm.updateHaircutFrequency(suggestedFreq) }) {
                                        Text("Apply", color = DeepForestGreen, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Style Reference Upload Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Style Reference Photo", style = MaterialTheme.typography.titleMedium)
                    Text("Share an inspiration photo before your next appointment.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (profile?.stylePhotoUri != null) {
                        AsyncImage(
                            model = profile.stylePhotoUri,
                            contentDescription = "Uploaded style reference",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (profile?.stylePhotoUri != null) "Change Reference Photo" else "Upload Hairstyle Reference")
                    }
                }
            }
        }

        item { SectionHeader(title = "Journal Timeline (${history.size})") }
        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Your grooming diary is empty",
                    description = "Completed haircuts automatically log here with style notes and next-cut dates."
                )
            }
        } else {
            itemsIndexed(history, key = { _, item -> item.id }) { idx, h ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Vertical editorial timeline indicator
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(if (idx == 0) DeepForestGreen else ChampagneGold, CircleShape)
                        )
                        if (idx < history.lastIndex) {
                            Box(modifier = Modifier.width(2.dp).height(136.dp).background(MutedSage.copy(alpha = 0.6f)))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (h.stylePhotoUri != null) {
                                    AsyncImage(
                                        model = h.stylePhotoUri,
                                        contentDescription = h.serviceName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(drawableResForKey(h.imageKey)),
                                        contentDescription = h.serviceName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(DateUtils.formatDate(h.haircutEpochDay), style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(h.serviceName, style = MaterialTheme.typography.titleMedium)
                                    Text("${h.salonName} · ${h.barberName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(DateUtils.formatInr(h.amountPaidInr), fontFamily = StatFontFamily, style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                                        if (h.rating != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(13.dp))
                                                Text(" ${h.rating}/5", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                            if (h.styleNote.isNotBlank()) {
                                Text(h.styleNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Next: ${DateUtils.formatDate(h.nextRecommendedEpochDay, "d MMM")}", style = MaterialTheme.typography.labelSmall, color = DeepForestGreen)
                                Button(
                                    onClick = {
                                        val svc = state.services.firstOrNull { it.salonId == h.salonId && it.name == h.serviceName }
                                        vm.openBooking(h.salonId, svc?.id, h.barberName)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(42.dp)
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Repeat", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Haircut Frequency") },
            text = {
                OutlinedTextField(
                    value = customDaysInput,
                    onValueChange = { customDaysInput = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Days between haircuts (7–90)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = customDaysInput.toIntOrNull()?.coerceIn(7, 90) ?: 30
                    vm.updateHaircutFrequency(d)
                    showCustomDialog = false
                }) { Text("Save", color = DeepForestGreen) }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }
}
