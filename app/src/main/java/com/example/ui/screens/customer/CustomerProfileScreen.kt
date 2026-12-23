package com.example.ui.screens.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.NotificationPrefsEntity
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.util.DateUtils
import com.example.ui.components.DeleteAccountConfirmDialog
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.languageForCode
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PremiumGold
import com.example.ui.theme.RubyAlert
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel
import com.example.ui.viewmodel.WhatsAppEngagementViewModel

@Composable
fun CustomerProfileScreen(
    state: TrimTrackUiState,
    vm: TrimTrackViewModel,
    engagementVm: WhatsAppEngagementViewModel = viewModel()
) {
    val s = LocalAppStrings.current
    val engState by engagementVm.uiState.collectAsStateWithLifecycle()
    val user = state.currentUser
    val profile = state.currentCustomerProfile
    val pts = profile?.loyaltyPoints ?: 0
    val myPayments = state.payments.filter { it.customerUserId == user?.id || (profile != null && it.customerProfileId == profile.id) }
    val nPrefs = state.notificationPrefs ?: NotificationPrefsEntity(userId = user?.id ?: 0L)
    val salonId = profile?.salonId ?: user?.preferredSalonId ?: state.salons.firstOrNull()?.id ?: 1L
    val userPhone = user?.phone.orEmpty()
    val waConsent = engState.consents.firstOrNull { it.salonId == salonId && it.phone == userPhone }
        ?: WhatsAppConsentEntity(
            salonId = salonId,
            phone = userPhone,
            userId = user?.id,
            customerProfileId = profile?.id,
            waHaircutReminders = false,
            waAppointmentUpdates = false,
            waPromotionalOffers = false,
            waBirthdayFestival = false,
            inAppEnabled = nPrefs.inAppEnabled,
            smsEnabled = nPrefs.smsEnabled
        )
    var birthdayInput by remember(waConsent.birthdayDayMonth) { mutableStateOf(waConsent.birthdayDayMonth) }
    val activeLang = languageForCode(state.session.languageCode)
    var showLangPicker by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user?.fullName ?: "Customer", style = MaterialTheme.typography.headlineLarge)
                    Text("${user?.email ?: ""} · +91 ${user?.phone ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${user?.location ?: ""} · Cycle: Every ${profile?.frequencyDays ?: user?.preferredFrequencyDays ?: 30} days", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { user?.phone?.let { vm.linkWalkInByPhone(it) } },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Check & Link Walk-In Visit History")
                    }
                }
            }
        }

        // Loyalty & Rewards Tracker
        item {
            SectionHeader(title = s.loyaltyRewards)
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PremiumGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = PremiumGold)
                            Spacer(Modifier.width(8.dp))
                            Text("$pts Reward Points", style = MaterialTheme.typography.headlineMedium, color = PremiumGold)
                        }
                        StatusPill("Gold Member", EmeraldGreen)
                    }
                    LinearProgressIndicator(
                        progress = { (pts / 500f).coerceIn(0f, 1f) },
                        color = PremiumGold,
                        trackColor = PremiumGold.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Text("${(500 - pts).coerceAtLeast(0)} pts away from your next Free Signature Haircut!", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        items(state.rewards, key = { it.id }) { offer ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(offer.discountLabel, PremiumGold)
                        Spacer(Modifier.height(4.dp))
                        Text(offer.title, style = MaterialTheme.typography.titleMedium)
                        Text(offer.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (offer.pointsRequired > 0 && profile != null) {
                        Button(
                            onClick = { vm.redeemReward(offer) },
                            enabled = pts >= offer.pointsRequired,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) { Text("${offer.pointsRequired}p", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }

        // Communication & Explicit WhatsApp Consent Preferences
        item {
            SectionHeader(title = "Communication & WhatsApp Consent")
            Spacer(Modifier.height(6.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Marketing & festival WhatsApp messages are OFF by default. You can change preferences or unsubscribe anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PrefSwitchRow("WhatsApp Haircut Reminders", waConsent.waHaircutReminders) {
                        engagementVm.saveConsent(waConsent.copy(waHaircutReminders = it, unsubscribedAll = false, consentSource = "CUSTOMER_PROFILE_SETTINGS")) { m -> vm.showMessage(m) }
                    }
                    PrefSwitchRow("WhatsApp Appointment Updates", waConsent.waAppointmentUpdates) {
                        engagementVm.saveConsent(waConsent.copy(waAppointmentUpdates = it, unsubscribedAll = false, consentSource = "CUSTOMER_PROFILE_SETTINGS")) { m -> vm.showMessage(m) }
                    }
                    PrefSwitchRow("WhatsApp Promotional Offers", waConsent.waPromotionalOffers) {
                        engagementVm.saveConsent(waConsent.copy(waPromotionalOffers = it, unsubscribedAll = false, consentSource = "CUSTOMER_PROFILE_SETTINGS")) { m -> vm.showMessage(m) }
                        vm.updateNotificationPrefs(nPrefs.copy(marketingOptIn = it))
                    }
                    PrefSwitchRow("Birthday & Festival Messages", waConsent.waBirthdayFestival) {
                        engagementVm.saveConsent(waConsent.copy(waBirthdayFestival = it, unsubscribedAll = false, consentSource = "CUSTOMER_PROFILE_SETTINGS")) { m -> vm.showMessage(m) }
                    }
                    PrefSwitchRow("In-App Notifications", nPrefs.inAppEnabled) {
                        vm.updateNotificationPrefs(nPrefs.copy(inAppEnabled = it))
                        engagementVm.saveConsent(waConsent.copy(inAppEnabled = it, consentSource = "CUSTOMER_PROFILE_SETTINGS"))
                    }
                    PrefSwitchRow("SMS Notifications", nPrefs.smsEnabled) {
                        vm.updateNotificationPrefs(nPrefs.copy(smsEnabled = it))
                        engagementVm.saveConsent(waConsent.copy(smsEnabled = it, consentSource = "CUSTOMER_PROFILE_SETTINGS"))
                    }
                    OutlinedTextField(
                        value = birthdayInput,
                        onValueChange = { birthdayInput = it.take(5) },
                        label = { Text("Optional Birthday (DD/MM)") },
                        placeholder = { Text("e.g. 14/08") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                engagementVm.saveConsent(waConsent.copy(birthdayDayMonth = birthdayInput.trim(), consentSource = "CUSTOMER_BIRTHDAY_CONSENT")) { m -> vm.showMessage(m) }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Save Birthday") }
                        OutlinedButton(
                            onClick = {
                                if (userPhone.isNotBlank()) {
                                    engagementVm.optOutByPhone(userPhone, "IN_APP_STOP_BUTTON") { m -> vm.showMessage(m) }
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("customer_wa_stop_btn")
                        ) { Text("STOP / Opt Out", color = RubyAlert) }
                    }
                }
            }
        }

        // Payment History
        item { SectionHeader(title = "Payment History & Receipts") }
        items(myPayments, key = { it.id }) { p ->
            Surface(
                onClick = { vm.openReceipt(p) },
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = EmeraldGreen)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.serviceName, style = MaterialTheme.typography.titleMedium)
                        Text("${p.receiptCode} · ${p.salonName} · ${p.method}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(DateUtils.formatInr(p.amountInr), style = MaterialTheme.typography.titleMedium, color = EmeraldGreen, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Appearance, Language & Logout
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrefSwitchRow(s.darkMode, state.session.isDarkMode) { vm.toggleDarkMode(it) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Surface(
                        onClick = { showLangPicker = true },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("customer_language_picker_btn")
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
                        modifier = Modifier.fillMaxWidth().testTag("customer_privacy_btn")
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
            Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("customer_delete_account_btn"),
                border = BorderStroke(1.dp, RubyAlert.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RubyAlert),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.Filled.DeleteForever,
                    contentDescription = "Delete account and data",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Delete My Account & Data", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }

    if (showDeleteConfirm) {
        DeleteAccountConfirmDialog(
            isBarber = false,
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
}

@Composable
private fun PrefSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
