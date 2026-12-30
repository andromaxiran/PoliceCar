package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.EnvironmentType
import com.example.data.model.MissionDef
import com.example.data.model.MissionsCatalog
import com.example.data.model.WeatherType
import com.example.ui.components.PoliceTopBar
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.DividerGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.SirenRed
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MissionSelectScreen(
    snapshot: GameSnapshot,
    onStartMission: (Int) -> Unit,
    onBack: () -> Unit,
) {
    var selectedEnv by remember { mutableStateOf<EnvironmentType?>(null) }
    var briefingMission by remember { mutableStateOf<MissionDef?>(null) }

    val filteredMissions = remember(selectedEnv) {
        if (selectedEnv == null) MissionsCatalog.allMissions
        else MissionsCatalog.allMissions.filter { it.environment == selectedEnv }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        PoliceTopBar(
            title = stringResource(R.string.menu_mission_select),
            coins = snapshot.profile.coins,
            onBack = onBack,
        )

        // Environment region filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedEnv == null,
                onClick = { selectedEnv = null },
                label = { Text("همه (${formatPersianNumber(30)})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricCyan,
                    selectedLabelColor = MidnightAsphalt,
                ),
            )
            EnvironmentType.entries.forEach { env ->
                val shortLabel = when (env) {
                    EnvironmentType.TEHRAN_HIGHWAY -> "تهران"
                    EnvironmentType.KARAJ_HIGHWAY -> "کرج"
                    EnvironmentType.NORTH_FOREST_FOG -> "شمال و چالوس"
                    EnvironmentType.DESERT_HIGHWAY -> "کویر"
                    EnvironmentType.ISFAHAN_BOULEVARD -> "اصفهان"
                }
                FilterChip(
                    selected = selectedEnv == env,
                    onClick = { selectedEnv = env },
                    label = { Text(shortLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan,
                        selectedLabelColor = MidnightAsphalt,
                    ),
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(filteredMissions, key = { it.number }) { mission ->
                val isUnlocked = mission.number <= snapshot.profile.highestUnlockedMission
                val progress = snapshot.missionProgress[mission.number]
                MissionCard(
                    mission = mission,
                    isUnlocked = isUnlocked,
                    stars = progress?.stars ?: 0,
                    onClick = {
                        if (isUnlocked) briefingMission = mission
                    },
                    modifier = Modifier.widthIn(max = 640.dp),
                )
            }
        }
    }

    briefingMission?.let { mission ->
        AlertDialog(
            onDismissRequest = { briefingMission = null },
            containerColor = ElevatedCard,
            title = {
                Column {
                    Text(
                        text = "مرحله ${formatPersianNumber(mission.number)}: ${mission.titleFa}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${mission.environment.titleFa} • ${mission.weather.titleFa}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MidnightAsphalt,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "پیام ${mission.briefingCue.speaker.titleFa}:",
                                style = MaterialTheme.typography.labelLarge,
                                color = PersianGold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "«${mission.briefingCue.textFa}»",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("مظنون: ${mission.suspectNameFa}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(mission.criminalCarNameFa, style = MaterialTheme.typography.bodyMedium, color = SunsetOrange)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("مهلت: ${formatPersianNumber(mission.timeLimitSeconds)} ثانیه", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("پاداش: ${formatPersianNumber(mission.rewardCoins)} سکه", style = MaterialTheme.typography.labelLarge, color = PersianGold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val num = mission.number
                        briefingMission = null
                        onStartMission(num)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SirenRed),
                    modifier = Modifier.testTag("briefing_start_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.mission_briefing_start))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { briefingMission = null }) {
                    Text(stringResource(R.string.common_back), color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun MissionCard(
    mission: MissionDef,
    isUnlocked: Boolean,
    stars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weatherIcon = when (mission.weather) {
        WeatherType.DAY -> Icons.Filled.WbSunny
        WeatherType.SUNSET -> Icons.Filled.WbTwilight
        WeatherType.NIGHT -> Icons.Filled.NightsStay
        WeatherType.RAINY -> Icons.Filled.WaterDrop
    }
    val borderColor = if (isUnlocked) PoliceBlue.copy(alpha = 0.6f) else DividerGlow.copy(alpha = 0.4f)

    Surface(
        onClick = onClick,
        enabled = isUnlocked,
        shape = RoundedCornerShape(18.dp),
        color = if (isUnlocked) ElevatedCard else DeepNavySurface.copy(alpha = 0.65f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .testTag("mission_card_${mission.number}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (isUnlocked) PoliceBlue.copy(alpha = 0.25f) else MidnightAsphalt)
                    .border(1.5.dp, if (isUnlocked) ElectricCyan else DividerGlow, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isUnlocked) {
                    Text(
                        text = formatPersianNumber(mission.number),
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.common_locked), tint = TextSecondary)
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mission.titleFa,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isUnlocked) TextPrimary else TextSecondary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${mission.environment.titleFa} • ${mission.criminalCarNameFa}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(weatherIcon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                        Text(mission.weather.titleFa, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = PersianGold, modifier = Modifier.size(14.dp))
                        Text("${formatPersianNumber(mission.timeLimitSeconds)} ث", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s <= stars) PersianGold else DividerGlow,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "+${formatPersianNumber(mission.rewardCoins)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = PersianGold,
                )
            }
        }
    }
}
