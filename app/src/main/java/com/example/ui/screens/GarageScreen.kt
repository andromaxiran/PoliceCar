package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.data.model.GameCatalog
import com.example.ui.components.PoliceTopBar
import com.example.ui.components.StatBarRow
import com.example.ui.components.VehiclePreviewCanvas
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.DividerGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.SirenRed
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GarageScreen(
    snapshot: GameSnapshot,
    onSelectOrBuyVehicle: (String) -> Unit,
    onSelectOrBuyLivery: (String) -> Unit,
    onOpenUpgrades: () -> Unit,
    onBack: () -> Unit,
) {
    var inspectedVehicleId by remember(snapshot.profile.selectedVehicleId) {
        mutableStateOf(snapshot.profile.selectedVehicleId)
    }
    val inspected = snapshot.vehicles.firstOrNull { it.def.id == inspectedVehicleId }
        ?: snapshot.selectedVehicle
    val activeLivery = GameCatalog.liveries.firstOrNull { it.id == snapshot.profile.selectedLiveryId }
        ?: GameCatalog.liveries.first()
    val unlockedLiveries = snapshot.unlockedLiveries
    val isCurrentlySelected = inspected.def.id == snapshot.profile.selectedVehicleId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        PoliceTopBar(
            title = stringResource(R.string.menu_garage),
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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Vehicle Showcase Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PoliceBlue.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inspected.def.nameFa,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = inspected.def.subtitleFa,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricCyan,
                                )
                            }
                            if (isCurrentlySelected) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = EmeraldSuccess.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = stringResource(R.string.common_selected),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldSuccess,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        VehiclePreviewCanvas(
                            bodyHex = if (inspected.state.unlocked) activeLivery.bodyHex else inspected.def.primaryColorHex,
                            stripeHex = if (inspected.state.unlocked) activeLivery.stripeHex else inspected.def.accentColorHex,
                            isSupercar = inspected.def.id == "raad_kavir_gt" || inspected.def.id == "simorgh_phantom_x",
                            vehicleId = inspected.def.id,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(128.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = inspected.def.descriptionFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(12.dp))

                        StatBarRow("حداکثر سرعت", inspected.effectiveSpeed, ElectricCyan)
                        Spacer(Modifier.height(8.dp))
                        StatBarRow("شتاب اولیه", inspected.effectiveAcceleration, EmeraldSuccess)
                        Spacer(Modifier.height(8.dp))
                        StatBarRow("فرمان‌پذیری", inspected.effectiveHandling, PoliceBlue)
                        Spacer(Modifier.height(8.dp))
                        StatBarRow("قدرت ضربه و استحکام", inspected.effectiveDurability, SunsetOrange)
                        Spacer(Modifier.height(8.dp))
                        StatBarRow("ظرفیت نیترو", inspected.effectiveNitro, PersianGold)

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { onSelectOrBuyVehicle(inspected.def.id) },
                                enabled = !isCurrentlySelected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (inspected.state.unlocked) PoliceBlue else PersianGold,
                                    contentColor = if (inspected.state.unlocked) TextPrimary else MidnightAsphalt,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("garage_vehicle_action_button"),
                            ) {
                                Text(
                                    text = when {
                                        isCurrentlySelected -> "در حال استفاده"
                                        inspected.state.unlocked -> stringResource(R.string.common_select)
                                        else -> "خرید (${formatPersianNumber(inspected.def.unlockPrice)} سکه)"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            if (inspected.state.unlocked) {
                                OutlinedButton(
                                    onClick = onOpenUpgrades,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("garage_to_upgrades_button"),
                                ) {
                                    Icon(Icons.Filled.Build, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ارتقا", color = EmeraldSuccess)
                                }
                            }
                        }
                    }
                }

                // Vehicle Fleet Selector
                Text(
                    text = "ناوگان خودروهای پلیس",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    snapshot.vehicles.forEach { v ->
                        val active = v.def.id == inspected.def.id
                        Surface(
                            onClick = { inspectedVehicleId = v.def.id },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) PoliceBlue.copy(alpha = 0.25f) else DeepNavySurface,
                            modifier = Modifier
                                .width(156.dp)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) ElectricCyan else DividerGlow,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .testTag("garage_car_${v.def.id}"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (v.state.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (v.state.unlocked) EmeraldSuccess else PersianGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    if (!v.state.unlocked) {
                                        Text(
                                            text = formatPersianNumber(v.def.unlockPrice),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PersianGold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = v.def.nameFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }

                // Cosmetic Paint Liveries
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = PersianGold)
                    Text(
                        text = "شخصی‌سازی رنگ بدنه",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameCatalog.liveries.forEach { livery ->
                        val owned = livery.id in unlockedLiveries
                        val selected = livery.id == snapshot.profile.selectedLiveryId
                        Surface(
                            onClick = { onSelectOrBuyLivery(livery.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (selected) ElectricCyan else DividerGlow.copy(alpha = 0.5f),
                                    RoundedCornerShape(14.dp),
                                )
                                .testTag("livery_${livery.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(livery.bodyHex))
                                        .border(3.dp, Color(livery.stripeHex), CircleShape),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = livery.nameFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = when {
                                        selected -> "فعال"
                                        owned -> "اعمال رنگ"
                                        else -> "${formatPersianNumber(livery.price)} سکه"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        selected -> EmeraldSuccess
                                        owned -> ElectricCyan
                                        else -> PersianGold
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
