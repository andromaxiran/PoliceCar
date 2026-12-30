package com.example.game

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
    private val data = ArrayList<Float>(2048)

    fun addBox(
        cx: Float,
        cy: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f

        // Top (+Y)
        addQuad(
            cx - hx, cy + hy, cz - hz,
            cx + hx, cy + hy, cz - hz,
            cx + hx, cy + hy, cz + hz,
            cx - hx, cy + hy, cz + hz,
            0f, 1f, 0f, r * 1.08f, g * 1.08f, b * 1.08f,
        )
        // Bottom (-Y)
        addQuad(
            cx - hx, cy - hy, cz + hz,
            cx + hx, cy - hy, cz + hz,
            cx + hx, cy - hy, cz - hz,
            cx - hx, cy - hy, cz - hz,
            0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f,
        )
        // Front (+Z)
        addQuad(
            cx - hx, cy - hy, cz + hz,
            cx - hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz + hz,
            cx + hx, cy - hy, cz + hz,
            0f, 0f, 1f, r * 0.94f, g * 0.94f, b * 0.94f,
        )
        // Back (-Z)
        addQuad(
            cx + hx, cy - hy, cz - hz,
            cx + hx, cy + hy, cz - hz,
            cx - hx, cy + hy, cz - hz,
            cx - hx, cy - hy, cz - hz,
            0f, 0f, -1f, r * 0.88f, g * 0.88f, b * 0.88f,
        )
        // Left (-X)
        addQuad(
            cx - hx, cy - hy, cz - hz,
            cx - hx, cy + hy, cz - hz,
            cx - hx, cy + hy, cz + hz,
            cx - hx, cy - hy, cz + hz,
            -1f, 0f, 0f, r * 0.80f, g * 0.80f, b * 0.80f,
        )
        // Right (+X)
        addQuad(
            cx + hx, cy - hy, cz + hz,
            cx + hx, cy + hy, cz + hz,
            cx + hx, cy + hy, cz - hz,
            cx + hx, cy - hy, cz - hz,
            1f, 0f, 0f, r * 0.84f, g * 0.84f, b * 0.84f,
        )
    }

    fun addSlopedBox(
        cx: Float,
        cy: Float,
        cz: Float,
        sxBottom: Float,
        sxTop: Float,
        sy: Float,
        szBottom: Float,
        szTop: Float,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val hxb = sxBottom * 0.5f
        val hxt = sxTop * 0.5f
        val hy = sy * 0.5f
        val hzb = szBottom * 0.5f
        val hzt = szTop * 0.5f

        // Top
        addQuad(
            cx - hxt, cy + hy, cz - hzt,
            cx + hxt, cy + hy, cz - hzt,
            cx + hxt, cy + hy, cz + hzt,
            cx - hxt, cy + hy, cz + hzt,
            0f, 1f, 0f, r, g, b,
        )
        // Front slope (+Z)
        addQuad(
            cx - hxb, cy - hy, cz + hzb,
            cx - hxt, cy + hy, cz + hzt,
            cx + hxt, cy + hy, cz + hzt,
            cx + hxb, cy - hy, cz + hzb,
            0f, 0.45f, 0.89f, r * 0.92f, g * 0.92f, b * 0.92f,
        )
        // Rear slope (-Z)
        addQuad(
            cx + hxb, cy - hy, cz - hzb,
            cx + hxt, cy + hy, cz - hzt,
            cx - hxt, cy + hy, cz - hzt,
            cx - hxb, cy - hy, cz - hzb,
            0f, 0.55f, -0.83f, r * 0.85f, g * 0.85f, b * 0.85f,
        )
        // Left (-X)
        addQuad(
            cx - hxb, cy - hy, cz - hzb,
            cx - hxt, cy + hy, cz - hzt,
            cx - hxt, cy + hy, cz + hzt,
            cx - hxb, cy - hy, cz + hzb,
            -0.9f, 0.3f, 0f, r * 0.76f, g * 0.76f, b * 0.76f,
        )
        // Right (+X)
        addQuad(
            cx + hxb, cy - hy, cz + hzb,
            cx + hxt, cy + hy, cz + hzt,
            cx + hxt, cy + hy, cz - hzt,
            cx + hxb, cy - hy, cz - hzb,
            0.9f, 0.3f, 0f, r * 0.80f, g * 0.80f, b * 0.80f,
        )
    }

    fun addWheelCylinder(
        cx: Float,
        cy: Float,
        cz: Float,
        radius: Float,
        width: Float,
        tireR: Float,
        tireG: Float,
        tireB: Float,
        rimR: Float,
        rimG: Float,
        rimB: Float,
    ) {
        val segments = 10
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

            // Outer tire tread
            addQuad(
                cx - hx, y0, z0,
                cx + hx, y0, z0,
                cx + hx, y1, z1,
                cx - hx, y1, z1,
                0f, ny, nz, tireR, tireG, tireB,
            )

            // Sidewall & alloy rim wedges on both left and right faces
            val rimRadius = radius * 0.58f
            val ry0 = cy + sin(a0).toFloat() * rimRadius
            val rz0 = cz + cos(a0).toFloat() * rimRadius
            val ry1 = cy + sin(a1).toFloat() * rimRadius
            val rz1 = cz + cos(a1).toFloat() * rimRadius

            // Outer (-X) and (+X) rim discs
            addTri(cx - hx - 0.01f, cy, cz, cx - hx - 0.01f, ry1, rz1, cx - hx - 0.01f, ry0, rz0, -1f, 0f, 0f, rimR, rimG, rimB)
            addTri(cx + hx + 0.01f, cy, cz, cx + hx + 0.01f, ry0, rz0, cx + hx + 0.01f, ry1, rz1, 1f, 0f, 0f, rimR, rimG, rimB)

            // Tire sidewall ring
            addQuad(
                cx - hx, ry0, rz0,
                cx - hx, ry1, rz1,
                cx - hx, y1, z1,
                cx - hx, y0, z0,
                -1f, 0f, 0f, tireR * 1.15f, tireG * 1.15f, tireB * 1.15f,
            )
            addQuad(
                cx + hx, y0, z0,
                cx + hx, y1, z1,
                cx + hx, ry1, rz1,
                cx + hx, ry0, rz0,
                1f, 0f, 0f, tireR * 1.15f, tireG * 1.15f, tireB * 1.15f,
            )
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

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        data.add(x)
        data.add(y)
        data.add(z)
        data.add(nx)
        data.add(ny)
        data.add(nz)
        data.add(r.coerceIn(0f, 1.25f))
        data.add(g.coerceIn(0f, 1.25f))
        data.add(b.coerceIn(0f, 1.25f))
    }

    fun build(): ColorMesh {
        val arr = FloatArray(data.size) { data[it] }
        val buf = ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(arr)
        buf.position(0)
        return ColorMesh(buf, arr.size / ColorMesh.FLOATS_PER_VERTEX)
    }
}

object MeshFactory {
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
        val bodyWidth = if (isSupercar) 1.92f else if (isBenz) 1.84f else 1.78f
        val carLength = if (isBenz) 4.40f else 4.20f

        // Lower chassis & side skirts
        b.addBox(0f, 0.40f, 0f, bodyWidth, bodyHeight, carLength, br, bg, bb)
        b.addBox(0f, 0.19f, 0f, bodyWidth + 0.04f, 0.10f, carLength - 0.15f, 0.12f, 0.14f, 0.18f)

        // Sculpted hood & rear trunk decklid
        val deckY = 0.40f + bodyHeight * 0.5f + 0.04f
        b.addSlopedBox(
            cx = 0f, cy = deckY, cz = carLength * 0.28f,
            sxBottom = bodyWidth - 0.04f, sxTop = bodyWidth - 0.16f,
            sy = 0.10f, szBottom = 1.45f, szTop = 1.18f,
            r = br, g = bg, b = bb,
        )
        b.addSlopedBox(
            cx = 0f, cy = deckY + 0.01f, cz = -carLength * 0.33f,
            sxBottom = bodyWidth - 0.04f, sxTop = bodyWidth - 0.18f,
            sy = 0.10f, szBottom = 1.05f, szTop = 0.85f,
            r = br, g = bg, b = bb,
        )

        // Police door & fender stripe livery
        b.addBox(0f, 0.44f, -0.05f, bodyWidth + 0.03f, 0.22f, 2.15f, sr, sg, sb)
        // Crisp white/gold badge stripe along lower door edge
        b.addBox(0f, 0.30f, -0.05f, bodyWidth + 0.04f, 0.06f, 2.35f, 0.96f, 0.78f, 0.18f)
        // Hood V-stripe / badge panel
        b.addBox(0f, deckY + 0.055f, carLength * 0.26f, 0.78f, 0.02f, 1.12f, sr, sg, sb)
        // Rear trunk police accent strip
        b.addBox(0f, deckY + 0.06f, -carLength * 0.34f, bodyWidth - 0.22f, 0.02f, 0.34f, sr, sg, sb)

        // Cabin greenhouse (dark tinted glass)
        val cabinBaseY = 0.40f + bodyHeight * 0.5f + 0.06f
        val cabinH = if (isSupercar) 0.44f else 0.54f
        b.addSlopedBox(
            cx = 0f,
            cy = cabinBaseY + cabinH * 0.5f,
            cz = -0.18f,
            sxBottom = bodyWidth - 0.16f,
            sxTop = bodyWidth - 0.48f,
            sy = cabinH,
            szBottom = 2.18f,
            szTop = 1.38f,
            r = 0.08f,
            g = 0.12f,
            b = 0.20f,
        )
        // Painted roof cap + panoramic dark glass sunroof
        val roofY = cabinBaseY + cabinH + 0.02f
        b.addBox(0f, roofY, -0.22f, bodyWidth - 0.46f, 0.06f, 1.32f, br, bg, bb)
        b.addBox(0f, roofY + 0.032f, -0.05f, bodyWidth - 0.74f, 0.015f, 0.55f, 0.06f, 0.09f, 0.14f)

        // Chrome window beltline trim (especially signature for Benz Elegance)
        if (isBenz) {
            b.addBox(0f, cabinBaseY, -0.18f, bodyWidth - 0.12f, 0.035f, 2.24f, 0.86f, 0.90f, 0.95f)
            // Classic upright Mercedes hood ornament star pedestal
            b.addBox(0f, deckY + 0.10f, carLength * 0.45f, 0.04f, 0.10f, 0.04f, 0.92f, 0.95f, 1.0f)
            b.addBox(0f, deckY + 0.15f, carLength * 0.45f, 0.09f, 0.06f, 0.02f, 0.95f, 0.97f, 1.0f)
        }

        // Side Mirrors (Left & Right)
        val mirrorY = cabinBaseY + 0.06f
        b.addBox(-bodyWidth * 0.5f - 0.10f, mirrorY, 0.45f, 0.20f, 0.11f, 0.14f, br, bg, bb)
        b.addBox(bodyWidth * 0.5f + 0.10f, mirrorY, 0.45f, 0.20f, 0.11f, 0.14f, br, bg, bb)

        // Multi-module Roof Police Siren Lightbar with chrome mounting feet
        val barY = roofY + 0.11f
        b.addBox(-0.46f, roofY + 0.05f, -0.22f, 0.14f, 0.06f, 0.22f, 0.78f, 0.82f, 0.88f)
        b.addBox(0.46f, roofY + 0.05f, -0.22f, 0.14f, 0.06f, 0.22f, 0.78f, 0.82f, 0.88f)
        b.addBox(-0.36f, barY, -0.22f, 0.44f, 0.11f, 0.26f, 1.0f, 0.10f, 0.18f)
        b.addBox(0f, barY, -0.22f, 0.28f, 0.10f, 0.26f, 0.92f, 0.96f, 1.0f)
        b.addBox(0.36f, barY, -0.22f, 0.44f, 0.11f, 0.26f, 0.10f, 0.52f, 1.0f)

        // Front Grille & Headlights (unique per model)
        val frontZ = carLength * 0.5f + 0.01f
        if (isBenz) {
            // Benz Elegance slatted chrome grille + quad-look twin headlights
            b.addBox(0f, 0.43f, frontZ, 0.72f, 0.24f, 0.05f, 0.75f, 0.80f, 0.86f)
            b.addBox(0f, 0.43f, frontZ + 0.02f, 0.62f, 0.04f, 0.02f, 0.92f, 0.95f, 1.0f)
            b.addBox(-0.62f, 0.44f, frontZ, 0.34f, 0.15f, 0.05f, 1.0f, 0.96f, 0.84f)
            b.addBox(0.62f, 0.44f, frontZ, 0.34f, 0.15f, 0.05f, 1.0f, 0.96f, 0.84f)
        } else {
            // Samand / 405 / Dena wide grille + xenon headlights + amber fog lamps
            b.addBox(0f, 0.41f, frontZ, 0.76f, 0.18f, 0.04f, 0.12f, 0.14f, 0.18f)
            if (isSamand) {
                b.addBox(0f, 0.41f, frontZ + 0.02f, 0.66f, 0.03f, 0.02f, 0.80f, 0.84f, 0.90f)
            }
            b.addBox(-0.60f, 0.44f, frontZ, 0.34f, 0.13f, 0.04f, 1.0f, 0.94f, 0.80f)
            b.addBox(0.60f, 0.44f, frontZ, 0.34f, 0.13f, 0.04f, 1.0f, 0.94f, 0.80f)
            b.addBox(-0.64f, 0.25f, frontZ, 0.18f, 0.07f, 0.04f, 1.0f, 0.72f, 0.15f)
            b.addBox(0.64f, 0.25f, frontZ, 0.18f, 0.07f, 0.04f, 1.0f, 0.72f, 0.15f)
        }

        // Rear Fascia: Wraparound Taillights, Iranian-style Police Plate, Bumper & Quad/Dual Exhausts
        val rearZ = -carLength * 0.5f - 0.015f
        b.addBox(-0.64f, 0.48f, rearZ, 0.42f, 0.14f, 0.06f, 1.0f, 0.10f, 0.12f)
        b.addBox(0.64f, 0.48f, rearZ, 0.42f, 0.14f, 0.06f, 1.0f, 0.10f, 0.12f)
        // Amber turn-signal accents on taillights
        b.addBox(-0.76f, 0.53f, rearZ - 0.01f, 0.16f, 0.05f, 0.05f, 1.0f, 0.65f, 0.10f)
        b.addBox(0.76f, 0.53f, rearZ - 0.01f, 0.16f, 0.05f, 0.05f, 1.0f, 0.65f, 0.10f)
        // Center trunk chrome bar & third brake light
        b.addBox(0f, 0.54f, rearZ, 0.62f, 0.04f, 0.04f, 0.85f, 0.88f, 0.94f)
        b.addBox(0f, cabinBaseY + 0.06f, -carLength * 0.28f, 0.44f, 0.04f, 0.06f, 1.0f, 0.12f, 0.12f)

        // Rear License Plate (white plate with blue left Iran strip)
        b.addBox(0f, 0.37f, rearZ - 0.01f, 0.46f, 0.12f, 0.04f, 0.95f, 0.96f, 0.98f)
        b.addBox(0.18f, 0.37f, rearZ - 0.015f, 0.08f, 0.12f, 0.04f, 0.10f, 0.36f, 0.88f)

        // Rear bumper, diffuser & dual chrome exhausts
        b.addBox(0f, 0.22f, rearZ, bodyWidth + 0.03f, 0.18f, 0.12f, 0.13f, 0.15f, 0.19f)
        b.addBox(-0.48f, 0.18f, rearZ - 0.06f, 0.15f, 0.10f, 0.12f, 0.78f, 0.83f, 0.90f)
        b.addBox(0.48f, 0.18f, rearZ - 0.06f, 0.15f, 0.10f, 0.12f, 0.78f, 0.83f, 0.90f)

        // Rear Spoiler (sports/interceptor models)
        if (hasSpoiler) {
            val spY = deckY + 0.22f
            b.addBox(-0.58f, spY - 0.10f, -carLength * 0.45f, 0.08f, 0.20f, 0.16f, sr, sg, sb)
            b.addBox(0.58f, spY - 0.10f, -carLength * 0.45f, 0.08f, 0.20f, 0.16f, sr, sg, sb)
            b.addBox(0f, spY, -carLength * 0.46f, bodyWidth - 0.08f, 0.06f, 0.28f, sr, sg, sb)
        }

        // Detailed 10-segment Wheels with silver alloy rims
        addDetailedWheels(b, bodyWidth * 0.5f - 0.02f, carLength * 0.31f, isBenz || isSupercar)
        return b.build()
    }

    fun buildCivilianOrCriminalMesh(
        colorHex: Int,
        lengthScale: Float,
        widthScale: Float,
        heightScale: Float,
        isTruck: Boolean,
        isSporty: Boolean,
    ): ColorMesh {
        val b = MeshBuilder()
        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val bl = (colorHex and 0xFF) / 255f

        val w = 1.74f * widthScale
        val l = 4.05f * lengthScale

        if (isTruck) {
            b.addBox(0f, 0.72f, l * 0.28f, w * 0.92f, 1.05f, l * 0.34f, r, g, bl)
            b.addBox(0f, 0.92f, l * 0.35f, w * 0.84f, 0.48f, l * 0.22f, 0.12f, 0.18f, 0.26f)
            b.addBox(0f, 1.18f, -l * 0.16f, w, 1.68f, l * 0.62f, 0.92f, 0.93f, 0.96f)
            b.addBox(0f, 1.18f, -l * 0.47f, w * 0.88f, 0.12f, 0.05f, 0.85f, 0.22f, 0.15f)
            b.addBox(-w * 0.36f, 0.45f, -l * 0.48f, 0.32f, 0.14f, 0.06f, 1.0f, 0.15f, 0.10f)
            b.addBox(w * 0.36f, 0.45f, -l * 0.48f, 0.32f, 0.14f, 0.06f, 1.0f, 0.15f, 0.10f)
            addDetailedWheels(b, w * 0.48f, l * 0.32f, sportyRims = false)
        } else {
            val h = 0.48f * heightScale
            b.addBox(0f, 0.40f, 0f, w, h, l, r, g, bl)
            b.addBox(0f, 0.18f, 0f, w + 0.03f, 0.09f, l - 0.1f, 0.10f, 0.12f, 0.16f)

            val cabinY = 0.40f + h * 0.5f + 0.26f * heightScale
            b.addSlopedBox(
                cx = 0f,
                cy = cabinY,
                cz = -0.18f * lengthScale,
                sxBottom = w - 0.16f,
                sxTop = w - 0.46f,
                sy = 0.52f * heightScale,
                szBottom = l * 0.52f,
                szTop = l * 0.34f,
                r = 0.10f,
                g = 0.15f,
                b = 0.23f,
            )
            b.addBox(0f, cabinY + 0.26f * heightScale, -0.20f * lengthScale, w - 0.46f, 0.06f, l * 0.32f, r, g, bl)

            // Side mirrors
            b.addBox(-w * 0.5f - 0.08f, cabinY - 0.12f, 0.38f * lengthScale, 0.16f, 0.09f, 0.12f, r, g, bl)
            b.addBox(w * 0.5f + 0.08f, cabinY - 0.12f, 0.38f * lengthScale, 0.16f, 0.09f, 0.12f, r, g, bl)

            // Headlights + Taillights + License plate
            b.addBox(-w * 0.34f, 0.44f, l * 0.50f + 0.01f, 0.30f, 0.12f, 0.05f, 1.0f, 0.94f, 0.80f)
            b.addBox(w * 0.34f, 0.44f, l * 0.50f + 0.01f, 0.30f, 0.12f, 0.05f, 1.0f, 0.94f, 0.80f)
            b.addBox(-w * 0.34f, 0.46f, -l * 0.50f - 0.02f, 0.36f, 0.13f, 0.05f, 1.0f, 0.10f, 0.10f)
            b.addBox(w * 0.34f, 0.46f, -l * 0.50f - 0.02f, 0.36f, 0.13f, 0.05f, 1.0f, 0.10f, 0.10f)
            b.addBox(0f, 0.34f, -l * 0.50f - 0.025f, 0.42f, 0.11f, 0.04f, 0.95f, 0.96f, 0.98f)
            b.addBox(0f, 0.21f, -l * 0.50f - 0.02f, w + 0.02f, 0.15f, 0.08f, 0.12f, 0.14f, 0.18f)

            if (isSporty) {
                b.addBox(0f, 0.42f + h * 0.5f + 0.18f, -l * 0.44f, w - 0.10f, 0.06f, 0.24f, r * 0.7f, g * 0.7f, bl * 0.7f)
            }
            addDetailedWheels(b, w * 0.48f, l * 0.31f, sportyRims = isSporty)
        }
        return b.build()
    }

    fun buildLampPostMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 2.8f, 0f, 0.16f, 5.6f, 0.16f, 0.38f, 0.43f, 0.52f)
        b.addBox(-0.6f, 5.55f, 0f, 1.35f, 0.14f, 0.16f, 0.42f, 0.46f, 0.55f)
        b.addBox(-1.15f, 5.42f, 0f, 0.48f, 0.14f, 0.32f, 1.0f, 0.88f, 0.52f)
        return b.build()
    }

    fun buildGuardrailPostMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.45f, 0f, 0.12f, 0.90f, 0.12f, 0.52f, 0.58f, 0.66f)
        b.addBox(0f, 0.72f, 0f, 0.16f, 0.12f, 0.16f, 1.0f, 0.68f, 0.12f)
        return b.build()
    }

    fun buildPineTreeMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addBox(0f, 1.1f, 0f, 0.38f, 2.2f, 0.38f, 0.35f, 0.22f, 0.14f)
        b.addSlopedBox(0f, 2.9f, 0f, 2.6f, 0.4f, 2.2f, 2.6f, 0.4f, 0.09f, 0.36f, 0.18f)
        b.addSlopedBox(0f, 4.3f, 0f, 1.9f, 0.15f, 1.8f, 1.9f, 0.15f, 0.12f, 0.45f, 0.22f)
        return b.build()
    }

    fun buildCityTowerMesh(isIsfahan: Boolean): ColorMesh {
        val b = MeshBuilder()
        if (isIsfahan) {
            b.addBox(0f, 2.5f, 0f, 5.5f, 5.0f, 5.0f, 0.82f, 0.72f, 0.55f)
            b.addSlopedBox(0f, 6.4f, 0f, 4.0f, 0.8f, 2.8f, 4.0f, 0.8f, 0.05f, 0.68f, 0.74f)
            b.addBox(-3.6f, 5.2f, 0f, 0.9f, 10.4f, 0.9f, 0.78f, 0.68f, 0.52f)
            b.addBox(3.6f, 5.2f, 0f, 0.9f, 10.4f, 0.9f, 0.78f, 0.68f, 0.52f)
        } else {
            b.addBox(0f, 6.5f, 0f, 4.6f, 13.0f, 4.6f, 0.18f, 0.23f, 0.35f)
            b.addBox(0f, 6.8f, -2.35f, 3.4f, 10.5f, 0.1f, 0.32f, 0.58f, 0.86f)
            b.addBox(0f, 13.1f, 0f, 2.4f, 0.4f, 2.4f, 0.95f, 0.32f, 0.32f)
        }
        return b.build()
    }

    fun buildMountainRidgeMesh(isDesert: Boolean): ColorMesh {
        val b = MeshBuilder()
        if (isDesert) {
            b.addSlopedBox(0f, 3.5f, 0f, 16f, 4.5f, 7.0f, 12f, 3.5f, 0.62f, 0.44f, 0.28f)
        } else {
            b.addSlopedBox(0f, 6.5f, 0f, 22f, 3.5f, 13.0f, 16f, 2.5f, 0.20f, 0.26f, 0.36f)
            b.addSlopedBox(0f, 11.5f, 0f, 7.2f, 1.0f, 3.5f, 5.4f, 0.8f, 0.86f, 0.90f, 0.96f)
        }
        return b.build()
    }

    fun buildDesertRockMesh(): ColorMesh {
        val b = MeshBuilder()
        b.addSlopedBox(0f, 1.8f, 0f, 5.2f, 2.6f, 3.6f, 4.5f, 2.2f, 0.65f, 0.45f, 0.28f)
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
        val rimR = if (sportyRims) 0.86f else 0.72f
        val rimG = if (sportyRims) 0.88f else 0.75f
        val rimB = if (sportyRims) 0.94f else 0.80f
        b.addWheelCylinder(-offsetX, 0.28f, offsetZ, 0.30f, 0.24f, 0.09f, 0.10f, 0.12f, rimR, rimG, rimB)
        b.addWheelCylinder(offsetX, 0.28f, offsetZ, 0.30f, 0.24f, 0.09f, 0.10f, 0.12f, rimR, rimG, rimB)
        b.addWheelCylinder(-offsetX, 0.28f, -offsetZ, 0.30f, 0.24f, 0.09f, 0.10f, 0.12f, rimR, rimG, rimB)
        b.addWheelCylinder(offsetX, 0.28f, -offsetZ, 0.30f, 0.24f, 0.09f, 0.10f, 0.12f, rimR, rimG, rimB)
    }
}
