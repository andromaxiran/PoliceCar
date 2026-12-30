package com.example.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.model.CivilianCarType
import com.example.data.model.EnvironmentType
import com.example.data.model.GraphicsQuality
import com.example.data.model.WeatherType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class ChaseGLRenderer(
    private val context: Context,
    private val simulation: ChaseSimulation,
    private val quality: GraphicsQuality,
    private val onHudUpdate: (ChaseHudState) -> Unit,
) : GLSurfaceView.Renderer {

    private var colorProgram = 0
    private var texProgram = 0
    private var signTextureIds = IntArray(0)

    // Cached GL attribute/uniform locations (prevents per-draw JNI lookups for smooth 60 FPS)
    private var cPosLoc = 0
    private var cNormLoc = 0
    private var cColLoc = 0
    private var cMvpLoc = 0
    private var cModelLoc = 0
    private var cFogColorLoc = 0
    private var cFogDensityLoc = 0
    private var cAmbientLoc = 0
    private var cSirenPosLoc = 0
    private var cSirenColorLoc = 0
    private var cCamPosLoc = 0
    private var cHeadlightPosLoc = 0
    private var cHeadlightPowerLoc = 0
    private var cWetShininessLoc = 0

    private var tPosLoc = 0
    private var tUvLoc = 0
    private var tMvpLoc = 0
    private var tTexLoc = 0

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val identityMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    // Pre-built 3D meshes
    private lateinit var playerMesh: ColorMesh
    private lateinit var suspectMesh: ColorMesh
    private lateinit var trafficMeshes: Map<CivilianCarType, ColorMesh>
    private lateinit var carShadowMesh: ColorMesh
    private lateinit var coneMesh: ColorMesh
    private lateinit var barrierMesh: ColorMesh
    private lateinit var roadworkSignMesh: ColorMesh

    private lateinit var lampMesh: ColorMesh
    private lateinit var guardrailPostMesh: ColorMesh
    private lateinit var gantryFrameMesh: ColorMesh
    private lateinit var targetMarkerMesh: ColorMesh
    private lateinit var ridgeMesh: ColorMesh
    private lateinit var envPropMeshes: List<ColorMesh>
    private lateinit var landmarkMesh: ColorMesh
    private var tollBoothMesh: ColorMesh? = null
    private lateinit var skyMesh: ColorMesh

    // Dynamic road & particle buffers
    private val roadSegCount = when (quality) {
        GraphicsQuality.LOW -> 48
        GraphicsQuality.MEDIUM -> 68
        GraphicsQuality.HIGH -> 88
    }
    private val segLength = 3.2f
    private val maxQuadsPerSegment = 13
    private val roadBuffer: FloatBuffer = ByteBuffer.allocateDirect(roadSegCount * maxQuadsPerSegment * 6 * ColorMesh.STRIDE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val roadFloats = FloatArray(roadSegCount * maxQuadsPerSegment * 6 * ColorMesh.FLOATS_PER_VERTEX)

    private val particleBuffer: FloatBuffer = ByteBuffer.allocateDirect(460 * 6 * ColorMesh.STRIDE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val particleFloats = FloatArray(460 * 6 * ColorMesh.FLOATS_PER_VERTEX)

    private val signQuadBuffer: FloatBuffer = run {
        val arr = floatArrayOf(
            -4.8f, 5.15f, 0f, 1f, 1f,
            4.8f, 5.15f, 0f, 0f, 1f,
            4.8f, 7.75f, 0f, 0f, 0f,
            -4.8f, 5.15f, 0f, 1f, 1f,
            4.8f, 7.75f, 0f, 0f, 0f,
            -4.8f, 7.75f, 0f, 1f, 0f,
        )
        ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr)
            position(0)
        }
    }

    private var lastFrameNanos = System.nanoTime()
    private var hudAccumSec = 0f
    private var viewportAspect = 1.6f
    private val rainRng = Random(42)

    private val weather = simulation.mission.weather
    private val env = simulation.mission.environment

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        colorProgram = buildProgram(COLOR_VERTEX_SHADER, COLOR_FRAGMENT_SHADER)
        texProgram = buildProgram(TEX_VERTEX_SHADER, TEX_FRAGMENT_SHADER)

        cPosLoc = GLES20.glGetAttribLocation(colorProgram, "aPos")
        cNormLoc = GLES20.glGetAttribLocation(colorProgram, "aNorm")
        cColLoc = GLES20.glGetAttribLocation(colorProgram, "aColor")
        cMvpLoc = GLES20.glGetUniformLocation(colorProgram, "uMvp")
        cModelLoc = GLES20.glGetUniformLocation(colorProgram, "uModel")
        cFogColorLoc = GLES20.glGetUniformLocation(colorProgram, "uFogColor")
        cFogDensityLoc = GLES20.glGetUniformLocation(colorProgram, "uFogDensity")
        cAmbientLoc = GLES20.glGetUniformLocation(colorProgram, "uAmbient")
        cSirenPosLoc = GLES20.glGetUniformLocation(colorProgram, "uSirenPos")
        cSirenColorLoc = GLES20.glGetUniformLocation(colorProgram, "uSirenColor")
        cCamPosLoc = GLES20.glGetUniformLocation(colorProgram, "uCamPos")
        cHeadlightPosLoc = GLES20.glGetUniformLocation(colorProgram, "uHeadlightPos")
        cHeadlightPowerLoc = GLES20.glGetUniformLocation(colorProgram, "uHeadlightPower")
        cWetShininessLoc = GLES20.glGetUniformLocation(colorProgram, "uWetShininess")

        tPosLoc = GLES20.glGetAttribLocation(texProgram, "aPos")
        tUvLoc = GLES20.glGetAttribLocation(texProgram, "aUv")
        tMvpLoc = GLES20.glGetUniformLocation(texProgram, "uMvp")
        tTexLoc = GLES20.glGetUniformLocation(texProgram, "uTex")

        signTextureIds = PersianSignTexture.createHighwaySignTextures(context, env.highwaySigns)

        val vId = simulation.playerVehicle.def.id
        playerMesh = MeshFactory.buildPoliceCarMesh(
            vehicleId = vId,
            bodyHex = simulation.bodyColorHex,
            stripeHex = simulation.stripeColorHex,
            hasSpoiler = vId != "samand_saaegheh" && vId != "benz_elegance_police",
            isSupercar = vId == "raad_kavir_gt" || vId == "simorgh_phantom_x",
        )
        val m = simulation.mission
        suspectMesh = MeshFactory.buildIranianVehicleMesh(m.criminalCarType, m.criminalCarColorHex)

        trafficMeshes = mapOf(
            CivilianCarType.PEYKAN to MeshFactory.buildIranianVehicleMesh(CivilianCarType.PEYKAN, 0xFFF2F2F2.toInt()),
            CivilianCarType.PRIDE to MeshFactory.buildIranianVehicleMesh(CivilianCarType.PRIDE, 0xFFE2E7EE.toInt()),
            CivilianCarType.PEUGEOT_206 to MeshFactory.buildIranianVehicleMesh(CivilianCarType.PEUGEOT_206, 0xFF1E88E5.toInt()),
            CivilianCarType.SAMAND to MeshFactory.buildIranianVehicleMesh(CivilianCarType.SAMAND, 0xFFFFCA28.toInt()),
            CivilianCarType.PEUGEOT_405 to MeshFactory.buildIranianVehicleMesh(CivilianCarType.PEUGEOT_405, 0xFF90A4AE.toInt()),
            CivilianCarType.PEUGEOT_PARS to MeshFactory.buildIranianVehicleMesh(CivilianCarType.PEUGEOT_PARS, 0xFF263238.toInt()),
            CivilianCarType.DENA to MeshFactory.buildIranianVehicleMesh(CivilianCarType.DENA, 0xFFD32F2F.toInt()),
            CivilianCarType.VANET_PICKUP to MeshFactory.buildIranianVehicleMesh(CivilianCarType.VANET_PICKUP, 0xFF1565C0.toInt()),
            CivilianCarType.CARGO_TRUCK to MeshFactory.buildIranianVehicleMesh(CivilianCarType.CARGO_TRUCK, 0xFFFF8F00.toInt()),
        )

        carShadowMesh = MeshFactory.buildShadowMesh()
        coneMesh = MeshFactory.buildTrafficConeMesh()
        barrierMesh = MeshFactory.buildJerseyBarrierMesh()
        roadworkSignMesh = MeshFactory.buildRoadworkSignMesh()

        lampMesh = MeshFactory.buildLampPostMesh()
        guardrailPostMesh = MeshFactory.buildGuardrailPostMesh()
        ridgeMesh = MeshFactory.buildMountainRidgeMesh(isDesert = env == EnvironmentType.DESERT_HIGHWAY)
        gantryFrameMesh = MeshFactory.buildGantryFrameMesh()
        targetMarkerMesh = MeshBuilder().apply {
            addSlopedBox(0f, 0f, 0f, 0.1f, 0.95f, 0.85f, 0.1f, 0.55f, 1.15f, 0.18f, 0.22f)
        }.build()

        // Rich environment-specific multi-mesh variety
        val shopMesh = MeshFactory.buildIranianShopBuildingMesh()
        val planeTree = MeshFactory.buildPlaneTreeMesh()
        val pineTree = MeshFactory.buildPineTreeMesh()
        val trafficLight = MeshFactory.buildTrafficLightMesh()
        val brtStop = MeshFactory.buildBrtBusStopMesh()

        envPropMeshes = when (env) {
            EnvironmentType.TEHRAN_HIGHWAY -> listOf(shopMesh, brtStop, planeTree, trafficLight, shopMesh)
            EnvironmentType.KARAJ_HIGHWAY -> listOf(planeTree, shopMesh, trafficLight, pineTree)
            EnvironmentType.NORTH_FOREST_FOG -> listOf(pineTree, MeshFactory.buildNorthernStallMesh(), planeTree, pineTree)
            EnvironmentType.DESERT_HIGHWAY -> listOf(MeshFactory.buildYazdWindcatcherMesh(), MeshFactory.buildPalmTreeMesh(), MeshFactory.buildDesertRockMesh())
            EnvironmentType.ISFAHAN_BOULEVARD -> listOf(MeshFactory.buildIsfahanMosqueMesh(), MeshFactory.buildIsfahanBridgeMesh(), planeTree, shopMesh)
        }
        landmarkMesh = when (env) {
            EnvironmentType.TEHRAN_HIGHWAY -> MeshFactory.buildMiladTowerMesh()
            EnvironmentType.KARAJ_HIGHWAY -> MeshFactory.buildAzadiArchMesh()
            EnvironmentType.NORTH_FOREST_FOG -> pineTree
            EnvironmentType.DESERT_HIGHWAY -> MeshFactory.buildYazdWindcatcherMesh()
            EnvironmentType.ISFAHAN_BOULEVARD -> MeshFactory.buildIsfahanMosqueMesh()
        }
        tollBoothMesh = if (env == EnvironmentType.KARAJ_HIGHWAY) MeshFactory.buildTollBoothArchMesh() else null

        skyMesh = buildSkyBackdropMesh()
        lastFrameNanos = System.nanoTime()
    }

    private fun buildSkyBackdropMesh(): ColorMesh {
        val b = MeshBuilder()
        val skyColors = when (weather) {
            WeatherType.DAY -> if (env == EnvironmentType.NORTH_FOREST_FOG) {
                floatArrayOf(0.32f, 0.48f, 0.60f, 0.62f, 0.72f, 0.76f)
            } else if (env == EnvironmentType.DESERT_HIGHWAY) {
                floatArrayOf(0.14f, 0.46f, 0.86f, 0.74f, 0.84f, 0.90f)
            } else {
                floatArrayOf(0.10f, 0.36f, 0.78f, 0.56f, 0.78f, 0.95f)
            }
            WeatherType.SUNSET -> floatArrayOf(0.22f, 0.14f, 0.38f, 0.96f, 0.44f, 0.22f)
            WeatherType.NIGHT -> floatArrayOf(0.01f, 0.02f, 0.07f, 0.07f, 0.12f, 0.24f)
            WeatherType.RAINY -> floatArrayOf(0.12f, 0.16f, 0.24f, 0.26f, 0.32f, 0.39f)
        }
        val topR = skyColors[0]
        val topG = skyColors[1]
        val topB = skyColors[2]
        val horR = skyColors[3]
        val horG = skyColors[4]
        val horB = skyColors[5]
        // Large horizon billboard sky quad
        b.addBox(0f, 75f, 260f, 520f, 110f, 2f, topR, topG, topB)
        b.addBox(0f, 12f, 260f, 520f, 48f, 2f, horR, horG, horB)

        // Sun or Moon celestial disk
        if (weather == WeatherType.DAY || weather == WeatherType.SUNSET) {
            val sunY = if (weather == WeatherType.SUNSET) 34f else 66f
            val sunG = if (weather == WeatherType.SUNSET) 0.62f else 0.96f
            val sunB = if (weather == WeatherType.SUNSET) 0.22f else 0.75f
            b.addBox(-36f, sunY, 255f, 16f, 16f, 2f, 1.25f, sunG, sunB)
        } else if (weather == WeatherType.NIGHT) {
            b.addBox(42f, 64f, 255f, 11f, 11f, 2f, 1.05f, 1.08f, 1.18f)
            val starRng = Random(77)
            for (s in 0 until 26) {
                b.addBox((starRng.nextFloat() - 0.5f) * 340f, 28f + starRng.nextFloat() * 75f, 254f, 1.3f, 1.3f, 1f, 0.95f, 0.98f, 1.05f)
            }
        }
        return b.build()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        simulation.step(dt)
        hudAccumSec += dt
        if (hudAccumSec >= 0.033f) {
            hudAccumSec = 0f
            onHudUpdate(simulation.snapshotHud())
        }

        val (skyR, skyG, skyB, fogDensity) = when (weather) {
            WeatherType.DAY -> if (env == EnvironmentType.NORTH_FOREST_FOG) {
                floatArrayOf(0.56f, 0.67f, 0.72f, 0.0072f)
            } else {
                floatArrayOf(0.45f, 0.72f, 0.94f, 0.0036f)
            }
            WeatherType.SUNSET -> floatArrayOf(0.82f, 0.38f, 0.24f, 0.0044f)
            WeatherType.NIGHT -> floatArrayOf(0.04f, 0.07f, 0.16f, 0.0058f)
            WeatherType.RAINY -> floatArrayOf(0.20f, 0.25f, 0.33f, 0.0076f)
        }
        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val nitroZoom = if (simulation.nitroPressed && simulation.nitroCharge > 0.05f) 11f else 0f
        val fov = 56f + (simulation.playerSpeedMs * 0.18f).coerceAtMost(14f) + nitroZoom
        Matrix.perspectiveM(projMatrix, 0, fov, viewportAspect, 0.5f, 360f)

        val camZ = simulation.playerZ - 7.8f
        val shakeX = if (simulation.cameraShake > 0.01f) (sin(simulation.sirenTimer * 65f) * simulation.cameraShake * 0.42f) else 0f
        val shakeY = if (simulation.cameraShake > 0.01f) (cos(simulation.sirenTimer * 52f) * simulation.cameraShake * 0.28f) else 0f
        val camX = simulation.playerX * 0.72f + simulation.roadCurveAt(camZ) + shakeX
        val camY = simulation.roadHeightAt(camZ) + 3.35f + shakeY

        val lookZ = simulation.playerZ + 23f
        val lookX = simulation.playerX * 0.45f + simulation.roadCurveAt(lookZ)
        val lookY = simulation.roadHeightAt(lookZ) + 1.15f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sirenPulse = if (simulation.sirenActive) sin(simulation.sirenTimer * 18f) else 0f
        val sirenR = if (sirenPulse > 0f) 1.0f else 0.05f
        val sirenB = if (sirenPulse < 0f) 1.0f else 0.05f
        val sirenPower = if (simulation.sirenActive) (if (weather == WeatherType.NIGHT || weather == WeatherType.RAINY) 1.25f else 0.72f) else 0f

        GLES20.glUseProgram(colorProgram)

        // 0. Sky & Celestial Backdrop (zero fog so sun/moon/gradient stays vivid)
        setFrameUniforms(skyR, skyG, skyB, 0f, sirenR, sirenB, 0f)
        drawMesh(skyMesh, camX, simulation.roadHeightAt(simulation.playerZ) * 0.6f, simulation.playerZ, 0f, 0f, 0f)

        // Restore world fog & dynamic lights
        setFrameUniforms(skyR, skyG, skyB, fogDensity, sirenR, sirenB, sirenPower)

        // 1. Road Ribbon (asphalt, curbs, continuous steel guardrails, lane lines, cat's-eye studs)
        drawRoadRibbon()

        // 2. Roadside Iranian Props, Lamp Posts, Cultural Landmarks & Varied Gantries
        drawEnvironmentProps()

        // 3. Road Obstacles (Cones, Jersey Barriers, Construction Signs)
        for (obs in simulation.obstacles) {
            val dz = obs.z - simulation.playerZ
            if (dz in -12f..220f) {
                val ox = obs.laneX + simulation.roadCurveAt(obs.z)
                val oy = simulation.roadHeightAt(obs.z) + obs.knockY
                val mesh = when (obs.type) {
                    ObstacleType.TRAFFIC_CONE -> coneMesh
                    ObstacleType.JERSEY_BARRIER -> barrierMesh
                    ObstacleType.ROADWORK_SIGN -> roadworkSignMesh
                }
                val slope = -simulation.roadSlopeDegAt(obs.z)
                val yaw = simulation.roadYawDegAt(obs.z) + obs.knockAngleDeg
                val roll = if (obs.knockedOver) (obs.knockAngleDeg * 0.02f) else 0f
                drawMesh(mesh, ox, oy, obs.z, roll, yaw, slope)
            }
        }

        // 4. Civilian Traffic (with ground shadows & road slope/curve orientation)
        for (car in simulation.trafficCars) {
            val dz = car.z - simulation.playerZ
            if (dz in -14f..220f) {
                val mesh = trafficMeshes[car.type] ?: continue
                val wx = car.laneX + simulation.roadCurveAt(car.z)
                val wy = simulation.roadHeightAt(car.z)
                val yaw = simulation.roadYawDegAt(car.z)
                val pitch = -simulation.roadSlopeDegAt(car.z)
                drawMesh(carShadowMesh, wx, wy, car.z, 0f, yaw, pitch)
                drawMesh(mesh, wx, wy, car.z, 0f, yaw, pitch)
            }
        }

        // 5. Criminal Target Car + Shadow + Floating Target Arrow
        val suspectDz = simulation.suspectZ - simulation.playerZ
        if (suspectDz in -15f..250f) {
            val sx = simulation.suspectX + simulation.roadCurveAt(simulation.suspectZ)
            val sy = simulation.roadHeightAt(simulation.suspectZ)
            val sYaw = simulation.roadYawDegAt(simulation.suspectZ)
            val sPitch = -simulation.roadSlopeDegAt(simulation.suspectZ)
            drawMesh(carShadowMesh, sx, sy, simulation.suspectZ, 0f, sYaw, sPitch)
            drawMesh(suspectMesh, sx, sy, simulation.suspectZ, simulation.suspectWobble, sYaw, sPitch)

            val bob = sin(simulation.sirenTimer * 6f) * 0.25f
            drawMesh(targetMarkerMesh, sx, sy + 2.75f + bob, simulation.suspectZ, 0f, simulation.sirenTimer * 90f, 0f)
        }

        // 6. Player Police Car + Shadow + Wheel/Slope Orientation
        val px = simulation.playerX + simulation.roadCurveAt(simulation.playerZ)
        val py = simulation.roadHeightAt(simulation.playerZ)
        val pYaw = simulation.roadYawDegAt(simulation.playerZ) + simulation.playerSteerAngle * 42f
        val pPitch = -simulation.roadSlopeDegAt(simulation.playerZ)
        drawMesh(carShadowMesh, px, py, simulation.playerZ, 0f, pYaw, pPitch)
        drawMesh(playerMesh, px, py, simulation.playerZ, simulation.playerRoll, pYaw, pPitch)

        // 7. Sparks, Nitro Flames, Suspect Fire/Smoke & Rain Particles
        drawParticles()
    }

    private fun setFrameUniforms(
        fogR: Float, fogG: Float, fogB: Float, fogDensity: Float,
        sirenR: Float, sirenB: Float, sirenPower: Float,
    ) {
        GLES20.glUniform3f(cFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(cFogDensityLoc, fogDensity)
        val ambient = when (weather) {
            WeatherType.NIGHT -> 0.36f
            WeatherType.RAINY -> 0.56f
            WeatherType.SUNSET -> 0.74f
            WeatherType.DAY -> 0.86f
        }
        GLES20.glUniform1f(cAmbientLoc, ambient)
        val px = simulation.playerX + simulation.roadCurveAt(simulation.playerZ)
        val py = simulation.roadHeightAt(simulation.playerZ) + 1.5f
        GLES20.glUniform3f(cSirenPosLoc, px, py, simulation.playerZ)
        GLES20.glUniform3f(cSirenColorLoc, sirenR * sirenPower, 0.08f * sirenPower, sirenB * sirenPower)
        GLES20.glUniform3f(cCamPosLoc, px, py + 2.0f, simulation.playerZ - 7.8f)
        val headlightPower = when (weather) {
            WeatherType.NIGHT -> 0.95f
            WeatherType.RAINY -> 0.65f
            WeatherType.SUNSET -> 0.42f
            WeatherType.DAY -> 0.14f
        }
        GLES20.glUniform3f(cHeadlightPosLoc, px, py - 0.9f, simulation.playerZ + 12f)
        GLES20.glUniform1f(cHeadlightPowerLoc, headlightPower)
        GLES20.glUniform1f(cWetShininessLoc, if (weather == WeatherType.RAINY) 0.72f else 0.38f)
    }

    private fun drawMesh(mesh: ColorMesh, x: Float, y: Float, z: Float, rollRad: Float, yawDeg: Float, pitchDeg: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollRad != 0f) Matrix.rotateM(modelMatrix, 0, Math.toDegrees(rollRad.toDouble()).toFloat(), 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(cModelLoc, 1, false, modelMatrix, 0)

        bindAndDrawColorBuffer(mesh.floatBuffer, mesh.vertexCount)
    }

    private fun drawRoadRibbon() {
        val baseZ = ((simulation.playerZ - 12f) / segLength).toInt() * segLength
        var idx = 0

        val asphaltBase = env.roadTintHex
        val ar = ((asphaltBase shr 16) and 0xFF) / 255f
        val ag = ((asphaltBase shr 8) and 0xFF) / 255f
        val ab = (asphaltBase and 0xFF) / 255f

        val shoulderBase = env.shoulderTintHex
        val sr = ((shoulderBase shr 16) and 0xFF) / 255f
        val sg = ((shoulderBase shr 8) and 0xFF) / 255f
        val sb = (shoulderBase and 0xFF) / 255f

        for (i in 0 until roadSegCount) {
            val z0 = baseZ + i * segLength
            val z1 = z0 + segLength
            val c0 = simulation.roadCurveAt(z0)
            val c1 = simulation.roadCurveAt(z1)
            val y0 = simulation.roadHeightAt(z0)
            val y1 = simulation.roadHeightAt(z1)
            val segIndex = (z0 / segLength).toInt()
            val alt = (segIndex and 1) == 0
            val shade = if (alt) 1.0f else 0.88f

            // 1. Main asphalt (with subtle surface grain shade per segment)
            idx = putQuad(
                roadFloats, idx,
                c0 - 5.4f, y0, z0, c0 + 5.4f, y0, z0,
                c1 + 5.4f, y1, z1, c1 - 5.4f, y1, z1,
                ar * shade, ag * shade, ab * shade,
            )

            // 2-3. Left & right painted curbs
            val cr = if (alt) 0.95f else 0.94f
            val cg = if (alt) 0.22f else 0.86f
            val cb = if (alt) 0.22f else 0.16f
            idx = putQuad(roadFloats, idx, c0 - 5.8f, y0 + 0.02f, z0, c0 - 5.4f, y0 + 0.02f, z0, c1 - 5.4f, y1 + 0.02f, z1, c1 - 5.8f, y1 + 0.02f, z1, cr, cg, cb)
            idx = putQuad(roadFloats, idx, c0 + 5.4f, y0 + 0.02f, z0, c0 + 5.8f, y0 + 0.02f, z0, c1 + 5.8f, y1 + 0.02f, z1, c1 + 5.4f, y1 + 0.02f, z1, cr, cg, cb)

            // 4-5. Continuous Steel Highway Guardrail Beams
            val gr = if (alt) 0.68f else 0.60f
            idx = putQuad(roadFloats, idx, c0 - 5.95f, y0 + 0.45f, z0, c0 - 5.95f, y0 + 0.72f, z0, c1 - 5.95f, y1 + 0.72f, z1, c1 - 5.95f, y1 + 0.45f, z1, gr, gr + 0.04f, gr + 0.08f)
            idx = putQuad(roadFloats, idx, c0 + 5.95f, y0 + 0.72f, z0, c0 + 5.95f, y0 + 0.45f, z0, c1 + 5.95f, y1 + 0.45f, z1, c1 + 5.95f, y1 + 0.72f, z1, gr, gr + 0.04f, gr + 0.08f)

            // 6-7. Wide Terrain Shoulders
            idx = putQuad(roadFloats, idx, c0 - 44f, y0 - 0.15f, z0, c0 - 5.8f, y0, z0, c1 - 5.8f, y1, z1, c1 - 44f, y1 - 0.15f, z1, sr * shade, sg * shade, sb * shade)
            idx = putQuad(roadFloats, idx, c0 + 5.8f, y0, z0, c0 + 44f, y0 - 0.15f, z0, c1 + 44f, y1 - 0.15f, z1, c1 + 5.8f, y1, z1, sr * shade, sg * shade, sb * shade)

            // 8-10. Dashed lane lines
            if (alt) {
                for (laneX in floatArrayOf(-2.55f, 0f, 2.55f)) {
                    val isCenter = laneX == 0f
                    val lr = if (isCenter) 1.0f else 0.94f
                    val lg = if (isCenter) 0.78f else 0.95f
                    val lb = if (isCenter) 0.15f else 0.98f
                    idx = putQuad(roadFloats, idx, c0 + laneX - 0.10f, y0 + 0.03f, z0, c0 + laneX + 0.10f, y0 + 0.03f, z0, c1 + laneX + 0.10f, y1 + 0.03f, z1, c1 + laneX - 0.10f, y1 + 0.03f, z1, lr, lg, lb)
                }
            }

            // 11-12. Glowing Road Cat's-Eye Studs ("چشم‌گربه‌ای") every 4th segment
            if ((segIndex and 3) == 0) {
                val zMid = z0 + 0.35f
                val cMid = simulation.roadCurveAt(z0)
                idx = putQuad(roadFloats, idx, cMid - 5.3f, y0 + 0.04f, z0, cMid - 5.1f, y0 + 0.04f, z0, cMid - 5.1f, y0 + 0.04f, zMid, cMid - 5.3f, y0 + 0.04f, zMid, 1.25f, 0.28f, 0.18f)
                idx = putQuad(roadFloats, idx, cMid + 5.1f, y0 + 0.04f, z0, cMid + 5.3f, y0 + 0.04f, z0, cMid + 5.3f, y0 + 0.04f, zMid, cMid + 5.1f, y0 + 0.04f, zMid, 1.25f, 0.85f, 0.18f)
            }
        }

        val vertexCount = idx / ColorMesh.FLOATS_PER_VERTEX
        roadBuffer.clear()
        roadBuffer.put(roadFloats, 0, idx)
        roadBuffer.position(0)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(cModelLoc, 1, false, identityMatrix, 0)
        bindAndDrawColorBuffer(roadBuffer, vertexCount)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawEnvironmentProps() {
        val step = 28f
        val startZ = ((simulation.playerZ - 10f) / step).toInt() * step
        val endZ = simulation.playerZ + 220f
        var z = startZ
        while (z < endZ) {
            val idx = (z / step).toInt()
            val c = simulation.roadCurveAt(z)
            val y = simulation.roadHeightAt(z)
            val yaw = simulation.roadYawDegAt(z)

            // Lamp posts & highway guardrail posts
            drawMesh(lampMesh, c + 6.3f, y, z, 0f, yaw, 0f)
            drawMesh(lampMesh, c - 6.3f, y, z, 0f, yaw + 180f, 0f)
            drawMesh(guardrailPostMesh, c + 5.95f, y, z + 14f, 0f, 0f, 0f)
            drawMesh(guardrailPostMesh, c - 5.95f, y, z + 14f, 0f, 0f, 0f)

            // Alternating Iranian buildings, trees, bus stops, shops, mosques & stalls on both sides
            if (quality != GraphicsQuality.LOW || (idx % 2 == 0)) {
                val propRight = envPropMeshes[(idx.and(0x7FFF)) % envPropMeshes.size]
                val propLeft = envPropMeshes[((idx + 2).and(0x7FFF)) % envPropMeshes.size]
                drawMesh(propRight, c + 12.5f, y, z + 5f, 0f, yaw + 180f, 0f)
                drawMesh(propLeft, c - 12.5f, y, z + 13f, 0f, yaw, 0f)

                // Iconic Skyline Landmark (Milad Tower / Azadi Arch / Mosque / Windcatcher)
                if (idx % 4 == 0) {
                    val side = if ((idx / 4) % 2 == 0) 1f else -1f
                    drawMesh(landmarkMesh, c + side * 24f, y - 0.5f, z + 18f, 0f, 0f, 0f)
                }

                // Distant Alborz Mountains / Desert Mesas
                if (idx % 3 == 0 && env != EnvironmentType.ISFAHAN_BOULEVARD) {
                    val side = if (idx % 2 == 0) -1f else 1f
                    drawMesh(ridgeMesh, c + side * 36f, y - 2.0f, z + 20f, 0f, 0f, 0f)
                }
            }

            // Karaj highway toll booth plaza or Varied Persian Highway Gantry
            if (idx > 0 && idx % 5 == 0) {
                val toll = tollBoothMesh
                if (toll != null && idx % 10 == 0) {
                    drawMesh(toll, c, y, z, 0f, yaw, 0f)
                } else {
                    drawMesh(gantryFrameMesh, c, y, z, 0f, yaw, 0f)
                    if (signTextureIds.isNotEmpty()) {
                        val texId = signTextureIds[((idx / 5).and(0x7FFF)) % signTextureIds.size]
                        drawSignQuad(c, y, z - 0.16f, yaw, texId)
                        GLES20.glUseProgram(colorProgram)
                    }
                }
            }
            z += step
        }
    }

    private fun drawSignQuad(x: Float, y: Float, z: Float, yawDeg: Float, texId: Int) {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(texProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvpLoc, 1, false, mvpMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(tTexLoc, 0)

        signQuadBuffer.position(0)
        GLES20.glEnableVertexAttribArray(tPosLoc)
        GLES20.glVertexAttribPointer(tPosLoc, 3, GLES20.GL_FLOAT, false, 20, signQuadBuffer)
        signQuadBuffer.position(3)
        GLES20.glEnableVertexAttribArray(tUvLoc)
        GLES20.glVertexAttribPointer(tUvLoc, 2, GLES20.GL_FLOAT, false, 20, signQuadBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(tPosLoc)
        GLES20.glDisableVertexAttribArray(tUvLoc)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawParticles() {
        var idx = 0
        for (s in simulation.sparks) {
            if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
            val sx = s.x + simulation.roadCurveAt(s.z)
            val sy = s.y + simulation.roadHeightAt(s.z)
            val size = if (s.isFlame) 0.30f else if (s.isSmoke) 0.40f else 0.14f
            val r = if (s.isSmoke) 0.32f else 1.15f
            val g = if (s.isSmoke) 0.33f else if (s.isFlame) 0.45f else 0.88f
            val b = if (s.isSmoke) 0.36f else if (s.isFlame) 0.08f else 0.22f
            idx = putQuad(
                particleFloats, idx,
                sx - size, sy - size, s.z, sx + size, sy - size, s.z,
                sx + size, sy + size, s.z, sx - size, sy + size, s.z,
                r, g, b,
            )
        }

        if (weather == WeatherType.RAINY && quality != GraphicsQuality.LOW) {
            val dropCount = if (quality == GraphicsQuality.HIGH) 75 else 35
            for (d in 0 until dropCount) {
                if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
                val rz = simulation.playerZ + rainRng.nextFloat() * 38f
                val rx = simulation.playerX + (rainRng.nextFloat() - 0.5f) * 18f + simulation.roadCurveAt(rz)
                val ry = simulation.roadHeightAt(rz) + rainRng.nextFloat() * 9f
                idx = putQuad(
                    particleFloats, idx,
                    rx - 0.02f, ry, rz, rx + 0.02f, ry, rz,
                    rx + 0.09f, ry + 0.85f, rz, rx + 0.05f, ry + 0.85f, rz,
                    0.75f, 0.85f, 0.98f,
                )
            }
        }

        if (idx == 0) return
        val vCount = idx / ColorMesh.FLOATS_PER_VERTEX
        particleBuffer.clear()
        particleBuffer.put(particleFloats, 0, idx)
        particleBuffer.position(0)

        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(cModelLoc, 1, false, identityMatrix, 0)
        bindAndDrawColorBuffer(particleBuffer, vCount)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun bindAndDrawColorBuffer(buf: FloatBuffer, vertexCount: Int) {
        buf.position(0)
        GLES20.glEnableVertexAttribArray(cPosLoc)
        GLES20.glVertexAttribPointer(cPosLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(cNormLoc)
        GLES20.glVertexAttribPointer(cNormLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(cColLoc)
        GLES20.glVertexAttribPointer(cColLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(cPosLoc)
        GLES20.glDisableVertexAttribArray(cNormLoc)
        GLES20.glDisableVertexAttribArray(cColLoc)
    }

    private fun putQuad(
        arr: FloatArray,
        start: Int,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float,
    ): Int {
        var i = start
        i = putV(arr, i, x1, y1, z1, r, g, b)
        i = putV(arr, i, x3, y3, z3, r, g, b)
        i = putV(arr, i, x2, y2, z2, r, g, b)

        i = putV(arr, i, x1, y1, z1, r, g, b)
        i = putV(arr, i, x4, y4, z4, r, g, b)
        i = putV(arr, i, x3, y3, z3, r, g, b)
        return i
    }

    private fun putV(arr: FloatArray, start: Int, x: Float, y: Float, z: Float, r: Float, g: Float, b: Float): Int {
        arr[start] = x
        arr[start + 1] = y
        arr[start + 2] = z
        arr[start + 3] = 0f
        arr[start + 4] = 1f
        arr[start + 5] = 0f
        arr[start + 6] = r
        arr[start + 7] = g
        arr[start + 8] = b
        return start + 9
    }

    private fun buildProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vShader)
        GLES20.glAttachShader(prog, fShader)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val COLOR_VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec3 aColor;
            varying vec3 vColor;
            varying vec3 vNorm;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNorm = mat3(uModel) * aNorm;
                vColor = aColor;
                vec4 clipPos = uMvp * vec4(aPos, 1.0);
                vDepth = clipPos.w;
                gl_Position = clipPos;
            }
        """

        private const val COLOR_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAmbient;
            uniform vec3 uSirenPos;
            uniform vec3 uSirenColor;
            uniform vec3 uCamPos;
            uniform vec3 uHeadlightPos;
            uniform float uHeadlightPower;
            uniform float uWetShininess;
            varying vec3 vColor;
            varying vec3 vNorm;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNorm);
                vec3 sunDir = normalize(vec3(0.4, 0.85, 0.35));
                float diff = max(dot(n, sunDir), 0.0) * 0.50;
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 halfDir = normalize(sunDir + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 24.0) * uWetShininess;

                float distToSiren = length(vWorldPos - uSirenPos);
                float sirenGlow = 1.0 / (1.0 + 0.012 * distToSiren * distToSiren);

                float distToBeam = length(vWorldPos - uHeadlightPos);
                float beamGlow = uHeadlightPower / (1.0 + 0.007 * distToBeam * distToBeam);

                vec3 lit = vColor * (uAmbient + diff)
                    + vec3(spec)
                    + vec3(1.0, 0.96, 0.84) * beamGlow * 0.42
                    + uSirenColor * sirenGlow * 0.56;
                float fogFactor = clamp(exp(-pow(vDepth * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, lit, fogFactor);
                gl_FragColor = vec4(finalRgb, 1.0);
            }
        """

        private const val TEX_VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val TEX_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            varying vec2 vUv;
            void main() {
                gl_FragColor = texture2D(uTex, vUv);
            }
        """
    }
}
