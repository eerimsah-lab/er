package com.example.game

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved static/dynamic mesh buffer:
 * [x, y, z, nx, ny, nz, u, v, r, g, b] = 11 floats per vertex.
 */
class GlMesh(
    val buffer: FloatBuffer,
    val vertexCount: Int,
) {
    companion object {
        const val STRIDE_FLOATS = 11
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }
}

class MeshBuilder(initialFloats: Int = 11 * 36) {
    private var data = FloatArray(initialFloats)
    private var count = 0

    private fun ensureCapacity(extra: Int) {
        if (count + extra <= data.size) return
        var newCap = data.size * 2
        while (newCap < count + extra) newCap *= 2
        data = data.copyOf(newCap)
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f,
    ) {
        ensureCapacity(11)
        data[count++] = x
        data[count++] = y
        data[count++] = z
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = u
        data[count++] = v
        data[count++] = r
        data[count++] = g
        data[count++] = b
    }

    fun quad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        u0: Float, v0: Float, u1: Float, v1: Float,
        r0: Float = 1f, g0: Float = 1f, b0: Float = 1f,
        r1: Float = r0, g1: Float = g0, b1: Float = b0,
        r2: Float = r0, g2: Float = g0, b2: Float = b0,
        r3: Float = r0, g3: Float = g0, b3: Float = b0,
    ) {
        // CCW triangle 1
        vertex(x0, y0, z0, nx, ny, nz, u0, v0, r0, g0, b0)
        vertex(x1, y1, z1, nx, ny, nz, u1, v0, r1, g1, b1)
        vertex(x2, y2, z2, nx, ny, nz, u1, v1, r2, g2, b2)
        // CCW triangle 2
        vertex(x0, y0, z0, nx, ny, nz, u0, v0, r0, g0, b0)
        vertex(x2, y2, z2, nx, ny, nz, u1, v1, r2, g2, b2)
        vertex(x3, y3, z3, nx, ny, nz, u0, v1, r3, g3, b3)
    }

    /**
     * Adds an axis-aligned box with subtle baked-style vertical AO gradient (darker at base!).
     */
    fun addBox(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        uvScale: Float = 0.5f,
        cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
        baseAo: Float = 0.68f,
        topBrightness: Float = 1.04f,
    ) {
        val sx = maxX - minX
        val sy = maxY - minY
        val sz = maxZ - minZ
        val ux = sx * uvScale
        val uy = sy * uvScale
        val uz = sz * uvScale
        val br = cr * baseAo; val bg = cg * baseAo; val bb = cb * baseAo
        val tr = cr * topBrightness; val tg = cg * topBrightness; val tb = cb * topBrightness

        // +Z front
        quad(
            minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ,
            0f, 0f, 1f, 0f, uy, ux, 0f,
            br, bg, bb, br, bg, bb, cr, cg, cb, cr, cg, cb,
        )
        // -Z back
        quad(
            maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ,
            0f, 0f, -1f, 0f, uy, ux, 0f,
            br, bg, bb, br, bg, bb, cr, cg, cb, cr, cg, cb,
        )
        // +X right
        quad(
            maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ,
            1f, 0f, 0f, 0f, uy, uz, 0f,
            br, bg, bb, br, bg, bb, cr, cg, cb, cr, cg, cb,
        )
        // -X left
        quad(
            minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ,
            -1f, 0f, 0f, 0f, uy, uz, 0f,
            br, bg, bb, br, bg, bb, cr, cg, cb, cr, cg, cb,
        )
        // +Y top
        quad(
            minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, minX, maxY, minZ,
            0f, 1f, 0f, 0f, 0f, ux, uz,
            tr, tg, tb, tr, tg, tb, tr, tg, tb, tr, tg, tb,
        )
        // -Y bottom
        quad(
            minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ,
            0f, -1f, 0f, 0f, 0f, ux, uz,
            br * 0.7f, bg * 0.7f, bb * 0.7f,
        )
    }

    /**
     * Adds a horizontal floor/liquid quad facing +Y.
     */
    fun addFloorQuad(
        minX: Float, minZ: Float, maxX: Float, maxZ: Float, y: Float,
        uvScale: Float = 0.25f,
        cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
    ) {
        val u = (maxX - minX) * uvScale
        val v = (maxZ - minZ) * uvScale
        quad(
            minX, y, maxZ, maxX, y, maxZ, maxX, y, minZ, minX, y, minZ,
            0f, 1f, 0f, 0f, 0f, u, v, cr, cg, cb,
        )
    }

    /**
     * Adds a cylinder aligned along Y centered at (cx, bottomY..bottomY+height, cz).
     */
    fun addCylinder(
        cx: Float, bottomY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float,
        height: Float, segments: Int = 14,
        cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
        capTop: Boolean = true, capBottom: Boolean = true,
        baseAo: Float = 0.72f,
    ) {
        val topY = bottomY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments * 2f
            val u1 = (i + 1).toFloat() / segments * 2f

            val x0b = cx + c0 * radiusBottom; val z0b = cz + s0 * radiusBottom
            val x1b = cx + c1 * radiusBottom; val z1b = cz + s1 * radiusBottom
            val x0t = cx + c0 * radiusTop; val z0t = cz + s0 * radiusTop
            val x1t = cx + c1 * radiusTop; val z1t = cz + s1 * radiusTop

            val br = cr * baseAo; val bg = cg * baseAo; val bb = cb * baseAo
            quad(
                x0b, bottomY, z0b, x1b, bottomY, z1b, x1t, topY, z1t, x0t, topY, z0t,
                (c0 + c1) * 0.5f, 0f, (s0 + s1) * 0.5f,
                u0, 1f, u1, 0f,
                br, bg, bb, br, bg, bb, cr, cg, cb, cr, cg, cb,
            )
            if (capTop) {
                vertex(cx, topY, cz, 0f, 1f, 0f, 0.5f, 0.5f, cr * 1.05f, cg * 1.05f, cb * 1.05f)
                vertex(x0t, topY, z0t, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, cr, cg, cb)
                vertex(x1t, topY, z1t, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, cr, cg, cb)
            }
            if (capBottom) {
                vertex(cx, bottomY, cz, 0f, -1f, 0f, 0.5f, 0.5f, br, bg, bb)
                vertex(x1b, bottomY, z1b, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, br, bg, bb)
                vertex(x0b, bottomY, z0b, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, br, bg, bb)
            }
        }
    }

    /**
     * Adds a UV sphere centered at (cx, cy, cz).
     */
    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        radius: Float, stacks: Int = 10, slices: Int = 14,
        cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
    ) {
        for (i in 0 until stacks) {
            val phi0 = (i.toFloat() / stacks - 0.5f) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / stacks - 0.5f) * PI.toFloat()
            val y0 = sin(phi0); val r0 = cos(phi0)
            val y1 = sin(phi1); val r1 = cos(phi1)
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks

            for (j in 0 until slices) {
                val t0 = j.toFloat() / slices * 2f * PI.toFloat()
                val t1 = (j + 1).toFloat() / slices * 2f * PI.toFloat()
                val c0 = cos(t0); val s0 = sin(t0)
                val c1 = cos(t1); val s1 = sin(t1)
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices

                val n00x = r0 * c0; val n00z = r0 * s0
                val n01x = r0 * c1; val n01z = r0 * s1
                val n10x = r1 * c0; val n10z = r1 * s1
                val n11x = r1 * c1; val n11z = r1 * s1

                vertex(cx + n00x * radius, cy + y0 * radius, cz + n00z * radius, n00x, y0, n00z, u0, v0, cr, cg, cb)
                vertex(cx + n01x * radius, cy + y0 * radius, cz + n01z * radius, n01x, y0, n01z, u1, v0, cr, cg, cb)
                vertex(cx + n11x * radius, cy + y1 * radius, cz + n11z * radius, n11x, y1, n11z, u1, v1, cr, cg, cb)

                vertex(cx + n00x * radius, cy + y0 * radius, cz + n00z * radius, n00x, y0, n00z, u0, v0, cr, cg, cb)
                vertex(cx + n11x * radius, cy + y1 * radius, cz + n11z * radius, n11x, y1, n11z, u1, v1, cr, cg, cb)
                vertex(cx + n10x * radius, cy + y1 * radius, cz + n10z * radius, n10x, y1, n10z, u0, v1, cr, cg, cb)
            }
        }
    }

    /**
     * Adds a glowing ring (torus) lying in XZ plane centered at (cx, cy, cz).
     */
    fun addTorus(
        cx: Float, cy: Float, cz: Float,
        majorR: Float, minorR: Float,
        majorSegs: Int = 24, minorSegs: Int = 8,
        cr: Float = 1f, cg: Float = 1f, cb: Float = 1f,
    ) {
        for (i in 0 until majorSegs) {
            val a0 = i.toFloat() / majorSegs * 2f * PI.toFloat()
            val a1 = (i + 1).toFloat() / majorSegs * 2f * PI.toFloat()
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            for (j in 0 until minorSegs) {
                val b0 = j.toFloat() / minorSegs * 2f * PI.toFloat()
                val b1 = (j + 1).toFloat() / minorSegs * 2f * PI.toFloat()
                val cb0 = cos(b0); val sb0 = sin(b0)
                val cb1 = cos(b1); val sb1 = sin(b1)

                fun put(ca: Float, sa: Float, cbm: Float, sbm: Float, u: Float, v: Float) {
                    val rr = majorR + minorR * cbm
                    vertex(
                        cx + rr * ca, cy + minorR * sbm, cz + rr * sa,
                        cbm * ca, sbm, cbm * sa,
                        u, v, cr, cg, cb,
                    )
                }
                val u0 = i.toFloat() / majorSegs; val u1 = (i + 1).toFloat() / majorSegs
                val v0 = j.toFloat() / minorSegs; val v1 = (j + 1).toFloat() / minorSegs
                put(ca0, sa0, cb0, sb0, u0, v0)
                put(ca1, sa1, cb0, sb0, u1, v0)
                put(ca1, sa1, cb1, sb1, u1, v1)
                put(ca0, sa0, cb0, sb0, u0, v0)
                put(ca1, sa1, cb1, sb1, u1, v1)
                put(ca0, sa0, cb1, sb1, u0, v1)
            }
        }
    }

    /**
     * Adds an ornate beveled Anatolian column with pedestal base, shaft, and flared capital.
     */
    fun addOrnatePillar(cx: Float, cz: Float, baseY: Float, height: Float, halfW: Float) {
        val pedH = 0.65f
        val capH = 0.72f
        val shaftH = (height - pedH - capH).coerceAtLeast(1f)
        // Pedestal
        addBox(cx - halfW * 1.28f, baseY, cz - halfW * 1.28f, cx + halfW * 1.28f, baseY + pedH, cz + halfW * 1.28f, 0.6f, 0.90f, 0.85f, 0.78f, 0.56f, 1.0f)
        // Collar ring
        addBox(cx - halfW * 1.12f, baseY + pedH, cz - halfW * 1.12f, cx + halfW * 1.12f, baseY + pedH + 0.16f, cz + halfW * 1.12f, 0.8f, 1.0f, 0.86f, 0.58f, 0.8f, 1.05f)
        // Fluted shaft (octagon cylinder looks crisp and architectural)
        addCylinder(cx, baseY + pedH + 0.16f, cz, halfW * 0.92f, halfW * 0.86f, shaftH - 0.16f, 10, 0.98f, 0.95f, 0.89f, false, false, 0.78f)
        // Flared capital
        addBox(cx - halfW * 1.18f, baseY + pedH + shaftH, cz - halfW * 1.18f, cx + halfW * 1.18f, baseY + pedH + shaftH + 0.30f, cz + halfW * 1.18f, 0.8f, 1.0f, 0.86f, 0.56f, 0.82f, 1.04f)
        addBox(cx - halfW * 1.38f, baseY + pedH + shaftH + 0.30f, cz - halfW * 1.38f, cx + halfW * 1.38f, baseY + height, cz + halfW * 1.38f, 0.6f, 0.92f, 0.87f, 0.79f, 0.86f, 1.06f)
    }

    /**
     * Adds a sloped ramp ascending along +Z or -Z or +X or -X for walkable stairs/balconies.
     */
    fun addRampZ(
        minX: Float, maxX: Float, minZ: Float, maxZ: Float,
        yAtMinZ: Float, yAtMaxZ: Float,
        cr: Float = 0.92f, cg: Float = 0.87f, cb: Float = 0.78f,
    ) {
        val dz = maxZ - minZ
        val dy = yAtMaxZ - yAtMinZ
        val len = sqrt(dz * dz + dy * dy).coerceAtLeast(0.001f)
        val ny = dz / len
        val nz = -dy / len
        quad(
            minX, yAtMaxZ, maxZ, maxX, yAtMaxZ, maxZ, maxX, yAtMinZ, minZ, minX, yAtMinZ, minZ,
            0f, ny, nz, 0f, 0f, (maxX - minX) * 0.4f, len * 0.4f, cr, cg, cb,
        )
        // Side triangles
        vertex(minX, 0f, minZ, -1f, 0f, 0f, 0f, 1f, cr * 0.6f, cg * 0.6f, cb * 0.6f)
        vertex(minX, 0f, maxZ, -1f, 0f, 0f, 1f, 1f, cr * 0.6f, cg * 0.6f, cb * 0.6f)
        vertex(minX, yAtMaxZ, maxZ, -1f, 0f, 0f, 1f, 0f, cr * 0.9f, cg * 0.9f, cb * 0.9f)

        vertex(maxX, 0f, maxZ, 1f, 0f, 0f, 1f, 1f, cr * 0.6f, cg * 0.6f, cb * 0.6f)
        vertex(maxX, 0f, minZ, 1f, 0f, 0f, 0f, 1f, cr * 0.6f, cg * 0.6f, cb * 0.6f)
        vertex(maxX, yAtMaxZ, maxZ, 1f, 0f, 0f, 1f, 0f, cr * 0.9f, cg * 0.9f, cb * 0.9f)
    }

    /**
     * Builds a weapon viewmodel star muzzle flash burst.
     */
    fun addMuzzleStar(size: Float) {
        val s = size
        quad(-s, -s, 0f, s, -s, 0f, s, s, 0f, -s, s, 0f, 0f, 0f, 1f, 0f, 0f, 1f, 1f, 1f, 0.88f, 0.50f)
        quad(0f, -s * 0.6f, -s * 1.4f, 0f, s * 0.6f, -s * 1.4f, 0f, s * 0.35f, s * 0.4f, 0f, -s * 0.35f, s * 0.4f, 1f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 0.95f, 0.65f)
        quad(-s * 0.6f, 0f, -s * 1.4f, s * 0.6f, 0f, -s * 1.4f, s * 0.35f, 0f, s * 0.4f, -s * 0.35f, 0f, s * 0.4f, 0f, 1f, 0f, 0f, 0f, 1f, 1f, 1f, 0.80f, 0.35f)
    }

    fun build(): GlMesh {
        val bb = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data, 0, count)
        fb.position(0)
        return GlMesh(fb, count / GlMesh.STRIDE_FLOATS)
    }

    val isEmpty: Boolean get() = count == 0
}
