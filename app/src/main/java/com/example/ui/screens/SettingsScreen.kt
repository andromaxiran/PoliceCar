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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameSnapshot
import com.example.data.model.ControlMode
import com.example.data.model.GraphicsQuality
import com.example.ui.components.PoliceTopBar
import com.example.ui.components.formatPersianNumber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.PersianGold
import com.example.ui.theme.PoliceBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    snapshot: GameSnapshot,
    onUpdateSettings: (
        musicVolume: Float?,
        sfxVolume: Float?,
        voiceRadioEnabled: Boolean?,
        graphicsQuality: GraphicsQuality?,
        controlMode: ControlMode?,
        cameraShakeEnabled: Boolean?,
    ) -> Unit,
    onBack: () -> Unit,
) {
    val profile = snapshot.profile
    val currentQuality = runCatching { GraphicsQuality.valueOf(profile.graphicsQuality) }
        .getOrDefault(GraphicsQuality.HIGH)
    val currentControl = runCatching { ControlMode.valueOf(profile.controlMode) }
        .getOrDefault(ControlMode.BUTTONS)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        PoliceTopBar(
            title = stringResource(R.string.menu_settings),
            coins = profile.coins,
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
                // Audio Settings
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PoliceBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("صدا و موسیقی", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                        Spacer(Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("موسیقی آرکید", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("${formatPersianNumber((profile.musicVolume * 100).toInt())}٪", color = PersianGold)
                        }
                        Slider(
                            value = profile.musicVolume,
                            onValueChange = { onUpdateSettings(it, null, null, null, null, null) },
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                            modifier = Modifier.testTag("settings_music_slider"),
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("صدای موتور، آژیر و تصادف", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Text("${formatPersianNumber((profile.sfxVolume * 100).toInt())}٪", color = PersianGold)
                        }
                        Slider(
                            value = profile.sfxVolume,
                            onValueChange = { onUpdateSettings(null, it, null, null, null, null) },
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                            modifier = Modifier.testTag("settings_sfx_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("بی‌سیم و دیالوگ‌های فارسی", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("پخش پیام‌های طنز افسران و مرکز ۱۱۰", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = profile.voiceRadioEnabled,
                                onCheckedChange = { onUpdateSettings(null, null, it, null, null, null) },
                                colors = SwitchDefaults.colors(checkedThumbColor = MidnightAsphalt, checkedTrackColor = ElectricCyan),
                            )
                        }
                    }
                }

                // Graphics Quality
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PoliceBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("کیفیت گرافیک سه‌بعدی", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = currentQuality == q,
                                onClick = { onUpdateSettings(null, null, null, q, null, null) },
                                label = { Text(q.titleFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = MidnightAsphalt,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quality_${q.name}"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("لرزش دوربین هنگام برخورد", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("افزایش حس کوبش در تصادف‌ها", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = profile.cameraShakeEnabled,
                                onCheckedChange = { onUpdateSettings(null, null, null, null, null, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = MidnightAsphalt, checkedTrackColor = ElectricCyan),
                            )
                        }
                    }
                }

                // Controls
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PoliceBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("روش هدایت خودرو", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                        ControlMode.entries.forEach { mode ->
                            FilterChip(
                                selected = currentControl == mode,
                                onClick = { onUpdateSettings(null, null, null, null, mode, null) },
                                label = { Text(mode.titleFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PersianGold,
                                    selectedLabelColor = MidnightAsphalt,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("control_${mode.name}"),
                            )
                        }
                    }
                }
            }
        }
    }
}
