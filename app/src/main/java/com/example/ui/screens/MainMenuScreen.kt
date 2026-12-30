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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GameSnapshot
import com.example.data.model.GameCatalog
import com.example.data.model.MissionsCatalog
import com.example.ui.components.ArcadeActionTile
import com.example.ui.components.CoinBadge
import com.example.ui.components.SirenAccentStrip
import com.example.ui.components.VehiclePreviewCanvas
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.DeepNavySurface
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
fun MainMenuScreen(
    snapshot: GameSnapshot,
    onStartQuickMission: (Int) -> Unit,
    onOpenMissions: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenUpgrades: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStore: () -> Unit,
    onExitApp: () -> Unit,
) {
    var showExitDialog by remember { mutableStateOf(false) }
    val selectedVehicle = snapshot.selectedVehicle
    val activeLivery = GameCatalog.liveries.firstOrNull { it.id == snapshot.profile.selectedLiveryId }
        ?: GameCatalog.liveries.first()
    val nextMissionNum = snapshot.profile.highestUnlockedMission.coerceIn(1, MissionsCatalog.allMissions.size)
    val nextMission = MissionsCatalog.getMission(nextMissionNum)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_menu_backdrop_1798593501588)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        AsyncImage(
            model = R.drawable.img_menu_backdrop_1798593501588,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to MidnightAsphalt.copy(alpha = 0.78f),
                        0.4f to MidnightAsphalt.copy(alpha = 0.65f),
                        1.0f to MidnightAsphalt.copy(alpha = 0.96f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.widthIn(max = 640.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val avatarPreview = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_officer_avatar_1798653031351)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_officer_avatar_1798653031351,
                            contentDescription = "سروان کیانی",
                            placeholder = avatarPreview,
                            error = avatarPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .border(2.dp, PersianGold, CircleShape),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displayMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "دستگیری‌ها: ${formatPersianNumber(snapshot.profile.totalArrests)}  •  مرحله ${formatPersianNumber(nextMissionNum)} از ۳۰",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ElectricCyan,
                            )
                        }
                    }
                    CoinBadge(coins = snapshot.profile.coins)
                }

                Spacer(Modifier.height(10.dp))
                SirenAccentStrip()
                Spacer(Modifier.height(14.dp))

                // Active Patrol Unit Showcase Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepNavySurface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PoliceBlue.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "واحد آماده اعزام",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PersianGold,
                                )
                                Text(
                                    text = selectedVehicle.def.nameFa,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "مأموریت فعلی: ${nextMission.titleFa}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                            VehiclePreviewCanvas(
                                bodyHex = activeLivery.bodyHex,
                                stripeHex = activeLivery.stripeHex,
                                isSupercar = selectedVehicle.def.id == "raad_kavir_gt" || selectedVehicle.def.id == "simorgh_phantom_x",
                                vehicleId = selectedVehicle.def.id,
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(72.dp),
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = { onStartQuickMission(nextMissionNum) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SirenRed,
                                contentColor = TextPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("menu_start_game_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.menu_start_game),
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Main Menu Navigation Grid (2-column pairs for clean visual rhythm)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_mission_select),
                        subtitle = "۳۰ عملیات تعقیب",
                        icon = Icons.Filled.Map,
                        accent = ElectricCyan,
                        testTag = "menu_missions_button",
                        onClick = onOpenMissions,
                        modifier = Modifier.weight(1f),
                    )
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_garage),
                        subtitle = "۶ خودروی پلیس",
                        icon = Icons.Filled.DirectionsCar,
                        accent = PoliceBlue,
                        testTag = "menu_garage_button",
                        onClick = onOpenGarage,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_upgrades),
                        subtitle = "توربو و تقویت بدنه",
                        icon = Icons.Filled.Build,
                        accent = EmeraldSuccess,
                        testTag = "menu_upgrades_button",
                        onClick = onOpenUpgrades,
                        modifier = Modifier.weight(1f),
                    )
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_store),
                        subtitle = "پاداش و بسته‌ها",
                        icon = Icons.Filled.Storefront,
                        accent = PersianGold,
                        testTag = "menu_store_button",
                        onClick = onOpenStore,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_settings),
                        subtitle = "صدا، گرافیک و کنترل",
                        icon = Icons.Filled.Settings,
                        accent = SunsetOrange,
                        testTag = "menu_settings_button",
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                    ArcadeActionTile(
                        title = stringResource(R.string.menu_exit),
                        subtitle = "بستن بازی",
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        accent = SirenRed,
                        testTag = "menu_exit_button",
                        onClick = { showExitDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = ElevatedCard,
            title = {
                Text(stringResource(R.string.exit_dialog_title), color = TextPrimary)
            },
            text = {
                Text(stringResource(R.string.exit_dialog_message), color = TextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitApp()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SirenRed),
                    modifier = Modifier.testTag("confirm_exit_button"),
                ) {
                    Text(stringResource(R.string.exit_dialog_confirm))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.exit_dialog_cancel), color = ElectricCyan)
                }
            },
        )
    }
}
