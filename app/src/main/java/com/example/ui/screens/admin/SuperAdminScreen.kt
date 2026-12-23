package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.util.DateUtils
import com.example.ui.components.LuxuryKpiCard
import com.example.ui.components.SimulatedBadge
import com.example.ui.components.StatusPill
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
fun SuperAdminScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    var tab by remember { mutableIntStateOf(0) } // 0=Salons, 1=Users, 2=Complaints, 3=Reviews, 4=Audit Logs
    val totalRevenue = state.payments.filter { it.status == "PAID" }.sumOf { it.amountInr }
    val reportedReviews = state.reviews.filter { it.isReported }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Super Admin Panel", style = MaterialTheme.typography.headlineLarge)
                        Text("TrimTrack Platform Governance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { vm.logout() }) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = RubyAlert)
                }
            }
            Spacer(Modifier.height(10.dp))
            SimulatedBadge("ADMIN AUDIT LOGS ACTIVE")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LuxuryKpiCard("Platform Rev", DateUtils.formatInr(totalRevenue), "${state.salons.size} salons", Icons.Filled.CurrencyRupee, PremiumGold, Modifier.weight(1f))
                LuxuryKpiCard("Accounts", "${state.users.size}", "${state.complaints.count { it.status == "Open" }} open tickets", Icons.Filled.Groups, EmeraldGreen, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Salons", "Users", "Complaints", "Reported", "Audit Logs").forEachIndexed { idx, label ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) })
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                0 -> items(state.salons, key = { it.id }) { salon ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = PremiumGold)
                                    Spacer(Modifier.width(8.dp))
                                    Text(salon.name, style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(if (salon.isVerified) "Verified" else "Pending", if (salon.isVerified) EmeraldGreen else AmberWarn)
                            }
                            Text("${salon.address} · Plan: ${salon.subscriptionPlan}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.toggleSalonVerified(salon) },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (salon.isVerified) AmberWarn else EmeraldGreen, contentColor = MatteBlack),
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (salon.isVerified) "Revoke" else "Verify", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val nextPlan = if (salon.subscriptionPlan.contains("Starter")) "Pro Gold ₹1,999/mo" else "Enterprise ₹3,999/mo"
                                        vm.updateSalonPlan(salon, nextPlan)
                                    },
                                    modifier = Modifier.height(40.dp)
                                ) { Text("Upgrade Plan") }
                            }
                        }
                    }
                }
                1 -> items(state.users, key = { it.id }) { user ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(user.role, InfoBlue)
                                }
                                Text("${user.email} · +91 ${user.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (user.isSuspended) StatusPill("SUSPENDED", RubyAlert)
                            }
                            if (user.role != "ADMIN") {
                                OutlinedButton(onClick = { vm.toggleUserSuspended(user) }, modifier = Modifier.height(42.dp)) {
                                    Icon(Icons.Filled.Block, contentDescription = null, tint = if (user.isSuspended) EmeraldGreen else RubyAlert, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (user.isSuspended) "Restore" else "Suspend")
                                }
                            }
                        }
                    }
                }
                2 -> items(state.complaints, key = { it.id }) { c ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = if (c.status == "Resolved") EmeraldGreen else AmberWarn)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.subject, style = MaterialTheme.typography.titleMedium)
                                Text("${c.reporterName} vs ${c.salonName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { vm.resolveComplaint(c) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (c.status == "Resolved") AmberWarn else EmeraldGreen, contentColor = MatteBlack),
                                modifier = Modifier.height(40.dp)
                            ) { Text(if (c.status == "Resolved") "Reopen" else "Resolve", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                3 -> {
                    if (reportedReviews.isEmpty()) {
                        item { Text("No reported reviews pending moderation.", color = EmeraldGreen, modifier = Modifier.padding(16.dp)) }
                    } else {
                        items(reportedReviews, key = { it.id }) { r ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RubyAlert.copy(alpha = 0.4f))) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${r.customerName} (${"★".repeat(r.rating)})", style = MaterialTheme.typography.titleMedium)
                                        Text(r.comment, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { vm.removeReportedReview(r.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete review", tint = RubyAlert)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> items(state.adminLogs, key = { it.id }) { log ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("${log.action}: ${log.target}", style = MaterialTheme.typography.labelLarge, color = PremiumGold)
                            Text("By ${log.adminName} · ${DateUtils.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
