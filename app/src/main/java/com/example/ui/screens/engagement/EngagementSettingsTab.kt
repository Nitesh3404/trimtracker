package com.example.ui.screens.engagement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.WhatsAppSettingsEntity
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory

@Composable
fun EngagementSettingsTab(
    settings: WhatsAppSettingsEntity,
    monthlySpentInr: Double,
    isBusy: Boolean,
    onSave: (WhatsAppSettingsEntity) -> Unit,
    onConnect: (WhatsAppSettingsEntity) -> Unit,
    onDisconnect: () -> Unit
) {
    var businessPhone by remember(settings.salonId, settings.businessPhoneNumber) { mutableStateOf(settings.businessPhoneNumber) }
    var displayName by remember(settings.salonId, settings.businessDisplayName) { mutableStateOf(settings.businessDisplayName) }
    var phoneNumberId by remember(settings.salonId, settings.phoneNumberId) { mutableStateOf(settings.phoneNumberId) }
    var wabaId by remember(settings.salonId, settings.wabaId) { mutableStateOf(settings.wabaId) }
    var backendUrl by remember(settings.salonId, settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }
    var timezone by remember(settings.salonId, settings.timezone) { mutableStateOf(settings.timezone) }
    var quietStart by remember(settings.salonId, settings.quietHoursStartHour) { mutableStateOf(settings.quietHoursStartHour.toString()) }
    var quietEnd by remember(settings.salonId, settings.quietHoursEndHour) { mutableStateOf(settings.quietHoursEndHour.toString()) }
    var monthlyBudget by remember(settings.salonId, settings.monthlyBudgetInr) { mutableStateOf(settings.monthlyBudgetInr.toInt().toString()) }
    var maxRecipients by remember(settings.salonId, settings.maxCampaignRecipients) { mutableStateOf(settings.maxCampaignRecipients.toString()) }
    var maxWeekly by remember(settings.salonId, settings.maxMessagesPerCustomerPerWeek) { mutableStateOf(settings.maxMessagesPerCustomerPerWeek.toString()) }

    val draftSettings = settings.copy(
        businessPhoneNumber = businessPhone.trim(),
        businessDisplayName = displayName.trim(),
        phoneNumberId = phoneNumberId.trim(),
        wabaId = wabaId.trim(),
        backendBaseUrl = backendUrl.trim(),
        timezone = timezone.trim().ifBlank { "Asia/Kolkata" },
        quietHoursStartHour = (quietStart.toIntOrNull() ?: 21).coerceIn(0, 23),
        quietHoursEndHour = (quietEnd.toIntOrNull() ?: 9).coerceIn(0, 23),
        monthlyBudgetInr = (monthlyBudget.toDoubleOrNull() ?: 2000.0).coerceAtLeast(0.0),
        maxCampaignRecipients = (maxRecipients.toIntOrNull() ?: 250).coerceAtLeast(1),
        maxMessagesPerCustomerPerWeek = (maxWeekly.toIntOrNull() ?: 3).coerceIn(1, 20)
    )

    val budgetPct = if (settings.monthlyBudgetInr <= 0) 0f else (monthlySpentInr / settings.monthlyBudgetInr).toFloat().coerceIn(0f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Connection Status Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (settings.isConnected) StatusVisitedGreen.copy(alpha = 0.5f) else StatusOverdueRed.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (settings.isConnected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (settings.isConnected) StatusVisitedGreen else StatusOverdueRed
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Meta WhatsApp Business", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(settings.connectionStatus.replace("_", " "), if (settings.isConnected) StatusVisitedGreen else StatusOverdueRed)
                    }
                    Text(
                        "Business Verification: ${settings.verificationStatus} · Number: ${settings.businessPhoneNumber.ifBlank { "Not configured" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Meta Access Tokens, App Secrets & Webhook Verify Tokens are stored strictly on your Firebase Cloud Functions backend — never inside this Android APK.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepForestGreen
                    )
                }
            }
        }

        // Credentials / Backend Link Form (NON-SECRET IDs ONLY)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Connect Salon Business Number", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(backendUrl, { backendUrl = it }, label = { Text("Firebase Functions HTTPS Base URL") }, placeholder = { Text("https://us-central1-your-project.cloudfunctions.net") }, modifier = Modifier.fillMaxWidth().testTag("wa_backend_url_input"), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(businessPhone, { businessPhone = it }, label = { Text("Business Phone Number (display)") }, placeholder = { Text("+91 XXXXX XXXXX") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    OutlinedTextField(displayName, { displayName = it }, label = { Text("Verified Business Display Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(phoneNumberId, { phoneNumberId = it }, label = { Text("Phone Number ID") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(wabaId, { wabaId = it }, label = { Text("WABA ID") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onConnect(draftSettings) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("wa_connect_btn")
                        ) {
                            if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = WarmIvory, strokeWidth = 2.dp)
                            else Text("Verify & Connect", fontWeight = FontWeight.SemiBold)
                        }
                        if (settings.isConnected) {
                            OutlinedButton(
                                onClick = onDisconnect,
                                modifier = Modifier.height(48.dp)
                            ) { Text("Disconnect", color = StatusOverdueRed) }
                        }
                    }
                }
            }
        }

        // Budget, Pricing & Quiet Hours
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pricing, Spending Limit & Quiet Hours", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Official Meta WhatsApp Business messaging may incur per-conversation charges. Campaigns exceeding your budget are blocked automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Monthly Estimated Usage: ₹${"%.2f".format(monthlySpentInr)} / ₹${"%.0f".format(settings.monthlyBudgetInr)}", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(
                        progress = { budgetPct },
                        color = if (budgetPct >= 0.85f) StatusOverdueRed else ChampagneGold,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(monthlyBudget, { monthlyBudget = it.filter { c -> c.isDigit() } }, label = { Text("Budget (₹/mo)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(maxRecipients, { maxRecipients = it.filter { c -> c.isDigit() } }, label = { Text("Max Recip.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(maxWeekly, { maxWeekly = it.filter { c -> c.isDigit() } }, label = { Text("Max/Week/Cust") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(timezone, { timezone = it }, label = { Text("Timezone") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(quietStart, { quietStart = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Quiet Start (hr)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(quietEnd, { quietEnd = it.filter { c -> c.isDigit() }.take(2) }, label = { Text("Quiet End (hr)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Button(
                        onClick = { onSave(draftSettings) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Controls", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Official Setup Guide Summary
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Setup Checklist (See WHATSAPP_SETUP_GUIDE.md)", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text("1. Create Meta Business account & WhatsApp Business app.", style = MaterialTheme.typography.bodySmall)
                    Text("2. Verify business phone number & copy Phone Number ID + WABA ID.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Deploy Firebase Cloud Functions from backend/firebase-functions/.", style = MaterialTheme.typography.bodySmall)
                    Text("4. Store META_WHATSAPP_ACCESS_TOKEN, META_APP_SECRET & WHATSAPP_WEBHOOK_VERIFY_TOKEN via Firebase Secrets.", style = MaterialTheme.typography.bodySmall)
                    Text("5. Configure webhook URL & Cloud Scheduler (every 15 min).", style = MaterialTheme.typography.bodySmall)
                    Text("6. Approve templates in Meta Business Manager & test with authorized numbers.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
