package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.ArcadeSoundEngine
import com.example.data.local.GameSnapshot
import com.example.data.model.ControlMode
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.MissionsCatalog
import com.example.game.ChaseGLSurface
import com.example.game.ChaseHudState
import com.example.game.ChasePhase
import com.example.game.ChaseSimulation
import com.example.game.RadarBlip
import com.example.game.RadarBlipKind
import com.example.ui.components.formatPersianNumber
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
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameplayScreen(
    missionNumber: Int,
    snapshot: GameSnapshot,
    soundEngine: ArcadeSoundEngine,
    onRecordOutcome: (missionNumber: Int, won: Boolean, timeRemainingSec: Int, score: Int, earnedCoins: Int) -> Unit,
    onNextMission: (Int) -> Unit,
    onExitToMenu: () -> Unit,
) {
    var retryCounter by remember { mutableIntStateOf(0) }
    val mission = remember(missionNumber) { MissionsCatalog.getMission(missionNumber) }
    val activeLivery = remember(snapshot.profile.selectedLiveryId) {
        GameCatalog.liveries.firstOrNull { it.id == snapshot.profile.selectedLiveryId }
            ?: GameCatalog.liveries.first()
    }
    val quality = runCatching { GraphicsQuality.valueOf(snapshot.profile.graphicsQuality) }
        .getOrDefault(GraphicsQuality.HIGH)
    val controlMode = runCatching { ControlMode.valueOf(snapshot.profile.controlMode) }
        .getOrDefault(ControlMode.BUTTONS)

    val simulation = remember(missionNumber, retryCounter) {
        ChaseSimulation(
            mission = mission,
            playerVehicle = snapshot.selectedVehicle,
            bodyColorHex = activeLivery.bodyHex,
            stripeColorHex = activeLivery.stripeHex,
            cameraShakeEnabled = snapshot.profile.cameraShakeEnabled,
            audioCallback = soundEngine,
        )
    }

    var hud by remember(simulation) { mutableStateOf(simulation.snapshotHud()) }
    var outcomeRecorded by remember(simulation) { mutableStateOf(false) }

    DisposableEffect(soundEngine) {
        soundEngine.setChaseMode(true)
        onDispose {
            soundEngine.setChaseMode(false)
        }
    }

    val earnedCoins = remember(hud.phase, hud.timeRemainingSec, hud.nearMissCount) {
        if (hud.phase == ChasePhase.WON) {
            mission.rewardCoins + hud.timeRemainingSec * 4 + hud.nearMissCount * 15
        } else {
            (hud.nearMissCount * 10 + 35).coerceAtMost(120)
        }
    }

    LaunchedEffect(hud.phase) {
        if ((hud.phase == ChasePhase.WON || hud.phase == ChasePhase.LOST) && !outcomeRecorded) {
            outcomeRecorded = true
            onRecordOutcome(
                mission.number,
                hud.phase == ChasePhase.WON,
                hud.timeRemainingSec,
                hud.score,
                earnedCoins,
            )
        }
    }

    BackHandler {
        when (hud.phase) {
            ChasePhase.ACTIVE -> simulation.pause()
            ChasePhase.PAUSED -> simulation.resume()
            else -> onExitToMenu()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt),
    ) {
        // 3D OpenGL ES Surface
        ChaseGLSurface(
            simulation = simulation,
            quality = quality,
            controlMode = controlMode,
            onHudUpdate = { hud = it },
            modifier = Modifier.fillMaxSize(),
        )

        // Speed lines & impact flash overlay
        if (hud.speedBoostVisual > 0.1f || hud.hitFlashAlpha > 0.02f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (hud.speedBoostVisual > 0.1f) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val maxR = size.maxDimension * 0.65f
                    val lineAlpha = (hud.speedBoostVisual * 0.42f).coerceIn(0f, 0.45f)
                    for (i in 0 until 22) {
                        val angle = (i / 22.0) * Math.PI * 2.0
                        val inner = maxR * 0.56f
                        val outer = maxR * 0.98f
                        drawLine(
                            color = (if (hud.nitroActive) ElectricCyan else Color.White).copy(alpha = lineAlpha),
                            start = Offset(
                                cx + cos(angle).toFloat() * inner,
                                cy + sin(angle).toFloat() * inner,
                            ),
                            end = Offset(
                                cx + cos(angle).toFloat() * outer,
                                cy + sin(angle).toFloat() * outer,
                            ),
                            strokeWidth = if (hud.nitroActive) 4f else 2.2f,
                        )
                    }
                }
                if (hud.hitFlashAlpha > 0.02f) {
                    drawRect(color = SirenRed.copy(alpha = hud.hitFlashAlpha * 0.35f))
                }
            }
        }

        // Top Arcade HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Pause Button
                Surface(
                    shape = CircleShape,
                    color = MidnightAsphalt.copy(alpha = 0.78f),
                    modifier = Modifier.border(1.dp, DividerGlow, CircleShape),
                ) {
                    IconButton(
                        onClick = { simulation.pause() },
                        modifier = Modifier.testTag("hud_pause_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.hud_pause),
                            tint = TextPrimary,
                        )
                    }
                }

                // Timer Pill
                val urgent = hud.timeRemainingSec <= 10
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = (if (urgent) SirenRed else MidnightAsphalt).copy(alpha = 0.85f),
                    modifier = Modifier.border(1.5.dp, if (urgent) Color.White else PersianGold, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = formatPersianNumber(hud.timeRemainingSec),
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                        )
                        Text(
                            text = "ثانیه",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (urgent) Color.White else PersianGold,
                        )
                    }
                }

                // Arcade Dial Speedometer + Distance & Score Pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MidnightAsphalt.copy(alpha = 0.86f),
                    modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        SpeedometerDial(speedKmh = hud.speedKmh, nitroActive = hud.nitroActive)
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "فاصله: ${formatPersianNumber(hud.distanceMeters)} م",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "امتیاز: ${formatPersianNumber(hud.score)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PersianGold,
                            )
                        }
                    }
                }
            }

            // Suspect HP Bar + Live Mini-Radar Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                PursuitMiniRadar(
                    playerLaneNorm = hud.playerLaneNorm,
                    blips = hud.radarBlips,
                    modifier = Modifier.size(width = 58.dp, height = 96.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MidnightAsphalt.copy(alpha = 0.82f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SirenRed.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "تعقیب: ${mission.suspectNameFa} (${mission.criminalCarNameFa})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${formatPersianNumber((hud.suspectHpFraction * 100).toInt())}٪",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SirenRed,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { hud.suspectHpFraction },
                                color = SirenRed,
                                trackColor = ElevatedCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp)),
                            )
                        }
                    }

                    // Humorous Persian Radio Dialogue Bubble with Cartoon Officer Avatar
                    AnimatedVisibility(
                        visible = hud.activeDialogue != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        hud.activeDialogue?.let { cue ->
                            val avatarPreview = if (LocalInspectionMode.current) {
                                painterResource(R.drawable.img_officer_avatar_1798653031351)
                            } else {
                                null
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, PersianGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = R.drawable.img_officer_avatar_1798653031351,
                                        contentDescription = cue.speaker.titleFa,
                                        placeholder = avatarPreview,
                                        error = avatarPreview,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, ElectricCyan, CircleShape),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(cue.speaker.titleFa, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                        Text(cue.textFa, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Countdown Overlay
        if (hud.phase == ChasePhase.COUNTDOWN) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MidnightAsphalt.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(124.dp)
                        .border(3.dp, ElectricCyan, CircleShape),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = formatPersianNumber(hud.countdownSec),
                            style = MaterialTheme.typography.displayLarge,
                            color = PersianGold,
                        )
                    }
                }
            }
        }

        // Bottom Multi-Touch Controls
        if (hud.phase == ChasePhase.ACTIVE || hud.phase == ChasePhase.COUNTDOWN) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // In RTL layout, Start is Right and End is Left, OR let's keep explicit steering physical Left/Right!
                // Right-side (RTL start): Gas, Brake, Nitro, Siren
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Siren Toggle
                        Surface(
                            onClick = { simulation.toggleSiren() },
                            shape = CircleShape,
                            color = (if (hud.sirenActive) PoliceBlue else ElevatedCard).copy(alpha = 0.88f),
                            modifier = Modifier
                                .size(54.dp)
                                .border(2.dp, if (hud.sirenActive) SirenRed else DividerGlow, CircleShape)
                                .testTag("hud_siren_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = stringResource(R.string.hud_siren),
                                    tint = if (hud.sirenActive) Color.White else TextSecondary,
                                )
                            }
                        }

                        // Nitro Hold Button
                        HoldActionButton(
                            label = stringResource(R.string.hud_nitro),
                            accent = ElectricCyan,
                            progress = hud.nitroFraction,
                            testTag = "hud_nitro_button",
                            onPressChanged = { simulation.nitroPressed = it },
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = stringResource(R.string.hud_nitro), tint = Color.White)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoldActionButton(
                            label = "گاز",
                            accent = EmeraldSuccess,
                            progress = null,
                            testTag = "hud_gas_button",
                            onPressChanged = { simulation.acceleratePressed = it || true }, // Auto-cruise assist + boost feel
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = "گاز", tint = Color.White)
                        }

                        HoldActionButton(
                            label = "ترمز",
                            accent = SirenRed,
                            progress = null,
                            testTag = "hud_brake_button",
                            onPressChanged = { simulation.brakePressed = it },
                        ) {
                            Text("ترمز", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }

                // Steering Cluster (Left/Right physical directions)
                if (controlMode == ControlMode.BUTTONS) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HoldActionButton(
                                label = "چپ",
                                accent = PoliceBlue,
                                progress = null,
                                testTag = "hud_steer_left_button",
                                onPressChanged = { simulation.steerLeftPressed = it },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "چپ", tint = Color.White, modifier = Modifier.size(32.dp))
                            }

                            HoldActionButton(
                                label = "راست",
                                accent = PoliceBlue,
                                progress = null,
                                testTag = "hud_steer_right_button",
                                onPressChanged = { simulation.steerRightPressed = it },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "راست", tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MidnightAsphalt.copy(alpha = 0.78f),
                        modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                    ) {
                        Text(
                            text = "هدایت با چرخش گوشی",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Pause Overlay
        if (hud.phase == ChasePhase.PAUSED) {
            OverlayModalCard(title = "عملیات متوقف شد", accent = ElectricCyan) {
                Button(
                    onClick = { simulation.resume() },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = MidnightAsphalt),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("ادامه تعقیب", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { retryCounter++ },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = PersianGold)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.result_retry), color = PersianGold)
                }
                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button"),
                ) {
                    Text(stringResource(R.string.result_main_menu), color = TextPrimary)
                }
            }
        }

        // Win / Loss Result Overlay
        if (hud.phase == ChasePhase.WON || hud.phase == ChasePhase.LOST) {
            val won = hud.phase == ChasePhase.WON
            val stars = if (!won) 0 else {
                val ratio = hud.timeRemainingSec.toFloat() / mission.timeLimitSeconds.toFloat()
                when {
                    ratio >= 0.35f -> 3
                    ratio >= 0.15f -> 2
                    else -> 1
                }
            }
            OverlayModalCard(
                title = stringResource(if (won) R.string.result_victory else R.string.result_failed),
                accent = if (won) EmeraldSuccess else SirenRed,
            ) {
                if (won) {
                    val arrestPreviewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_arrest_scene)
                    } else {
                        null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, PersianGold.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                            .testTag("arrest_scene_image"),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_arrest_scene,
                            contentDescription = stringResource(R.string.result_arrest_scene_desc),
                            placeholder = arrestPreviewPainter,
                            error = arrestPreviewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.55f to Color.Transparent,
                                        1.0f to MidnightAsphalt.copy(alpha = 0.72f),
                                    ),
                                ),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SirenRed.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .border(1.dp, PersianGold, RoundedCornerShape(8.dp)),
                        ) {
                            Text(
                                text = stringResource(R.string.result_arrest_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (s <= stars) PersianGold else DividerGlow,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightAsphalt,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "«${if (won) mission.victoryCue.textFa else mission.failCue.textFa}»",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("امتیاز عملیات:", color = TextSecondary)
                            Text(formatPersianNumber(hud.score), color = ElectricCyan, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("لایی‌کشی موفق:", color = TextSecondary)
                            Text(formatPersianNumber(hud.nearMissCount), color = SunsetOrange, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("پاداش سکه:", color = TextSecondary)
                            Text("+${formatPersianNumber(earnedCoins)} سکه", color = PersianGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (won && mission.number < MissionsCatalog.allMissions.size) {
                    Button(
                        onClick = { onNextMission(mission.number + 1) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = MidnightAsphalt),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("result_next_button"),
                    ) {
                        Text(stringResource(R.string.result_next_mission), fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = { retryCounter++ },
                    colors = ButtonDefaults.buttonColors(containerColor = PoliceBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_retry_button"),
                ) {
                    Text(stringResource(R.string.result_retry), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_menu_button"),
                ) {
                    Text(stringResource(R.string.result_main_menu), color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    accent: Color,
    progress: Float?,
    testTag: String,
    onPressChanged: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = (if (pressed) accent else MidnightAsphalt).copy(alpha = if (pressed) 0.92f else 0.78f),
        modifier = Modifier
            .size(width = 70.dp, height = 64.dp)
            .border(2.dp, accent, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChanged(false)
                }
            }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = PersianGold,
                    trackColor = ElevatedCard,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}

@Composable
private fun OverlayModalCard(
    title: String,
    accent: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAsphalt.copy(alpha = 0.75f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ElevatedCard,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .border(2.dp, accent.copy(alpha = 0.8f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = accent,
                        textAlign = TextAlign.Center,
                    )
                    content()
                },
            )
        }
    }
}

@Composable
private fun SpeedometerDial(speedKmh: Int, nitroActive: Boolean) {
    val speedFrac = (speedKmh / 300f).coerceIn(0f, 1f)
    val arcColor = when {
        nitroActive -> SirenRed
        speedKmh >= 200 -> PersianGold
        else -> ElectricCyan
    }
    Box(
        modifier = Modifier.size(46.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 5f, cap = StrokeCap.Round)
            drawArc(
                color = DividerGlow.copy(alpha = 0.5f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = arcColor,
                startAngle = 135f,
                sweepAngle = 270f * speedFrac,
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatPersianNumber(speedKmh),
                style = MaterialTheme.typography.labelMedium,
                color = arcColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun PursuitMiniRadar(
    playerLaneNorm: Float,
    blips: List<RadarBlip>,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MidnightAsphalt.copy(alpha = 0.84f),
        modifier = modifier.border(1.dp, PoliceBlue.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            // Highway lane guide lines
            for (f in floatArrayOf(0.25f, 0.5f, 0.75f)) {
                drawLine(
                    color = DividerGlow.copy(alpha = 0.45f),
                    start = Offset(w * f, 0f),
                    end = Offset(w * f, h),
                    strokeWidth = 1.5f,
                )
            }
            // Note: +X is screen-left in 3D view, so screenX = (1 - laneNorm) * 0.5 * w
            blips.forEach { b ->
                val bx = ((1f - b.laneNorm) * 0.5f).coerceIn(0.08f, 0.92f) * w
                val by = (1f - b.distNorm).coerceIn(0.08f, 0.92f) * h
                when (b.kind) {
                    RadarBlipKind.SUSPECT -> {
                        drawCircle(SirenRed, radius = 5.5f, center = Offset(bx, by))
                        drawCircle(Color.White, radius = 2.2f, center = Offset(bx, by))
                    }
                    RadarBlipKind.OBSTACLE -> {
                        drawRect(
                            color = SunsetOrange,
                            topLeft = Offset(bx - 3.5f, by - 3.5f),
                            size = Size(7f, 7f),
                        )
                    }
                    RadarBlipKind.TRAFFIC -> {
                        drawCircle(TextSecondary.copy(alpha = 0.75f), radius = 3.0f, center = Offset(bx, by))
                    }
                }
            }
            // Player police dot at bottom
            val px = ((1f - playerLaneNorm) * 0.5f).coerceIn(0.1f, 0.9f) * w
            drawCircle(ElectricCyan, radius = 5.5f, center = Offset(px, h * 0.90f))
            drawCircle(Color.White, radius = 2.2f, center = Offset(px, h * 0.90f))
        }
    }
}

