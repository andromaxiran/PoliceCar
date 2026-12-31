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
    private var roadTexId = 0
    private var skyTexId = 0
    private var shadowTexId = 0
    private var glowTexId = 0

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
    private var cSkyTintLoc = 0
    private var cGroundTintLoc = 0

    private var tPosLoc = 0
    private var tUvLoc = 0
    private var tMvpLoc = 0
    private var tModelLoc = 0
    private var tTexLoc = 0
    private var tTintLoc = 0
    private var tAlphaLoc = 0
    private var tFogColorLoc = 0
    private var tFogDensityLoc = 0
    private var tSirenPosLoc = 0
    private var tSirenColorLoc = 0
    private var tHeadlightPosLoc = 0
    private var tHeadlightPowerLoc = 0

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

    // Dynamic road & particle buffers
    private val roadSegCount = when (quality) {
        GraphicsQuality.LOW -> 50
        GraphicsQuality.MEDIUM -> 70
        GraphicsQuality.HIGH -> 92
    }
    private val segLength = 3.2f
    private val maxColorQuadsPerSegment = 10
    private val roadColorBuffer: FloatBuffer = ByteBuffer.allocateDirect(
        roadSegCount * maxColorQuadsPerSegment * 6 * ColorMesh.STRIDE_BYTES,
    ).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val roadColorFloats = FloatArray(roadSegCount * maxColorQuadsPerSegment * 6 * ColorMesh.FLOATS_PER_VERTEX)

    private val roadTexBuffer: FloatBuffer = ByteBuffer.allocateDirect(
        roadSegCount * 6 * 5 * 4,
    ).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val roadTexFloats = FloatArray(roadSegCount * 6 * 5)

    private val particleBuffer: FloatBuffer = ByteBuffer.allocateDirect(520 * 6 * ColorMesh.STRIDE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val particleFloats = FloatArray(520 * 6 * ColorMesh.FLOATS_PER_VERTEX)

    // Highway sign quad (preserved UV orientation for Persian RTL signs)
    private val signQuadBuffer: FloatBuffer = makeDirectFloatBuffer(
        floatArrayOf(
            -4.8f, 5.15f, 0f, 1f, 1f,
            4.8f, 5.15f, 0f, 0f, 1f,
            4.8f, 7.75f, 0f, 0f, 0f,
            -4.8f, 5.15f, 0f, 1f, 1f,
            4.8f, 7.75f, 0f, 0f, 0f,
            -4.8f, 7.75f, 0f, 1f, 0f,
        ),
    )

    // Wide horizon sky dome billboard quad
    private val skyQuadBuffer: FloatBuffer = makeDirectFloatBuffer(
        floatArrayOf(
            -270f, -12f, 255f, 0f, 1f,
            270f, -12f, 255f, 1f, 1f,
            270f, 140f, 255f, 1f, 0f,
            -270f, -12f, 255f, 0f, 1f,
            270f, 140f, 255f, 1f, 0f,
            -270f, 140f, 255f, 0f, 0f,
        ),
    )

    // Unit horizontal quad on XZ plane for soft ground shadows, siren pools & headlight cones
    private val unitGroundQuadBuffer: FloatBuffer = makeDirectFloatBuffer(
        floatArrayOf(
            -0.5f, 0f, -0.5f, 0f, 1f,
            0.5f, 0f, -0.5f, 1f, 1f,
            0.5f, 0f, 0.5f, 1f, 0f,
            -0.5f, 0f, -0.5f, 0f, 1f,
            0.5f, 0f, 0.5f, 1f, 0f,
            -0.5f, 0f, 0.5f, 0f, 0f,
        ),
    )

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
        cSkyTintLoc = GLES20.glGetUniformLocation(colorProgram, "uSkyTint")
        cGroundTintLoc = GLES20.glGetUniformLocation(colorProgram, "uGroundTint")

        tPosLoc = GLES20.glGetAttribLocation(texProgram, "aPos")
        tUvLoc = GLES20.glGetAttribLocation(texProgram, "aUv")
        tMvpLoc = GLES20.glGetUniformLocation(texProgram, "uMvp")
        tModelLoc = GLES20.glGetUniformLocation(texProgram, "uModel")
        tTexLoc = GLES20.glGetUniformLocation(texProgram, "uTex")
        tTintLoc = GLES20.glGetUniformLocation(texProgram, "uTint")
        tAlphaLoc = GLES20.glGetUniformLocation(texProgram, "uAlpha")
        tFogColorLoc = GLES20.glGetUniformLocation(texProgram, "uFogColor")
        tFogDensityLoc = GLES20.glGetUniformLocation(texProgram, "uFogDensity")
        tSirenPosLoc = GLES20.glGetUniformLocation(texProgram, "uSirenPos")
        tSirenColorLoc = GLES20.glGetUniformLocation(texProgram, "uSirenColor")
        tHeadlightPosLoc = GLES20.glGetUniformLocation(texProgram, "uHeadlightPos")
        tHeadlightPowerLoc = GLES20.glGetUniformLocation(texProgram, "uHeadlightPower")

        signTextureIds = PersianSignTexture.createHighwaySignTextures(context, env.highwaySigns)
        roadTexId = GameTextures.createRoadTexture(env, weather)
        skyTexId = GameTextures.createSkyTexture(env, weather)
        shadowTexId = GameTextures.createShadowTexture()
        glowTexId = GameTextures.createRadialGlowTexture()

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

        coneMesh = MeshFactory.buildTrafficConeMesh()
        barrierMesh = MeshFactory.buildJerseyBarrierMesh()
        roadworkSignMesh = MeshFactory.buildRoadworkSignMesh()

        lampMesh = MeshFactory.buildLampPostMesh()
        guardrailPostMesh = MeshFactory.buildGuardrailPostMesh()
        ridgeMesh = MeshFactory.buildMountainRidgeMesh(isDesert = env == EnvironmentType.DESERT_HIGHWAY)
        gantryFrameMesh = MeshFactory.buildGantryFrameMesh()
        targetMarkerMesh = MeshBuilder().apply {
            addSlopedBox(0f, 0f, 0f, 0.12f, 1.05f, 0.95f, 0.12f, 0.62f, 1.25f, 0.16f, 0.18f)
        }.build()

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

        lastFrameNanos = System.nanoTime()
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

        val fogParams = when (weather) {
            WeatherType.DAY -> if (env == EnvironmentType.NORTH_FOREST_FOG) {
                floatArrayOf(0.68f, 0.78f, 0.82f, 0.0068f)
            } else if (env == EnvironmentType.DESERT_HIGHWAY) {
                floatArrayOf(0.86f, 0.78f, 0.64f, 0.0034f)
            } else {
                floatArrayOf(0.66f, 0.82f, 0.96f, 0.0032f)
            }
            WeatherType.SUNSET -> floatArrayOf(0.92f, 0.50f, 0.30f, 0.0040f)
            WeatherType.NIGHT -> floatArrayOf(0.06f, 0.11f, 0.24f, 0.0052f)
            WeatherType.RAINY -> floatArrayOf(0.28f, 0.34f, 0.44f, 0.0066f)
        }
        val fogR = fogParams[0]
        val fogG = fogParams[1]
        val fogB = fogParams[2]
        val fogDensity = fogParams[3]

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val nitroZoom = if (simulation.nitroPressed && simulation.nitroCharge > 0.05f) 11f else 0f
        val fov = 56f + (simulation.playerSpeedMs * 0.18f).coerceAtMost(14f) + nitroZoom
        Matrix.perspectiveM(projMatrix, 0, fov, viewportAspect, 0.5f, 380f)

        val camZ = simulation.playerZ - 7.8f
        val shakeX = if (simulation.cameraShake > 0.01f) (sin(simulation.sirenTimer * 65f) * simulation.cameraShake * 0.42f) else 0f
        val shakeY = if (simulation.cameraShake > 0.01f) (cos(simulation.sirenTimer * 52f) * simulation.cameraShake * 0.28f) else 0f
        val camX = simulation.playerX * 0.72f + simulation.roadCurveAt(camZ) + shakeX
        val camY = simulation.roadHeightAt(camZ) + 3.35f + shakeY

        val lookZ = simulation.playerZ + 24f
        val lookX = simulation.playerX * 0.45f + simulation.roadCurveAt(lookZ)
        val lookY = simulation.roadHeightAt(lookZ) + 1.15f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val sirenPulse = if (simulation.sirenActive) sin(simulation.sirenTimer * 20f) else 0f
        val sirenR = if (sirenPulse > 0f) 1.0f else 0.06f
        val sirenB = if (sirenPulse < 0f) 1.0f else 0.06f
        val sirenPower = if (simulation.sirenActive) {
            if (weather == WeatherType.NIGHT || weather == WeatherType.RAINY) 1.35f else 0.85f
        } else 0f

        val px = simulation.playerX + simulation.roadCurveAt(simulation.playerZ)
        val py = simulation.roadHeightAt(simulation.playerZ)
        val headlightPower = when (weather) {
            WeatherType.NIGHT -> 1.05f
            WeatherType.RAINY -> 0.72f
            WeatherType.SUNSET -> 0.46f
            WeatherType.DAY -> 0.16f
        }

        // 0. Painterly textured sky dome backdrop (no fog, depth write off)
        drawSkyDome(camX, simulation.roadHeightAt(simulation.playerZ) * 0.55f, simulation.playerZ)

        // 1. Textured asphalt road ribbon + shoulders + guardrails + cat's-eye studs
        drawRoadRibbon(
            fogR, fogG, fogB, fogDensity,
            px, py + 1.5f, simulation.playerZ,
            sirenR * sirenPower, 0.08f * sirenPower, sirenB * sirenPower,
            headlightPower,
        )

        // 2. Solid 3D environment props, landmarks, traffic & police cars
        GLES20.glUseProgram(colorProgram)
        setColorFrameUniforms(fogR, fogG, fogB, fogDensity, px, py + 1.5f, sirenR, sirenB, sirenPower, headlightPower)

        drawEnvironmentProps(fogR, fogG, fogB, fogDensity)

        for (obs in simulation.obstacles) {
            val dz = obs.z - simulation.playerZ
            if (dz in -12f..230f) {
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

        for (car in simulation.trafficCars) {
            val dz = car.z - simulation.playerZ
            if (dz in -14f..230f) {
                val mesh = trafficMeshes[car.type] ?: continue
                val wx = car.laneX + simulation.roadCurveAt(car.z)
                val wy = simulation.roadHeightAt(car.z)
                val yaw = simulation.roadYawDegAt(car.z)
                val pitch = -simulation.roadSlopeDegAt(car.z)
                drawMesh(mesh, wx, wy, car.z, 0f, yaw, pitch)
            }
        }

        val suspectDz = simulation.suspectZ - simulation.playerZ
        val sx = simulation.suspectX + simulation.roadCurveAt(simulation.suspectZ)
        val sy = simulation.roadHeightAt(simulation.suspectZ)
        val sYaw = simulation.roadYawDegAt(simulation.suspectZ)
        val sPitch = -simulation.roadSlopeDegAt(simulation.suspectZ)
        if (suspectDz in -15f..280f) {
            drawMesh(suspectMesh, sx, sy, simulation.suspectZ, simulation.suspectWobble, sYaw, sPitch)
            val bob = sin(simulation.sirenTimer * 6f) * 0.25f
            drawMesh(targetMarkerMesh, sx, sy + 2.85f + bob, simulation.suspectZ, 0f, simulation.sirenTimer * 95f, 0f)
        }

        val pYaw = simulation.roadYawDegAt(simulation.playerZ) + simulation.playerSteerAngle * 42f
        val pPitch = -simulation.roadSlopeDegAt(simulation.playerZ)
        drawMesh(playerMesh, px, py, simulation.playerZ, simulation.playerRoll, pYaw, pPitch)

        // 3. Soft alpha-blended shadows + additive siren/headlight/fire ground glow pools
        drawGroundEffects(
            px = px, py = py, pz = simulation.playerZ, pYaw = pYaw, pPitch = pPitch,
            sx = sx, sy = sy, sz = simulation.suspectZ, sYaw = sYaw, sPitch = sPitch,
            suspectVisible = suspectDz in -15f..280f,
            sirenR = sirenR, sirenB = sirenB, sirenPower = sirenPower,
            headlightPower = headlightPower,
        )

        // 4. Sparks, Nitro Flames, Suspect Fire/Smoke & Rain Particles
        GLES20.glUseProgram(colorProgram)
        setColorFrameUniforms(fogR, fogG, fogB, fogDensity, px, py + 1.5f, sirenR, sirenB, sirenPower, headlightPower)
        drawParticles()
    }

    private fun drawSkyDome(camX: Float, baseY: Float, playerZ: Float) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glUseProgram(texProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, baseY, playerZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(tMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(tTintLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(tAlphaLoc, 1f)
        GLES20.glUniform1f(tFogDensityLoc, 0f)
        GLES20.glUniform3f(tSirenColorLoc, 0f, 0f, 0f)
        GLES20.glUniform1f(tHeadlightPowerLoc, 0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, skyTexId)
        GLES20.glUniform1i(tTexLoc, 0)

        drawTexturedBuffer(skyQuadBuffer, 6)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawGroundEffects(
        px: Float, py: Float, pz: Float, pYaw: Float, pPitch: Float,
        sx: Float, sy: Float, sz: Float, sYaw: Float, sPitch: Float,
        suspectVisible: Boolean,
        sirenR: Float, sirenB: Float, sirenPower: Float,
        headlightPower: Float,
    ) {
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(texProgram)
        GLES20.glUniform1f(tFogDensityLoc, 0f)
        GLES20.glUniform3f(tSirenColorLoc, 0f, 0f, 0f)
        GLES20.glUniform1f(tHeadlightPowerLoc, 0f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(tTexLoc, 0)

        // Pass A: Soft elliptical ground shadows (standard alpha blend)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowTexId)
        GLES20.glUniform3f(tTintLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(tAlphaLoc, 0.88f)

        for (car in simulation.trafficCars) {
            val dz = car.z - simulation.playerZ
            if (dz in -14f..220f) {
                val wx = car.laneX + simulation.roadCurveAt(car.z)
                val wy = simulation.roadHeightAt(car.z) + 0.04f
                val yaw = simulation.roadYawDegAt(car.z)
                val pitch = -simulation.roadSlopeDegAt(car.z)
                drawGroundSprite(wx, wy, car.z, yaw, pitch, 2.35f * car.type.widthScale, 5.1f * car.type.lengthScale)
            }
        }
        if (suspectVisible) {
            drawGroundSprite(sx, sy + 0.04f, sz, sYaw, sPitch, 2.5f, 5.3f)
        }
        drawGroundSprite(px, py + 0.04f, pz, pYaw, pPitch, 2.65f, 5.5f)

        // Pass B: Additive light pools on asphalt (siren flashes, headlights, nitro & fire glow)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, glowTexId)

        // Police siren light pool sweeping across road surface
        if (sirenPower > 0.05f) {
            val poolAlpha = if (weather == WeatherType.NIGHT || weather == WeatherType.RAINY) 0.56f else 0.34f
            GLES20.glUniform3f(tTintLoc, sirenR, 0.14f, sirenB)
            GLES20.glUniform1f(tAlphaLoc, poolAlpha)
            drawGroundSprite(px, py + 0.06f, pz, pYaw, pPitch, 8.8f, 9.6f)
        }

        // Dual headlight cone pools ahead of police car
        if (headlightPower > 0.2f) {
            val beamAlpha = (headlightPower * 0.44f).coerceAtMost(0.55f)
            GLES20.glUniform3f(tTintLoc, 1.0f, 0.94f, 0.72f)
            GLES20.glUniform1f(tAlphaLoc, beamAlpha)
            drawGroundSprite(px, py + 0.05f, pz + 7.2f, pYaw, pPitch, 5.2f, 13.5f)
            if (suspectVisible) {
                GLES20.glUniform1f(tAlphaLoc, beamAlpha * 0.7f)
                drawGroundSprite(sx, sy + 0.05f, sz + 6.4f, sYaw, sPitch, 4.4f, 11.2f)
            }
        }

        // Nitro blue-cyan exhaust ground flare
        if (simulation.nitroPressed && simulation.nitroCharge > 0.05f) {
            GLES20.glUniform3f(tTintLoc, 0.20f, 0.78f, 1.0f)
            GLES20.glUniform1f(tAlphaLoc, 0.62f)
            drawGroundSprite(px, py + 0.06f, pz - 2.6f, pYaw, pPitch, 2.8f, 4.2f)
        }

        // Suspect rear fire glow on asphalt when burning
        val hpFrac = simulation.suspectHp / simulation.effectiveSuspectMaxHp
        if (suspectVisible && hpFrac < 0.65f) {
            val flicker = 0.75f + sin(simulation.sirenTimer * 42f) * 0.25f
            GLES20.glUniform3f(tTintLoc, 1.0f, 0.42f, 0.08f)
            GLES20.glUniform1f(tAlphaLoc, (0.45f + (0.65f - hpFrac) * 0.55f) * flicker)
            drawGroundSprite(sx, sy + 0.06f, sz - 2.1f, sYaw, sPitch, 3.8f, 4.6f)
        }

        GLES20.glDisable(GLES20.GL_BLEND)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawGroundSprite(x: Float, y: Float, z: Float, yawDeg: Float, pitchDeg: Float, scaleX: Float, scaleZ: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, scaleX, 1f, scaleZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModelLoc, 1, false, modelMatrix, 0)
        drawTexturedBuffer(unitGroundQuadBuffer, 6)
    }

    private fun setColorFrameUniforms(
        fogR: Float, fogG: Float, fogB: Float, fogDensity: Float,
        sirenX: Float, sirenY: Float, sirenR: Float, sirenB: Float, sirenPower: Float,
        headlightPower: Float,
    ) {
        GLES20.glUniform3f(cFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(cFogDensityLoc, fogDensity)
        val ambient = when (weather) {
            WeatherType.NIGHT -> 0.34f
            WeatherType.RAINY -> 0.52f
            WeatherType.SUNSET -> 0.68f
            WeatherType.DAY -> 0.78f
        }
        GLES20.glUniform1f(cAmbientLoc, ambient)
        // Hemisphere sky & ground bounce tint for richer sculpted vehicle shading
        when (weather) {
            WeatherType.SUNSET -> {
                GLES20.glUniform3f(cSkyTintLoc, 1.0f, 0.72f, 0.52f)
                GLES20.glUniform3f(cGroundTintLoc, 0.42f, 0.24f, 0.22f)
            }
            WeatherType.NIGHT -> {
                GLES20.glUniform3f(cSkyTintLoc, 0.42f, 0.58f, 0.88f)
                GLES20.glUniform3f(cGroundTintLoc, 0.14f, 0.16f, 0.24f)
            }
            WeatherType.RAINY -> {
                GLES20.glUniform3f(cSkyTintLoc, 0.72f, 0.80f, 0.90f)
                GLES20.glUniform3f(cGroundTintLoc, 0.28f, 0.32f, 0.38f)
            }
            WeatherType.DAY -> {
                GLES20.glUniform3f(cSkyTintLoc, 0.82f, 0.92f, 1.0f)
                GLES20.glUniform3f(cGroundTintLoc, 0.48f, 0.44f, 0.38f)
            }
        }
        GLES20.glUniform3f(cSirenPosLoc, sirenX, sirenY, simulation.playerZ)
        GLES20.glUniform3f(cSirenColorLoc, sirenR * sirenPower, 0.09f * sirenPower, sirenB * sirenPower)
        GLES20.glUniform3f(cCamPosLoc, sirenX, sirenY + 2.0f, simulation.playerZ - 7.8f)
        GLES20.glUniform3f(cHeadlightPosLoc, sirenX, sirenY - 0.9f, simulation.playerZ + 12f)
        GLES20.glUniform1f(cHeadlightPowerLoc, headlightPower)
        GLES20.glUniform1f(cWetShininessLoc, if (weather == WeatherType.RAINY) 0.95f else 0.58f)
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

    private fun drawRoadRibbon(
        fogR: Float, fogG: Float, fogB: Float, fogDensity: Float,
        sirenX: Float, sirenY: Float, sirenZ: Float,
        sr: Float, sg: Float, sb: Float,
        headlightPower: Float,
    ) {
        val baseZ = ((simulation.playerZ - 12f) / segLength).toInt() * segLength
        var cIdx = 0
        var tIdx = 0

        val shoulderBase = env.shoulderTintHex
        val shr = ((shoulderBase shr 16) and 0xFF) / 255f
        val shg = ((shoulderBase shr 8) and 0xFF) / 255f
        val shb = (shoulderBase and 0xFF) / 255f

        val roadHalfW = 5.8f
        val uvScaleZ = 12f

        for (i in 0 until roadSegCount) {
            val z0 = baseZ + i * segLength
            val z1 = z0 + segLength
            val c0 = simulation.roadCurveAt(z0)
            val c1 = simulation.roadCurveAt(z1)
            val y0 = simulation.roadHeightAt(z0)
            val y1 = simulation.roadHeightAt(z1)
            val segIndex = (z0 / segLength).toInt()
            val alt = (segIndex and 1) == 0
            val shade = if (alt) 1.0f else 0.90f

            // Textured asphalt quad (seamless scrolling UVs with lane lines, tire tracks, double gold center & curbs)
            val v0 = z0 / uvScaleZ
            val v1 = z1 / uvScaleZ
            tIdx = putTexQuad(
                roadTexFloats, tIdx,
                c0 - roadHalfW, y0, z0, 0f, v0,
                c0 + roadHalfW, y0, z0, 1f, v0,
                c1 + roadHalfW, y1, z1, 1f, v1,
                c1 - roadHalfW, y1, z1, 0f, v1,
            )

            // Wide terrain shoulders
            cIdx = putQuadN(roadColorFloats, cIdx, c0 - 48f, y0 - 0.16f, z0, c0 - roadHalfW, y0, z0, c1 - roadHalfW, y1, z1, c1 - 48f, y1 - 0.16f, z1, 0f, 1f, 0f, shr * shade, shg * shade, shb * shade)
            cIdx = putQuadN(roadColorFloats, cIdx, c0 + roadHalfW, y0, z0, c0 + 48f, y0 - 0.16f, z0, c1 + 48f, y1 - 0.16f, z1, c1 + roadHalfW, y1, z1, 0f, 1f, 0f, shr * shade, shg * shade, shb * shade)

            // Continuous steel guardrail beams with proper inward normals
            val gr = if (alt) 0.72f else 0.62f
            cIdx = putQuadN(roadColorFloats, cIdx, c0 - 5.95f, y0 + 0.44f, z0, c0 - 5.95f, y0 + 0.74f, z0, c1 - 5.95f, y1 + 0.74f, z1, c1 - 5.95f, y1 + 0.44f, z1, 1f, 0f, 0f, gr, gr + 0.04f, gr + 0.09f)
            cIdx = putQuadN(roadColorFloats, cIdx, c0 + 5.95f, y0 + 0.74f, z0, c0 + 5.95f, y0 + 0.44f, z0, c1 + 5.95f, y1 + 0.44f, z1, c1 + 5.95f, y1 + 0.74f, z1, -1f, 0f, 0f, gr, gr + 0.04f, gr + 0.09f)
            // Guardrail top caps for crisp metallic rim highlights
            cIdx = putQuadN(roadColorFloats, cIdx, c0 - 6.08f, y0 + 0.74f, z0, c0 - 5.92f, y0 + 0.74f, z0, c1 - 5.92f, y1 + 0.74f, z1, c1 - 6.08f, y1 + 0.74f, z1, 0f, 1f, 0f, 0.85f, 0.88f, 0.94f)
            cIdx = putQuadN(roadColorFloats, cIdx, c0 + 5.92f, y0 + 0.74f, z0, c0 + 6.08f, y0 + 0.74f, z0, c1 + 6.08f, y1 + 0.74f, z1, c1 + 5.92f, y1 + 0.74f, z1, 0f, 1f, 0f, 0.85f, 0.88f, 0.94f)

            // Glowing road cat's-eye studs ("چشم‌گربه‌ای")
            if ((segIndex and 3) == 0) {
                val zMid = z0 + 0.36f
                cIdx = putQuadN(roadColorFloats, cIdx, c0 - 5.3f, y0 + 0.03f, z0, c0 - 5.05f, y0 + 0.03f, z0, c0 - 5.05f, y0 + 0.03f, zMid, c0 - 5.3f, y0 + 0.03f, zMid, 0f, 1f, 0f, 1.30f, 0.25f, 0.16f)
                cIdx = putQuadN(roadColorFloats, cIdx, c0 + 5.05f, y0 + 0.03f, z0, c0 + 5.3f, y0 + 0.03f, z0, c0 + 5.3f, y0 + 0.03f, zMid, c0 + 5.05f, y0 + 0.03f, zMid, 0f, 1f, 0f, 1.30f, 0.88f, 0.16f)
            }
        }

        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Draw textured asphalt highway ribbon
        roadTexBuffer.clear()
        roadTexBuffer.put(roadTexFloats, 0, tIdx)
        roadTexBuffer.position(0)
        GLES20.glUseProgram(texProgram)
        GLES20.glUniformMatrix4fv(tMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModelLoc, 1, false, identityMatrix, 0)
        GLES20.glUniform3f(tTintLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(tAlphaLoc, 1f)
        GLES20.glUniform3f(tFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(tFogDensityLoc, fogDensity)
        GLES20.glUniform3f(tSirenPosLoc, sirenX, sirenY, sirenZ)
        GLES20.glUniform3f(tSirenColorLoc, sr, sg, sb)
        GLES20.glUniform3f(tHeadlightPosLoc, sirenX, sirenY - 0.8f, sirenZ + 12f)
        GLES20.glUniform1f(tHeadlightPowerLoc, headlightPower)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, roadTexId)
        GLES20.glUniform1i(tTexLoc, 0)
        drawTexturedBuffer(roadTexBuffer, tIdx / 5)

        // Draw terrain shoulders, guardrails & cat's-eye studs
        val colorVertCount = cIdx / ColorMesh.FLOATS_PER_VERTEX
        roadColorBuffer.clear()
        roadColorBuffer.put(roadColorFloats, 0, cIdx)
        roadColorBuffer.position(0)
        GLES20.glUseProgram(colorProgram)
        setColorFrameUniforms(fogR, fogG, fogB, fogDensity, sirenX, sirenY, sr, sb, if (simulation.sirenActive) 1f else 0f, headlightPower)
        GLES20.glUniformMatrix4fv(cMvpLoc, 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(cModelLoc, 1, false, identityMatrix, 0)
        bindAndDrawColorBuffer(roadColorBuffer, colorVertCount)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawEnvironmentProps(fogR: Float, fogG: Float, fogB: Float, fogDensity: Float) {
        val step = 28f
        val startZ = ((simulation.playerZ - 10f) / step).toInt() * step
        val endZ = simulation.playerZ + 225f
        var z = startZ
        while (z < endZ) {
            val idx = (z / step).toInt()
            val c = simulation.roadCurveAt(z)
            val y = simulation.roadHeightAt(z)
            val yaw = simulation.roadYawDegAt(z)

            drawMesh(lampMesh, c + 6.3f, y, z, 0f, yaw, 0f)
            drawMesh(lampMesh, c - 6.3f, y, z, 0f, yaw + 180f, 0f)
            drawMesh(guardrailPostMesh, c + 5.95f, y, z + 14f, 0f, 0f, 0f)
            drawMesh(guardrailPostMesh, c - 5.95f, y, z + 14f, 0f, 0f, 0f)

            if (quality != GraphicsQuality.LOW || (idx % 2 == 0)) {
                val propRight = envPropMeshes[(idx.and(0x7FFF)) % envPropMeshes.size]
                val propLeft = envPropMeshes[((idx + 2).and(0x7FFF)) % envPropMeshes.size]
                drawMesh(propRight, c + 12.5f, y, z + 5f, 0f, yaw + 180f, 0f)
                drawMesh(propLeft, c - 12.5f, y, z + 13f, 0f, yaw, 0f)

                if (idx % 4 == 0) {
                    val side = if ((idx / 4) % 2 == 0) 1f else -1f
                    drawMesh(landmarkMesh, c + side * 24f, y - 0.5f, z + 18f, 0f, 0f, 0f)
                }

                if (idx % 3 == 0 && env != EnvironmentType.ISFAHAN_BOULEVARD) {
                    val side = if (idx % 2 == 0) -1f else 1f
                    drawMesh(ridgeMesh, c + side * 36f, y - 2.0f, z + 20f, 0f, 0f, 0f)
                }
            }

            if (idx > 0 && idx % 5 == 0) {
                val toll = tollBoothMesh
                if (toll != null && idx % 10 == 0) {
                    drawMesh(toll, c, y, z, 0f, yaw, 0f)
                } else {
                    drawMesh(gantryFrameMesh, c, y, z, 0f, yaw, 0f)
                    if (signTextureIds.isNotEmpty()) {
                        val texId = signTextureIds[((idx / 5).and(0x7FFF)) % signTextureIds.size]
                        drawSignQuad(c, y, z - 0.16f, yaw, texId, fogR, fogG, fogB, fogDensity)
                        GLES20.glUseProgram(colorProgram)
                    }
                }
            }
            z += step
        }
    }

    private fun drawSignQuad(
        x: Float, y: Float, z: Float, yawDeg: Float, texId: Int,
        fogR: Float, fogG: Float, fogB: Float, fogDensity: Float,
    ) {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(texProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(tMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(tModelLoc, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(tTintLoc, 1f, 1f, 1f)
        GLES20.glUniform1f(tAlphaLoc, 1f)
        GLES20.glUniform3f(tFogColorLoc, fogR, fogG, fogB)
        GLES20.glUniform1f(tFogDensityLoc, fogDensity)
        GLES20.glUniform3f(tSirenColorLoc, 0f, 0f, 0f)
        GLES20.glUniform1f(tHeadlightPowerLoc, 0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(tTexLoc, 0)

        drawTexturedBuffer(signQuadBuffer, 6)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawParticles() {
        var idx = 0
        for (s in simulation.sparks) {
            if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
            val sx = s.x + simulation.roadCurveAt(s.z)
            val sy = s.y + simulation.roadHeightAt(s.z)
            val size = if (s.isFlame) 0.34f else if (s.isSmoke) 0.44f else 0.16f
            val r = if (s.isSmoke) 0.28f else 1.25f
            val g = if (s.isSmoke) 0.29f else if (s.isFlame) 0.48f else 0.92f
            val b = if (s.isSmoke) 0.32f else if (s.isFlame) 0.10f else 0.24f
            idx = putQuadN(
                particleFloats, idx,
                sx - size, sy - size, s.z, sx + size, sy - size, s.z,
                sx + size, sy + size, s.z, sx - size, sy + size, s.z,
                0f, 1f, 0f, r, g, b,
            )
        }

        if (weather == WeatherType.RAINY && quality != GraphicsQuality.LOW) {
            val dropCount = if (quality == GraphicsQuality.HIGH) 90 else 42
            for (d in 0 until dropCount) {
                if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
                val rz = simulation.playerZ + rainRng.nextFloat() * 40f
                val rx = simulation.playerX + (rainRng.nextFloat() - 0.5f) * 19f + simulation.roadCurveAt(rz)
                val ry = simulation.roadHeightAt(rz) + rainRng.nextFloat() * 9.5f
                idx = putQuadN(
                    particleFloats, idx,
                    rx - 0.02f, ry, rz, rx + 0.02f, ry, rz,
                    rx + 0.10f, ry + 0.92f, rz, rx + 0.06f, ry + 0.92f, rz,
                    0f, 1f, 0f, 0.78f, 0.88f, 1.0f,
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

    private fun drawTexturedBuffer(buf: FloatBuffer, vertexCount: Int) {
        buf.position(0)
        GLES20.glEnableVertexAttribArray(tPosLoc)
        GLES20.glVertexAttribPointer(tPosLoc, 3, GLES20.GL_FLOAT, false, 20, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(tUvLoc)
        GLES20.glVertexAttribPointer(tUvLoc, 2, GLES20.GL_FLOAT, false, 20, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(tPosLoc)
        GLES20.glDisableVertexAttribArray(tUvLoc)
    }

    private fun putQuadN(
        arr: FloatArray,
        start: Int,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ): Int {
        var i = start
        i = putV(arr, i, x1, y1, z1, nx, ny, nz, r, g, b)
        i = putV(arr, i, x3, y3, z3, nx, ny, nz, r, g, b)
        i = putV(arr, i, x2, y2, z2, nx, ny, nz, r, g, b)
        i = putV(arr, i, x1, y1, z1, nx, ny, nz, r, g, b)
        i = putV(arr, i, x4, y4, z4, nx, ny, nz, r, g, b)
        i = putV(arr, i, x3, y3, z3, nx, ny, nz, r, g, b)
        return i
    }

    private fun putV(
        arr: FloatArray,
        start: Int,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ): Int {
        arr[start] = x
        arr[start + 1] = y
        arr[start + 2] = z
        arr[start + 3] = nx
        arr[start + 4] = ny
        arr[start + 5] = nz
        arr[start + 6] = r
        arr[start + 7] = g
        arr[start + 8] = b
        return start + 9
    }

    private fun putTexQuad(
        arr: FloatArray,
        start: Int,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        x4: Float, y4: Float, z4: Float, u4: Float, v4: Float,
    ): Int {
        var i = start
        i = putTV(arr, i, x1, y1, z1, u1, v1)
        i = putTV(arr, i, x3, y3, z3, u3, v3)
        i = putTV(arr, i, x2, y2, z2, u2, v2)
        i = putTV(arr, i, x1, y1, z1, u1, v1)
        i = putTV(arr, i, x4, y4, z4, u4, v4)
        i = putTV(arr, i, x3, y3, z3, u3, v3)
        return i
    }

    private fun putTV(arr: FloatArray, start: Int, x: Float, y: Float, z: Float, u: Float, v: Float): Int {
        arr[start] = x
        arr[start + 1] = y
        arr[start + 2] = z
        arr[start + 3] = u
        arr[start + 4] = v
        return start + 5
    }

    private fun makeDirectFloatBuffer(arr: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
            put(arr)
            position(0)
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
            uniform vec3 uSkyTint;
            uniform vec3 uGroundTint;
            varying vec3 vColor;
            varying vec3 vNorm;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNorm);
                vec3 sunDir = normalize(vec3(0.45, 0.85, 0.30));
                float diff = max(dot(n, sunDir), 0.0) * 0.56;
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambientColor = mix(uGroundTint, uSkyTint, hemi) * uAmbient;

                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 halfDir = normalize(sunDir + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 30.0) * uWetShininess;
                float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0) * 0.22;

                float distToSiren = length(vWorldPos - uSirenPos);
                float sirenGlow = 1.0 / (1.0 + 0.011 * distToSiren * distToSiren);

                float distToBeam = length(vWorldPos - uHeadlightPos);
                float beamGlow = uHeadlightPower / (1.0 + 0.006 * distToBeam * distToBeam);

                vec3 lit = vColor * (ambientColor + vec3(diff))
                    + uSkyTint * rim * uAmbient
                    + vec3(spec)
                    + vec3(1.0, 0.95, 0.82) * beamGlow * 0.45
                    + uSirenColor * sirenGlow * 0.62;
                float fogFactor = clamp(exp(-pow(vDepth * uFogDensity, 1.55)), 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, lit, fogFactor);
                gl_FragColor = vec4(finalRgb, 1.0);
            }
        """

        private const val TEX_VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vUv = aUv;
                vec4 clipPos = uMvp * vec4(aPos, 1.0);
                vDepth = clipPos.w;
                gl_Position = clipPos;
            }
        """

        private const val TEX_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uTint;
            uniform float uAlpha;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uSirenPos;
            uniform vec3 uSirenColor;
            uniform vec3 uHeadlightPos;
            uniform float uHeadlightPower;
            varying vec2 vUv;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec4 tex = texture2D(uTex, vUv);
                vec3 col = tex.rgb * uTint;
                if (uFogDensity > 0.0001) {
                    float distToSiren = length(vWorldPos - uSirenPos);
                    float sirenGlow = 1.0 / (1.0 + 0.015 * distToSiren * distToSiren);
                    float distToBeam = length(vWorldPos - uHeadlightPos);
                    float beamGlow = uHeadlightPower / (1.0 + 0.008 * distToBeam * distToBeam);
                    col += uSirenColor * sirenGlow * 0.45 + vec3(1.0, 0.94, 0.78) * beamGlow * 0.36;
                    float fogFactor = clamp(exp(-pow(vDepth * uFogDensity, 1.55)), 0.0, 1.0);
                    col = mix(uFogColor, col, fogFactor);
                }
                gl_FragColor = vec4(col, tex.a * uAlpha);
            }
        """
    }
}
