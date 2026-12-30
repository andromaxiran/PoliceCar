package com.example.game

import com.example.data.local.VehicleWithState
import com.example.data.model.CivilianCarType
import com.example.data.model.DialogueCue
import com.example.data.model.GameCatalog
import com.example.data.model.MissionDef
import com.example.data.model.WeatherType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ChasePhase {
    COUNTDOWN,
    ACTIVE,
    PAUSED,
    WON,
    LOST,
}

data class TrafficCarState(
    val id: Int,
    val type: CivilianCarType,
    val colorHex: Int,
    var laneX: Float,
    var z: Float,
    var speedMs: Float,
    var rollAngle: Float = 0f,
    var nearMissAwarded: Boolean = false,
)

data class SparkParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var life: Float,
    var isFlame: Boolean = false,
)

data class ChaseHudState(
    val phase: ChasePhase = ChasePhase.COUNTDOWN,
    val countdownSec: Int = 3,
    val speedKmh: Int = 0,
    val timeRemainingSec: Int = 60,
    val suspectHpFraction: Float = 1f,
    val distanceMeters: Int = 80,
    val nitroFraction: Float = 1f,
    val nitroActive: Boolean = false,
    val sirenActive: Boolean = true,
    val score: Int = 0,
    val nearMissCount: Int = 0,
    val activeDialogue: DialogueCue? = null,
    val speedBoostVisual: Float = 0f,
    val hitFlashAlpha: Float = 0f,
)

interface ChaseAudioCallback {
    fun onCollision(heavy: Boolean)
    fun onSuspectRam(critical: Boolean)
    fun onNearMiss()
    fun onNitroStart()
    fun onCloseToSuspect()
    fun onDialogueCue(cue: DialogueCue)
    fun onMissionWin()
    fun onMissionFail()
    fun updateContinuousAudio(speedRatio: Float, nitroActive: Boolean, sirenActive: Boolean, intensity: Float)
}

class ChaseSimulation(
    val mission: MissionDef,
    val playerVehicle: VehicleWithState,
    val bodyColorHex: Int,
    val stripeColorHex: Int,
    val cameraShakeEnabled: Boolean,
    private val audioCallback: ChaseAudioCallback? = null,
) {
    companion object {
        const val ROAD_HALF_WIDTH = 5.4f
        val LANE_CENTERS = floatArrayOf(-3.8f, -1.3f, 1.3f, 3.8f)
    }

    var phase: ChasePhase = ChasePhase.COUNTDOWN
        private set
    private var countdownTimer = 2.6f

    // Player state
    var playerX = 1.3f
    var playerZ = 0f
    var playerSpeedMs = 0f
    var playerSteerAngle = 0f
    var playerRoll = 0f
    var nitroCharge = 1.0f // 0..1
    var sirenActive = true
    var sirenTimer = 0f

    // Inputs
    @Volatile var steerLeftPressed = false
    @Volatile var steerRightPressed = false
    @Volatile var tiltSteerInput = 0f // -1..1
    @Volatile var acceleratePressed = true // arcade auto-gas assist unless brake pressed, or explicit pedal
    @Volatile var brakePressed = false
    @Volatile var nitroPressed = false

    // Suspect state
    var suspectX = -1.3f
    var suspectZ = 72f
    var suspectSpeedMs = (mission.suspectBaseSpeedKmh / 3.6f) * 0.85f
    var suspectHp = mission.suspectMaxHp
    var suspectTargetLane = 1
    var suspectLaneTimer = 1.8f
    var suspectWobble = 0f
    var suspectDamageFlash = 0f

    // Timer & score
    var timeRemaining = mission.timeLimitSeconds.toFloat()
    var score = 0
    var nearMissCount = 0
    var cameraShake = 0f
    var hitFlashAlpha = 0f
    var ramCooldown = 0f
    var trafficCooldown = 0f

    // Dialogue & callout state
    private var activeDialogue: DialogueCue? = null
    private var dialogueTimer = 0f
    private var nextQuipTimer = 5.5f
    private var quipCursor = 0
    private var closeCalloutCooldown = 2.0f
    private var wasInCloseRange = false

    // World objects
    val trafficCars = mutableListOf<TrafficCarState>()
    val sparks = mutableListOf<SparkParticle>()
    private val rng = Random(mission.number * 9973)

    // Derived vehicle capabilities
    private val maxSpeedMs = (210f + playerVehicle.effectiveSpeed * 1.15f) / 3.6f
    private val accelRate = 18f + playerVehicle.effectiveAcceleration * 0.24f
    private val handlingRate = 5.2f + playerVehicle.effectiveHandling * 0.055f
    private val ramPower = 16f + playerVehicle.effectiveDurability * 0.22f
    private val nitroDrainRate = (0.34f - playerVehicle.effectiveNitro * 0.0016f).coerceAtLeast(0.16f)
    private val nitroRechargeRate = 0.085f + playerVehicle.effectiveNitro * 0.0008f
    private val gripMultiplier = if (mission.weather == WeatherType.RAINY) 0.82f else 1.0f

    init {
        spawnInitialTraffic()
        triggerDialogue(mission.briefingCue, 4.2f)
    }

    private fun spawnInitialTraffic() {
        val count = (7 + (mission.trafficDensity * 7).toInt()).coerceIn(7, 14)
        for (i in 0 until count) {
            trafficCars.add(
                createTrafficCar(
                    id = i,
                    z = 38f + i * 26f + rng.nextFloat() * 14f,
                ),
            )
        }
    }

    private fun createTrafficCar(id: Int, z: Float): TrafficCarState {
        val types = CivilianCarType.entries
        val type = types[rng.nextInt(types.size)]
        val palette = when (type) {
            CivilianCarType.PEYKAN -> intArrayOf(0xFFF5F5F5.toInt(), 0xFFFFB300.toInt(), 0xFF42A5F5.toInt(), 0xFFB0BEC5.toInt())
            CivilianCarType.PRIDE -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF2E7D32.toInt(), 0xFFE53935.toInt())
            CivilianCarType.SAMAND -> intArrayOf(0xFFFFFFFF.toInt(), 0xFF90A4AE.toInt(), 0xFF263238.toInt(), 0xFFFFCA28.toInt())
            CivilianCarType.PEUGEOT_405 -> intArrayOf(0xFFB0BEC5.toInt(), 0xFF37474F.toInt(), 0xFFF5F5F5.toInt())
            CivilianCarType.PEUGEOT_PARS -> intArrayOf(0xFFFFFFFF.toInt(), 0xFF212121.toInt(), 0xFF78909C.toInt())
            CivilianCarType.DENA -> intArrayOf(0xFFECEFF1.toInt(), 0xFF1A237E.toInt(), 0xFFC62828.toInt())
            CivilianCarType.CARGO_TRUCK -> intArrayOf(0xFFFF8F00.toInt(), 0xFF1565C0.toInt(), 0xFFECEFF1.toInt())
        }
        val laneIdx = rng.nextInt(LANE_CENTERS.size)
        val laneSpeed = when (type) {
            CivilianCarType.CARGO_TRUCK -> 20f + rng.nextFloat() * 5f
            CivilianCarType.PEYKAN, CivilianCarType.PRIDE -> 24f + rng.nextFloat() * 7f
            else -> 28f + rng.nextFloat() * 10f
        }
        return TrafficCarState(
            id = id,
            type = type,
            colorHex = palette[rng.nextInt(palette.size)],
            laneX = LANE_CENTERS[laneIdx],
            z = z,
            speedMs = laneSpeed,
        )
    }

    fun roadCurveAt(z: Float): Float {
        val i = mission.curveIntensity
        return (sin(z * 0.0085f) * 1.15f + cos(z * 0.0042f) * 0.85f) * i
    }

    fun roadHeightAt(z: Float): Float {
        val hillAmp = when (mission.environment) {
            com.example.data.model.EnvironmentType.NORTH_FOREST_FOG -> 3.6f
            com.example.data.model.EnvironmentType.KARAJ_HIGHWAY -> 2.1f
            com.example.data.model.EnvironmentType.DESERT_HIGHWAY -> 0.9f
            else -> 1.3f
        }
        return (sin(z * 0.006f) * hillAmp + cos(z * 0.0028f) * hillAmp * 0.5f)
    }

    fun roadWidthScaleAt(): Float = 1.0f

    fun toggleSiren() {
        sirenActive = !sirenActive
    }

    fun pause() {
        if (phase == ChasePhase.ACTIVE) phase = ChasePhase.PAUSED
    }

    fun resume() {
        if (phase == ChasePhase.PAUSED) phase = ChasePhase.ACTIVE
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        sirenTimer += dt
        if (dialogueTimer > 0f) {
            dialogueTimer -= dt
            if (dialogueTimer <= 0f) activeDialogue = null
        }
        if (hitFlashAlpha > 0f) hitFlashAlpha = (hitFlashAlpha - dt * 2.5f).coerceAtLeast(0f)
        if (cameraShake > 0f) cameraShake = (cameraShake - dt * 3.2f).coerceAtLeast(0f)
        if (suspectDamageFlash > 0f) suspectDamageFlash = (suspectDamageFlash - dt * 3.5f).coerceAtLeast(0f)
        if (ramCooldown > 0f) ramCooldown -= dt
        if (trafficCooldown > 0f) trafficCooldown -= dt
        if (closeCalloutCooldown > 0f) closeCalloutCooldown -= dt

        updateSparks(dt)

        if (phase == ChasePhase.PAUSED || phase == ChasePhase.WON || phase == ChasePhase.LOST) {
            audioCallback?.updateContinuousAudio(0f, false, false, 0f)
            return
        }

        if (phase == ChasePhase.COUNTDOWN) {
            countdownTimer -= dt
            playerSpeedMs = (playerSpeedMs + 14f * dt).coerceAtMost(22f)
            playerZ += playerSpeedMs * dt
            suspectZ += 25f * dt
            if (countdownTimer <= 0f) {
                phase = ChasePhase.ACTIVE
            }
            audioCallback?.updateContinuousAudio(playerSpeedMs / maxSpeedMs, false, sirenActive, 0.35f)
            return
        }

        // ACTIVE CHASE
        timeRemaining = (timeRemaining - dt).coerceAtLeast(0f)
        if (timeRemaining <= 0f) {
            phase = ChasePhase.LOST
            triggerDialogue(mission.failCue, 5f)
            audioCallback?.onMissionFail()
            return
        }

        // Nitro logic
        val nitroActuallyActive = nitroPressed && nitroCharge > 0.03f && !brakePressed
        if (nitroActuallyActive) {
            if (nitroCharge > 0.96f) audioCallback?.onNitroStart()
            nitroCharge = (nitroCharge - nitroDrainRate * dt).coerceAtLeast(0f)
            spawnNitroFlames()
        } else {
            nitroCharge = (nitroCharge + nitroRechargeRate * dt).coerceAtMost(1f)
        }

        // Player longitudinal physics
        val effectiveTopSpeed = if (nitroActuallyActive) maxSpeedMs * 1.24f else maxSpeedMs
        val targetAccel = when {
            brakePressed -> -accelRate * 1.65f
            nitroActuallyActive -> accelRate * 1.85f
            acceleratePressed -> accelRate
            else -> -6.5f
        }
        playerSpeedMs = (playerSpeedMs + targetAccel * dt).coerceIn(10f, effectiveTopSpeed)

        // Curve centrifugal push
        val curve = roadCurveAt(playerZ)
        val centrifugalPush = -curve * (playerSpeedMs / maxSpeedMs) * 1.15f * dt

        // Steering (+X is screen-left when looking along +Z, -X is screen-right)
        val buttonSteer = (if (steerLeftPressed) 1f else 0f) - (if (steerRightPressed) 1f else 0f)
        val combinedSteer = (buttonSteer - tiltSteerInput).coerceIn(-1f, 1f)
        val speedSteerScale = (0.55f + (playerSpeedMs / maxSpeedMs) * 0.65f) * gripMultiplier
        playerX += combinedSteer * handlingRate * speedSteerScale * dt + centrifugalPush
        playerRoll += (-combinedSteer * 0.14f - playerRoll) * (dt * 10f).coerceAtMost(1f)
        playerSteerAngle = combinedSteer * 0.2f

        if (abs(playerX) > ROAD_HALF_WIDTH - 0.7f) {
            playerX = playerX.coerceIn(-(ROAD_HALF_WIDTH - 0.7f), ROAD_HALF_WIDTH - 0.7f)
            playerSpeedMs *= (1f - 0.45f * dt)
            if (rng.nextFloat() < 0.35f) spawnImpactSparks(playerX, playerZ, 2, isPlayerWall = true)
        }

        playerZ += playerSpeedMs * dt
        score += (playerSpeedMs * dt * 0.6f).toInt()

        // Suspect AI
        updateSuspect(dt)

        // Traffic
        updateTraffic(dt)

        // Ramming check
        checkSuspectRam()

        // Humorous Persian radio quips
        nextQuipTimer -= dt
        if (nextQuipTimer <= 0f && activeDialogue == null) {
            val pool = mission.chaseCues + GameCatalog.genericChaseQuips
            val cue = pool[quipCursor % pool.size]
            quipCursor++
            triggerDialogue(cue, 3.8f)
            nextQuipTimer = 8.5f + rng.nextFloat() * 4f
        }

        val distance = (suspectZ - playerZ).coerceAtLeast(0f)
        val inCloseRange = distance <= 28f
        if (inCloseRange && (!wasInCloseRange || closeCalloutCooldown <= 0f)) {
            if (closeCalloutCooldown <= 0f) {
                closeCalloutCooldown = 8.0f
                audioCallback?.onCloseToSuspect()
            }
        }
        wasInCloseRange = inCloseRange

        val intensity = (1f - (distance / 150f)).coerceIn(0.2f, 1f)
        audioCallback?.updateContinuousAudio(
            speedRatio = (playerSpeedMs / maxSpeedMs).coerceIn(0f, 1.3f),
            nitroActive = nitroActuallyActive,
            sirenActive = sirenActive,
            intensity = intensity,
        )
    }

    private fun updateSuspect(dt: Float) {
        val gap = suspectZ - playerZ
        val baseSuspectMs = mission.suspectBaseSpeedKmh / 3.6f
        // Fair Chase H.Q. rubber-banding so suspect never runs infinitely far away or stalls passively
        val rubberBand = when {
            gap > 115f -> -16f
            gap > 75f -> -7f
            gap < 16f -> +7f
            else -> 0f
        }
        val hpPenalty = if (suspectHp < mission.suspectMaxHp * 0.3f) -4.5f else 0f
        val targetSuspectSpeed = (baseSuspectMs + rubberBand + hpPenalty).coerceAtLeast(24f)
        suspectSpeedMs += (targetSuspectSpeed - suspectSpeedMs) * (dt * 2.5f).coerceAtMost(1f)
        suspectZ += suspectSpeedMs * dt

        suspectLaneTimer -= dt
        if (suspectLaneTimer <= 0f) {
            suspectTargetLane = rng.nextInt(LANE_CENTERS.size)
            suspectLaneTimer = 1.4f + rng.nextFloat() * 1.8f
        }
        val targetX = LANE_CENTERS[suspectTargetLane]
        suspectX += (targetX - suspectX) * (dt * 3.0f).coerceAtMost(1f)
        suspectWobble *= (1f - dt * 4f).coerceAtLeast(0f)
    }

    private fun updateTraffic(dt: Float) {
        for (car in trafficCars) {
            car.z += car.speedMs * dt
            // If siren is on and car is close ahead, slightly yield toward outer side of its lane
            val dz = car.z - playerZ
            if (sirenActive && dz in 5f..42f && abs(car.laneX - playerX) < 2.3f) {
                val pushDir = if (car.laneX >= 0f) 1f else -1f
                car.laneX = (car.laneX + pushDir * 1.5f * dt).coerceIn(-4.2f, 4.2f)
            }

            // Respawn behind camera far ahead
            if (car.z < playerZ - 18f) {
                val farthest = trafficCars.maxOfOrNull { it.z } ?: (playerZ + 120f)
                val fresh = createTrafficCar(car.id, maxOf(farthest + 22f, playerZ + 170f) + rng.nextFloat() * 24f)
                car.laneX = fresh.laneX
                car.z = fresh.z
                car.speedMs = fresh.speedMs
                car.nearMissAwarded = false
            }

            // Collision with player
            val dx = abs(car.laneX - playerX)
            val carHalfW = 0.92f * car.type.widthScale
            val carHalfL = 2.15f * car.type.lengthScale
            if (abs(car.z - playerZ) < (carHalfL + 2.0f) && dx < (carHalfW + 0.88f)) {
                if (trafficCooldown <= 0f) {
                    trafficCooldown = 0.45f
                    playerSpeedMs = (playerSpeedMs * 0.62f).coerceAtLeast(16f)
                    playerX += if (playerX >= car.laneX) 1.25f else -1.25f
                    playerX = playerX.coerceIn(-(ROAD_HALF_WIDTH - 0.8f), ROAD_HALF_WIDTH - 0.8f)
                    car.z += 4.5f
                    if (cameraShakeEnabled) cameraShake = 0.85f
                    hitFlashAlpha = 0.45f
                    spawnImpactSparks((playerX + car.laneX) * 0.5f, playerZ + 1.5f, 16)
                    audioCallback?.onCollision(heavy = true)
                }
            } else if (!car.nearMissAwarded && abs(car.z - playerZ) < 2.2f && dx < (carHalfW + 1.65f) && playerSpeedMs > 38f) {
                car.nearMissAwarded = true
                nearMissCount++
                score += 150
                nitroCharge = (nitroCharge + 0.14f).coerceAtMost(1f)
                audioCallback?.onNearMiss()
            }
        }
    }

    private fun checkSuspectRam() {
        val dz = abs(suspectZ - playerZ)
        val dx = abs(suspectX - playerX)
        if (dz < 4.5f && dx < 1.95f && ramCooldown <= 0f) {
            ramCooldown = 0.55f
            val relativeSpeed = (playerSpeedMs - suspectSpeedMs).coerceAtLeast(6f)
            val nitroBonus = if (nitroPressed && nitroCharge > 0.05f) 1.45f else 1.0f
            val damage = (ramPower + relativeSpeed * 0.9f) * nitroBonus
            suspectHp = (suspectHp - damage).coerceAtLeast(0f)
            suspectDamageFlash = 1.0f
            suspectWobble = if (playerX < suspectX) 0.45f else -0.45f
            suspectZ += 4.2f
            playerSpeedMs = (playerSpeedMs * 0.84f).coerceAtLeast(22f)
            score += 450
            if (cameraShakeEnabled) cameraShake = 1.0f
            hitFlashAlpha = 0.3f
            spawnImpactSparks((playerX + suspectX) * 0.5f, (playerZ + suspectZ) * 0.5f, 24)

            if (suspectHp <= 0f) {
                phase = ChasePhase.WON
                score += (timeRemaining * 40).toInt()
                triggerDialogue(mission.victoryCue, 5f)
                audioCallback?.onSuspectRam(critical = true)
                audioCallback?.onMissionWin()
            } else {
                triggerDialogue(mission.ramCue, 3.2f)
                audioCallback?.onSuspectRam(critical = damage > 35f)
            }
        }
    }

    private fun spawnImpactSparks(x: Float, z: Float, count: Int, isPlayerWall: Boolean = false) {
        repeat(count) {
            if (sparks.size > 120) sparks.removeAt(0)
            sparks.add(
                SparkParticle(
                    x = x + (rng.nextFloat() - 0.5f) * 0.8f,
                    y = 0.55f + rng.nextFloat() * 0.5f,
                    z = z,
                    vx = (rng.nextFloat() - 0.5f) * (if (isPlayerWall) 4f else 9f),
                    vy = 2f + rng.nextFloat() * 5f,
                    vz = playerSpeedMs * 0.5f + (rng.nextFloat() - 0.5f) * 8f,
                    life = 0.35f + rng.nextFloat() * 0.3f,
                    isFlame = false,
                ),
            )
        }
    }

    private fun spawnNitroFlames() {
        repeat(2) {
            if (sparks.size > 120) sparks.removeAt(0)
            sparks.add(
                SparkParticle(
                    x = playerX + (if (it == 0) -0.42f else 0.42f),
                    y = 0.32f,
                    z = playerZ - 2.2f,
                    vx = (rng.nextFloat() - 0.5f) * 0.8f,
                    vy = 0.3f + rng.nextFloat() * 0.6f,
                    vz = playerSpeedMs - 14f,
                    life = 0.16f + rng.nextFloat() * 0.08f,
                    isFlame = true,
                ),
            )
        }
    }

    private fun updateSparks(dt: Float) {
        val iter = sparks.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.life -= dt
            if (s.life <= 0f) {
                iter.remove()
            } else {
                s.x += s.vx * dt
                s.y = (s.y + s.vy * dt).coerceAtLeast(0.05f)
                s.z += s.vz * dt
                if (!s.isFlame) s.vy -= 14f * dt
            }
        }
    }

    private fun triggerDialogue(cue: DialogueCue, durationSec: Float) {
        activeDialogue = cue
        dialogueTimer = durationSec
        audioCallback?.onDialogueCue(cue)
    }

    fun snapshotHud(): ChaseHudState {
        val nitroActive = nitroPressed && nitroCharge > 0.03f && phase == ChasePhase.ACTIVE && !brakePressed
        val speedNorm = (playerSpeedMs / maxSpeedMs).coerceIn(0f, 1.3f)
        return ChaseHudState(
            phase = phase,
            countdownSec = kotlin.math.ceil(countdownTimer).toInt().coerceIn(1, 3),
            speedKmh = (playerSpeedMs * 3.6f).toInt(),
            timeRemainingSec = kotlin.math.ceil(timeRemaining).toInt().coerceAtLeast(0),
            suspectHpFraction = (suspectHp / mission.suspectMaxHp).coerceIn(0f, 1f),
            distanceMeters = ((suspectZ - playerZ).coerceAtLeast(0f)).toInt(),
            nitroFraction = nitroCharge,
            nitroActive = nitroActive,
            sirenActive = sirenActive,
            score = score,
            nearMissCount = nearMissCount,
            activeDialogue = activeDialogue,
            speedBoostVisual = if (nitroActive) 1f else ((speedNorm - 0.65f) * 1.5f).coerceIn(0f, 0.7f),
            hitFlashAlpha = hitFlashAlpha,
        )
    }
}
