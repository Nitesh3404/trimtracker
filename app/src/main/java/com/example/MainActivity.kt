package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.UserRole
import com.example.ui.components.DigitalReceiptDialog
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.languageForCode
import com.example.ui.localization.stringsForLanguage
import com.example.ui.screens.admin.SuperAdminScreen
import com.example.ui.screens.auth.AuthRouter
import com.example.ui.screens.barber.BarberAppointmentsScreen
import com.example.ui.screens.barber.BarberCustomersScreen
import com.example.ui.screens.barber.BarberHomeScreen
import com.example.ui.screens.barber.BarberProfileScreen
import com.example.ui.screens.engagement.CustomerEngagementScreen
import com.example.ui.screens.customer.BookingFlowDialog
import com.example.ui.screens.customer.CustomerBookingsScreen
import com.example.ui.screens.customer.CustomerHomeScreen
import com.example.ui.screens.customer.CustomerProfileScreen
import com.example.ui.screens.customer.ExploreSalonsScreen
import com.example.ui.screens.customer.HaircutHistoryScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.SageSoft
import com.example.ui.theme.TrimTrackTheme
import com.example.ui.theme.WarmIvory
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: TrimTrackViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val activeLang = languageForCode(state.session.languageCode)
            val strings = stringsForLanguage(activeLang.code)
            val layoutDir = if (activeLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            TrimTrackTheme(darkTheme = state.session.isDarkMode) {
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalLayoutDirection provides layoutDir
                ) {
                    TrimTrackRootApp(state, vm)
                }
            }
        }
    }
}

private data class NavItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun TrimTrackRootApp(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        val user = state.currentUser
        if (!state.isReady || user == null) {
            AuthRouter(state, vm)
        } else {
            when (user.role) {
                UserRole.BARBER -> BarberShell(state, vm)
                UserRole.ADMIN -> SuperAdminScreen(state, vm)
                else -> CustomerShell(state, vm)
            }
        }

        if (user != null) {
            state.bookingRequest?.let { req ->
                BookingFlowDialog(state = state, request = req, vm = vm)
            }
            state.activeReceipt?.let { receipt ->
                DigitalReceiptDialog(payment = receipt, onDismiss = { vm.closeReceipt() })
            }
        }
    }
}

@Composable
private fun BarberShell(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val s = LocalAppStrings.current
    val items = listOf(
        NavItem(s.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        NavItem(s.navCustomers, Icons.Filled.Groups, Icons.Outlined.Groups),
        NavItem(s.navCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        NavItem(s.navReminders, Icons.Filled.Notifications, Icons.Outlined.Notifications),
        NavItem(s.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )
    var showAddCustomerExt by remember { mutableStateOf(false) }
    var createApptWalkInExt by remember { mutableStateOf<Boolean?>(null) }
    var showBlockSlotExt by remember { mutableStateOf(false) }
    var profileSubTab by remember { mutableIntStateOf(0) }

    if (state.barberTab != 0) {
        BackHandler { vm.setBarberTab(0) }
    }

    AdaptiveRoleScaffold(
        items = items,
        selectedIndex = state.barberTab,
        darkMode = state.session.isDarkMode,
        onSelect = { vm.setBarberTab(it) }
    ) {
        when (state.barberTab) {
            0 -> BarberHomeScreen(
                state = state,
                vm = vm,
                onOpenAddCustomer = { showAddCustomerExt = true; vm.setBarberTab(1) },
                onOpenCreateAppointment = { walkIn -> createApptWalkInExt = walkIn; vm.setBarberTab(2) },
                onOpenBlockSlot = { showBlockSlotExt = true; vm.setBarberTab(2) },
                onOpenServices = { profileSubTab = 0; vm.setBarberTab(4) }
            )
            1 -> BarberCustomersScreen(
                state = state,
                vm = vm,
                showAddDialogExternal = showAddCustomerExt,
                onDismissAddDialogExternal = { showAddCustomerExt = false }
            )
            2 -> BarberAppointmentsScreen(
                state = state,
                vm = vm,
                externalCreateWalkIn = createApptWalkInExt,
                onDismissExternalCreate = { createApptWalkInExt = null },
                externalShowBlock = showBlockSlotExt,
                onDismissExternalBlock = { showBlockSlotExt = false }
            )
            3 -> CustomerEngagementScreen(state = state, vm = vm)
            4 -> BarberProfileScreen(state = state, vm = vm, initialSubTab = profileSubTab)
        }
    }
}

@Composable
private fun CustomerShell(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val s = LocalAppStrings.current
    val items = listOf(
        NavItem(s.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        NavItem(s.navExplore, Icons.Filled.Explore, Icons.Outlined.Explore),
        NavItem(s.navBookings, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        NavItem(s.navHistory, Icons.Filled.History, Icons.Outlined.History),
        NavItem(s.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )

    if (state.customerTab != 0) {
        BackHandler { vm.setCustomerTab(0) }
    }

    AdaptiveRoleScaffold(
        items = items,
        selectedIndex = state.customerTab,
        darkMode = state.session.isDarkMode,
        onSelect = { vm.setCustomerTab(it) }
    ) {
        when (state.customerTab) {
            0 -> CustomerHomeScreen(state, vm)
            1 -> ExploreSalonsScreen(state, vm)
            2 -> CustomerBookingsScreen(state, vm)
            3 -> HaircutHistoryScreen(state, vm)
            4 -> CustomerProfileScreen(state, vm)
        }
    }
}

@Composable
private fun AdaptiveRoleScaffold(
    items: List<NavItem>,
    selectedIndex: Int,
    darkMode: Boolean,
    onSelect: (Int) -> Unit,
    content: @Composable () -> Unit
) {
    val indicatorColor = if (darkMode) ChampagneGold else SageSoft
    val selectedIconColor = DeepForestGreen
    val selectedTextColor = if (darkMode) ChampagneGold else DeepForestGreen

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Row(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    items.forEachIndexed { idx, item ->
                        NavigationRailItem(
                            selected = selectedIndex == idx,
                            onClick = { onSelect(idx) },
                            icon = { Icon(if (selectedIndex == idx) item.selectedIcon else item.unselectedIcon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) { content() }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        items.forEachIndexed { idx, item ->
                            NavigationBarItem(
                                selected = selectedIndex == idx,
                                onClick = { onSelect(idx) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedIndex == idx) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = selectedIconColor,
                                    selectedTextColor = selectedTextColor,
                                    indicatorColor = indicatorColor,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    content()
                }
            }
        }
    }
}
