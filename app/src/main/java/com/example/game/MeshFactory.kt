package com.example.game

import com.example.data.model.CivilianCarType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight 3D vertex mesh builder with interleaved [x, y, z, nx, ny, nz, r, g, b].
 */
class ColorMesh(val floatBuffer: FloatBuffer, val vertexCount: Int) {
    companion object {
        const val FLOATS_PER_VERTEX = 9
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(4096)

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f

        addQuad(cx - hx, cy + hy, cz - hz, cx + hx, cy + hy, cz - hz, cx + hx, cy + hy, cz + hz, cx - hx, cy + hy, cz + hz, 0f, 1f, 0f, r * 1.08f, g * 1.08f, b * 1.08f)
        addQuad(cx - hx, cy - hy, cz + hz, cx + hx, cy - hy, cz + hz, cx + hx, cy - hy, cz - hz, cx - hx, cy - hy, cz - hz, 0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f)
        addQuad(cx - hx, cy - hy, cz + hz, cx - hx, cy + hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy - hy, cz + hz, 0f, 0f, 1f, r * 0.94f, g * 0.94f, b * 0.94f)
        addQuad(cx + hx, cy - hy, cz - hz, cx + hx, cy + hy, cz - hz, cx - hx, cy + hy, cz - hz, cx - hx, cy - hy, cz - hz, 0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f)
        addQuad(cx - hx, cy - hy, cz - hz, cx - hx, cy + hy, cz - hz, cx - hx, cy + hy, cz + hz, cx - hx, cy - hy, cz + hz, -1f, 0f, 0f, r * 0.80f, g * 0.80f, b * 0.80f)
        addQuad(cx + hx, cy - hy, cz + hz, cx + hx, cy + hy, cz + hz, cx + hx, cy + hy, cz - hz, cx + hx, cy - hy, cz - hz, 1f, 0f, 0f, r * 0.84f, g * 0.84f, b * 0.84f)
    }

    fun addSlopedBox(
        cx: Float, cy: Float, cz: Float,
        sxBottom: Float, sxTop: Float, sy: Float, szBottom: Float, szTop: Float,
        r: Float, g: Float, b: Float,
    ) {
        val hxb = sxBottom * 0.5f
        val hxt = sxTop * 0.5f
        val hy = sy * 0.5f
        val hzb = szBottom * 0.5f
        val hzt = szTop * 0.5f

        addQuad(cx - hxt, cy + hy, cz - hzt, cx + hxt, cy + hy, cz - hzt, cx + hxt, cy + hy, cz + hzt, cx - hxt, cy + hy, cz + hzt, 0f, 1f, 0f, r, g, b)
        addQuad(cx - hxb, cy - hy, cz + hzb, cx - hxt, cy + hy, cz + hzt, cx + hxt, cy + hy, cz + hzt, cx + hxb, cy - hy, cz + hzb, 0f, 0.45f, 0.89f, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(cx + hxb, cy - hy, cz - hzb, cx + hxt, cy + hy, cz - hzt, cx - hxt, cy + hy, cz - hzt, cx - hxb, cy - hy, cz - hzb, 0f, 0.55f, -0.83f, r * 0.85f, g * 0.85f, b * 0.85f)
        addQuad(cx - hxb, cy - hy, cz - hzb, cx - hxt, cy + hy, cz - hzt, cx - hxt, cy + hy, cz + hzt, cx - hxb, cy - hy, cz + hzb, -0.9f, 0.3f, 0f, r * 0.76f, g * 0.76f, b * 0.76f)
        addQuad(cx + hxb, cy - hy, cz + hzb, cx + hxt, cy + hy, cz + hzt, cx + hxt, cy + hy, cz - hzt, cx + hxb, cy - hy, cz - hzb, 0.9f, 0.3f, 0f, r * 0.80f, g * 0.80f, b * 0.80f)
    }

    fun addCylinderY(
        cx: Float, cy: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
    ) {
        val hy = height * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (Math.PI * 2.0)
            val a1 = ((i + 1).toFloat() / segments) * (Math.PI * 2.0)
            val c0 = cos(a0).toFloat()
            val s0 = sin(a0).toFloat()
            val c1 = cos(a1).toFloat()
            val s1 = sin(a1).toFloat()
            val nx = cos((a0 + a1) * 0.5).toFloat()
            val nz = sin((a0 + a1) * 0.5).toFloat()

            addQuad(
                cx + c0 * rBottom, cy - hy, cz + s0 * rBottom,
                cx + c0 * rTop, cy + hy, cz + s0 * rTop,
                cx + c1 * rTop, cy + hy, cz + s1 * rTop,
                cx + c1 * rBottom, cy - hy, cz + s1 * rBottom,
                nx, 0.25f, nz, r, g, b,
            )
            if (rTop > 0.02f) {
                addTri(cx, cy + hy, cz, cx + c1 * rTop, cy + hy, cz + s1 * rTop, cx + c0 * rTop, cy + hy, cz + s0 * rTop, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b * 1.05f)
            }
        }
    }

    fun addWheelCylinder(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float,
        tireR: Float, tireG: Float, tireB: Float,
        rimR: Float, rimG: Float, rimB: Float,
    ) {
        val segments = 12
        val hx = width * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (Math.PI * 2.0)
            val a1 = ((i + 1).toFloat() / segments) * (Math.PI * 2.0)
            val y0 = cy + sin(a0).toFloat() * radius
            val z0 = cz + cos(a0).toFloat() * radius
            val y1 = cy + sin(a1).toFloat() * radius
            val z1 = cz + cos(a1).toFloat() * radius
            val ny = sin((a0 + a1) * 0.5).toFloat()
            val nz = cos((a0 + a1) * 0.5).toFloat()

            addQuad(cx - hx, y0, z0, cx + hx, y0, z0, cx + hx, y1, z1, cx - hx, y1, z1, 0f, ny, nz, tireR, tireG, tireB)

            val rimRadius = radius * 0.58f
            val ry0 = cy + sin(a0).toFloat() * rimRadius
            val rz0 = cz + cos(a0).toFloat() * rimRadius
            val ry1 = cy + sin(a1).toFloat() * rimRadius
            val rz1 = cz + cos(a1).toFloat() * rimRadius
            val spokeTint = if (i % 2 == 0) 1.0f else 0.72f

            addTri(cx - hx - 0.01f, cy, cz, cx - hx - 0.01f, ry1, rz1, cx - hx - 0.01f, ry0, rz0, -1f, 0f, 0f, rimR * spokeTint, rimG * spokeTint, rimB * spokeTint)
            addTri(cx + hx + 0.01f, cy, cz, cx + hx + 0.01f, ry0, rz0, cx + hx + 0.01f, ry1, rz1, 1f, 0f, 0f, rimR * spokeTint, rimG * spokeTint, rimB * spokeTint)

            addQuad(cx - hx, ry0, rz0, cx - hx, ry1, rz1, cx - hx, y1, z1, cx - hx, y0, z0, -1f, 0f, 0f, tireR * 1.15f, tireG * 1.15f, tireB * 1.15f)
            addQuad(cx + hx, y0, z0, cx + hx, y1, z1, cx + hx, ry1, rz1, cx + hx, ry0, rz0, 1f, 0f, 0f, tireR * 1.15f, tireG * 1.15f, tireB * 1.15f)
        }
    }

    private fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    private fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)

        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
        addVertex(x4, y4, z4, nx, ny, nz, r, g, b)
    }

    fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        data.add(x)
        data.add(y)
        data.add(z)
        data.add(nx)
        data.add(ny)
        data.add(nz)
        data.add(r.coerceIn(0f, 1.35f))
        data.add(g.coerceIn(0f, 1.35f))
        data.add(b.coerceIn(0f, 1.35f))
    }

    fun build(): ColorMesh {
        val arr = FloatArray(data.size) { data[it] }
        val buf = ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(arr)
        buf.position(0)
        return ColorMesh(buf, arr.size / ColorMesh.FLOATS_PER_VERTEX)
    }
}

object MeshFactory {

    fun buildShadowMesh(width: Float = 2.1f, length: Float = 4.6f): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.03f, 0f, width, 0.02f, length, 0.03f, 0.04f, 0.06f)
        return b.build()
    }

    fun buildPoliceCarMesh(
        vehicleId: String,
        bodyHex: Int,
        stripeHex: Int,
        hasSpoiler: Boolean,
        isSupercar: Boolean,
    ): ColorMesh {
        val b = MeshBuilder()
        val br = ((bodyHex shr 16) and 0xFF) / 255f
        val bg = ((bodyHex shr 8) and 0xFF) / 255f
        val bb = (bodyHex and 0xFF) / 255f

        val sr = ((stripeHex shr 16) and 0xFF) / 255f
        val sg = ((stripeHex shr 8) and 0xFF) / 255f
        val sb = (stripeHex and 0xFF) / 255f

        val isBenz = vehicleId == "benz_elegance_police"
        val isSamand = vehicleId == "samand_saaegheh"

        val bodyHeight = if (isSupercar) 0.42f else if (isBenz) 0.49f else 0.50f
        val bodyWidth = if (isSupercar) 1.94f else if (isBenz) 1.86f else 1.80f
        val carLength = if (isBenz) 4.44f else 4.24f

        // Lower chassis, flared wheel arches & aero side skirts
        b.addBox(0f, 0.41f, 0f, bodyWidth, bodyHeight, carLength, br, bg, bb)
        b.addBox(0f, 0.19f, 0f, bodyWidth + 0.05f, 0.11f, carLength - 0.12f, 0.10f, 0.13f, 0.18f)
        b.addBox(-bodyWidth * 0.5f - 0.01f, 0.34f, carLength * 0.31f, 0.06f, 0.24f, 0.78f, br * 0.9f, bg * 0.9f, bb * 0.9f)
        b.addBox(bodyWidth * 0.5f + 0.01f, 0.34f, carLength * 0.31f, 0.06f, 0.24f, 0.78f, br * 0.9f, bg * 0.9f, bb * 0.9f)
        b.addBox(-bodyWidth * 0.5f - 0.01f, 0.34f, -carLength * 0.31f, 0.06f, 0.24f, 0.78f, br * 0.9f, bg * 0.9f, bb * 0.9f)
        b.addBox(bodyWidth * 0.5f + 0.01f, 0.34f, -carLength * 0.31f, 0.06f, 0.24f, 0.78f, br * 0.9f, bg * 0.9f, bb * 0.9f)

        // Sculpted hood & rear trunk decklid
        val deckY = 0.41f + bodyHeight * 0.5f + 0.04f
        b.addSlopedBox(0f, deckY, carLength * 0.28f, bodyWidth - 0.04f, bodyWidth - 0.18f, 0.10f, 1.46f, 1.18f, br, bg, bb)
        b.addSlopedBox(0f, deckY + 0.01f, -carLength * 0.33f, bodyWidth - 0.04f, bodyWidth - 0.18f, 0.10f, 1.06f, 0.86f, br, bg, bb)

        // Police door & fender stripe livery + gold 110 patrol accent
        b.addBox(0f, 0.44f, -0.05f, bodyWidth + 0.03f, 0.22f, 2.18f, sr, sg, sb)
        b.addBox(0f, 0.30f, -0.05f, bodyWidth + 0.04f, 0.06f, 2.38f, 0.98f, 0.80f, 0.18f)
        b.addBox(0f, deckY + 0.055f, carLength * 0.26f, 0.82f, 0.02f, 1.14f, sr, sg, sb)
        b.addBox(0f, deckY + 0.06f, -carLength * 0.34f, bodyWidth - 0.20f, 0.02f, 0.34f, sr, sg, sb)

        // Cabin greenhouse + pillars
        val cabinBaseY = 0.41f + bodyHeight * 0.5f + 0.06f
        val cabinH = if (isSupercar) 0.44f else 0.54f
        b.addSlopedBox(0f, cabinBaseY + cabinH * 0.5f, -0.18f, bodyWidth - 0.16f, bodyWidth - 0.48f, cabinH, 2.20f, 1.40f, 0.08f, 0.13f, 0.22f)
        val roofY = cabinBaseY + cabinH + 0.02f
        b.addBox(0f, roofY, -0.22f, bodyWidth - 0.46f, 0.06f, 1.34f, br, bg, bb)
        b.addBox(0f, roofY + 0.032f, -0.05f, bodyWidth - 0.74f, 0.015f, 0.55f, 0.06f, 0.09f, 0.14f)

        // Radio whip antenna on rear trunk/roof
        b.addBox(-0.52f, roofY + 0.22f, -0.80f, 0.025f, 0.42f, 0.025f, 0.2f, 0.24f, 0.30f)

        // Front push-bar / bullbar on heavy interceptors
        if (!isSupercar) {
            b.addBox(0f, 0.32f, carLength * 0.5f + 0.08f, 1.05f, 0.18f, 0.08f, 0.14f, 0.16f, 0.20f)
            b.addBox(-0.38f, 0.36f, carLength * 0.5f + 0.06f, 0.07f, 0.26f, 0.12f, 0.14f, 0.16f, 0.20f)
            b.addBox(0.38f, 0.36f, carLength * 0.5f + 0.06f, 0.07f, 0.26f, 0.12f, 0.14f, 0.16f, 0.20f)
        }

        if (isBenz) {
            // Signature W211 Elegance chrome beltline, door trim strips & chrome door handles
            b.addBox(0f, cabinBaseY, -0.18f, bodyWidth - 0.12f, 0.04f, 2.28f, 0.88f, 0.92f, 0.97f)
            b.addBox(-bodyWidth * 0.5f - 0.012f, 0.36f, -0.04f, 0.025f, 0.032f, 2.48f, 0.90f, 0.94f, 0.98f)
            b.addBox(bodyWidth * 0.5f + 0.012f, 0.36f, -0.04f, 0.025f, 0.032f, 2.48f, 0.90f, 0.94f, 0.98f)
            // Chrome door handles (front & rear)
            for (hz in floatArrayOf(0.28f, -0.58f)) {
                b.addBox(-bodyWidth * 0.5f - 0.018f, 0.58f, hz, 0.03f, 0.04f, 0.18f, 0.92f, 0.95f, 1.0f)
                b.addBox(bodyWidth * 0.5f + 0.018f, 0.58f, hz, 0.03f, 0.04f, 0.18f, 0.92f, 0.95f, 1.0f)
            }
            // Upright freestanding Mercedes 3-point star hood ornament pedestal
            b.addBox(0f, deckY + 0.10f, carLength * 0.45f, 0.045f, 0.11f, 0.045f, 0.94f, 0.97f, 1.0f)
            b.addBox(0f, deckY + 0.16f, carLength * 0.45f, 0.11f, 0.075f, 0.025f, 0.98f, 0.99f, 1.0f)
        } else if (isSamand) {
            // Iconic Iranian Samand LX side body molding & sculpted power-dome hood ridge
            b.addBox(-bodyWidth * 0.5f - 0.012f, 0.37f, -0.04f, 0.03f, 0.055f, 2.42f, 0.12f, 0.14f, 0.18f)
            b.addBox(bodyWidth * 0.5f + 0.012f, 0.37f, -0.04f, 0.03f, 0.055f, 2.42f, 0.12f, 0.14f, 0.18f)
            b.addBox(0f, deckY + 0.05f, carLength * 0.25f, 0.68f, 0.04f, 1.18f, br * 0.96f, bg * 0.96f, bb * 0.96f)
        }

        // Side Mirrors (integrated indicator strip on Benz Elegance)
        val mirrorY = cabinBaseY + 0.06f
        b.addBox(-bodyWidth * 0.5f - 0.10f, mirrorY, 0.45f, 0.20f, 0.11f, 0.14f, br, bg, bb)
        b.addBox(bodyWidth * 0.5f + 0.10f, mirrorY, 0.45f, 0.20f, 0.11f, 0.14f, br, bg, bb)
        if (isBenz) {
            b.addBox(-bodyWidth * 0.5f - 0.11f, mirrorY, 0.52f, 0.18f, 0.03f, 0.02f, 1.0f, 0.85f, 0.25f)
            b.addBox(bodyWidth * 0.5f + 0.11f, mirrorY, 0.52f, 0.18f, 0.03f, 0.02f, 1.0f, 0.85f, 0.25f)
        }

        // Multi-module Roof Police Siren Lightbar with bright white center strobe
        val barY = roofY + 0.11f
        b.addBox(-0.46f, roofY + 0.05f, -0.22f, 0.14f, 0.06f, 0.22f, 0.80f, 0.84f, 0.90f)
        b.addBox(0.46f, roofY + 0.05f, -0.22f, 0.14f, 0.06f, 0.22f, 0.80f, 0.84f, 0.90f)
        b.addBox(-0.37f, barY, -0.22f, 0.48f, 0.13f, 0.29f, 1.25f, 0.12f, 0.20f)
        b.addBox(0f, barY, -0.22f, 0.26f, 0.11f, 0.29f, 1.05f, 1.08f, 1.12f)
        b.addBox(0.37f, barY, -0.22f, 0.48f, 0.13f, 0.29f, 0.12f, 0.62f, 1.25f)

        // Front Grille & Headlights
        val frontZ = carLength * 0.5f + 0.01f
        if (isBenz) {
            // W211 Multi-slat tall chrome radiator grille
            b.addBox(0f, 0.44f, frontZ, 0.72f, 0.28f, 0.06f, 0.18f, 0.21f, 0.25f)
            b.addBox(0f, 0.44f, frontZ + 0.02f, 0.74f, 0.30f, 0.02f, 0.86f, 0.90f, 0.96f)
            for (sy in floatArrayOf(0.51f, 0.44f, 0.37f)) {
                b.addBox(0f, sy, frontZ + 0.032f, 0.66f, 0.025f, 0.02f, 0.94f, 0.96f, 1.0f)
            }
            b.addBox(0f, 0.44f, frontZ + 0.035f, 0.035f, 0.28f, 0.02f, 0.96f, 0.98f, 1.0f)
            // Signature W211 Quad Oval Clear-Lens Headlamps (outer large + inner small)
            b.addBox(-0.68f, 0.45f, frontZ, 0.20f, 0.18f, 0.06f, 1.18f, 1.12f, 0.96f)
            b.addBox(-0.48f, 0.44f, frontZ + 0.005f, 0.14f, 0.13f, 0.06f, 1.15f, 1.06f, 0.86f)
            b.addBox(0.68f, 0.45f, frontZ, 0.20f, 0.18f, 0.06f, 1.18f, 1.12f, 0.96f)
            b.addBox(0.48f, 0.44f, frontZ + 0.005f, 0.14f, 0.13f, 0.06f, 1.15f, 1.06f, 0.86f)
            // Lower chrome bumper insert strip & twin fog lamps
            b.addBox(0f, 0.24f, frontZ + 0.015f, bodyWidth - 0.16f, 0.035f, 0.03f, 0.88f, 0.92f, 0.96f)
            b.addBox(-0.66f, 0.22f, frontZ + 0.01f, 0.16f, 0.08f, 0.04f, 1.10f, 0.98f, 0.72f)
            b.addBox(0.66f, 0.22f, frontZ + 0.01f, 0.16f, 0.08f, 0.04f, 1.10f, 0.98f, 0.72f)
        } else {
            b.addBox(0f, 0.41f, frontZ, 0.76f, 0.18f, 0.04f, 0.11f, 0.13f, 0.17f)
            if (isSamand) {
                // Wide horizontal Samand LX nose bar & chrome badge
                b.addBox(0f, 0.41f, frontZ + 0.02f, 0.74f, 0.04f, 0.025f, 0.88f, 0.91f, 0.96f)
                b.addBox(0f, 0.41f, frontZ + 0.032f, 0.11f, 0.10f, 0.02f, 0.95f, 0.96f, 1.0f)
                // Recessed rectangular headlamps + amber corners
                b.addBox(-0.56f, 0.44f, frontZ, 0.30f, 0.14f, 0.05f, 1.14f, 1.06f, 0.88f)
                b.addBox(0.56f, 0.44f, frontZ, 0.30f, 0.14f, 0.05f, 1.14f, 1.06f, 0.88f)
                b.addBox(-0.74f, 0.44f, frontZ, 0.09f, 0.14f, 0.05f, 1.08f, 0.65f, 0.12f)
                b.addBox(0.74f, 0.44f, frontZ, 0.09f, 0.14f, 0.05f, 1.08f, 0.65f, 0.12f)
            } else {
                b.addBox(-0.60f, 0.44f, frontZ, 0.34f, 0.13f, 0.04f, 1.10f, 1.02f, 0.84f)
                b.addBox(0.60f, 0.44f, frontZ, 0.34f, 0.13f, 0.04f, 1.10f, 1.02f, 0.84f)
            }
            b.addBox(-0.64f, 0.25f, frontZ, 0.18f, 0.07f, 0.04f, 1.0f, 0.72f, 0.15f)
            b.addBox(0.64f, 0.25f, frontZ, 0.18f, 0.07f, 0.04f, 1.0f, 0.72f, 0.15f)
        }

        // Rear Fascia + Taillights + Iranian Police Plate + Chrome Trim + Dual Exhausts
        val rearZ = -carLength * 0.5f - 0.015f
        if (isBenz) {
            // Wide sculpted W211 triangular LED taillamps + chrome trunk lip
            b.addBox(-0.66f, 0.49f, rearZ, 0.48f, 0.17f, 0.06f, 1.24f, 0.10f, 0.12f)
            b.addBox(0.66f, 0.49f, rearZ, 0.48f, 0.17f, 0.06f, 1.24f, 0.10f, 0.12f)
            b.addBox(-0.66f, 0.51f, rearZ - 0.01f, 0.32f, 0.04f, 0.05f, 1.08f, 0.98f, 0.98f)
            b.addBox(0.66f, 0.51f, rearZ - 0.01f, 0.32f, 0.04f, 0.05f, 1.08f, 0.98f, 0.98f)
            b.addBox(0f, 0.56f, rearZ, 0.78f, 0.035f, 0.04f, 0.92f, 0.95f, 1.0f)
        } else {
            b.addBox(-0.64f, 0.48f, rearZ, 0.44f, 0.14f, 0.06f, 1.18f, 0.12f, 0.12f)
            b.addBox(0.64f, 0.48f, rearZ, 0.44f, 0.14f, 0.06f, 1.18f, 0.12f, 0.12f)
            b.addBox(-0.76f, 0.53f, rearZ - 0.01f, 0.16f, 0.05f, 0.05f, 1.0f, 0.65f, 0.10f)
            b.addBox(0.76f, 0.53f, rearZ - 0.01f, 0.16f, 0.05f, 0.05f, 1.0f, 0.65f, 0.10f)
            b.addBox(0f, 0.54f, rearZ, 0.62f, 0.04f, 0.04f, 0.85f, 0.88f, 0.94f)
        }
        b.addBox(0f, cabinBaseY + 0.06f, -carLength * 0.28f, 0.46f, 0.045f, 0.06f, 1.22f, 0.12f, 0.12f)

        // Iranian Police License Plate (white with blue IR edge)
        b.addBox(0f, 0.37f, rearZ - 0.01f, 0.48f, 0.12f, 0.04f, 0.96f, 0.97f, 0.99f)
        b.addBox(0.19f, 0.37f, rearZ - 0.015f, 0.09f, 0.12f, 0.04f, 0.10f, 0.38f, 0.92f)

        // Dark rear diffuser + dual chrome exhaust tips
        b.addBox(0f, 0.22f, rearZ, bodyWidth + 0.03f, 0.18f, 0.12f, 0.12f, 0.14f, 0.18f)
        if (isBenz) {
            b.addBox(0f, 0.29f, rearZ - 0.05f, bodyWidth - 0.16f, 0.03f, 0.04f, 0.88f, 0.92f, 0.96f)
        }
        b.addBox(-0.48f, 0.18f, rearZ - 0.06f, 0.16f, 0.10f, 0.12f, 0.86f, 0.90f, 0.96f)
        b.addBox(0.48f, 0.18f, rearZ - 0.06f, 0.16f, 0.10f, 0.12f, 0.86f, 0.90f, 0.96f)

        if (hasSpoiler) {
            val spY = deckY + 0.22f
            b.addBox(-0.58f, spY - 0.10f, -carLength * 0.45f, 0.08f, 0.20f, 0.16f, sr, sg, sb)
            b.addBox(0.58f, spY - 0.10f, -carLength * 0.45f, 0.08f, 0.20f, 0.16f, sr, sg, sb)
            b.addBox(0f, spY, -carLength * 0.46f, bodyWidth - 0.08f, 0.06f, 0.28f, sr, sg, sb)
        }

        addDetailedWheels(b, bodyWidth * 0.5f - 0.02f, carLength * 0.31f, isBenz || isSupercar)
        return b.build()
    }

    fun buildIranianVehicleMesh(type: CivilianCarType, colorHex: Int): ColorMesh {
        val b = MeshBuilder()
        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val bl = (colorHex and 0xFF) / 255f
        val w = 1.74f * type.widthScale
        val l = 4.05f * type.lengthScale

        when (type) {
            CivilianCarType.CARGO_TRUCK -> {
                b.addBox(0f, 0.74f, l * 0.28f, w * 0.92f, 1.08f, l * 0.34f, r, g, bl)
                b.addBox(0f, 0.96f, l * 0.36f, w * 0.84f, 0.48f, l * 0.22f, 0.10f, 0.16f, 0.25f)
                b.addBox(0f, 0.42f, l * 0.46f, w * 0.78f, 0.20f, 0.05f, 0.22f, 0.24f, 0.28f)
                b.addBox(-w * 0.34f, 0.42f, l * 0.46f, 0.24f, 0.14f, 0.06f, 1.0f, 0.95f, 0.82f)
                b.addBox(w * 0.34f, 0.42f, l * 0.46f, 0.24f, 0.14f, 0.06f, 1.0f, 0.95f, 0.82f)
                // Cargo container box + hazard stripe
                b.addBox(0f, 1.22f, -l * 0.16f, w, 1.74f, l * 0.62f, 0.94f, 0.95f, 0.97f)
                b.addBox(0f, 1.22f, -l * 0.47f, w * 0.90f, 0.16f, 0.05f, 0.90f, 0.22f, 0.12f)
                b.addBox(0f, 0.36f, -l * 0.48f, w * 0.88f, 0.14f, 0.07f, 0.98f, 0.76f, 0.14f)
                b.addBox(-w * 0.36f, 0.48f, -l * 0.48f, 0.32f, 0.14f, 0.06f, 1.15f, 0.14f, 0.10f)
                b.addBox(w * 0.36f, 0.48f, -l * 0.48f, 0.32f, 0.14f, 0.06f, 1.15f, 0.14f, 0.10f)
                addDetailedWheels(b, w * 0.48f, l * 0.32f, sportyRims = false)
            }

            CivilianCarType.VANET_PICKUP -> {
                // Iconic Iranian Blue Nissan Zamyad / Vanet Pickup with open cargo bed!
                // Front engine hood & boxy cab
                b.addBox(0f, 0.44f, l * 0.16f, w, 0.56f, l * 0.48f, r, g, bl)
                b.addBox(0f, 0.94f, l * 0.12f, w - 0.14f, 0.58f, l * 0.28f, r, g, bl)
                b.addBox(0f, 0.98f, l * 0.265f, w - 0.26f, 0.38f, 0.04f, 0.10f, 0.16f, 0.26f)
                b.addBox(0f, 0.98f, -l * 0.025f, w - 0.28f, 0.34f, 0.04f, 0.10f, 0.16f, 0.26f)
                // Round vintage headlights + chrome grille + steel bumper
                b.addBox(0f, 0.46f, l * 0.405f, 0.85f, 0.20f, 0.05f, 0.78f, 0.82f, 0.88f)
                b.addBox(-w * 0.34f, 0.48f, l * 0.405f, 0.22f, 0.18f, 0.05f, 1.0f, 0.94f, 0.78f)
                b.addBox(w * 0.34f, 0.48f, l * 0.405f, 0.22f, 0.18f, 0.05f, 1.0f, 0.94f, 0.78f)
                // Open cargo bed floor + 3 wooden/blue slatted cargo walls
                b.addBox(0f, 0.38f, -l * 0.26f, w * 0.96f, 0.16f, l * 0.46f, 0.18f, 0.20f, 0.24f)
                b.addBox(-w * 0.45f, 0.66f, -l * 0.26f, 0.10f, 0.46f, l * 0.46f, r * 0.9f, g * 0.9f, bl * 0.9f)
                b.addBox(w * 0.45f, 0.66f, -l * 0.26f, 0.10f, 0.46f, l * 0.46f, r * 0.9f, g * 0.9f, bl * 0.9f)
                b.addBox(0f, 0.66f, -l * 0.48f, w * 0.96f, 0.46f, 0.10f, r * 0.85f, g * 0.85f, bl * 0.85f)
                // Guard rails & wooden fruit/cargo crates + green watermelons inside bed!
                b.addBox(-w * 0.22f, 0.62f, -l * 0.26f, 0.48f, 0.34f, 0.52f, 0.78f, 0.56f, 0.28f)
                b.addBox(w * 0.22f, 0.62f, -l * 0.22f, 0.44f, 0.30f, 0.46f, 0.18f, 0.58f, 0.22f)
                // Taillights & rear bumper
                b.addBox(-w * 0.34f, 0.36f, -l * 0.50f, 0.28f, 0.12f, 0.05f, 1.15f, 0.12f, 0.10f)
                b.addBox(w * 0.34f, 0.36f, -l * 0.50f, 0.28f, 0.12f, 0.05f, 1.15f, 0.12f, 0.10f)
                addDetailedWheels(b, w * 0.47f, l * 0.30f, sportyRims = false)
            }

            CivilianCarType.PEUGEOT_206 -> {
                // Iconic sporty hatchback silhouette!
                b.addBox(0f, 0.38f, 0f, w, 0.44f, l, r, g, bl)
                b.addBox(0f, 0.18f, 0f, w + 0.02f, 0.09f, l - 0.08f, 0.12f, 0.14f, 0.18f)
                // Black side rubbing strips
                b.addBox(-w * 0.5f - 0.01f, 0.36f, 0f, 0.04f, 0.07f, l * 0.62f, 0.10f, 0.11f, 0.14f)
                b.addBox(w * 0.5f + 0.01f, 0.36f, 0f, 0.04f, 0.07f, l * 0.62f, 0.10f, 0.11f, 0.14f)
                // Sloped hatchback greenhouse extending toward rear bumper
                b.addSlopedBox(0f, 0.84f, -l * 0.09f, w - 0.16f, w - 0.44f, 0.50f, l * 0.62f, l * 0.38f, 0.10f, 0.15f, 0.24f)
                b.addBox(0f, 1.09f, -l * 0.11f, w - 0.44f, 0.06f, l * 0.37f, r, g, bl)
                // Hatchback roof spoiler
                b.addBox(0f, 1.10f, -l * 0.33f, w - 0.40f, 0.05f, 0.20f, r * 0.8f, g * 0.8f, bl * 0.8f)
                // Swept headlights & rear crystal lamps
                b.addBox(-w * 0.34f, 0.43f, l * 0.50f + 0.01f, 0.32f, 0.13f, 0.05f, 1.05f, 0.98f, 0.84f)
                b.addBox(w * 0.34f, 0.43f, l * 0.50f + 0.01f, 0.32f, 0.13f, 0.05f, 1.05f, 0.98f, 0.84f)
                b.addBox(-w * 0.36f, 0.50f, -l * 0.50f - 0.01f, 0.26f, 0.20f, 0.05f, 1.12f, 0.14f, 0.16f)
                b.addBox(w * 0.36f, 0.50f, -l * 0.50f - 0.01f, 0.26f, 0.20f, 0.05f, 1.12f, 0.14f, 0.16f)
                b.addBox(0f, 0.33f, -l * 0.50f - 0.015f, 0.40f, 0.10f, 0.04f, 0.95f, 0.96f, 0.98f)
                addDetailedWheels(b, w * 0.48f, l * 0.32f, sportyRims = true)
            }

            CivilianCarType.PEYKAN -> {
                // Classic 70s boxy Peykan with chrome bumpers & round headlights!
                val h = 0.48f * type.heightScale
                b.addBox(0f, 0.42f, 0f, w, h, l, r, g, bl)
                // Chrome front & rear bumpers
                b.addBox(0f, 0.22f, l * 0.50f + 0.03f, w + 0.05f, 0.11f, 0.10f, 0.84f, 0.88f, 0.94f)
                b.addBox(0f, 0.22f, -l * 0.50f - 0.03f, w + 0.05f, 0.11f, 0.10f, 0.84f, 0.88f, 0.94f)
                // Boxy classic upright cabin + chrome roof drip rail
                val cabinY = 0.42f + h * 0.5f + 0.26f
                b.addSlopedBox(0f, cabinY, -0.06f, w - 0.16f, w - 0.32f, 0.52f, l * 0.52f, l * 0.40f, 0.10f, 0.16f, 0.24f)
                b.addBox(0f, cabinY + 0.26f, -0.06f, w - 0.30f, 0.06f, l * 0.40f, r, g, bl)
                // Chrome grille + twin round headlights + iconic vertical taillights
                b.addBox(0f, 0.44f, l * 0.50f + 0.01f, w * 0.48f, 0.16f, 0.04f, 0.82f, 0.86f, 0.92f)
                b.addBox(-w * 0.35f, 0.45f, l * 0.50f + 0.015f, 0.22f, 0.16f, 0.05f, 1.0f, 0.94f, 0.78f)
                b.addBox(w * 0.35f, 0.45f, l * 0.50f + 0.015f, 0.22f, 0.16f, 0.05f, 1.0f, 0.94f, 0.78f)
                b.addBox(-w * 0.38f, 0.48f, -l * 0.50f - 0.01f, 0.18f, 0.22f, 0.05f, 1.10f, 0.12f, 0.10f)
                b.addBox(w * 0.38f, 0.48f, -l * 0.50f - 0.01f, 0.18f, 0.22f, 0.05f, 1.10f, 0.12f, 0.10f)
                b.addBox(0f, 0.36f, -l * 0.50f - 0.015f, 0.42f, 0.11f, 0.04f, 0.96f, 0.96f, 0.98f)
                addDetailedWheels(b, w * 0.48f, l * 0.31f, sportyRims = false)
            }

            CivilianCarType.PRIDE -> {
                // Compact boxy Pride 131 with black plastic bumpers
                val h = 0.46f * type.heightScale
                b.addBox(0f, 0.39f, 0f, w, h, l, r, g, bl)
                b.addBox(0f, 0.19f, 0f, w + 0.03f, 0.11f, l + 0.03f, 0.10f, 0.11f, 0.14f)
                val cabinY = 0.39f + h * 0.5f + 0.25f
                b.addSlopedBox(0f, cabinY, -0.10f, w - 0.14f, w - 0.36f, 0.50f, l * 0.54f, l * 0.40f, 0.10f, 0.15f, 0.23f)
                b.addBox(0f, cabinY + 0.25f, -0.10f, w - 0.35f, 0.05f, l * 0.38f, r, g, bl)
                b.addBox(-w * 0.34f, 0.42f, l * 0.50f + 0.01f, 0.28f, 0.12f, 0.05f, 1.0f, 0.94f, 0.80f)
                b.addBox(w * 0.34f, 0.42f, l * 0.50f + 0.01f, 0.28f, 0.12f, 0.05f, 1.0f, 0.94f, 0.80f)
                b.addBox(-w * 0.34f, 0.44f, -l * 0.50f - 0.015f, 0.32f, 0.13f, 0.05f, 1.12f, 0.10f, 0.10f)
                b.addBox(w * 0.34f, 0.44f, -l * 0.50f - 0.015f, 0.32f, 0.13f, 0.05f, 1.12f, 0.10f, 0.10f)
                b.addBox(0f, 0.32f, -l * 0.50f - 0.02f, 0.40f, 0.10f, 0.04f, 0.95f, 0.96f, 0.98f)
                addDetailedWheels(b, w * 0.48f, l * 0.31f, sportyRims = false)
            }

            else -> {
                // SAMAND, PEUGEOT_405, PEUGEOT_PARS, DENA with sculpted hoods & distinct trims
                val isDena = type == CivilianCarType.DENA
                val isPars = type == CivilianCarType.PEUGEOT_PARS
                val isSamand = type == CivilianCarType.SAMAND
                val h = 0.48f * type.heightScale
                b.addBox(0f, 0.40f, 0f, w, h, l, r, g, bl)
                b.addBox(0f, 0.18f, 0f, w + 0.03f, 0.09f, l - 0.1f, 0.10f, 0.12f, 0.16f)

                // Signature side molding strip on 405/Pars
                if (!isDena) {
                    b.addBox(-w * 0.5f - 0.01f, 0.36f, 0f, 0.03f, 0.06f, l * 0.65f, 0.12f, 0.13f, 0.16f)
                    b.addBox(w * 0.5f + 0.01f, 0.36f, 0f, 0.03f, 0.06f, l * 0.65f, 0.12f, 0.13f, 0.16f)
                }

                // Sculpted hood & decklid
                val deckY = 0.40f + h * 0.5f + 0.035f
                b.addSlopedBox(0f, deckY, l * 0.27f, w - 0.06f, w - 0.22f, 0.08f, l * 0.32f, l * 0.25f, r, g, bl)

                val cabinY = 0.40f + h * 0.5f + 0.26f * type.heightScale
                b.addSlopedBox(0f, cabinY, -0.18f * type.lengthScale, w - 0.16f, w - 0.46f, 0.52f * type.heightScale, l * 0.52f, l * 0.34f, 0.10f, 0.15f, 0.23f)
                b.addBox(0f, cabinY + 0.26f * type.heightScale, -0.20f * type.lengthScale, w - 0.46f, 0.06f, l * 0.32f, r, g, bl)

                // Mirrors
                b.addBox(-w * 0.5f - 0.08f, cabinY - 0.12f, 0.38f * type.lengthScale, 0.16f, 0.09f, 0.12f, r, g, bl)
                b.addBox(w * 0.5f + 0.08f, cabinY - 0.12f, 0.38f * type.lengthScale, 0.16f, 0.09f, 0.12f, r, g, bl)

                // Unique front grilles + LED headlights
                b.addBox(0f, 0.41f, l * 0.50f + 0.01f, w * 0.42f, 0.16f, 0.04f, if (isDena) 0.09f else 0.15f, 0.16f, 0.20f)
                if (isPars || isSamand) {
                    b.addBox(0f, 0.43f, l * 0.50f + 0.02f, w * 0.36f, 0.035f, 0.02f, 0.84f, 0.88f, 0.94f)
                }
                b.addBox(-w * 0.34f, 0.44f, l * 0.50f + 0.01f, 0.32f, 0.12f, 0.05f, 1.08f, 0.98f, 0.82f)
                b.addBox(w * 0.34f, 0.44f, l * 0.50f + 0.01f, 0.32f, 0.12f, 0.05f, 1.08f, 0.98f, 0.82f)

                // Taillights + Iranian plate
                b.addBox(-w * 0.34f, 0.46f, -l * 0.50f - 0.02f, 0.38f, 0.13f, 0.05f, 1.15f, 0.10f, 0.10f)
                b.addBox(w * 0.34f, 0.46f, -l * 0.50f - 0.02f, 0.38f, 0.13f, 0.05f, 1.15f, 0.10f, 0.10f)
                b.addBox(0f, 0.34f, -l * 0.50f - 0.025f, 0.44f, 0.11f, 0.04f, 0.95f, 0.96f, 0.98f)
                b.addBox(0f, 0.21f, -l * 0.50f - 0.02f, w + 0.02f, 0.15f, 0.08f, 0.12f, 0.14f, 0.18f)

                if (isDena || isPars) {
                    b.addBox(0f, 0.42f + h * 0.5f + 0.18f, -l * 0.44f, w - 0.12f, 0.05f, 0.22f, r * 0.72f, g * 0.72f, bl * 0.72f)
                }
                addDetailedWheels(b, w * 0.48f, l * 0.31f, sportyRims = isDena || isPars)
            }
        }
        return b.build()
    }

    // --- Road Obstacles ---

    fun buildTrafficConeMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.04f, 0f, 0.62f, 0.08f, 0.62f, 0.10f, 0.11f, 0.13f)
        b.addCylinderY(0f, 0.24f, 0f, 0.24f, 0.16f, 0.32f, 8, 1.0f, 0.42f, 0.05f)
        b.addCylinderY(0f, 0.48f, 0f, 0.16f, 0.11f, 0.18f, 8, 0.96f, 0.97f, 0.98f)
        b.addCylinderY(0f, 0.68f, 0f, 0.11f, 0.04f, 0.22f, 8, 1.0f, 0.42f, 0.05f)
        return b.build()
    }

    fun buildJerseyBarrierMesh(): ColorMesh {
        val b = MeshBuilder()
        // Concrete New Jersey barrier with yellow/black hazard stripes + top amber beacon
        b.addSlopedBox(0f, 0.46f, 0f, 1.78f, 1.55f, 0.92f, 0.74f, 0.34f, 0.88f, 0.70f, 0.12f)
        b.addBox(-0.45f, 0.48f, 0f, 0.30f, 0.76f, 0.46f, 0.14f, 0.15f, 0.18f)
        b.addBox(0.45f, 0.48f, 0f, 0.30f, 0.76f, 0.46f, 0.14f, 0.15f, 0.18f)
        b.addBox(0f, 1.02f, 0f, 0.22f, 0.18f, 0.22f, 1.18f, 0.62f, 0.08f)
        return b.build()
    }

    fun buildRoadworkSignMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(-0.55f, 0.55f, 0f, 0.10f, 1.10f, 0.45f, 0.95f, 0.35f, 0.10f)
        b.addBox(0.55f, 0.55f, 0f, 0.10f, 1.10f, 0.45f, 0.95f, 0.35f, 0.10f)
        b.addBox(0f, 0.98f, 0f, 1.38f, 0.62f, 0.12f, 1.0f, 0.82f, 0.12f)
        b.addBox(0f, 0.98f, -0.07f, 1.18f, 0.16f, 0.04f, 0.88f, 0.12f, 0.12f)
        b.addBox(0f, 0.35f, 0f, 1.32f, 0.22f, 0.10f, 0.96f, 0.96f, 0.98f)
        return b.build()
    }

    // --- Iranian Landmarks & Environment Props ---

    fun buildLampPostMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 2.8f, 0f, 0.16f, 5.6f, 0.16f, 0.36f, 0.42f, 0.52f)
        b.addBox(-0.6f, 5.55f, 0f, 1.35f, 0.14f, 0.16f, 0.40f, 0.46f, 0.56f)
        b.addBox(-1.15f, 5.42f, 0f, 0.48f, 0.14f, 0.32f, 1.15f, 0.95f, 0.58f)
        return b.build()
    }

    fun buildGuardrailPostMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.45f, 0f, 0.12f, 0.90f, 0.12f, 0.52f, 0.58f, 0.66f)
        b.addBox(0f, 0.72f, 0f, 0.16f, 0.12f, 0.16f, 1.0f, 0.68f, 0.12f)
        return b.build()
    }

    fun buildTrafficLightMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 2.5f, 0f, 0.20f, 5.0f, 0.20f, 0.24f, 0.28f, 0.34f)
        b.addBox(-1.1f, 4.9f, 0f, 2.3f, 0.18f, 0.18f, 0.24f, 0.28f, 0.34f)
        b.addBox(-1.7f, 4.55f, 0f, 0.42f, 1.10f, 0.32f, 0.12f, 0.14f, 0.18f)
        b.addBox(-1.7f, 4.86f, -0.17f, 0.22f, 0.22f, 0.04f, 1.18f, 0.15f, 0.15f)
        b.addBox(-1.7f, 4.56f, -0.17f, 0.22f, 0.22f, 0.04f, 1.12f, 0.78f, 0.10f)
        b.addBox(-1.7f, 4.26f, -0.17f, 0.22f, 0.22f, 0.04f, 0.15f, 1.12f, 0.42f)
        return b.build()
    }

    fun buildBrtBusStopMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.12f, 0f, 2.6f, 0.24f, 7.2f, 0.42f, 0.46f, 0.52f)
        b.addBox(-1.05f, 1.45f, -3.1f, 0.16f, 2.5f, 0.16f, 0.85f, 0.16f, 0.18f)
        b.addBox(-1.05f, 1.45f, 3.1f, 0.16f, 2.5f, 0.16f, 0.85f, 0.16f, 0.18f)
        b.addBox(0f, 2.75f, 0f, 2.8f, 0.18f, 7.6f, 0.88f, 0.18f, 0.20f)
        b.addBox(-1.0f, 1.35f, 0f, 0.08f, 2.2f, 5.8f, 0.35f, 0.65f, 0.88f)
        b.addBox(-0.4f, 0.58f, 0f, 0.55f, 0.12f, 3.6f, 0.92f, 0.76f, 0.18f)
        return b.build()
    }

    fun buildIranianShopBuildingMesh(): ColorMesh {
        val b = MeshBuilder()
        // Warm cream/brick Iranian apartment + ground floor shopfront with striped awning
        b.addBox(0f, 4.6f, 0f, 6.2f, 9.2f, 6.4f, 0.76f, 0.70f, 0.60f)
        // Roof parapet
        b.addBox(0f, 9.35f, 0f, 6.5f, 0.4f, 6.7f, 0.48f, 0.44f, 0.40f)
        // Ground-floor shopfront glowing glass + awning
        b.addBox(-3.12f, 1.4f, 0f, 0.06f, 2.4f, 4.8f, 0.95f, 0.82f, 0.45f)
        b.addSlopedBox(-3.55f, 2.75f, 0f, 1.1f, 0.2f, 0.45f, 5.2f, 5.2f, 0.88f, 0.20f, 0.18f)
        // Lit upper apartment windows
        for (floorY in floatArrayOf(4.6f, 7.0f)) {
            b.addBox(-3.12f, floorY, -1.6f, 0.06f, 1.2f, 1.5f, 0.32f, 0.64f, 0.90f)
            b.addBox(-3.12f, floorY, 1.6f, 0.06f, 1.2f, 1.5f, 0.96f, 0.86f, 0.48f)
        }
        return b.build()
    }

    fun buildMiladTowerMesh(): ColorMesh {
        val b = MeshBuilder()
        // Concrete fluted base & shaft
        b.addCylinderY(0f, 8f, 0f, 3.2f, 1.6f, 16f, 8, 0.72f, 0.75f, 0.80f)
        // Iconic multi-deck golden/turquoise gondola head
        b.addCylinderY(0f, 17.5f, 0f, 2.6f, 4.2f, 3.2f, 8, 0.18f, 0.44f, 0.72f)
        b.addCylinderY(0f, 20.0f, 0f, 4.0f, 1.4f, 2.2f, 8, 0.88f, 0.76f, 0.35f)
        // Tall antenna mast + red beacon
        b.addCylinderY(0f, 25.5f, 0f, 0.45f, 0.12f, 9.0f, 6, 0.86f, 0.88f, 0.92f)
        b.addBox(0f, 30.2f, 0f, 0.45f, 0.45f, 0.45f, 1.15f, 0.15f, 0.15f)
        return b.build()
    }

    fun buildAzadiArchMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(-3.2f, 3.2f, 0f, 2.2f, 6.4f, 3.0f, 0.94f, 0.95f, 0.96f)
        b.addBox(3.2f, 3.2f, 0f, 2.2f, 6.4f, 3.0f, 0.94f, 0.95f, 0.96f)
        b.addSlopedBox(0f, 7.6f, 0f, 8.8f, 4.4f, 2.6f, 3.0f, 2.4f, 0.96f, 0.96f, 0.98f)
        b.addBox(0f, 9.8f, 0f, 3.2f, 2.2f, 2.0f, 0.20f, 0.62f, 0.78f)
        return b.build()
    }

    fun buildTollBoothArchMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(-6.0f, 2.2f, 0f, 0.9f, 4.4f, 2.2f, 0.90f, 0.46f, 0.12f)
        b.addBox(6.0f, 2.2f, 0f, 0.9f, 4.4f, 2.2f, 0.90f, 0.46f, 0.12f)
        b.addBox(0f, 5.2f, 0f, 14.0f, 1.2f, 2.8f, 0.10f, 0.48f, 0.34f)
        b.addBox(0f, 5.85f, 0f, 13.6f, 0.22f, 2.9f, 0.98f, 0.80f, 0.20f)
        return b.build()
    }

    fun buildIsfahanMosqueMesh(): ColorMesh {
        val b = MeshBuilder()
        // Sand-brick facade + pointed iwan portal
        b.addBox(0f, 2.8f, 0f, 7.6f, 5.6f, 6.2f, 0.84f, 0.72f, 0.52f)
        b.addBox(0f, 3.6f, -3.15f, 3.4f, 4.4f, 0.15f, 0.08f, 0.54f, 0.70f)
        // Turquoise dome
        b.addCylinderY(0f, 7.2f, 0f, 2.7f, 1.6f, 2.8f, 10, 0.06f, 0.72f, 0.78f)
        b.addCylinderY(0f, 9.1f, 0f, 1.6f, 0.15f, 1.4f, 10, 0.08f, 0.80f, 0.84f)
        // Twin minarets with turquoise bands
        b.addCylinderY(-4.6f, 5.8f, 0f, 0.65f, 0.52f, 11.6f, 8, 0.82f, 0.70f, 0.52f)
        b.addCylinderY(4.6f, 5.8f, 0f, 0.65f, 0.52f, 11.6f, 8, 0.82f, 0.70f, 0.52f)
        b.addCylinderY(-4.6f, 11.8f, 0f, 0.75f, 0.15f, 1.6f, 8, 0.06f, 0.74f, 0.80f)
        b.addCylinderY(4.6f, 11.8f, 0f, 0.75f, 0.15f, 1.6f, 8, 0.06f, 0.74f, 0.80f)
        return b.build()
    }

    fun buildIsfahanBridgeMesh(): ColorMesh {
        val b = MeshBuilder()
        for (zOff in floatArrayOf(-5f, 0f, 5f)) {
            b.addBox(0f, 1.8f, zOff, 2.2f, 3.6f, 1.8f, 0.80f, 0.68f, 0.50f)
        }
        b.addBox(0f, 4.0f, 0f, 2.4f, 1.4f, 13.0f, 0.84f, 0.72f, 0.54f)
        b.addBox(0f, 4.9f, 0f, 2.5f, 0.45f, 13.2f, 0.08f, 0.62f, 0.70f)
        return b.build()
    }

    fun buildNorthernStallMesh(): ColorMesh {
        val b = MeshBuilder()
        // Chalous roadside wood stall ("دکه بلال و چای") with warm lamp
        b.addBox(0f, 1.3f, 0f, 3.4f, 2.6f, 4.2f, 0.54f, 0.34f, 0.18f)
        b.addSlopedBox(0f, 3.15f, 0f, 4.2f, 0.5f, 1.3f, 4.8f, 1.2f, 0.76f, 0.20f, 0.16f)
        b.addBox(-1.74f, 1.2f, 0f, 0.08f, 1.1f, 2.8f, 1.0f, 0.82f, 0.35f)
        return b.build()
    }

    fun buildPineTreeMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 1.3f, 0f, 0.42f, 2.6f, 0.42f, 0.36f, 0.22f, 0.14f)
        b.addCylinderY(0f, 3.2f, 0f, 1.9f, 0.45f, 2.5f, 7, 0.08f, 0.36f, 0.17f)
        b.addCylinderY(0f, 4.9f, 0f, 1.4f, 0.12f, 2.2f, 7, 0.12f, 0.46f, 0.21f)
        return b.build()
    }

    fun buildPlaneTreeMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 1.6f, 0f, 0.46f, 3.2f, 0.46f, 0.48f, 0.38f, 0.28f)
        b.addCylinderY(0f, 3.9f, 0f, 2.1f, 1.6f, 2.4f, 8, 0.18f, 0.54f, 0.22f)
        return b.build()
    }

    fun buildYazdWindcatcherMesh(): ColorMesh {
        val b = MeshBuilder()
        // Mudbrick house + Badgir windcatcher tower
        b.addBox(0f, 2.0f, 0f, 5.4f, 4.0f, 5.6f, 0.78f, 0.62f, 0.42f)
        b.addCylinderY(0f, 4.3f, 0f, 2.2f, 0.4f, 1.4f, 8, 0.82f, 0.66f, 0.46f)
        b.addBox(1.4f, 5.6f, 0f, 1.6f, 3.8f, 1.6f, 0.76f, 0.58f, 0.38f)
        b.addBox(1.4f, 5.8f, 0f, 1.7f, 1.4f, 0.42f, 0.32f, 0.24f, 0.16f)
        return b.build()
    }

    fun buildPalmTreeMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 2.6f, 0f, 0.38f, 0.24f, 5.2f, 6, 0.46f, 0.32f, 0.18f)
        b.addBox(0f, 5.2f, 0f, 3.4f, 0.35f, 0.8f, 0.18f, 0.54f, 0.18f)
        b.addBox(0f, 5.2f, 0f, 0.8f, 0.35f, 3.4f, 0.16f, 0.50f, 0.16f)
        b.addBox(0f, 5.5f, 0f, 2.2f, 0.30f, 2.2f, 0.22f, 0.60f, 0.20f)
        return b.build()
    }

    fun buildMountainRidgeMesh(isDesert: Boolean): ColorMesh {
        val b = MeshBuilder()
        if (isDesert) {
            b.addSlopedBox(0f, 4.0f, 0f, 18f, 5.5f, 8.0f, 14f, 4.0f, 0.66f, 0.46f, 0.28f)
        } else {
            b.addSlopedBox(0f, 7.5f, 0f, 24f, 4.2f, 15.0f, 18f, 3.2f, 0.20f, 0.27f, 0.38f)
            b.addSlopedBox(0f, 13.5f, 0f, 8.6f, 1.0f, 4.2f, 6.4f, 0.9f, 0.92f, 0.95f, 1.0f)
        }
        return b.build()
    }

    fun buildDesertRockMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addSlopedBox(0f, 2.1f, 0f, 5.6f, 2.8f, 4.2f, 4.8f, 2.2f, 0.68f, 0.46f, 0.28f)
        return b.build()
    }

    fun buildGantryFrameMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(-5.9f, 3.4f, 0f, 0.28f, 6.8f, 0.28f, 0.58f, 0.64f, 0.72f)
        b.addBox(5.9f, 3.4f, 0f, 0.28f, 6.8f, 0.28f, 0.58f, 0.64f, 0.72f)
        b.addBox(0f, 6.7f, 0f, 12.2f, 0.28f, 0.28f, 0.58f, 0.64f, 0.72f)
        return b.build()
    }

    private fun addDetailedWheels(b: MeshBuilder, offsetX: Float, offsetZ: Float, sportyRims: Boolean) {
        val rimR = if (sportyRims) 0.88f else 0.74f
        val rimG = if (sportyRims) 0.90f else 0.77f
        val rimB = if (sportyRims) 0.96f else 0.82f
        b.addWheelCylinder(-offsetX, 0.28f, offsetZ, 0.30f, 0.24f, 0.08f, 0.09f, 0.11f, rimR, rimG, rimB)
        b.addWheelCylinder(offsetX, 0.28f, offsetZ, 0.30f, 0.24f, 0.08f, 0.09f, 0.11f, rimR, rimG, rimB)
        b.addWheelCylinder(-offsetX, 0.28f, -offsetZ, 0.30f, 0.24f, 0.08f, 0.09f, 0.11f, rimR, rimG, rimB)
        b.addWheelCylinder(offsetX, 0.28f, -offsetZ, 0.30f, 0.24f, 0.08f, 0.09f, 0.11f, rimR, rimG, rimB)
    }
}
