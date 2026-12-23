package com.example.ui.screens.auth

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GroomingClockLogo
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.TrimTrackHorizontalLogo
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.languageForCode
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageSoft
import com.example.ui.theme.SoftCharcoal
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import com.example.data.auth.OtpChannel
import com.example.ui.viewmodel.AppAuthScreen
import com.example.ui.viewmodel.TrimTrackUiState
import com.example.ui.viewmodel.TrimTrackViewModel
import kotlinx.coroutines.launch

@Composable
fun AuthRouter(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    when (state.authScreen) {
        AppAuthScreen.SPLASH -> SplashScreen()
        AppAuthScreen.ONBOARDING -> OnboardingScreen(vm)
        AppAuthScreen.WELCOME -> WelcomeScreen(state, vm)
        AppAuthScreen.LOGIN -> LoginScreen(state, vm)
        AppAuthScreen.REGISTER_ROLE -> RoleSelectScreen(vm)
        AppAuthScreen.REGISTER_BARBER -> BarberRegisterScreen(state, vm)
        AppAuthScreen.REGISTER_CUSTOMER -> CustomerRegisterScreen(state, vm)
    }
}

@Composable
private fun SplashScreen() {
    var showText by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { showText = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(DeepForestGreen, ForestGreenDark))
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GroomingClockLogo(
                size = 112.dp,
                animated = true,
                showContainer = false,
                backgroundColor = DeepForestGreen
            )
            Spacer(Modifier.height(22.dp))
            AnimatedVisibility(
                visible = showText,
                enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { 24 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TrimTrack",
                        style = MaterialTheme.typography.displayLarge,
                        color = WarmIvory
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Fresh Looks. Perfect Timing.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold
                    )
                }
            }
        }
    }
}

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val imageRes: Int,
    val icon: ImageVector,
    val badge: String
)

@Composable
private fun OnboardingScreen(vm: TrimTrackViewModel) {
    val pages = remember {
        listOf(
            OnboardingPage(
                title = "Stay Fresh, Always",
                subtitle = "Track every haircut, save reference photos, and maintain your signature look effortlessly.",
                imageRes = R.drawable.img_onboarding_grooming,
                icon = Icons.Filled.ContentCut,
                badge = "GROOMING DIARY"
            ),
            OnboardingPage(
                title = "Your Barber, One Tap Away",
                subtitle = "Discover curated salons nearby, compare live pricing, and reserve conflict-free slots in seconds.",
                imageRes = R.drawable.img_forest_salon_hero,
                icon = Icons.Filled.CalendarMonth,
                badge = "SMART BOOKING"
            ),
            OnboardingPage(
                title = "Perfect Timing, Every Time",
                subtitle = "Personalized reminders tell you when your next cut is due—and pause automatically once you book.",
                imageRes = R.drawable.img_style_beard,
                icon = Icons.Filled.NotificationsActive,
                badge = "AUTO REMINDERS"
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
            val page = pages[idx]
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxWidth().weight(0.58f)) {
                    Image(
                        painter = painterResource(page.imageRes),
                        contentDescription = page.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to DeepForestGreen.copy(alpha = 0.25f),
                                    0.72f to Color.Transparent,
                                    1f to WarmIvory
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.42f)
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = SageSoft,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, MutedSage)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(page.icon, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(page.badge, style = MaterialTheme.typography.labelSmall, color = DeepForestGreen)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = SoftCharcoal,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF5A635E),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Top Bar with Logo + Skip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GroomingClockLogo(size = 38.dp, showContainer = true, backgroundColor = DeepForestGreen)
            Surface(
                onClick = { vm.setAuthScreen(AppAuthScreen.WELCOME) },
                color = WarmIvory.copy(alpha = 0.88f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Skip", style = MaterialTheme.typography.labelLarge, color = DeepForestGreen)
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(pages.size) { i ->
                    val width by animateDpAsState(if (pagerState.currentPage == i) 28.dp else 8.dp, label = "dot_w")
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) DeepForestGreen else MutedSage)
                    )
                }
            }
            val isLast = pagerState.currentPage == pages.size - 1
            Button(
                onClick = {
                    if (isLast) vm.setAuthScreen(AppAuthScreen.WELCOME)
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(52.dp).testTag("onboarding_next_btn")
            ) {
                Text(if (isLast) "Get Started" else "Next", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun WelcomeScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    val s = LocalAppStrings.current
    val activeLang = languageForCode(state.session.languageCode)
    var showLangPicker by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize().background(WarmIvory)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().weight(0.46f)) {
                Image(
                    painter = painterResource(R.drawable.img_forest_salon_hero),
                    contentDescription = "TrimTrack sanctuary salon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to DeepForestGreen.copy(alpha = 0.42f),
                                0.55f to Color.Transparent,
                                1f to WarmIvory
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrimTrackHorizontalLogo(showTagline = false, darkSurface = true, logoSize = 38.dp)
                    Surface(
                        onClick = { showLangPicker = true },
                        color = DeepForestGreen.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp).testTag("welcome_lang_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = s.chooseLanguage,
                                tint = ChampagneLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = activeLang.nativeName,
                                color = ChampagneLight,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    if (showLangPicker) {
                        LanguagePickerDialog(
                            selectedCode = state.session.languageCode,
                            onSelect = { vm.toggleLanguage(it) },
                            onDismiss = { showLangPicker = false }
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.displayMedium,
                        color = DeepForestGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Personal grooming routines, smart haircut reminders, and effortless salon management in one calm workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5A635E),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("welcome_get_started"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(s.getStarted, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { vm.setAuthScreen(AppAuthScreen.LOGIN) },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("welcome_sign_in"),
                        border = BorderStroke(1.2.dp, DeepForestGreen.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeepForestGreen),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(s.login, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { showPrivacy = true },
                        modifier = Modifier.height(48.dp).testTag("welcome_privacy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = "Privacy & Data Safety",
                            tint = DeepForestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Privacy & Data Safety",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepForestGreen
                        )
                    }
                }

            }
        }
    }
    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoginScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    BackHandler { vm.setAuthScreen(AppAuthScreen.WELCOME) }
    var loginTab by remember { mutableIntStateOf(0) } // 0=Email, 1=Phone
    var emailUseOtp by remember { mutableStateOf(false) }
    var phoneUseOtp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var countryCode by remember { mutableStateOf("+91") }
    var phone by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var showForgot by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }

    val countryCodes = listOf("+91", "+1", "+44", "+971", "+61", "+65")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { vm.setAuthScreen(AppAuthScreen.WELCOME) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                TrimTrackHorizontalLogo(showTagline = false, logoSize = 32.dp)
                Spacer(Modifier.size(48.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Sign in to TrimTrack", style = MaterialTheme.typography.displayMedium)
            Text(
                "Login is required to use TrimTrack. Sign in with your email or phone number using a secure 6-digit OTP.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            TabRow(
                selectedTabIndex = loginTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = loginTab == 0,
                    onClick = {
                        loginTab = 0
                        otpCode = ""
                        vm.resetOtpChallenge()
                    },
                    text = { Text("Email") },
                    modifier = Modifier.testTag("login_tab_email")
                )
                Tab(
                    selected = loginTab == 1,
                    onClick = {
                        loginTab = 1
                        otpCode = ""
                        vm.resetOtpChallenge()
                    },
                    text = { Text("Phone") },
                    modifier = Modifier.testTag("login_tab_phone")
                )
            }
            Spacer(Modifier.height(16.dp))

            if (state.authError != null) {
                Surface(
                    color = StatusOverdueRed.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(state.authError, color = StatusOverdueRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            if (loginTab == 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    FilterChip(
                        selected = !emailUseOtp,
                        onClick = {
                            emailUseOtp = false
                            otpCode = ""
                            vm.resetOtpChallenge()
                        },
                        label = { Text("Password") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageSoft,
                            selectedLabelColor = DeepForestGreen
                        )
                    )
                    FilterChip(
                        selected = emailUseOtp,
                        onClick = {
                            emailUseOtp = true
                            otpCode = ""
                            vm.resetOtpChallenge()
                        },
                        label = { Text("Email OTP") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageSoft,
                            selectedLabelColor = DeepForestGreen
                        )
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = "Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))

                if (!emailUseOtp) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Password") },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = { showForgot = true },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Forgot password?", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Button(
                        onClick = { vm.loginWithEmail(email, password) },
                        enabled = !state.isLoading && state.loginLockoutSeconds == 0,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("login_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        when {
                            state.isLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                            state.loginLockoutSeconds > 0 -> Text("Paused (${state.loginLockoutSeconds}s)", fontWeight = FontWeight.SemiBold)
                            else -> Text("Sign In", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    if (!state.otpConfigured) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Email OTP delivery isn't active on this build yet. You can sign in right now with your password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { emailUseOtp = false; otpCode = ""; vm.resetOtpChallenge() },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fallback_email_password_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Continue with Password", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else if (!state.otpSent || state.otpChannel != OtpChannel.EMAIL) {
                        Button(
                            onClick = { vm.requestAuthOtp(OtpChannel.EMAIL, email) },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("send_email_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send 6-Digit Email OTP", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Text(
                            "Enter the 6-digit code sent to ${state.otpIdentifierPending}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusVisitedGreen,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("6-Digit OTP") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("email_otp_code_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { vm.verifyAuthOtp(OtpChannel.EMAIL, state.otpIdentifierPending, otpCode) },
                            enabled = !state.isLoading && otpCode.length == 6,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("verify_email_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusVisitedGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                            else Text("Verify & Sign In", fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TextButton(
                                onClick = { otpCode = ""; vm.resetOtpChallenge() },
                                modifier = Modifier.height(48.dp)
                            ) { Text("Change Email") }
                            TextButton(
                                onClick = { vm.requestAuthOtp(OtpChannel.EMAIL, state.otpIdentifierPending) },
                                enabled = state.otpResendSeconds == 0 && !state.isLoading,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (state.otpResendSeconds > 0) "Resend in ${state.otpResendSeconds}s" else "Resend OTP")
                            }
                        }
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    FilterChip(
                        selected = !phoneUseOtp,
                        onClick = {
                            phoneUseOtp = false
                            otpCode = ""
                            vm.resetOtpChallenge()
                        },
                        label = { Text("Password") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageSoft,
                            selectedLabelColor = DeepForestGreen
                        )
                    )
                    FilterChip(
                        selected = phoneUseOtp,
                        onClick = {
                            phoneUseOtp = true
                            otpCode = ""
                            vm.resetOtpChallenge()
                        },
                        label = { Text("SMS OTP") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageSoft,
                            selectedLabelColor = DeepForestGreen
                        )
                    )
                }

                Text("Country Code", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                ) {
                    countryCodes.forEach { cc ->
                        FilterChip(
                            selected = countryCode == cc,
                            onClick = { countryCode = cc },
                            label = { Text(cc) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SageSoft,
                                selectedLabelColor = DeepForestGreen
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(15) },
                    label = { Text("Mobile Number ($countryCode)") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = "Phone number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("login_phone_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))

                if (!phoneUseOtp) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Password") },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_phone_password_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { vm.loginWithPhonePassword(phone, password) },
                        enabled = !state.isLoading && state.loginLockoutSeconds == 0,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("login_phone_submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        when {
                            state.isLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                            state.loginLockoutSeconds > 0 -> Text("Paused (${state.loginLockoutSeconds}s)", fontWeight = FontWeight.SemiBold)
                            else -> Text("Sign In", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    val fullPhone = "$countryCode$phone"
                    if (!state.otpConfigured) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "SMS OTP delivery isn't active on this build yet. You can sign in right now with your mobile number and password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { phoneUseOtp = false; otpCode = ""; vm.resetOtpChallenge() },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fallback_phone_password_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Continue with Password", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else if (!state.otpSent || state.otpChannel != OtpChannel.PHONE) {
                        Button(
                            onClick = { vm.requestAuthOtp(OtpChannel.PHONE, fullPhone) },
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("send_phone_otp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                            else {
                                Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send 6-Digit SMS OTP", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                    Text(
                        "Enter the 6-digit code sent to ${state.otpIdentifierPending}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusVisitedGreen,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("6-Digit OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("phone_otp_code_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { vm.verifyAuthOtp(OtpChannel.PHONE, state.otpIdentifierPending, otpCode) },
                        enabled = !state.isLoading && otpCode.length == 6,
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("verify_phone_otp_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusVisitedGreen, contentColor = WarmIvory),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WarmIvory, strokeWidth = 2.dp)
                        else Text("Verify & Sign In", fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(
                            onClick = { otpCode = ""; vm.resetOtpChallenge() },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Change Number") }
                        TextButton(
                            onClick = { vm.requestAuthOtp(OtpChannel.PHONE, state.otpIdentifierPending) },
                            enabled = state.otpResendSeconds == 0 && !state.isLoading,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (state.otpResendSeconds > 0) "Resend in ${state.otpResendSeconds}s" else "Resend OTP")
                        }
                    }
                }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text("New to TrimTrack?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Create Account", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(
                    onClick = { showPrivacy = true },
                    modifier = Modifier.height(48.dp).testTag("login_privacy_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = "Privacy & Data Safety",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy & Data Safety", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showPrivacy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacy = false })
    }

    if (showForgot) {
        AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text("Reset Password") },
            text = { Text("Use the Email OTP option above to verify your identity securely, or contact your salon admin if your account is stored locally on this device.") },
            confirmButton = {
                TextButton(
                    onClick = { showForgot = false },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("OK", color = DeepForestGreen)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgot = false },
                    modifier = Modifier.height(48.dp)
                ) { Text("Close") }
            }
        )
    }
}

@Composable
private fun RoleSelectScreen(vm: TrimTrackViewModel) {
    val s = LocalAppStrings.current
    BackHandler { vm.setAuthScreen(AppAuthScreen.WELCOME) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
            IconButton(onClick = { vm.setAuthScreen(AppAuthScreen.WELCOME) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.height(10.dp))
            Text("How will you use TrimTrack?", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Choose your role once. Every future sign-in automatically opens your dedicated dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))

            RoleIllustrationCard(
                title = s.iAmCustomer,
                subtitle = "Discover salons, book appointments and track your grooming routine.",
                icon = Icons.Filled.Schedule,
                imageRes = R.drawable.img_onboarding_grooming,
                accent = DeepForestGreen,
                tag = "select_role_customer",
                onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_CUSTOMER) }
            )
            Spacer(Modifier.height(16.dp))
            RoleIllustrationCard(
                title = s.iAmBarber,
                subtitle = "Manage customers, organize appointments and grow your business.",
                icon = Icons.Filled.Storefront,
                imageRes = R.drawable.img_forest_salon_hero,
                accent = ChampagneGold,
                tag = "select_role_barber",
                onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_BARBER) }
            )
        }
    }
}

@Composable
private fun RoleIllustrationCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    imageRes: Int,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, DeepForestGreen.copy(alpha = 0.55f)))))
                Surface(
                    color = WarmIvory,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp).size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent)
            }
        }
    }
}

@Composable
private fun BarberRegisterScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    BackHandler { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) }
    var fullName by remember { mutableStateOf("") }
    var salonName by remember { mutableStateOf("") }
    var phone by remember(state.verifiedPhonePrefill) { mutableStateOf(state.verifiedPhonePrefill) }
    var email by remember(state.verifiedEmailPrefill) { mutableStateOf(state.verifiedEmailPrefill) }
    var password by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var hours by remember { mutableStateOf("") }
    var serviceName by remember { mutableStateOf("") }
    var servicePrice by remember { mutableStateOf("") }
    var logoUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logoUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Barber / Salon Setup", style = MaterialTheme.typography.headlineLarge)
            }
            Text(
                "Stored locally on device · No extra permissions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ChampagneGold)
            ) {
                if (logoUri != null) {
                    AsyncImage(model = logoUri, contentDescription = "Salon logo", contentScale = ContentScale.Crop)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = "Pick salon logo", tint = DeepForestGreen)
                        Text("Logo", style = MaterialTheme.typography.labelSmall, color = DeepForestGreen)
                    }
                }
            }

            state.authError?.let { Text(it, color = StatusOverdueRed, style = MaterialTheme.typography.bodySmall) }

            OutlinedTextField(fullName, { fullName = it }, label = { Text("Owner Full Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(salonName, { salonName = it }, label = { Text("Salon / Barbershop Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Mobile Number *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(password, { password = it }, label = { Text("Password * (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(address, { address = it }, label = { Text("Salon Address & Area") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(hours, { hours = it }, label = { Text("Opening & Closing Hours") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(serviceName, { serviceName = it }, label = { Text("Starter Service") }, modifier = Modifier.weight(1.6f), shape = RoundedCornerShape(14.dp))
                OutlinedTextField(servicePrice, { servicePrice = it.filter { c -> c.isDigit() } }, label = { Text("Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    vm.registerBarber(fullName, salonName, phone, email, password, address, hours, logoUri?.toString(), serviceName, servicePrice.toIntOrNull() ?: 0)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Launch My Salon", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerRegisterScreen(state: TrimTrackUiState, vm: TrimTrackViewModel) {
    BackHandler { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) }
    var fullName by remember { mutableStateOf("") }
    var phone by remember(state.verifiedPhonePrefill) { mutableStateOf(state.verifiedPhonePrefill) }
    var email by remember(state.verifiedEmailPrefill) { mutableStateOf(state.verifiedEmailPrefill) }
    var password by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var frequency by remember { mutableIntStateOf(30) }
    var preferredSalonId by remember { mutableStateOf(state.salons.firstOrNull()?.id) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) avatarUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.setAuthScreen(AppAuthScreen.REGISTER_ROLE) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Customer Sign Up", style = MaterialTheme.typography.headlineLarge)
            }
            Text(
                "Stored locally on device · No extra permissions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(84.dp)
                    .clip(CircleShape)
                    .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, DeepForestGreen.copy(alpha = 0.45f))
            ) {
                if (avatarUri != null) {
                    AsyncImage(model = avatarUri, contentDescription = "Profile photo", contentScale = ContentScale.Crop)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = "Pick photo", tint = DeepForestGreen)
                        Text("Optional", style = MaterialTheme.typography.labelSmall, color = DeepForestGreen)
                    }
                }
            }

            state.authError?.let { Text(it, color = StatusOverdueRed, style = MaterialTheme.typography.bodySmall) }

            OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(phone, { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Mobile Number * (auto-links walk-ins)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(password, { password = it }, label = { Text("Password * (min 8 chars)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
            OutlinedTextField(location, { location = it }, label = { Text("Location / Area") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))

            Text("Preferred Haircut Frequency", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 15, 21, 30, 45).forEach { days ->
                    FilterChip(
                        selected = frequency == days,
                        onClick = { frequency = days },
                        label = { Text("Every $days d") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageSoft,
                            selectedLabelColor = DeepForestGreen
                        )
                    )
                }
            }

            if (state.salons.isNotEmpty()) {
                Text("Preferred Salon (Optional)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.salons.forEach { salon ->
                        FilterChip(
                            selected = preferredSalonId == salon.id,
                            onClick = { preferredSalonId = salon.id },
                            label = { Text(salon.name) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    vm.registerCustomer(fullName, phone, email, password, location, frequency, preferredSalonId, avatarUri?.toString())
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Create Account (+50 Pts)", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
