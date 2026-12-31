package com.example.game

import com.example.data.local.VehicleWithState
import com.example.data.model.CivilianCarType
import com.example.data.model.DialogueCue
import com.example.data.model.EnvironmentType
import com.example.data.model.GameCatalog
import com.example.data.model.MissionDef
import com.example.data.model.WeatherType
import kotlin.math.abs
import kotlin.math.atan2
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

enum class ObstacleType {
    TRAFFIC_CONE,
    JERSEY_BARRIER,
    ROADWORK_SIGN,
}

enum class RadarBlipKind {
    SUSPECT,
    TRAFFIC,
    OBSTACLE,
}

data class RadarBlip(
    val laneNorm: Float, // -1..1 across road width
    val distNorm: Float, // 0..1 ahead up to 140m
    val kind: RadarBlipKind,
)

data class TrafficCarState(
    val id: Int,
    var type: CivilianCarType,
    var colorHex: Int,
    var laneX: Float,
    var z: Float,
    var speedMs: Float,
    var rollAngle: Float = 0f,
    var nearMissAwarded: Boolean = false,
)

data class RoadObstacleState(
    val id: Int,
    var type: ObstacleType,
    var laneX: Float,
    var z: Float,
    var knockedOver: Boolean = false,
    var knockVx: Float = 0f,
    var knockVy: Float = 0f,
    var knockVz: Float = 0f,
    var knockY: Float = 0f,
    var knockAngleDeg: Float = 0f,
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
    var isSmoke: Boolean = false,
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
    val playerLaneNorm: Float = 0f,
    val radarBlips: List<RadarBlip> = emptyList(),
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
    var wheelSpinDeg = 0f
    var nitroCharge = 1.0f // 0..1
    var sirenActive = true
    var sirenTimer = 0f

    // Inputs
    @Volatile var steerLeftPressed = false
    @Volatile var steerRightPressed = false
    @Volatile var tiltSteerInput = 0f // -1..1
    @Volatile var acceleratePressed = true
    @Volatile var brakePressed = false
    @Volatile var nitroPressed = false

    // Suspect state
    val effectiveSuspectMaxHp = mission.suspectMaxHp * 1.35f
    var suspectX = -1.3f
    var suspectZ = 148f + (mission.number * 2.5f).coerceAtMost(75f)
    var suspectSpeedMs = mission.suspectBaseSpeedKmh / 3.6f
    var suspectHp = effectiveSuspectMaxHp
    var suspectTargetLane = 1
    var suspectLaneTimer = 1.8f
    var suspectWobble = 0f
    var suspectDamageFlash = 0f
    private var suspectEscapeBoostTimer = 0f

    // Timer & score
    var timeRemaining = mission.timeLimitSeconds.toFloat()
    var score = 0
    var nearMissCount = 0
    var cameraShake = 0f
    var hitFlashAlpha = 0f
    var ramCooldown = 0f
    var trafficCooldown = 0f
    var obstacleCooldown = 0f

    // Dialogue & callout state
    private var activeDialogue: DialogueCue? = null
    private var dialogueTimer = 0f
    private var nextQuipTimer = 5.5f
    private var quipCursor = 0
    private var closeCalloutCooldown = 2.0f
    private var wasInCloseRange = false

    // World objects
    val trafficCars = mutableListOf<TrafficCarState>()
    val obstacles = mutableListOf<RoadObstacleState>()
    val sparks = mutableListOf<SparkParticle>()
    private val rng = Random(mission.number * 9973)

    // Derived vehicle capabilities
    private val maxSpeedMs = (210f + playerVehicle.effectiveSpeed * 1.15f) / 3.6f
    private val accelRate = 18f + playerVehicle.effectiveAcceleration * 0.24f
    private val handlingRate = 5.6f + playerVehicle.effectiveHandling * 0.055f
    private val ramPower = 16f + playerVehicle.effectiveDurability * 0.22f
    private val nitroDrainRate = (0.34f - playerVehicle.effectiveNitro * 0.0016f).coerceAtLeast(0.16f)
    private val nitroRechargeRate = 0.085f + playerVehicle.effectiveNitro * 0.0008f
    private val gripMultiplier = if (mission.weather == WeatherType.RAINY) 0.82f else 1.0f

    init {
        spawnInitialTraffic()
        spawnInitialObstacles()
        triggerDialogue(mission.briefingCue, 4.2f)
    }

    private fun spawnInitialTraffic() {
        val count = (8 + (mission.trafficDensity * 7).toInt()).coerceIn(8, 15)
        for (i in 0 until count) {
            trafficCars.add(
                createTrafficCar(
                    id = i,
                    z = 38f + i * 24f + rng.nextFloat() * 12f,
                ),
            )
        }
    }

    private fun spawnInitialObstacles() {
        val count = (5 + (mission.trafficDensity * 4).toInt()).coerceIn(5, 9)
        for (i in 0 until count) {
            obstacles.add(
                createObstacle(
                    id = i,
                    z = 82f + i * 38f + rng.nextFloat() * 16f,
                ),
            )
        }
    }

    private fun createObstacle(id: Int, z: Float): RoadObstacleState {
        val types = ObstacleType.entries
        val type = types[rng.nextInt(types.size)]
        // Keep obstacle in a clear lane; shift slightly inside lane for realism
        val laneIdx = rng.nextInt(LANE_CENTERS.size)
        return RoadObstacleState(
            id = id,
            type = type,
            laneX = LANE_CENTERS[laneIdx],
            z = z,
        )
    }

    private fun createTrafficCar(id: Int, z: Float): TrafficCarState {
        val types = CivilianCarType.entries
        val type = types[rng.nextInt(types.size)]
        val palette = when (type) {
            CivilianCarType.PEYKAN -> intArrayOf(0xFFF5F5F5.toInt(), 0xFFFFB300.toInt(), 0xFF42A5F5.toInt(), 0xFF8D1E2A.toInt())
            CivilianCarType.PRIDE -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt(), 0xFF2E7D32.toInt(), 0xFFE53935.toInt())
            CivilianCarType.PEUGEOT_206 -> intArrayOf(0xFFFFFFFF.toInt(), 0xFF90A4AE.toInt(), 0xFF1E88E5.toInt(), 0xFFD81B60.toInt())
            CivilianCarType.SAMAND -> intArrayOf(0xFFFFFFFF.toInt(), 0xFF90A4AE.toInt(), 0xFF263238.toInt(), 0xFFFFCA28.toInt())
            CivilianCarType.PEUGEOT_405 -> intArrayOf(0xFFB0BEC5.toInt(), 0xFF37474F.toInt(), 0xFFF5F5F5.toInt())
            CivilianCarType.PEUGEOT_PARS -> intArrayOf(0xFFFFFFFF.toInt(), 0xFF212121.toInt(), 0xFF78909C.toInt())
            CivilianCarType.DENA -> intArrayOf(0xFFECEFF1.toInt(), 0xFF1A237E.toInt(), 0xFFC62828.toInt())
            CivilianCarType.VANET_PICKUP -> intArrayOf(0xFF1565C0.toInt(), 0xFF1976D2.toInt(), 0xFF0D47A1.toInt(), 0xFFECEFF1.toInt())
            CivilianCarType.CARGO_TRUCK -> intArrayOf(0xFFFF8F00.toInt(), 0xFF1565C0.toInt(), 0xFFECEFF1.toInt())
        }
        val laneIdx = rng.nextInt(LANE_CENTERS.size)
        val laneSpeed = when (type) {
            CivilianCarType.CARGO_TRUCK -> 20f + rng.nextFloat() * 5f
            CivilianCarType.VANET_PICKUP -> 22f + rng.nextFloat() * 6f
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
        val baseAmp = when (mission.environment) {
            EnvironmentType.NORTH_FOREST_FOG -> 14.5f
            EnvironmentType.ISFAHAN_BOULEVARD -> 8.5f
            EnvironmentType.TEHRAN_HIGHWAY -> 7.6f
            EnvironmentType.KARAJ_HIGHWAY -> 6.5f
            EnvironmentType.DESERT_HIGHWAY -> 5.2f
        }
        val i = mission.curveIntensity.coerceIn(0.4f, 1.0f)
        return (sin(z * 0.0155f) * baseAmp + cos(z * 0.0072f) * (baseAmp * 0.52f)) * i
    }

    fun roadHeightAt(z: Float): Float {
        val hillAmp = when (mission.environment) {
            EnvironmentType.NORTH_FOREST_FOG -> 9.0f
            EnvironmentType.KARAJ_HIGHWAY -> 5.4f
            EnvironmentType.TEHRAN_HIGHWAY -> 4.6f
            EnvironmentType.DESERT_HIGHWAY -> 3.8f
            EnvironmentType.ISFAHAN_BOULEVARD -> 3.2f
        }
        return sin(z * 0.0155f) * hillAmp + cos(z * 0.0074f) * (hillAmp * 0.44f)
    }

    fun roadYawDegAt(z: Float): Float {
        val dx = roadCurveAt(z + 1.0f) - roadCurveAt(z - 1.0f)
        return Math.toDegrees(atan2(dx.toDouble(), 2.0)).toFloat()
    }

    fun roadSlopeDegAt(z: Float): Float {
        val dy = roadHeightAt(z + 1.0f) - roadHeightAt(z - 1.0f)
        return Math.toDegrees(atan2(dy.toDouble(), 2.0)).toFloat()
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
        if (obstacleCooldown > 0f) obstacleCooldown -= dt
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
            wheelSpinDeg = (wheelSpinDeg + playerSpeedMs * dt * 110f) % 360f
            suspectZ += maxOf(29f, suspectSpeedMs * 0.85f) * dt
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
        wheelSpinDeg = (wheelSpinDeg + playerSpeedMs * dt * 115f) % 360f

        // Brake tire smoke
        if (brakePressed && playerSpeedMs > 26f && rng.nextFloat() < 0.65f) {
            spawnBrakeSmoke()
        }

        // Curve centrifugal push proportional to road tangent change
        val curveAhead = roadCurveAt(playerZ + 4f) - roadCurveAt(playerZ)
        val centrifugalPush = -curveAhead * (playerSpeedMs / maxSpeedMs) * 0.45f * dt

        // Steering (+X is screen-left when looking along +Z, -X is screen-right)
        val buttonSteer = (if (steerLeftPressed) 1f else 0f) - (if (steerRightPressed) 1f else 0f)
        val combinedSteer = (buttonSteer - tiltSteerInput).coerceIn(-1f, 1f)
        val speedSteerScale = (0.55f + (playerSpeedMs / maxSpeedMs) * 0.65f) * gripMultiplier
        playerX += combinedSteer * handlingRate * speedSteerScale * dt + centrifugalPush
        playerRoll += (-combinedSteer * 0.16f - playerRoll) * (dt * 10f).coerceAtMost(1f)
        playerSteerAngle = combinedSteer * 0.22f

        if (abs(playerX) > ROAD_HALF_WIDTH - 0.7f) {
            playerX = playerX.coerceIn(-(ROAD_HALF_WIDTH - 0.7f), ROAD_HALF_WIDTH - 0.7f)
            playerSpeedMs *= (1f - 0.45f * dt)
            if (rng.nextFloat() < 0.35f) spawnImpactSparks(playerX, playerZ, 2, isPlayerWall = true)
        }

        playerZ += playerSpeedMs * dt
        score += (playerSpeedMs * dt * 0.6f).toInt()

        // Suspect AI
        updateSuspect(dt)

        // Traffic & Road Obstacles
        updateTraffic(dt)
        updateObstacles(dt)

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
        if (suspectEscapeBoostTimer > 0f) suspectEscapeBoostTimer = (suspectEscapeBoostTimer - dt).coerceAtLeast(0f)
        val gap = suspectZ - playerZ
        val baseSuspectMs = maxOf(mission.suspectBaseSpeedKmh / 3.6f, maxSpeedMs * 0.86f)
        val rubberBand = when {
            gap > 145f -> -14f
            gap > 95f -> -5f
            gap < 18f -> +16f
            gap < 30f -> +11f
            else -> 0f
        }
        val escapeBoost = if (suspectEscapeBoostTimer > 0f) 14f else 0f
        val hpFrac = suspectHp / effectiveSuspectMaxHp
        val hpPenalty = if (hpFrac < 0.35f) -4.5f else 0f
        val targetSuspectSpeed = (baseSuspectMs + rubberBand + escapeBoost + hpPenalty).coerceAtLeast(28f)
        suspectSpeedMs += (targetSuspectSpeed - suspectSpeedMs) * (dt * 2.8f).coerceAtMost(1f)
        suspectZ += suspectSpeedMs * dt

        suspectLaneTimer -= dt
        if (suspectLaneTimer <= 0f) {
            suspectTargetLane = rng.nextInt(LANE_CENTERS.size)
            suspectLaneTimer = 1.3f + rng.nextFloat() * 1.6f
        }
        val targetX = LANE_CENTERS[suspectTargetLane]
        suspectX += (targetX - suspectX) * (dt * 3.4f).coerceAtMost(1f)
        suspectWobble *= (1f - dt * 4f).coerceAtLeast(0f)

        if (hpFrac < 0.65f) {
            if (rng.nextFloat() < (0.45f + (0.65f - hpFrac) * 1.8f)) {
                spawnSuspectFireAndSmoke(hpFrac < 0.35f)
            }
        }
    }

    private fun spawnSuspectFireAndSmoke(heavy: Boolean) {
        val count = if (heavy) 5 else 3
        repeat(count) {
            if (sparks.size > 160) sparks.removeAt(0)
            val isFlame = rng.nextFloat() < (if (heavy) 0.58f else 0.45f)
            sparks.add(
                SparkParticle(
                    x = suspectX + (rng.nextFloat() - 0.5f) * 0.95f,
                    y = 0.52f + rng.nextFloat() * 0.35f,
                    z = suspectZ - 2.15f,
                    vx = (rng.nextFloat() - 0.5f) * 1.6f,
                    vy = 1.3f + rng.nextFloat() * 2.4f,
                    vz = suspectSpeedMs * 0.38f + (rng.nextFloat() - 0.5f) * 3f,
                    life = 0.42f + rng.nextFloat() * 0.42f,
                    isFlame = isFlame,
                    isSmoke = !isFlame,
                ),
            )
        }
    }

    private fun updateTraffic(dt: Float) {
        for (car in trafficCars) {
            car.z += car.speedMs * dt
            val dz = car.z - playerZ
            if (sirenActive && dz in 5f..42f && abs(car.laneX - playerX) < 2.3f) {
                val pushDir = if (car.laneX >= 0f) 1f else -1f
                car.laneX = (car.laneX + pushDir * 1.5f * dt).coerceIn(-4.2f, 4.2f)
            }

            if (car.z < playerZ - 18f) {
                val farthest = trafficCars.maxOfOrNull { it.z } ?: (playerZ + 120f)
                val fresh = createTrafficCar(car.id, maxOf(farthest + 22f, playerZ + 175f) + rng.nextFloat() * 24f)
                car.type = fresh.type
                car.colorHex = fresh.colorHex
                car.laneX = fresh.laneX
                car.z = fresh.z
                car.speedMs = fresh.speedMs
                car.nearMissAwarded = false
            }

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

    private fun updateObstacles(dt: Float) {
        for (obs in obstacles) {
            if (obs.knockedOver) {
                obs.laneX += obs.knockVx * dt
                obs.knockY = (obs.knockY + obs.knockVy * dt).coerceAtLeast(0f)
                obs.knockVy -= 18f * dt
                obs.z += obs.knockVz * dt
                obs.knockAngleDeg += 320f * dt
            }

            if (obs.z < playerZ - 16f) {
                val farthest = obstacles.maxOfOrNull { it.z } ?: (playerZ + 160f)
                val fresh = createObstacle(obs.id, maxOf(farthest + 44f, playerZ + 195f) + rng.nextFloat() * 26f)
                obs.type = fresh.type
                obs.laneX = fresh.laneX
                obs.z = fresh.z
                obs.knockedOver = false
                obs.knockVx = 0f
                obs.knockVy = 0f
                obs.knockVz = 0f
                obs.knockY = 0f
                obs.knockAngleDeg = 0f
                continue
            }

            if (!obs.knockedOver) {
                val hitHalfW = when (obs.type) {
                    ObstacleType.TRAFFIC_CONE -> 0.85f
                    ObstacleType.JERSEY_BARRIER -> 1.25f
                    ObstacleType.ROADWORK_SIGN -> 1.15f
                }
                if (abs(obs.z - playerZ) < 1.95f && abs(obs.laneX - playerX) < hitHalfW) {
                    obs.knockedOver = true
                    obs.knockVx = if (obs.laneX >= playerX) 7.5f else -7.5f
                    obs.knockVy = if (obs.type == ObstacleType.TRAFFIC_CONE) 9.5f else 5.0f
                    obs.knockVz = playerSpeedMs * 0.65f
                    if (obs.type == ObstacleType.TRAFFIC_CONE) {
                        playerSpeedMs = (playerSpeedMs * 0.90f).coerceAtLeast(14f)
                        spawnImpactSparks(obs.laneX, obs.z, 7)
                        audioCallback?.onCollision(heavy = false)
                    } else if (obstacleCooldown <= 0f) {
                        obstacleCooldown = 0.45f
                        playerSpeedMs = (playerSpeedMs * 0.68f).coerceAtLeast(14f)
                        playerX += if (playerX >= obs.laneX) 1.05f else -1.05f
                        playerX = playerX.coerceIn(-(ROAD_HALF_WIDTH - 0.8f), ROAD_HALF_WIDTH - 0.8f)
                        if (cameraShakeEnabled) cameraShake = 0.80f
                        hitFlashAlpha = 0.35f
                        spawnImpactSparks(obs.laneX, obs.z, 15)
                        audioCallback?.onCollision(heavy = true)
                    }
                }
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
            suspectZ += 6.5f
            playerSpeedMs = (playerSpeedMs * 0.80f).coerceAtLeast(22f)
            score += 450
            if (cameraShakeEnabled) cameraShake = 1.0f
            hitFlashAlpha = 0.3f
            spawnImpactSparks((playerX + suspectX) * 0.5f, (playerZ + suspectZ) * 0.5f, 24)
            spawnSuspectFireAndSmoke(suspectHp < effectiveSuspectMaxHp * 0.45f)

            if (suspectHp <= 0f) {
                phase = ChasePhase.WON
                score += (timeRemaining * 40).toInt()
                triggerDialogue(mission.victoryCue, 5f)
                audioCallback?.onSuspectRam(critical = true)
                audioCallback?.onMissionWin()
            } else {
                // Suspect bolts forward and weaves to a different lane after taking a hit
                suspectEscapeBoostTimer = 2.2f
                suspectTargetLane = (suspectTargetLane + 1 + rng.nextInt(LANE_CENTERS.size - 1)) % LANE_CENTERS.size
                suspectLaneTimer = 1.6f
                triggerDialogue(mission.ramCue, 3.2f)
                audioCallback?.onSuspectRam(critical = damage > 35f)
            }
        }
    }

    private fun spawnImpactSparks(x: Float, z: Float, count: Int, isPlayerWall: Boolean = false) {
        repeat(count) {
            if (sparks.size > 160) sparks.removeAt(0)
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

    private fun spawnBrakeSmoke() {
        repeat(2) {
            if (sparks.size > 160) sparks.removeAt(0)
            sparks.add(
                SparkParticle(
                    x = playerX + (if (it == 0) -0.62f else 0.62f),
                    y = 0.18f,
                    z = playerZ - 1.7f,
                    vx = (rng.nextFloat() - 0.5f) * 1.2f,
                    vy = 0.9f + rng.nextFloat() * 0.8f,
                    vz = playerSpeedMs * 0.25f,
                    life = 0.35f + rng.nextFloat() * 0.2f,
                    isFlame = false,
                    isSmoke = true,
                ),
            )
        }
    }

    private fun spawnNitroFlames() {
        repeat(2) {
            if (sparks.size > 160) sparks.removeAt(0)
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
                if (s.isSmoke) {
                    s.vy += 3.2f * dt
                } else if (!s.isFlame) {
                    s.vy -= 14f * dt
                }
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

        val blips = ArrayList<RadarBlip>(12)
        val suspectDist = ((suspectZ - playerZ) / 140f).coerceIn(0f, 1f)
        blips.add(RadarBlip((suspectX / ROAD_HALF_WIDTH).coerceIn(-1f, 1f), suspectDist, RadarBlipKind.SUSPECT))

        for (car in trafficCars) {
            val dz = car.z - playerZ
            if (dz in 2f..135f) {
                blips.add(RadarBlip((car.laneX / ROAD_HALF_WIDTH).coerceIn(-1f, 1f), (dz / 140f).coerceIn(0f, 1f), RadarBlipKind.TRAFFIC))
            }
        }
        for (obs in obstacles) {
            if (!obs.knockedOver) {
                val dz = obs.z - playerZ
                if (dz in 2f..135f) {
                    blips.add(RadarBlip((obs.laneX / ROAD_HALF_WIDTH).coerceIn(-1f, 1f), (dz / 140f).coerceIn(0f, 1f), RadarBlipKind.OBSTACLE))
                }
            }
        }

        return ChaseHudState(
            phase = phase,
            countdownSec = kotlin.math.ceil(countdownTimer).toInt().coerceIn(1, 3),
            speedKmh = (playerSpeedMs * 3.6f).toInt(),
            timeRemainingSec = kotlin.math.ceil(timeRemaining).toInt().coerceAtLeast(0),
            suspectHpFraction = (suspectHp / effectiveSuspectMaxHp).coerceIn(0f, 1f),
            distanceMeters = ((suspectZ - playerZ).coerceAtLeast(0f)).toInt(),
            nitroFraction = nitroCharge,
            nitroActive = nitroActive,
            sirenActive = sirenActive,
            score = score,
            nearMissCount = nearMissCount,
            activeDialogue = activeDialogue,
            speedBoostVisual = if (nitroActive) 1f else ((speedNorm - 0.65f) * 1.5f).coerceIn(0f, 0.7f),
            hitFlashAlpha = hitFlashAlpha,
            playerLaneNorm = (playerX / ROAD_HALF_WIDTH).coerceIn(-1f, 1f),
            radarBlips = blips,
        )
    }
}
