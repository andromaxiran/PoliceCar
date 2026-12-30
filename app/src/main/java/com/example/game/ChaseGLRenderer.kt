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
    private var signTextureId = 0

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    // Pre-built 3D meshes
    private lateinit var playerMesh: ColorMesh
    private lateinit var suspectMesh: ColorMesh
    private lateinit var trafficMeshes: Map<CivilianCarType, ColorMesh>
    private lateinit var lampMesh: ColorMesh
    private lateinit var propMesh: ColorMesh
    private lateinit var ridgeMesh: ColorMesh
    private lateinit var guardrailPostMesh: ColorMesh
    private lateinit var gantryFrameMesh: ColorMesh
    private lateinit var targetMarkerMesh: ColorMesh

    // Dynamic road & particle buffers (reused per frame to avoid allocations)
    private val roadSegCount = when (quality) {
        GraphicsQuality.LOW -> 44
        GraphicsQuality.MEDIUM -> 64
        GraphicsQuality.HIGH -> 84
    }
    private val segLength = 3.2f
    private val maxQuadsPerSegment = 8
    private val roadBuffer: FloatBuffer = ByteBuffer.allocateDirect(roadSegCount * maxQuadsPerSegment * 6 * ColorMesh.STRIDE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val roadFloats = FloatArray(roadSegCount * maxQuadsPerSegment * 6 * ColorMesh.FLOATS_PER_VERTEX)

    private val particleBuffer: FloatBuffer = ByteBuffer.allocateDirect(400 * 6 * ColorMesh.STRIDE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private val particleFloats = FloatArray(400 * 6 * ColorMesh.FLOATS_PER_VERTEX)

    private val signQuadBuffer: FloatBuffer = run {
        // x, y, z, u, v (6 verts; +X is screen-left when facing +Z so u=0 at +4.6 and u=1 at -4.6)
        val arr = floatArrayOf(
            -4.6f, 5.2f, 0f, 1f, 1f,
            4.6f, 5.2f, 0f, 0f, 1f,
            4.6f, 7.6f, 0f, 0f, 0f,
            -4.6f, 5.2f, 0f, 1f, 1f,
            4.6f, 7.6f, 0f, 0f, 0f,
            -4.6f, 7.6f, 0f, 1f, 0f,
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
        signTextureId = PersianSignTexture.createHighwaySignTexture(context, env.highwaySignText)

        val vId = simulation.playerVehicle.def.id
        playerMesh = MeshFactory.buildPoliceCarMesh(
            vehicleId = vId,
            bodyHex = simulation.bodyColorHex,
            stripeHex = simulation.stripeColorHex,
            hasSpoiler = vId != "samand_saaegheh" && vId != "benz_elegance_police",
            isSupercar = vId == "raad_kavir_gt" || vId == "simorgh_phantom_x",
        )
        val m = simulation.mission
        suspectMesh = MeshFactory.buildCivilianOrCriminalMesh(
            colorHex = m.criminalCarColorHex,
            lengthScale = m.criminalCarType.lengthScale,
            widthScale = m.criminalCarType.widthScale,
            heightScale = m.criminalCarType.heightScale,
            isTruck = m.criminalCarType == CivilianCarType.CARGO_TRUCK,
            isSporty = m.criminalCarType == CivilianCarType.DENA || m.criminalCarType == CivilianCarType.PEUGEOT_PARS,
        )
        trafficMeshes = mapOf(
            CivilianCarType.PEYKAN to MeshFactory.buildCivilianOrCriminalMesh(0xFFF2F2F2.toInt(), 0.96f, 0.92f, 0.95f, false, false),
            CivilianCarType.PRIDE to MeshFactory.buildCivilianOrCriminalMesh(0xFFE0E5EC.toInt(), 0.88f, 0.86f, 0.90f, false, false),
            CivilianCarType.SAMAND to MeshFactory.buildCivilianOrCriminalMesh(0xFFFFCA28.toInt(), 1.04f, 0.98f, 0.98f, false, false),
            CivilianCarType.PEUGEOT_405 to MeshFactory.buildCivilianOrCriminalMesh(0xFF90A4AE.toInt(), 1.00f, 0.96f, 0.94f, false, false),
            CivilianCarType.PEUGEOT_PARS to MeshFactory.buildCivilianOrCriminalMesh(0xFF263238.toInt(), 1.03f, 0.98f, 0.95f, false, true),
            CivilianCarType.DENA to MeshFactory.buildCivilianOrCriminalMesh(0xFFD32F2F.toInt(), 1.06f, 1.00f, 0.93f, false, true),
            CivilianCarType.CARGO_TRUCK to MeshFactory.buildCivilianOrCriminalMesh(0xFFFF8F00.toInt(), 1.50f, 1.15f, 1.55f, true, false),
        )
        lampMesh = MeshFactory.buildLampPostMesh()
        guardrailPostMesh = MeshFactory.buildGuardrailPostMesh()
        ridgeMesh = MeshFactory.buildMountainRidgeMesh(isDesert = env == EnvironmentType.DESERT_HIGHWAY)
        propMesh = when (env) {
            EnvironmentType.NORTH_FOREST_FOG -> MeshFactory.buildPineTreeMesh()
            EnvironmentType.DESERT_HIGHWAY -> MeshFactory.buildDesertRockMesh()
            EnvironmentType.ISFAHAN_BOULEVARD -> MeshFactory.buildCityTowerMesh(isIsfahan = true)
            else -> MeshFactory.buildCityTowerMesh(isIsfahan = false)
        }
        gantryFrameMesh = MeshFactory.buildGantryFrameMesh()
        targetMarkerMesh = MeshBuilder().apply {
            addSlopedBox(0f, 0f, 0f, 0.1f, 0.95f, 0.85f, 0.1f, 0.55f, 1.0f, 0.18f, 0.25f)
        }.build()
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

        // Sky & Fog setup
        val (skyR, skyG, skyB, fogDensity) = when (weather) {
            WeatherType.DAY -> if (env == EnvironmentType.NORTH_FOREST_FOG) {
                floatArrayOf(0.56f, 0.67f, 0.72f, 0.0095f)
            } else {
                floatArrayOf(0.32f, 0.62f, 0.92f, 0.0042f)
            }
            WeatherType.SUNSET -> floatArrayOf(0.76f, 0.34f, 0.24f, 0.0052f)
            WeatherType.NIGHT -> floatArrayOf(0.03f, 0.05f, 0.12f, 0.0075f)
            WeatherType.RAINY -> floatArrayOf(0.18f, 0.22f, 0.29f, 0.0098f)
        }
        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Dynamic Chase Camera + Nitro FOV + Collision Shake
        val nitroZoom = if (simulation.nitroPressed && simulation.nitroCharge > 0.05f) 11f else 0f
        val fov = 56f + (simulation.playerSpeedMs * 0.18f).coerceAtMost(14f) + nitroZoom
        Matrix.perspectiveM(projMatrix, 0, fov, viewportAspect, 0.5f, 340f)

        val camZ = simulation.playerZ - 7.8f
        val shakeX = if (simulation.cameraShake > 0.01f) (sin(simulation.sirenTimer * 65f) * simulation.cameraShake * 0.42f) else 0f
        val shakeY = if (simulation.cameraShake > 0.01f) (cos(simulation.sirenTimer * 52f) * simulation.cameraShake * 0.28f) else 0f
        val camX = simulation.playerX * 0.72f + simulation.roadCurveAt(camZ) + shakeX
        val camY = simulation.roadHeightAt(camZ) + 3.25f + shakeY

        val lookZ = simulation.playerZ + 22f
        val lookX = simulation.playerX * 0.45f + simulation.roadCurveAt(lookZ)
        val lookY = simulation.roadHeightAt(lookZ) + 1.15f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Siren red/blue light pulse
        val sirenPulse = if (simulation.sirenActive) sin(simulation.sirenTimer * 18f) else 0f
        val sirenR = if (sirenPulse > 0f) 1.0f else 0.05f
        val sirenB = if (sirenPulse < 0f) 1.0f else 0.05f
        val sirenPower = if (simulation.sirenActive) (if (weather == WeatherType.NIGHT || weather == WeatherType.RAINY) 1.1f else 0.55f) else 0f

        GLES20.glUseProgram(colorProgram)
        setFrameUniforms(skyR, skyG, skyB, fogDensity, sirenR, sirenB, sirenPower)

        // 1. Road Ribbon
        drawRoadRibbon()

        // 2. Roadside Props, Lamp Posts & Overhead Gantries
        drawEnvironmentProps()

        // 3. Civilian Traffic
        for (car in simulation.trafficCars) {
            val dz = car.z - simulation.playerZ
            if (dz in -14f..220f) {
                val mesh = trafficMeshes[car.type] ?: continue
                val wx = car.laneX + simulation.roadCurveAt(car.z)
                val wy = simulation.roadHeightAt(car.z)
                drawMesh(mesh, wx, wy, car.z, 0f, 0f)
            }
        }

        // 4. Criminal Target Car + Floating Target Arrow
        val suspectDz = simulation.suspectZ - simulation.playerZ
        if (suspectDz in -15f..250f) {
            val sx = simulation.suspectX + simulation.roadCurveAt(simulation.suspectZ)
            val sy = simulation.roadHeightAt(simulation.suspectZ)
            drawMesh(suspectMesh, sx, sy, simulation.suspectZ, simulation.suspectWobble, 0f)

            val bob = sin(simulation.sirenTimer * 6f) * 0.25f
            drawMesh(targetMarkerMesh, sx, sy + 2.65f + bob, simulation.suspectZ, 0f, simulation.sirenTimer * 90f)
        }

        // 5. Player Police Car
        val px = simulation.playerX + simulation.roadCurveAt(simulation.playerZ)
        val py = simulation.roadHeightAt(simulation.playerZ)
        drawMesh(playerMesh, px, py, simulation.playerZ, simulation.playerRoll, simulation.playerSteerAngle * 42f)

        // 6. Sparks, Nitro Flames & Rain Particles
        drawParticles()
    }

    private fun setFrameUniforms(
        fogR: Float, fogG: Float, fogB: Float, fogDensity: Float,
        sirenR: Float, sirenB: Float, sirenPower: Float,
    ) {
        GLES20.glUniform3f(GLES20.glGetUniformLocation(colorProgram, "uFogColor"), fogR, fogG, fogB)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(colorProgram, "uFogDensity"), fogDensity)
        val ambient = when (weather) {
            WeatherType.NIGHT -> 0.34f
            WeatherType.RAINY -> 0.55f
            WeatherType.SUNSET -> 0.72f
            WeatherType.DAY -> 0.84f
        }
        GLES20.glUniform1f(GLES20.glGetUniformLocation(colorProgram, "uAmbient"), ambient)
        val px = simulation.playerX + simulation.roadCurveAt(simulation.playerZ)
        val py = simulation.roadHeightAt(simulation.playerZ) + 1.5f
        GLES20.glUniform3f(GLES20.glGetUniformLocation(colorProgram, "uSirenPos"), px, py, simulation.playerZ)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(colorProgram, "uSirenColor"), sirenR * sirenPower, 0.08f * sirenPower, sirenB * sirenPower)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(colorProgram, "uCamPos"), px, py + 2.0f, simulation.playerZ - 7.8f)
        val headlightPower = when (weather) {
            WeatherType.NIGHT -> 0.85f
            WeatherType.RAINY -> 0.55f
            WeatherType.SUNSET -> 0.35f
            WeatherType.DAY -> 0.12f
        }
        GLES20.glUniform3f(GLES20.glGetUniformLocation(colorProgram, "uHeadlightPos"), px, py - 0.9f, simulation.playerZ + 12f)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(colorProgram, "uHeadlightPower"), headlightPower)
    }

    private fun drawMesh(mesh: ColorMesh, x: Float, y: Float, z: Float, rollRad: Float, yawDeg: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (rollRad != 0f) Matrix.rotateM(modelMatrix, 0, Math.toDegrees(rollRad.toDouble()).toFloat(), 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uMvp"), 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uModel"), 1, false, modelMatrix, 0)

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
            val shade = if (alt) 1.0f else 0.92f

            // Main asphalt
            idx = putQuad(
                roadFloats, idx,
                c0 - 5.4f, y0, z0,
                c0 + 5.4f, y0, z0,
                c1 + 5.4f, y1, z1,
                c1 - 5.4f, y1, z1,
                ar * shade, ag * shade, ab * shade,
            )

            // Left & right curbs
            val cr = if (alt) 0.95f else 0.92f
            val cg = if (alt) 0.22f else 0.85f
            val cb = if (alt) 0.22f else 0.15f
            idx = putQuad(
                roadFloats, idx,
                c0 - 5.8f, y0 + 0.02f, z0,
                c0 - 5.4f, y0 + 0.02f, z0,
                c1 - 5.4f, y1 + 0.02f, z1,
                c1 - 5.8f, y1 + 0.02f, z1,
                cr, cg, cb,
            )
            idx = putQuad(
                roadFloats, idx,
                c0 + 5.4f, y0 + 0.02f, z0,
                c0 + 5.8f, y0 + 0.02f, z0,
                c1 + 5.8f, y1 + 0.02f, z1,
                c1 + 5.4f, y1 + 0.02f, z1,
                cr, cg, cb,
            )

            // Left & right terrain shoulders
            idx = putQuad(
                roadFloats, idx,
                c0 - 38f, y0 - 0.1f, z0,
                c0 - 5.8f, y0, z0,
                c1 - 5.8f, y1, z1,
                c1 - 38f, y1 - 0.1f, z1,
                sr * shade, sg * shade, sb * shade,
            )
            idx = putQuad(
                roadFloats, idx,
                c0 + 5.8f, y0, z0,
                c0 + 38f, y0 - 0.1f, z0,
                c1 + 38f, y1 - 0.1f, z1,
                c1 + 5.8f, y1, z1,
                sr * shade, sg * shade, sb * shade,
            )

            // Dashed lane lines (only on even segments for crisp speed sensation)
            if (alt) {
                for (laneX in floatArrayOf(-2.55f, 0f, 2.55f)) {
                    val isCenter = laneX == 0f
                    val lr = if (isCenter) 1.0f else 0.94f
                    val lg = if (isCenter) 0.78f else 0.95f
                    val lb = if (isCenter) 0.15f else 0.98f
                    idx = putQuad(
                        roadFloats, idx,
                        c0 + laneX - 0.09f, y0 + 0.03f, z0,
                        c0 + laneX + 0.09f, y0 + 0.03f, z0,
                        c1 + laneX + 0.09f, y1 + 0.03f, z1,
                        c1 + laneX - 0.09f, y1 + 0.03f, z1,
                        lr, lg, lb,
                    )
                }
            }
        }

        val vertexCount = idx / ColorMesh.FLOATS_PER_VERTEX
        roadBuffer.clear()
        roadBuffer.put(roadFloats, 0, idx)
        roadBuffer.position(0)

        Matrix.setIdentityM(modelMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uMvp"), 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uModel"), 1, false, modelMatrix, 0)
        bindAndDrawColorBuffer(roadBuffer, vertexCount)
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

            // Lamp posts & highway guardrail reflectors
            drawMesh(lampMesh, c + 6.4f, y, z, 0f, 0f)
            drawMesh(lampMesh, c - 6.4f, y, z, 0f, 180f)
            drawMesh(guardrailPostMesh, c + 5.95f, y, z + 14f, 0f, 0f)
            drawMesh(guardrailPostMesh, c - 5.95f, y, z + 14f, 0f, 0f)

            // Environment landmarks + distant mountain ridges
            if (quality != GraphicsQuality.LOW || (idx % 2 == 0)) {
                val side = if (idx % 2 == 0) 1f else -1f
                drawMesh(propMesh, c + side * 14.5f, y, z + 6f, 0f, 0f)
                if (idx % 3 == 0 && env != EnvironmentType.ISFAHAN_BOULEVARD) {
                    drawMesh(ridgeMesh, c - side * 34f, y - 1.5f, z + 18f, 0f, 0f)
                }
            }

            // Persian highway gantry every 140m
            if (idx > 0 && idx % 5 == 0) {
                drawMesh(gantryFrameMesh, c, y, z, 0f, 0f)
                drawSignQuad(c, y, z - 0.16f)
                // Restore color program for subsequent meshes
                GLES20.glUseProgram(colorProgram)
            }
            z += step
        }
    }

    private fun drawSignQuad(x: Float, y: Float, z: Float) {
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(texProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(texProgram, "uMvp"), 1, false, mvpMatrix, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, signTextureId)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(texProgram, "uTex"), 0)

        val posLoc = GLES20.glGetAttribLocation(texProgram, "aPos")
        val uvLoc = GLES20.glGetAttribLocation(texProgram, "aUv")
        signQuadBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 20, signQuadBuffer)
        signQuadBuffer.position(3)
        GLES20.glEnableVertexAttribArray(uvLoc)
        GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, 20, signQuadBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(uvLoc)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawParticles() {
        var idx = 0
        for (s in simulation.sparks) {
            if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
            val sx = s.x + simulation.roadCurveAt(s.z)
            val sy = s.y + simulation.roadHeightAt(s.z)
            val size = if (s.isFlame) 0.24f else 0.14f
            val r = 1.0f
            val g = if (s.isFlame) 0.45f else 0.85f
            val b = if (s.isFlame) 0.10f else 0.25f
            idx = putQuad(
                particleFloats, idx,
                sx - size, sy - size, s.z,
                sx + size, sy - size, s.z,
                sx + size, sy + size, s.z,
                sx - size, sy + size, s.z,
                r, g, b,
            )
        }

        // Rain streaks if rainy weather
        if (weather == WeatherType.RAINY && quality != GraphicsQuality.LOW) {
            val dropCount = if (quality == GraphicsQuality.HIGH) 75 else 35
            for (d in 0 until dropCount) {
                if (idx + 6 * ColorMesh.FLOATS_PER_VERTEX >= particleFloats.size) break
                val rz = simulation.playerZ + rainRng.nextFloat() * 38f
                val rx = simulation.playerX + (rainRng.nextFloat() - 0.5f) * 18f + simulation.roadCurveAt(rz)
                val ry = simulation.roadHeightAt(rz) + rainRng.nextFloat() * 9f
                idx = putQuad(
                    particleFloats, idx,
                    rx - 0.02f, ry, rz,
                    rx + 0.02f, ry, rz,
                    rx + 0.09f, ry + 0.85f, rz,
                    rx + 0.05f, ry + 0.85f, rz,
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
        Matrix.setIdentityM(modelMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uMvp"), 1, false, vpMatrix, 0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(colorProgram, "uModel"), 1, false, modelMatrix, 0)
        bindAndDrawColorBuffer(particleBuffer, vCount)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun bindAndDrawColorBuffer(buf: FloatBuffer, vertexCount: Int) {
        val posLoc = GLES20.glGetAttribLocation(colorProgram, "aPos")
        val normLoc = GLES20.glGetAttribLocation(colorProgram, "aNorm")
        val colLoc = GLES20.glGetAttribLocation(colorProgram, "aColor")

        buf.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(normLoc)
        GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(colLoc)
        GLES20.glVertexAttribPointer(colLoc, 3, GLES20.GL_FLOAT, false, ColorMesh.STRIDE_BYTES, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(normLoc)
        GLES20.glDisableVertexAttribArray(colLoc)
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
            varying vec3 vColor;
            varying vec3 vNorm;
            varying vec3 vWorldPos;
            varying float vDepth;
            void main() {
                vec3 n = normalize(vNorm);
                vec3 sunDir = normalize(vec3(0.4, 0.85, 0.35));
                float diff = max(dot(n, sunDir), 0.0) * 0.48;
                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 halfDir = normalize(sunDir + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 28.0) * 0.38;

                float distToSiren = length(vWorldPos - uSirenPos);
                float sirenGlow = 1.0 / (1.0 + 0.015 * distToSiren * distToSiren);

                float distToBeam = length(vWorldPos - uHeadlightPos);
                float beamGlow = uHeadlightPower / (1.0 + 0.008 * distToBeam * distToBeam);

                vec3 lit = vColor * (uAmbient + diff)
                    + vec3(spec)
                    + vec3(1.0, 0.96, 0.84) * beamGlow * 0.34
                    + uSirenColor * sirenGlow * 0.48;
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
