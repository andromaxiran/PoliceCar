package com.example.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DividerGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.SirenRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SirenAccentStrip(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "siren_strip")
    val leftColor by transition.animateColor(
        initialValue = SirenRed,
        targetValue = PoliceBlue,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "left_siren",
    )
    val rightColor by transition.animateColor(
        initialValue = PoliceBlue,
        targetValue = SirenRed,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "right_siren",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Brush.horizontalGradient(listOf(leftColor, ElectricCyan, rightColor))),
    )
}

@Composable
fun PoliceTopBar(
    title: String,
    coins: Int,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MidnightAsphalt.copy(alpha = 0.92f))
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.common_back),
                        tint = TextPrimary,
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            CoinBadge(coins = coins)
        }
        SirenAccentStrip()
    }
}

@Composable
fun CoinBadge(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ElevatedCard,
        modifier = modifier.border(1.dp, PersianGold.copy(alpha = 0.65f), RoundedCornerShape(50)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.MonetizationOn,
                contentDescription = stringResource(R.string.common_coin_unit),
                tint = PersianGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = formatPersianNumber(coins),
                style = MaterialTheme.typography.labelLarge,
                color = PersianGold,
            )
        }
    }
}

@Composable
fun StatBarRow(
    label: String,
    value: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val fraction by animateFloatAsState(
        targetValue = (value / 100f).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "stat_bar_$label",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(formatPersianNumber(value), style = MaterialTheme.typography.labelLarge, color = accentColor)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MidnightAsphalt),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.7f), accentColor))),
            )
        }
    }
}

@Composable
fun VehiclePreviewCanvas(
    bodyHex: Int,
    stripeHex: Int,
    isSupercar: Boolean,
    vehicleId: String = "samand_saaegheh",
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "car_siren")
    val sirenPhase by transition.animateColor(
        initialValue = SirenRed,
        targetValue = PoliceBlue,
        animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Reverse),
        label = "car_lightbar",
    )
    val bodyColor = Color(bodyHex)
    val stripeColor = Color(stripeHex)
    val isBenz = vehicleId == "benz_elegance_police"

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f
        val carW = w * (if (isBenz) 0.76f else 0.72f)
        val carH = h * (if (isSupercar) 0.30f else 0.35f)

        // Neon floor shadow
        drawOval(
            color = ElectricCyan.copy(alpha = 0.20f),
            topLeft = Offset(cx - carW * 0.56f, cy + carH * 0.36f),
            size = Size(carW * 1.12f, carH * 0.38f),
        )

        // Main chassis + metallic gradient sheen
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(bodyColor, bodyColor.copy(alpha = 0.85f)),
            ),
            topLeft = Offset(cx - carW * 0.5f, cy - carH * 0.30f),
            size = Size(carW, carH * 0.72f),
            cornerRadius = CornerRadius(18f, 18f),
        )

        // Police door stripe & gold trim accent
        drawRect(
            color = stripeColor,
            topLeft = Offset(cx - carW * 0.24f, cy - carH * 0.26f),
            size = Size(carW * 0.45f, carH * 0.56f),
        )
        drawRect(
            color = PersianGold,
            topLeft = Offset(cx - carW * 0.26f, cy + carH * 0.24f),
            size = Size(carW * 0.49f, carH * 0.08f),
        )

        // Cabin greenhouse with glass tint
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1F2D4A), Color(0xFF0D1526)),
            ),
            topLeft = Offset(cx - carW * 0.28f, cy - carH * 0.78f),
            size = Size(carW * 0.52f, carH * 0.54f),
            cornerRadius = CornerRadius(16f, 16f),
        )

        // Chrome beltline & door accents for Benz Elegance vs dark molding for Samand LX
        if (isBenz) {
            drawRect(
                color = Color(0xFFDDE5F0),
                topLeft = Offset(cx - carW * 0.29f, cy - carH * 0.30f),
                size = Size(carW * 0.54f, 3.5f),
            )
            drawRect(
                color = Color(0xFFECF2FA),
                topLeft = Offset(cx - carW * 0.44f, cy + carH * 0.18f),
                size = Size(carW * 0.88f, 2.5f),
            )
            // Classic upright Mercedes 3-point hood ornament badge
            drawRect(
                color = Color(0xFFE8EEF7),
                topLeft = Offset(cx + carW * 0.44f, cy - carH * 0.46f),
                size = Size(4f, carH * 0.16f),
            )
            drawCircle(
                color = Color(0xFFFFFFFF),
                radius = 5.5f,
                center = Offset(cx + carW * 0.44f + 2f, cy - carH * 0.47f),
            )
        } else {
            drawRect(
                color = Color(0xFF1A2230),
                topLeft = Offset(cx - carW * 0.40f, cy + carH * 0.10f),
                size = Size(carW * 0.80f, 3.5f),
            )
        }

        // Roof cap
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(cx - carW * 0.22f, cy - carH * 0.76f),
            size = Size(carW * 0.38f, carH * 0.15f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Side mirror
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(cx + carW * 0.14f, cy - carH * 0.38f),
            size = Size(carW * 0.06f, carH * 0.12f),
            cornerRadius = CornerRadius(4f, 4f),
        )

        // Siren lightbar + glow
        drawRoundRect(
            color = sirenPhase,
            topLeft = Offset(cx - carW * 0.09f, cy - carH * 0.94f),
            size = Size(carW * 0.15f, carH * 0.18f),
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawCircle(
            color = sirenPhase.copy(alpha = 0.36f),
            radius = carH * 0.66f,
            center = Offset(cx - carW * 0.02f, cy - carH * 0.85f),
        )

        // Headlight beam & taillight (quad oval halo for Benz Elegance, amber corner for Samand LX)
        drawCircle(
            color = Color(0xFFFFF59D).copy(alpha = 0.28f),
            radius = carH * 0.48f,
            center = Offset(cx + carW * 0.50f, cy - carH * 0.02f),
        )
        if (isBenz) {
            drawCircle(
                color = Color(0xFFFFFFFF),
                radius = carH * 0.13f,
                center = Offset(cx + carW * 0.47f, cy - carH * 0.06f),
            )
            drawCircle(
                color = Color(0xFFFFE082),
                radius = carH * 0.09f,
                center = Offset(cx + carW * 0.41f, cy - carH * 0.02f),
            )
        } else {
            drawCircle(
                color = Color(0xFFFFE082),
                radius = carH * 0.14f,
                center = Offset(cx + carW * 0.47f, cy - carH * 0.02f),
            )
            drawCircle(
                color = Color(0xFFFFA000),
                radius = carH * 0.07f,
                center = Offset(cx + carW * 0.41f, cy - carH * 0.02f),
            )
        }
        drawCircle(
            color = SirenRed,
            radius = carH * 0.14f,
            center = Offset(cx - carW * 0.47f, cy - carH * 0.02f),
        )

        // Wheels with multi-spoke alloy rims
        val wheelR = carH * 0.38f
        val rearX = cx - carW * 0.30f
        val frontX = cx + carW * 0.30f
        val wheelY = cy + carH * 0.38f
        listOf(rearX, frontX).forEach { wx ->
            drawCircle(color = Color(0xFF0A0E17), radius = wheelR, center = Offset(wx, wheelY))
            drawCircle(color = if (isBenz) Color(0xFFD5DEE9) else Color(0xFFB0BEC5), radius = wheelR * 0.58f, center = Offset(wx, wheelY))
            val spokeCount = if (isBenz) 8 else 5
            for (s in 0 until spokeCount) {
                val ang = (s.toFloat() / spokeCount) * Math.PI * 2.0
                drawLine(
                    color = Color(0xFF1F2A38),
                    start = Offset(wx, wheelY),
                    end = Offset(
                        wx + kotlin.math.cos(ang).toFloat() * wheelR * 0.54f,
                        wheelY + kotlin.math.sin(ang).toFloat() * wheelR * 0.54f,
                    ),
                    strokeWidth = if (isBenz) 2f else 3f,
                )
            }
            drawCircle(color = Color(0xFF263238), radius = wheelR * 0.22f, center = Offset(wx, wheelY))
            drawCircle(color = Color(0xFFECEFF1), radius = wheelR * 0.11f, center = Offset(wx, wheelY))
        }
    }
}

@Composable
fun ArcadeActionTile(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        tonalElevation = 4.dp,
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

fun formatPersianNumber(value: Int): String {
    val formatted = "%,d".format(java.util.Locale.US, value)
    val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(formatted.length)
    for (ch in formatted) {
        if (ch in '0'..'9') sb.append(persianDigits[ch - '0'])
        else if (ch == ',') sb.append('٬')
        else sb.append(ch)
    }
    return sb.toString()
}
