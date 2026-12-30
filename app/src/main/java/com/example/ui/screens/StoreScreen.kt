package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameSnapshot
import com.example.data.model.GameCatalog
import com.example.data.model.StoreBundle
import com.example.ui.components.PoliceTopBar
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.DividerGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StoreScreen(
    snapshot: GameSnapshot,
    onClaimBundle: (StoreBundle) -> Unit,
    onBack: () -> Unit,
) {
    val today = System.currentTimeMillis() / 86_400_000L
    val claimed = snapshot.claimedBundles

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        PoliceTopBar(
            title = stringResource(R.string.menu_store),
            coins = snapshot.profile.coins,
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PersianGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "تجهیزات و بسته‌های ویژه واحد تعقیب",
                            style = MaterialTheme.typography.titleLarge,
                            color = PersianGold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "با سکه‌هایی که از دستگیری مجرمان و پاداش روزانه گشت به دست می‌آورید، خودروهای ویژه و پوشش‌های اختصاصی را باز کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                GameCatalog.storeBundles.forEach { bundle ->
                    val isClaimed = if (bundle.isDailyReward) {
                        snapshot.profile.lastDailyClaimEpochDay >= today
                    } else {
                        bundle.id in claimed
                    }
                    val canAfford = snapshot.profile.coins >= bundle.unlockCoinCost
                    val icon = when {
                        bundle.isDailyReward -> Icons.Filled.CardGiftcard
                        bundle.unlocksVehicleId != null -> Icons.Filled.DirectionsCar
                        else -> Icons.Filled.Palette
                    }
                    val accent = if (bundle.isDailyReward) EmeraldSuccess else PersianGold

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bundle.titleFa, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(bundle.subtitleFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onClaimBundle(bundle) },
                                enabled = !isClaimed && canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isClaimed) DividerGlow else if (bundle.isDailyReward) EmeraldSuccess else PoliceBlue,
                                    contentColor = if (bundle.isDailyReward && !isClaimed) MidnightAsphalt else TextPrimary,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("store_bundle_${bundle.id}"),
                            ) {
                                if (isClaimed) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (bundle.isDailyReward) "امروز دریافت شد" else "دریافت شده")
                                } else {
                                    Text(
                                        text = if (bundle.unlockCoinCost == 0) {
                                            "دریافت پاداش (+${formatPersianNumber(bundle.coinBonus)} سکه)"
                                        } else {
                                            "خرید بسته (${formatPersianNumber(bundle.unlockCoinCost)} سکه)"
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
