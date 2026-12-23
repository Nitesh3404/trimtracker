package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.AppointmentStatus
import com.example.data.model.PaymentEntity
import com.example.data.util.DateUtils
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneLight
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.ForestGreenLight
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MutedSage
import com.example.ui.theme.SageDark
import com.example.ui.theme.SoftCharcoal
import com.example.ui.theme.StatFontFamily
import com.example.ui.theme.StatusDueSoonSage
import com.example.ui.theme.StatusDueTodayAmber
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusVisitedGreen
import com.example.ui.theme.WarmIvory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun drawableResForKey(key: String): Int = when (key) {
    "interior2" -> R.drawable.img_salon_interior_2
    "fade" -> R.drawable.img_style_fade
    "beard" -> R.drawable.img_style_beard
    "onboarding" -> R.drawable.img_onboarding_grooming
    else -> R.drawable.img_forest_salon_hero
}

/**
 * Custom vector Grooming Clock logo (Deep Forest Green #12372A, Champagne Gold #C9A66B clock ring/markings, Warm Ivory #FAF8F2 scissors hands).
 * Supports static, light/dark, monochrome, horizontal wordmark, and animated splash modes.
 */
@Composable
fun GroomingClockLogo(
    size: Dp = 64.dp,
    animated: Boolean = false,
    showContainer: Boolean = true,
    monochromeColor: Color? = null,
    backgroundColor: Color = DeepForestGreen,
    modifier: Modifier = Modifier
) {
    val ringProgress = remember { Animatable(if (animated) 0f else 1f) }
    val scissorsProgress = remember { Animatable(if (animated) 0f else 1f) }

    LaunchedEffect(animated) {
        if (animated) {
            ringProgress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
            scissorsProgress.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
        } else {
            ringProgress.snapTo(1f)
            scissorsProgress.snapTo(1f)
        }
    }

    val ringColor = monochromeColor ?: ChampagneGold
    val handColor = monochromeColor ?: WarmIvory
    val boxModifier = if (showContainer) {
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(backgroundColor)
    } else {
        modifier.size(size)
    }

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(if (showContainer) size * 0.78f else size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = (minOf(w, h) / 2f) * 0.88f
            val strokeW = (radius * 0.085f).coerceAtLeast(1.8f)

            // Outer Champagne Gold clock ring
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * ringProgress.value,
                useCenter = false,
                topLeft = Offset(cx - radius, cy - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // 12 minimal clock tick markings
            val tickCount = 12
            val visibleTicks = (tickCount * ringProgress.value).toInt()
            for (i in 0 until visibleTicks) {
                val angleRad = (i * 30.0 - 90.0) * PI / 180.0
                val isMajor = i % 3 == 0
                val innerR = radius * (if (isMajor) 0.74f else 0.80f)
                val outerR = radius * 0.90f
                drawLine(
                    color = ringColor.copy(alpha = if (isMajor) 1f else 0.75f),
                    start = Offset(cx + (cos(angleRad) * innerR).toFloat(), cy + (sin(angleRad) * innerR).toFloat()),
                    end = Offset(cx + (cos(angleRad) * outerR).toFloat(), cy + (sin(angleRad) * outerR).toFloat()),
                    strokeWidth = if (isMajor) strokeW * 0.82f else strokeW * 0.5f,
                    cap = StrokeCap.Round
                )
            }

            // Animated scissors blades integrated as clock hands (transforming from 12:00 into 10:10!)
            val sweep = scissorsProgress.value
            val leftAngle = -90f + (-42f * sweep)   // Left hand -> 10 o'clock blade
            val rightAngle = -90f + (50f * sweep)   // Right hand -> 2 o'clock blade

            // Left scissor blade + ring handle
            rotate(degrees = leftAngle + 90f, pivot = Offset(cx, cy)) {
                val bladePath = Path().apply {
                    moveTo(cx - radius * 0.04f, cy + radius * 0.06f)
                    lineTo(cx, cy - radius * 0.56f)
                    lineTo(cx + radius * 0.06f, cy + radius * 0.06f)
                    close()
                }
                drawPath(bladePath, color = handColor)
                // Handle shank & finger loop
                drawLine(
                    color = handColor,
                    start = Offset(cx, cy + radius * 0.06f),
                    end = Offset(cx, cy + radius * 0.36f),
                    strokeWidth = strokeW * 0.85f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = handColor,
                    radius = radius * 0.145f,
                    center = Offset(cx, cy + radius * 0.48f),
                    style = Stroke(width = strokeW * 0.75f)
                )
            }

            // Right scissor blade + ring handle
            rotate(degrees = rightAngle + 90f, pivot = Offset(cx, cy)) {
                val bladePath = Path().apply {
                    moveTo(cx - radius * 0.06f, cy + radius * 0.06f)
                    lineTo(cx, cy - radius * 0.62f)
                    lineTo(cx + radius * 0.04f, cy + radius * 0.06f)
                    close()
                }
                drawPath(bladePath, color = handColor)
                drawLine(
                    color = handColor,
                    start = Offset(cx, cy + radius * 0.06f),
                    end = Offset(cx, cy + radius * 0.36f),
                    strokeWidth = strokeW * 0.85f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = handColor,
                    radius = radius * 0.145f,
                    center = Offset(cx, cy + radius * 0.48f),
                    style = Stroke(width = strokeW * 0.75f)
                )
            }

            // Center pivot screw in Champagne Gold
            drawCircle(color = backgroundColor, radius = strokeW * 1.15f, center = Offset(cx, cy))
            drawCircle(color = ringColor, radius = strokeW * 0.72f, center = Offset(cx, cy))
        }
    }
}

@Composable
fun TrimTrackBrandLogo(size: Dp = 56.dp, showGlow: Boolean = false) {
    GroomingClockLogo(
        size = size,
        animated = false,
        showContainer = true,
        backgroundColor = DeepForestGreen,
        modifier = if (showGlow) Modifier.shadow(10.dp, RoundedCornerShape(size * 0.26f), ambientColor = ChampagneGold.copy(0.25f)) else Modifier
    )
}

@Composable
fun TrimTrackHorizontalLogo(
    showTagline: Boolean = false,
    darkSurface: Boolean = false,
    logoSize: Dp = 38.dp
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GroomingClockLogo(size = logoSize, showContainer = true, backgroundColor = DeepForestGreen)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = "TrimTrack",
                style = MaterialTheme.typography.headlineLarge,
                color = if (darkSurface) WarmIvory else MaterialTheme.colorScheme.onBackground,
                lineHeight = 26.sp
            )
            if (showTagline) {
                Text(
                    text = "Fresh Looks. Perfect Timing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (darkSurface) ChampagneLight else ChampagneGold
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AppointmentStatusPill(status: String) {
    val (label, color) = when (status) {
        AppointmentStatus.CONFIRMED -> "Confirmed" to StatusVisitedGreen
        AppointmentStatus.IN_PROGRESS -> "In Chair" to DeepForestGreen
        AppointmentStatus.PENDING -> "Pending" to StatusDueTodayAmber
        AppointmentStatus.COMPLETED -> "Completed" to InfoBlue
        AppointmentStatus.CANCELLED -> "Cancelled" to StatusOverdueRed
        AppointmentStatus.NO_SHOW -> "No-Show" to StatusOverdueRed
        else -> status to DeepForestGreen
    }
    StatusPill(label = label, color = color)
}

@Composable
fun SimulatedBadge(label: String = "DEMO SIMULATION", modifier: Modifier = Modifier) {
    StatusPill(label = label, color = StatusDueTodayAmber, modifier = modifier)
}

@Composable
fun LuxuryKpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accent.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = value,
                fontFamily = StatFontFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (actionText != null && onActionClick != null) {
            Surface(
                onClick = onActionClick,
                color = Color.Transparent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.Filled.ContentCut,
    title: String,
    description: String,
    ctaText: String? = null,
    onCtaClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MutedSage.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = DeepForestGreen, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (ctaText != null && onCtaClick != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onCtaClick,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(ctaText, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SkeletonShimmerCard(height: Dp = 84.dp) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "shimmer_alpha"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(MutedSage.copy(alpha = alpha * 0.45f))
    )
}

@Composable
fun HaircutCountdownGauge(
    daysSinceLast: Int,
    frequencyDays: Int,
    daysRemaining: Int,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val targetProgress = (daysSinceLast.toFloat() / frequencyDays.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "countdown_arc"
    )
    val gaugeColor = when {
        daysRemaining < 0 -> StatusOverdueRed
        daysRemaining == 0 -> StatusDueTodayAmber
        daysRemaining <= 3 -> ChampagneGold
        darkSurface -> ChampagneLight
        else -> DeepForestGreen
    }
    Box(
        modifier = modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(106.dp)) {
            val strokeWidth = 9.dp.toPx()
            drawArc(
                color = if (darkSurface) WarmIvory.copy(alpha = 0.16f) else MutedSage.copy(alpha = 0.45f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(gaugeColor, if (daysRemaining < 0) StatusOverdueRed else ChampagneGold)
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (daysRemaining >= 0) "$daysRemaining" else "+${-daysRemaining}",
                fontFamily = StatFontFamily,
                fontSize = 28.sp,
                color = if (darkSurface) WarmIvory else gaugeColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (daysRemaining >= 0) "days left" else "overdue",
                style = MaterialTheme.typography.labelSmall,
                color = if (darkSurface) WarmIvory.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GoldBarChart(
    labels: List<String>,
    values: List<Float>,
    modifier: Modifier = Modifier,
    barColor: Color = DeepForestGreen
) {
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        ) {
            val count = values.size.coerceAtLeast(1)
            val gap = size.width * 0.048f
            val barWidth = (size.width - gap * (count + 1)) / count
            values.forEachIndexed { i, v ->
                val ratio = (v / maxVal).coerceIn(0.08f, 1f)
                val barHeight = (size.height - 14.dp.toPx()) * ratio
                val left = gap + i * (barWidth + gap)
                val top = size.height - barHeight
                drawRoundRect(
                    color = MutedSage.copy(alpha = 0.25f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (i == values.indexOf(maxVal)) listOf(ChampagneLight, ChampagneGold)
                        else listOf(ForestGreenLight, barColor)
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun DigitalReceiptDialog(
    payment: PaymentEntity,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = DeepForestGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Digital Receipt", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close receipt")
                    }
                }
                Spacer(Modifier.height(4.dp))
                SimulatedBadge(label = "SIMULATED PAYMENT RECEIPT")
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StatusVisitedGreen.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StatusVisitedGreen, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            DateUtils.formatInr(payment.amountInr),
                            fontFamily = StatFontFamily,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepForestGreen
                        )
                        Text("${payment.status} via ${payment.method}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(14.dp))
                ReceiptRow("Receipt ID", payment.receiptCode)
                ReceiptRow("Salon", payment.salonName)
                ReceiptRow("Customer", payment.customerName)
                ReceiptRow("Service", payment.serviceName)
                ReceiptRow("Date", DateUtils.formatTimestamp(payment.createdAt))
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verified TrimTrack Invoice (INR)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("close_receipt_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepForestGreen, contentColor = WarmIvory),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CustomerDueStatusPill(daysLeft: Int?) {
    val (label, color) = when {
        daysLeft == null -> "Recently joined" to StatusVisitedGreen
        daysLeft < 0 -> "Overdue (${-daysLeft}d)" to StatusOverdueRed
        daysLeft == 0 -> "Due today" to StatusDueTodayAmber
        daysLeft <= 3 -> "Due soon (${daysLeft}d)" to StatusDueSoonSage
        else -> "Recently visited" to StatusVisitedGreen
    }
    StatusPill(label = label, color = color)
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PrivacyTip,
                            contentDescription = "Privacy and data safety",
                            tint = DeepForestGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Privacy & Data Safety",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close privacy notice")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrivacyItem(
                        title = "Only essential data",
                        body = "Sign-in is required to use TrimTrack. We collect only the profile, salon, service, appointment, and optional photo or birthday details you choose to enter."
                    )
                    PrivacyItem(
                        title = "No unnecessary permissions",
                        body = "We never ask for GPS location, contacts, microphone, camera, SMS, call logs, or broad storage access. Photos use the system Photo Picker."
                    )
                    PrivacyItem(
                        title = "Local-first storage & secure sign-in",
                        body = "Your data stays on this device by default with auto-backup turned off. Passwords use salted PBKDF2 hashing, and OTP codes are verified over HTTPS as short-lived hashes."
                    )
                    PrivacyItem(
                        title = "Optional WhatsApp messaging",
                        body = "If a salon connects the official WhatsApp Business Cloud API, communication uses encrypted HTTPS only and API secrets stay on the backend server—never in the app."
                    )
                    PrivacyItem(
                        title = "Marketing off by default",
                        body = "Promotional, birthday, and festival messages are turned off until you opt in. You can change preferences or tap STOP / Opt Out anytime."
                    )
                    PrivacyItem(
                        title = "No ads, no trackers, no data sales",
                        body = "TrimTrack contains no third-party ad SDKs, analytics trackers, or data brokers and never sells personal information."
                    )
                    PrivacyItem(
                        title = "Permanent account deletion",
                        body = "You can erase your account and all associated local profile, booking, receipt, and messaging data anytime from your Profile or Settings screen."
                    )
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("privacy_dialog_close_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepForestGreen,
                        contentColor = WarmIvory
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Got it", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PrivacyItem(title: String, body: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun DeleteAccountConfirmDialog(
    isBarber: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = "Delete account warning",
                tint = StatusOverdueRed
            )
        },
        title = {
            Text(
                if (isBarber) "Delete Account & Salon Data?" else "Delete My Account & Data?",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                if (isBarber) {
                    "This permanently deletes your owner account, salon profile, services, customers, appointments, haircut history, reminders, payments, reviews, and WhatsApp records stored on this device. This action cannot be undone."
                } else {
                    "This permanently deletes your account, notification preferences, favorites, customer profile, appointments, haircut history, reminders, receipts, reviews, and WhatsApp consent/message records stored on this device. This action cannot be undone."
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusOverdueRed,
                    contentColor = WarmIvory
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_delete_account_btn")
            ) {
                Text("Delete Permanently", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("cancel_delete_account_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}

