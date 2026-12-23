package com.example.ui.screens.engagement

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SalonEntity
import com.example.data.model.WhatsAppTemplateApproval
import com.example.data.model.WhatsAppTemplateCategory
import com.example.data.model.WhatsAppTemplateEntity
import com.example.data.whatsapp.WhatsAppTemplateEngine
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.localization.languageForCode
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngagementTemplatesTab(
    salon: SalonEntity,
    templates: List<WhatsAppTemplateEntity>,
    isConnected: Boolean,
    onSaveTemplate: (WhatsAppTemplateEntity) -> Unit,
    onSubmitTemplate: (WhatsAppTemplateEntity) -> Unit,
    onDeleteTemplate: (Long) -> Unit
) {
    var editingId by remember { mutableStateOf(0L) }
    var displayName by remember { mutableStateOf("") }
    var templateKey by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(WhatsAppTemplateCategory.UTILITY) }
    var languageCode by remember { mutableStateOf("en") }
    var bodyText by remember {
        mutableStateOf("Hi {{customer_name}}! Your next haircut at {{salon_name}} is recommended for {{next_haircut_date}}. Book now: {{booking_link}}")
    }
    var footerText by remember { mutableStateOf("Reply STOP to opt out") }
    var showLangPicker by remember { mutableStateOf(false) }

    val activeLang = languageForCode(languageCode)
    val previewVars = remember(salon.name) { WhatsAppTemplateEngine.sampleVars(salon.name) }
    val previewBody = remember(bodyText, previewVars) { WhatsAppTemplateEngine.render(bodyText, previewVars) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Message Template Editor", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Templates remain DRAFT until approved by Meta. Unapproved templates are never sent outside active customer service windows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Template Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = templateKey,
                            onValueChange = { templateKey = it.lowercase().replace(" ", "_") },
                            label = { Text("Meta Key (snake_case)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedButton(
                            onClick = { showLangPicker = true },
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = "Language", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(activeLang.nativeName)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(WhatsAppTemplateCategory.UTILITY, WhatsAppTemplateCategory.MARKETING, WhatsAppTemplateCategory.AUTHENTICATION).forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }

                    // Dynamic Variable Chips (14 variables)
                    Text("Tap to Insert Dynamic Variable", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WhatsAppTemplateEngine.availableVariables.forEach { (token, label) ->
                            FilterChip(
                                selected = false,
                                onClick = { bodyText = "$bodyText $token" },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = bodyText,
                        onValueChange = { bodyText = it },
                        label = { Text("Template Body *") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = footerText,
                        onValueChange = { footerText = it },
                        label = { Text("Footer") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Live Preview Bubble
                    Surface(
                        color = WarmIvory,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("WHATSAPP PREVIEW (${activeLang.englishName})", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                            Text(previewBody, style = MaterialTheme.typography.bodySmall, color = DeepForestGreen)
                            if (footerText.isNotBlank()) {
                                Text(footerText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val entity = WhatsAppTemplateEntity(
                                    id = editingId,
                                    salonId = salon.id,
                                    templateKey = templateKey.ifBlank { displayName.lowercase().replace(" ", "_") },
                                    displayName = displayName.trim(),
                                    purpose = category,
                                    category = category,
                                    languageCode = languageCode,
                                    bodyText = bodyText.trim(),
                                    footerText = footerText.trim(),
                                    approvalStatus = WhatsAppTemplateApproval.DRAFT
                                )
                                onSaveTemplate(entity)
                                editingId = 0L
                                displayName = ""
                                templateKey = ""
                            },
                            enabled = displayName.isNotBlank() && bodyText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Draft", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Templates (${templates.size})") }
        items(templates, key = { it.id }) { tpl ->
            val approvalColor = when (tpl.approvalStatus) {
                WhatsAppTemplateApproval.APPROVED -> StatusVisitedGreen
                WhatsAppTemplateApproval.PENDING_APPROVAL -> StatusDueTodayAmber
                WhatsAppTemplateApproval.REJECTED -> StatusOverdueRed
                else -> DeepForestGreen
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.displayName, style = MaterialTheme.typography.titleMedium)
                            Text("${tpl.templateKey} · ${tpl.category} · ${languageForCode(tpl.languageCode).englishName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(tpl.approvalStatus.replace("_", " "), approvalColor)
                    }
                    Text(tpl.bodyText, style = MaterialTheme.typography.bodySmall, maxLines = 4, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                editingId = tpl.id
                                displayName = tpl.displayName
                                templateKey = tpl.templateKey
                                category = tpl.category
                                languageCode = tpl.languageCode
                                bodyText = tpl.bodyText
                                footerText = tpl.footerText
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Edit") }
                        if (tpl.approvalStatus == WhatsAppTemplateApproval.DRAFT) {
                            OutlinedButton(
                                onClick = { onSubmitTemplate(tpl) },
                                enabled = isConnected,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Submit")
                            }
                        }
                        IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete template", tint = StatusOverdueRed)
                        }
                    }
                }
            }
        }
    }

    if (showLangPicker) {
        LanguagePickerDialog(
            selectedCode = languageCode,
            onSelect = { languageCode = it },
            onDismiss = { showLangPicker = false }
        )
    }
}
