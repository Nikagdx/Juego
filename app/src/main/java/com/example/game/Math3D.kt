package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun lengthSq() = x * x + y * y + z * z
    fun length() = sqrt(lengthSq())
    fun normalized(): Vec3 {
        val l = length()
        return if (l > 1e-5f) Vec3(x / l, y / l, z / l) else Vec3(0f, 0f, -1f)
    }
    fun horizontalDistTo(o: Vec3): Float {
        val dx = x - o.x
        val dz = z - o.z
        return sqrt(dx * dx + dz * dz)
    }
    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
    }
}

/**
 * Axis-aligned bounding box defined by center and half-extents.
 */
data class AABB(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val hx: Float,
    val hy: Float,
    val hz: Float,
    val color: Long = 0xFF1A2238,
    val trimColor: Long = 0xFF00E5FF,
    val hasNeonTrim: Boolean = true,
    val blocksBullets: Boolean = true,
    val blocksPlayer: Boolean = true
) {
    val minX get() = cx - hx
    val maxX get() = cx + hx
    val minY get() = cy - hy
    val maxY get() = cy + hy
    val minZ get() = cz - hz
    val maxZ get() = cz + hz

    fun intersectsCylinder(px: Float, pyBottom: Float, pyTop: Float, pz: Float, radius: Float): Boolean {
        if (pyTop <= minY || pyBottom >= maxY) return false
        val nearX = px.coerceIn(minX, maxX)
        val nearZ = pz.coerceIn(minZ, maxZ)
        val dx = px - nearX
        val dz = pz - nearZ
        return (dx * dx + dz * dz) < (radius * radius)
    }

    /**
     * Slab ray-AABB intersection. Returns distance t >= 0 or Float.MAX_VALUE if missed.
     */
    fun rayIntersect(origin: Vec3, dir: Vec3, maxDist: Float): Float {
        var tMin = 0f
        var tMax = maxDist

        fun slab(o: Float, d: Float, mn: Float, mx: Float): Boolean {
            if (abs(d) < 1e-6f) return o in mn..mx
            var t1 = (mn - o) / d
            var t2 = (mx - o) / d
            if (t1 > t2) {
                val tmp = t1; t1 = t2; t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }

        if (!slab(origin.x, dir.x, minX, maxX)) return Float.MAX_VALUE
        if (!slab(origin.y, dir.y, minY, maxY)) return Float.MAX_VALUE
        if (!slab(origin.z, dir.z, minZ, maxZ)) return Float.MAX_VALUE
        return if (tMin >= 0f) tMin else Float.MAX_VALUE
    }
}

fun raySphereIntersect(origin: Vec3, dir: Vec3, center: Vec3, radius: Float, maxDist: Float): Float {
    val oc = origin - center
    val b = oc.x * dir.x + oc.y * dir.y + oc.z * dir.z
    val c = oc.lengthSq() - radius * radius
    val disc = b * b - c
    if (disc < 0f) return Float.MAX_VALUE
    val t = -b - sqrt(disc)
    return if (t in 0f..maxDist) t else Float.MAX_VALUE
}
