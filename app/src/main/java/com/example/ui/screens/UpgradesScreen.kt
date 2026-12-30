package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameSnapshot
import com.example.data.local.UpgradeType
import com.example.ui.components.PoliceTopBar
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.DividerGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun UpgradesScreen(
    snapshot: GameSnapshot,
    onUpgrade: (String, UpgradeType) -> Unit,
    onBack: () -> Unit,
) {
    val selected = snapshot.selectedVehicle

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        PoliceTopBar(
            title = stringResource(R.string.menu_upgrades),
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
                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "خودروی فعال در کارگاه",
                            style = MaterialTheme.typography.labelLarge,
                            color = PersianGold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = selected.def.nameFa,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                        )
                        Text(
                            text = "تمامی ارتقاها بلافاصله روی عملکرد خودرو در بزرگراه اعمال می‌شوند.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                UpgradeType.entries.forEach { type ->
                    val level = selected.levelFor(type)
                    val maxed = level >= 5
                    val cost = selected.upgradeCost(type)
                    val canAfford = snapshot.profile.coins >= cost
                    val (icon, accent) = when (type) {
                        UpgradeType.ENGINE -> Icons.Filled.Speed to ElectricCyan
                        UpgradeType.NITRO -> Icons.Filled.Bolt to PersianGold
                        UpgradeType.ARMOR -> Icons.Filled.Shield to SunsetOrange
                        UpgradeType.HANDLING -> Icons.Filled.Tune to EmeraldSuccess
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(type.titleFa, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                    Text(type.descFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Text(
                                    text = "سطح ${formatPersianNumber(level)} از ۵",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent,
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (step in 1..5) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (step <= level) accent else DividerGlow.copy(alpha = 0.35f)),
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Button(
                                onClick = { onUpgrade(selected.def.id, type) },
                                enabled = !maxed && canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (maxed) DividerGlow else PoliceBlue,
                                    contentColor = TextPrimary,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("upgrade_${type.name}"),
                            ) {
                                Text(
                                    text = when {
                                        maxed -> "حداکثر سطح"
                                        else -> "ارتقا (${formatPersianNumber(cost)} سکه)"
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
