package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / FLOATS_PER_VERTEX
    val vboId: Int

    init {
        val buffer = ByteBuffer
            .allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        if (vboId != 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER,
                vertices.size * 4,
                buffer,
                GLES20.GL_STATIC_DRAW
            )
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        }
    }

    companion object {
        const val FLOATS_PER_VERTEX = 8 // x, y, z, nx, ny, nz, u, v
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

object GlMeshBuilder {

    fun createTexturedBox(uvScaleX: Float = 1f, uvScaleY: Float = 1f, uvScaleZ: Float = 1f): MeshData {
        val h = 0.5f
        val verts = floatArrayOf(
            // Front (+Z)
            -h, -h,  h,  0f, 0f, 1f,  0f, uvScaleY,
             h, -h,  h,  0f, 0f, 1f,  uvScaleX, uvScaleY,
             h,  h,  h,  0f, 0f, 1f,  uvScaleX, 0f,
            -h, -h,  h,  0f, 0f, 1f,  0f, uvScaleY,
             h,  h,  h,  0f, 0f, 1f,  uvScaleX, 0f,
            -h,  h,  h,  0f, 0f, 1f,  0f, 0f,
            // Back (-Z)
             h, -h, -h,  0f, 0f, -1f, 0f, uvScaleY,
            -h, -h, -h,  0f, 0f, -1f, uvScaleX, uvScaleY,
            -h,  h, -h,  0f, 0f, -1f, uvScaleX, 0f,
             h, -h, -h,  0f, 0f, -1f, 0f, uvScaleY,
            -h,  h, -h,  0f, 0f, -1f, uvScaleX, 0f,
             h,  h, -h,  0f, 0f, -1f, 0f, 0f,
            // Right (+X)
             h, -h,  h,  1f, 0f, 0f,  0f, uvScaleY,
             h, -h, -h,  1f, 0f, 0f,  uvScaleZ, uvScaleY,
             h,  h, -h,  1f, 0f, 0f,  uvScaleZ, 0f,
             h, -h,  h,  1f, 0f, 0f,  0f, uvScaleY,
             h,  h, -h,  1f, 0f, 0f,  uvScaleZ, 0f,
             h,  h,  h,  1f, 0f, 0f,  0f, 0f,
            // Left (-X)
            -h, -h, -h, -1f, 0f, 0f,  0f, uvScaleY,
            -h, -h,  h, -1f, 0f, 0f,  uvScaleZ, uvScaleY,
            -h,  h,  h, -1f, 0f, 0f,  uvScaleZ, 0f,
            -h, -h, -h, -1f, 0f, 0f,  0f, uvScaleY,
            -h,  h,  h, -1f, 0f, 0f,  uvScaleZ, 0f,
            -h,  h, -h, -1f, 0f, 0f,  0f, 0f,
            // Top (+Y)
            -h,  h,  h,  0f, 1f, 0f,  0f, uvScaleZ,
             h,  h,  h,  0f, 1f, 0f,  uvScaleX, uvScaleZ,
             h,  h, -h,  0f, 1f, 0f,  uvScaleX, 0f,
            -h,  h,  h,  0f, 1f, 0f,  0f, uvScaleZ,
             h,  h, -h,  0f, 1f, 0f,  uvScaleX, 0f,
            -h,  h, -h,  0f, 1f, 0f,  0f, 0f,
            // Bottom (-Y)
            -h, -h, -h,  0f, -1f, 0f, 0f, uvScaleZ,
             h, -h, -h,  0f, -1f, 0f, uvScaleX, uvScaleZ,
             h, -h,  h,  0f, -1f, 0f, uvScaleX, 0f,
            -h, -h, -h,  0f, -1f, 0f, 0f, uvScaleZ,
             h, -h,  h,  0f, -1f, 0f, uvScaleX, 0f,
            -h, -h,  h,  0f, -1f, 0f, 0f, 0f
        )
        return MeshData(verts)
    }

    /**
     * Smooth cylinder along Y axis (-0.5 to +0.5), with optional top/bottom taper.
     */
    fun createCylinder(
        segments: Int = 12,
        topRadius: Float = 0.5f,
        bottomRadius: Float = 0.5f
    ): MeshData {
        val list = ArrayList<Float>(segments * 12 * 8)
        fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(u); list.add(v)
        }

        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            val bx0 = c0 * bottomRadius; val bz0 = s0 * bottomRadius
            val bx1 = c1 * bottomRadius; val bz1 = s1 * bottomRadius
            val tx0 = c0 * topRadius; val tz0 = s0 * topRadius
            val tx1 = c1 * topRadius; val tz1 = s1 * topRadius

            val slopeY = (bottomRadius - topRadius)
            val nLen0 = sqrt(c0 * c0 + slopeY * slopeY + s0 * s0).coerceAtLeast(1e-5f)
            val nLen1 = sqrt(c1 * c1 + slopeY * slopeY + s1 * s1).coerceAtLeast(1e-5f)

            // Side quad (CCW facing outward)
            push(bx1, -0.5f, bz1, c1 / nLen1, slopeY / nLen1, s1 / nLen1, u1, 1f)
            push(bx0, -0.5f, bz0, c0 / nLen0, slopeY / nLen0, s0 / nLen0, u0, 1f)
            push(tx0, 0.5f, tz0, c0 / nLen0, slopeY / nLen0, s0 / nLen0, u0, 0f)

            push(bx1, -0.5f, bz1, c1 / nLen1, slopeY / nLen1, s1 / nLen1, u1, 1f)
            push(tx0, 0.5f, tz0, c0 / nLen0, slopeY / nLen0, s0 / nLen0, u0, 0f)
            push(tx1, 0.5f, tz1, c1 / nLen1, slopeY / nLen1, s1 / nLen1, u1, 0f)

            // Top cap
            if (topRadius > 0.001f) {
                push(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
                push(tx1, 0.5f, tz1, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)
                push(tx0, 0.5f, tz0, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f)
            }

            // Bottom cap
            if (bottomRadius > 0.001f) {
                push(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
                push(bx0, -0.5f, bz0, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f)
                push(bx1, -0.5f, bz1, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)
            }
        }
        return MeshData(list.toFloatArray())
    }

    /**
     * Smooth UV sphere centered at (0,0,0) with diameter 1 (radius 0.5).
     */
    fun createSphere(latBands: Int = 8, lonBands: Int = 10): MeshData {
        val list = ArrayList<Float>(latBands * lonBands * 6 * 8)
        fun push(x: Float, y: Float, z: Float, u: Float, v: Float) {
            list.add(x * 0.5f); list.add(y * 0.5f); list.add(z * 0.5f)
            list.add(x); list.add(y); list.add(z)
            list.add(u); list.add(v)
        }

        for (lat in 0 until latBands) {
            val theta0 = (lat * PI / latBands).toFloat()
            val theta1 = ((lat + 1) * PI / latBands).toFloat()
            val sinT0 = sin(theta0); val cosT0 = cos(theta0)
            val sinT1 = sin(theta1); val cosT1 = cos(theta1)
            val v0 = lat.toFloat() / latBands
            val v1 = (lat + 1).toFloat() / latBands

            for (lon in 0 until lonBands) {
                val phi0 = (lon * 2.0 * PI / lonBands).toFloat()
                val phi1 = ((lon + 1) * 2.0 * PI / lonBands).toFloat()
                val u0 = lon.toFloat() / lonBands
                val u1 = (lon + 1).toFloat() / lonBands

                val x00 = cos(phi0) * sinT0; val y00 = cosT0; val z00 = sin(phi0) * sinT0
                val x10 = cos(phi1) * sinT0; val y10 = cosT0; val z10 = sin(phi1) * sinT0
                val x01 = cos(phi0) * sinT1; val y01 = cosT1; val z01 = sin(phi0) * sinT1
                val x11 = cos(phi1) * sinT1; val y11 = cosT1; val z11 = sin(phi1) * sinT1

                push(x00, y00, z00, u0, v0)
                push(x10, y10, z10, u1, v0)
                push(x11, y11, z11, u1, v1)

                push(x00, y00, z00, u0, v0)
                push(x11, y11, z11, u1, v1)
                push(x01, y01, z01, u0, v1)
            }
        }
        return MeshData(list.toFloatArray())
    }

    /**
     * Flat circular disc in XZ plane (for soft character shadows & team rings).
     */
    fun createDisc(segments: Int = 14): MeshData {
        val list = ArrayList<Float>(segments * 3 * 8)
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cos(a0) * 0.5f; val z0 = sin(a0) * 0.5f
            val x1 = cos(a1) * 0.5f; val z1 = sin(a1) * 0.5f
            list.add(0f); list.add(0f); list.add(0f); list.add(0f); list.add(1f); list.add(0f); list.add(0.5f); list.add(0.5f)
            list.add(x1); list.add(0f); list.add(z1); list.add(0f); list.add(1f); list.add(0f); list.add(0.5f + x1); list.add(0.5f + z1)
            list.add(x0); list.add(0f); list.add(z0); list.add(0f); list.add(1f); list.add(0f); list.add(0.5f + x0); list.add(0.5f + z0)
        }
        return MeshData(list.toFloatArray())
    }

    fun createBatchedBoxes(boxes: List<MapBox>, tileSize: Float = 2.4f): MeshData {
        val totalFloats = boxes.size * 36 * MeshData.FLOATS_PER_VERTEX
        val out = FloatArray(totalFloats)
        var idx = 0

        for (b in boxes) {
            val ux = (b.sizeX / tileSize).coerceAtLeast(1f)
            val uy = (b.sizeY / tileSize).coerceAtLeast(1f)
            val uz = (b.sizeZ / tileSize).coerceAtLeast(1f)

            val x0 = b.minX; val x1 = b.maxX
            val y0 = b.minY; val y1 = b.maxY
            val z0 = b.minZ; val z1 = b.maxZ

            fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
                out[idx++] = x; out[idx++] = y; out[idx++] = z
                out[idx++] = nx; out[idx++] = ny; out[idx++] = nz
                out[idx++] = u; out[idx++] = vv
            }

            v(x0, y0, z1, 0f, 0f, 1f, 0f, uy); v(x1, y0, z1, 0f, 0f, 1f, ux, uy); v(x1, y1, z1, 0f, 0f, 1f, ux, 0f)
            v(x0, y0, z1, 0f, 0f, 1f, 0f, uy); v(x1, y1, z1, 0f, 0f, 1f, ux, 0f); v(x0, y1, z1, 0f, 0f, 1f, 0f, 0f)

            v(x1, y0, z0, 0f, 0f, -1f, 0f, uy); v(x0, y0, z0, 0f, 0f, -1f, ux, uy); v(x0, y1, z0, 0f, 0f, -1f, ux, 0f)
            v(x1, y0, z0, 0f, 0f, -1f, 0f, uy); v(x0, y1, z0, 0f, 0f, -1f, ux, 0f); v(x1, y1, z0, 0f, 0f, -1f, 0f, 0f)

            v(x1, y0, z1, 1f, 0f, 0f, 0f, uy); v(x1, y0, z0, 1f, 0f, 0f, uz, uy); v(x1, y1, z0, 1f, 0f, 0f, uz, 0f)
            v(x1, y0, z1, 1f, 0f, 0f, 0f, uy); v(x1, y1, z0, 1f, 0f, 0f, uz, 0f); v(x1, y1, z1, 1f, 0f, 0f, 0f, 0f)

            v(x0, y0, z0, -1f, 0f, 0f, 0f, uy); v(x0, y0, z1, -1f, 0f, 0f, uz, uy); v(x0, y1, z1, -1f, 0f, 0f, uz, 0f)
            v(x0, y0, z0, -1f, 0f, 0f, 0f, uy); v(x0, y1, z1, -1f, 0f, 0f, uz, 0f); v(x0, y1, z0, -1f, 0f, 0f, 0f, 0f)

            v(x0, y1, z1, 0f, 1f, 0f, 0f, uz); v(x1, y1, z1, 0f, 1f, 0f, ux, uz); v(x1, y1, z0, 0f, 1f, 0f, ux, 0f)
            v(x0, y1, z1, 0f, 1f, 0f, 0f, uz); v(x1, y1, z0, 0f, 1f, 0f, ux, 0f); v(x0, y1, z0, 0f, 1f, 0f, 0f, 0f)

            v(x0, y0, z0, 0f, -1f, 0f, 0f, uz); v(x1, y0, z0, 0f, -1f, 0f, ux, uz); v(x1, y0, z1, 0f, -1f, 0f, ux, 0f)
            v(x0, y0, z0, 0f, -1f, 0f, 0f, uz); v(x1, y0, z1, 0f, -1f, 0f, ux, 0f); v(x0, y0, z1, 0f, -1f, 0f, 0f, 0f)
        }
        return MeshData(out)
    }

    /**
     * Open-ended hollow cylinder (visible from both inside and outside) for the Battle Royale Storm Wall.
     */
    fun createOpenCylinder(segments: Int = 32): MeshData {
        val list = ArrayList<Float>(segments * 12 * 8)
        fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(u); list.add(v)
        }
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            // Outer face
            push(x1, 0f, z1, x1, 0f, z1, u1, 1f)
            push(x0, 0f, z0, x0, 0f, z0, u0, 1f)
            push(x0, 1f, z0, x0, 0f, z0, u0, 0f)
            push(x1, 0f, z1, x1, 0f, z1, u1, 1f)
            push(x0, 1f, z0, x0, 0f, z0, u0, 0f)
            push(x1, 1f, z1, x1, 0f, z1, u1, 0f)
            // Inner face
            push(x0, 0f, z0, -x0, 0f, -z0, u0, 1f)
            push(x1, 0f, z1, -x1, 0f, -z1, u1, 1f)
            push(x0, 1f, z0, -x0, 0f, -z0, u0, 0f)
            push(x1, 0f, z1, -x1, 0f, -z1, u1, 1f)
            push(x1, 1f, z1, -x1, 0f, -z1, u1, 0f)
            push(x0, 1f, z0, -x0, 0f, -z0, u0, 0f)
        }
        return MeshData(list.toFloatArray())
    }

    fun createGroundPlane(halfW: Float, halfD: Float, tileSize: Float): MeshData {
        val uMax = (halfW * 2f) / tileSize
        val vMax = (halfD * 2f) / tileSize
        val verts = floatArrayOf(
            -halfW, 0f,  halfD, 0f, 1f, 0f, 0f, vMax,
             halfW, 0f,  halfD, 0f, 1f, 0f, uMax, vMax,
             halfW, 0f, -halfD, 0f, 1f, 0f, uMax, 0f,
            -halfW, 0f,  halfD, 0f, 1f, 0f, 0f, vMax,
             halfW, 0f, -halfD, 0f, 1f, 0f, uMax, 0f,
            -halfW, 0f, -halfD, 0f, 1f, 0f, 0f, 0f
        )
        return MeshData(verts)
    }

    /**
     * Generates a true multi-bevel hollow-ground knife blade oriented along -Z (0 to -1),
     * spine along +Y, razor cutting edge along -Y.
     * Supports straight bayonet/tactical blades (curveY = 0f), upward katana curve (curveY > 0),
     * and downward karambit claw curvature (curveY < 0).
     */
    fun buildKnifeBladeVertices(curveY: Float = 0f, widthScale: Float = 1f): FloatArray {
        val list = ArrayList<Float>(1200)
        fun pushTri(
            ax: Float, ay: Float, az: Float, au: Float, av: Float,
            bx: Float, by: Float, bz: Float, bu: Float, bv: Float,
            cx: Float, cy: Float, cz: Float, cu: Float, cv: Float,
            outX: Float, outY: Float, outZ: Float
        ) {
            val e1x = bx - ax; val e1y = by - ay; val e1z = bz - az
            val e2x = cx - ax; val e2y = cy - ay; val e2z = cz - az
            var nx = e1y * e2z - e1z * e2y
            var ny = e1z * e2x - e1x * e2z
            var nz = e1x * e2y - e1y * e2x
            val dot = nx * outX + ny * outY + nz * outZ
            val flip = dot < 0f
            if (flip) {
                nx = -nx; ny = -ny; nz = -nz
            }
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
            nx /= nLen; ny /= nLen; nz /= nLen
            if (!flip) {
                list.add(ax); list.add(ay); list.add(az); list.add(nx); list.add(ny); list.add(nz); list.add(au); list.add(av)
                list.add(bx); list.add(by); list.add(bz); list.add(nx); list.add(ny); list.add(nz); list.add(bu); list.add(bv)
                list.add(cx); list.add(cy); list.add(cz); list.add(nx); list.add(ny); list.add(nz); list.add(cu); list.add(cv)
            } else {
                list.add(ax); list.add(ay); list.add(az); list.add(nx); list.add(ny); list.add(nz); list.add(au); list.add(av)
                list.add(cx); list.add(cy); list.add(cz); list.add(nx); list.add(ny); list.add(nz); list.add(cu); list.add(cv)
                list.add(bx); list.add(by); list.add(bz); list.add(nx); list.add(ny); list.add(nz); list.add(bu); list.add(bv)
            }
        }

        fun pushQuad(
            p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray,
            u0: Float, v0: Float, u1: Float, v1: Float,
            outX: Float, outY: Float, outZ: Float
        ) {
            pushTri(p0[0], p0[1], p0[2], u0, v0, p1[0], p1[1], p1[2], u1, v0, p2[0], p2[1], p2[2], u1, v1, outX, outY, outZ)
            pushTri(p0[0], p0[1], p0[2], u0, v0, p2[0], p2[1], p2[2], u1, v1, p3[0], p3[1], p3[2], u0, v1, outX, outY, outZ)
        }

        data class Slice(
            val spL: FloatArray,
            val spR: FloatArray,
            val rdL: FloatArray,
            val rdR: FloatArray,
            val edge: FloatArray,
            val t: Float
        )

        val steps = 10
        val slices = ArrayList<Slice>(steps + 1)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val z = -t
            val yBend = curveY * (t * t)
            // Taper profile near sharp tip
            val tipFactor = if (t < 0.65f) 1f else (1f - ((t - 0.65f) / 0.35f) * 0.94f).coerceAtLeast(0.03f)
            val belly = if (curveY < -0.1f) (1f - t * 0.7f) else (1f + sin(t * PI.toFloat()) * 0.14f) * tipFactor
            val halfW = 0.5f * tipFactor * widthScale
            val spineW = halfW * 0.62f
            val ySpine = yBend + (0.48f * belly) - (if (curveY >= 0f && t > 0.7f) (t - 0.7f) * 0.85f else 0f)
            val yMid = yBend + 0.08f * belly
            val yEdge = yBend - 0.50f * belly
            slices += Slice(
                spL = floatArrayOf(-spineW, ySpine, z),
                spR = floatArrayOf(spineW, ySpine, z),
                rdL = floatArrayOf(-halfW, yMid, z),
                rdR = floatArrayOf(halfW, yMid, z),
                edge = floatArrayOf(0f, yEdge, z),
                t = t
            )
        }

        for (i in 0 until steps) {
            val s0 = slices[i]
            val s1 = slices[i + 1]
            val u0 = s0.t
            val u1 = s1.t
            // Top spine flat
            pushQuad(s0.spL, s1.spL, s1.spR, s0.spR, u0, 0f, u1, 0.15f, 0f, 1f, 0f)
            // Left upper flat & lower razor bevel
            pushQuad(s0.rdL, s1.rdL, s1.spL, s0.spL, u0, 0.45f, u1, 0.15f, -1f, 0.25f, 0f)
            pushQuad(s0.edge, s1.edge, s1.rdL, s0.rdL, u0, 1.0f, u1, 0.45f, -1f, -0.45f, 0f)
            // Right upper flat & lower razor bevel
            pushQuad(s0.spR, s1.spR, s1.rdR, s0.rdR, u0, 0.15f, u1, 0.45f, 1f, 0.25f, 0f)
            pushQuad(s0.rdR, s1.rdR, s1.edge, s0.edge, u0, 0.45f, u1, 1.0f, 1f, -0.45f, 0f)
        }
        // Tang rear cap (z = 0)
        val b = slices.first()
        pushTri(b.spL[0], b.spL[1], b.spL[2], 0f, 0f, b.spR[0], b.spR[1], b.spR[2], 1f, 0f, b.rdR[0], b.rdR[1], b.rdR[2], 1f, 0.5f, 0f, 0f, 1f)
        pushTri(b.spL[0], b.spL[1], b.spL[2], 0f, 0f, b.rdR[0], b.rdR[1], b.rdR[2], 1f, 0.5f, b.edge[0], b.edge[1], b.edge[2], 0.5f, 1f, 0f, 0f, 1f)
        pushTri(b.spL[0], b.spL[1], b.spL[2], 0f, 0f, b.edge[0], b.edge[1], b.edge[2], 0.5f, 1f, b.rdL[0], b.rdL[1], b.rdL[2], 0f, 0.5f, 0f, 0f, 1f)
        return list.toFloatArray()
    }

    fun createKnifeBladeMesh(curveY: Float = 0f, widthScale: Float = 1f): MeshData =
        MeshData(buildKnifeBladeVertices(curveY = curveY, widthScale = widthScale))

    /**
     * Smooth 3D torus ring in XZ plane (for Karambit finger ring, M9 bayonet lug ring, grenade pull pin).
     */
    fun buildTorusRingVertices(
        majorRadius: Float = 0.36f,
        minorRadius: Float = 0.14f,
        majorSegs: Int = 16,
        minorSegs: Int = 10
    ): FloatArray {
        val list = ArrayList<Float>(majorSegs * minorSegs * 6 * 8)
        fun pushV(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(u); list.add(v)
        }
        val majStep = (2.0 * PI / majorSegs).toFloat()
        val minStep = (2.0 * PI / minorSegs).toFloat()
        for (i in 0 until majorSegs) {
            val u0 = i.toFloat() / majorSegs
            val u1 = (i + 1).toFloat() / majorSegs
            val a0 = i * majStep; val a1 = (i + 1) * majStep
            val ca0 = cos(a0); val sa0 = sin(a0)
            val ca1 = cos(a1); val sa1 = sin(a1)
            for (j in 0 until minorSegs) {
                val v0 = j.toFloat() / minorSegs
                val v1 = (j + 1).toFloat() / minorSegs
                val b0 = j * minStep; val b1 = (j + 1) * minStep
                val cb0 = cos(b0); val sb0 = sin(b0)
                val cb1 = cos(b1); val sb1 = sin(b1)

                val r00 = majorRadius + minorRadius * cb0
                val r01 = majorRadius + minorRadius * cb1

                val p00x = r00 * ca0; val p00y = minorRadius * sb0; val p00z = r00 * sa0
                val n00x = cb0 * ca0; val n00y = sb0; val n00z = cb0 * sa0

                val p10x = r00 * ca1; val p10y = minorRadius * sb0; val p10z = r00 * sa1
                val n10x = cb0 * ca1; val n10y = sb0; val n10z = cb0 * sa1

                val p11x = r01 * ca1; val p11y = minorRadius * sb1; val p11z = r01 * sa1
                val n11x = cb1 * ca1; val n11y = sb1; val n11z = cb1 * sa1

                val p01x = r01 * ca0; val p01y = minorRadius * sb1; val p01z = r01 * sa0
                val n01x = cb1 * ca0; val n01y = sb1; val n01z = cb1 * sa0

                pushV(p00x, p00y, p00z, n00x, n00y, n00z, u0, v0)
                pushV(p10x, p10y, p10z, n10x, n10y, n10z, u1, v0)
                pushV(p11x, p11y, p11z, n11x, n11y, n11z, u1, v1)

                pushV(p00x, p00y, p00z, n00x, n00y, n00z, u0, v0)
                pushV(p11x, p11y, p11z, n11x, n11y, n11z, u1, v1)
                pushV(p01x, p01y, p01z, n01x, n01y, n01z, u0, v1)
            }
        }
        return list.toFloatArray()
    }

    fun createTorusRingMesh(
        majorRadius: Float = 0.36f,
        minorRadius: Float = 0.14f
    ): MeshData = MeshData(buildTorusRingVertices(majorRadius, minorRadius))

    /**
     * Segmented "pineapple" / M67 fragmentation grenade body with raised waffle grid ribs.
     */
    fun buildFragGrenadeBodyVertices(latBands: Int = 10, lonBands: Int = 12): FloatArray {
        val list = ArrayList<Float>(latBands * lonBands * 6 * 8)
        fun sample(theta: Float, phi: Float): FloatArray {
            val sinT = sin(theta); val cosT = cos(theta)
            val cosP = cos(phi); val sinP = sin(phi)
            // Subtle raised waffle ridges around center equator for frag-cell specular lines
            val eq = sinT * sinT
            val ribLon = kotlin.math.abs(sin(phi * 6f))
            val ribLat = kotlin.math.abs(sin(theta * 5f))
            val ribBump = 1f + 0.11f * eq * ribLon * ribLat
            val x = cosP * sinT * 0.48f * ribBump
            val y = cosT * 0.54f
            val z = sinP * sinT * 0.48f * ribBump
            return floatArrayOf(x, y, z)
        }
        fun pushTri(a: FloatArray, b: FloatArray, c: FloatArray, u0: Float, v0: Float, u1: Float, v1: Float, u2: Float, v2: Float) {
            val e1x = b[0] - a[0]; val e1y = b[1] - a[1]; val e1z = b[2] - a[2]
            val e2x = c[0] - a[0]; val e2y = c[1] - a[1]; val e2z = c[2] - a[2]
            var nx = e1y * e2z - e1z * e2y
            var ny = e1z * e2x - e1x * e2z
            var nz = e1x * e2y - e1y * e2x
            val cx = (a[0] + b[0] + c[0]) * 0.333f
            val cy = (a[1] + b[1] + c[1]) * 0.333f
            val cz = (a[2] + b[2] + c[2]) * 0.333f
            val flip = (nx * cx + ny * cy + nz * cz) < 0f
            if (flip) { nx = -nx; ny = -ny; nz = -nz }
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
            nx /= nLen; ny /= nLen; nz /= nLen
            if (!flip) {
                list.add(a[0]); list.add(a[1]); list.add(a[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u0); list.add(v0)
                list.add(b[0]); list.add(b[1]); list.add(b[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u1); list.add(v1)
                list.add(c[0]); list.add(c[1]); list.add(c[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u2); list.add(v2)
            } else {
                list.add(a[0]); list.add(a[1]); list.add(a[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u0); list.add(v0)
                list.add(c[0]); list.add(c[1]); list.add(c[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u2); list.add(v2)
                list.add(b[0]); list.add(b[1]); list.add(b[2]); list.add(nx); list.add(ny); list.add(nz); list.add(u1); list.add(v1)
            }
        }

        for (lat in 0 until latBands) {
            val t0 = (lat * PI / latBands).toFloat()
            val t1 = ((lat + 1) * PI / latBands).toFloat()
            val v0 = lat.toFloat() / latBands; val v1 = (lat + 1).toFloat() / latBands
            for (lon in 0 until lonBands) {
                val p0 = (lon * 2.0 * PI / lonBands).toFloat()
                val p1 = ((lon + 1) * 2.0 * PI / lonBands).toFloat()
                val u0 = lon.toFloat() / lonBands; val u1 = (lon + 1).toFloat() / lonBands
                val a00 = sample(t0, p0); val a10 = sample(t0, p1)
                val a01 = sample(t1, p0); val a11 = sample(t1, p1)
                pushTri(a00, a10, a11, u0, v0, u1, v0, u1, v1)
                pushTri(a00, a11, a01, u0, v0, u1, v1, u0, v1)
            }
        }
        return list.toFloatArray()
    }

    fun createFragGrenadeBodyMesh(): MeshData = MeshData(buildFragGrenadeBodyVertices())
}

object GlShaders {
    const val VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vWorldPos;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(vec3(uModelMatrix * vec4(aNormal, 0.0)));
            vTexCoord = aTexCoord;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val FRAGMENT_SHADER = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform sampler2D uTexture;
        uniform vec3 uColorTint;
        uniform vec3 uLightDir;
        uniform vec3 uCameraPos;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uUseTexture;
        uniform float uFlashAmount;
        uniform float uUnlit;
        uniform float uSpecularStrength;
        uniform float uAlpha;
        varying vec3 vNormal;
        varying vec2 vTexCoord;
        varying vec3 vWorldPos;

        void main() {
            vec4 texColor = uUseTexture > 0.5 ? texture2D(uTexture, vTexCoord) : vec4(1.0);
            vec3 baseColor = texColor.rgb * uColorTint;

            if (uUnlit > 0.5) {
                gl_FragColor = vec4(baseColor, uAlpha);
                return;
            }

            vec3 n = normalize(vNormal);
            vec3 l = uLightDir;
            float ndotl = max(dot(n, l), 0.0);
            float wrapNdotl = max(dot(n, l) * 0.62 + 0.38, 0.0);
            float hemi = 0.5 + 0.5 * n.y;
            vec3 skyBounce = mix(vec3(0.20, 0.23, 0.30), vec3(0.55, 0.61, 0.72), hemi);
            vec3 lighting = skyBounce + vec3(0.74, 0.70, 0.63) * (ndotl * 0.76 + wrapNdotl * 0.24);
            vec3 litColor = baseColor * lighting;

            vec3 toCam = uCameraPos - vWorldPos;
            float distSq = dot(toCam, toCam);

            if (uSpecularStrength > 0.02) {
                float invDist = inversesqrt(max(distSq, 0.0001));
                vec3 viewDir = toCam * invDist;
                vec3 halfVec = normalize(l + viewDir);
                float ndoth = max(dot(n, halfVec), 0.0);
                float s2 = ndoth * ndoth;
                float s4 = s2 * s2;
                float s16 = s4 * s4;
                float s32 = s16 * s16;
                float spec = s32 * (uSpecularStrength * 1.25);
                float fres = 1.0 - max(dot(n, viewDir), 0.0);
                float rim = (fres * fres * fres) * 0.28 * uSpecularStrength;
                litColor += vec3(spec + rim * 0.85, spec + rim * 0.94, spec + rim);
            }

            // Crisp micro-contrast curve without blowing out bright highlights
            litColor = clamp(litColor * (1.05 - 0.04 * litColor), 0.0, 1.0);
            litColor = mix(litColor, vec3(1.0, 0.92, 0.85), uFlashAmount);

            float fogFactor = uFogDensity > 0.0001 ? clamp(sqrt(distSq) * uFogDensity, 0.0, 0.76) : 0.0;
            vec3 finalColor = mix(litColor, uFogColor, fogFactor);
            gl_FragColor = vec4(finalColor, uAlpha);
        }
    """

    fun buildProgram(vertexCode: String, fragmentCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode)
        if (vs == 0 || fs == 0) return 0
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            android.util.Log.e("GlShaders", "Program link failed: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            android.util.Log.e("GlShaders", "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}
