package com.example.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.VertexBuffer
import com.google.android.filament.android.TextureHelper
import com.google.android.filament.gltfio.FilamentInstance
import io.github.sceneview.loaders.MaterialLoader
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Holds GPU resources for a procedural textured relief mesh (terrain or road ribbon).
 */
class FilamentTexturedMeshHandle(
    val entity: Int,
    private val engine: Engine,
    private val vertexBuffer: VertexBuffer,
    private val indexBuffer: IndexBuffer,
    private val texture: Texture,
    private val materialInstance: MaterialInstance,
    private val materialLoader: MaterialLoader
) {
    private var destroyed = false

    fun destroy(scene: com.google.android.filament.Scene?) {
        if (destroyed) return
        destroyed = true
        runCatching { scene?.remove(entity) }
        runCatching { engine.destroyEntity(entity) }
        runCatching { EntityManager.get().destroy(entity) }
        runCatching { engine.destroyVertexBuffer(vertexBuffer) }
        runCatching { engine.destroyIndexBuffer(indexBuffer) }
        runCatching { materialLoader.destroyMaterialInstance(materialInstance) }
        runCatching { engine.destroyTexture(texture) }
    }
}

object RealisticTerrainFilament {

    /**
     * Decodes a downloaded/bundled 1K PBR diffuse image and uploads it as a repeating mipmapped Filament Texture.
     */
    fun decodeBitmapSampled(file: File, maxDim: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Builds an indexed, UV-mapped Filament renderable entity from [mesh] and [textureFile].
     * Uses SceneView's built-in textured material with repeating anisotropic-friendly sampling.
     */
    fun createTexturedMesh(
        engine: Engine,
        materialLoader: MaterialLoader,
        mesh: ProceduralMeshData,
        textureFile: File,
        maxTextureDim: Int = 1024
    ): FilamentTexturedMeshHandle? {
        val bitmap = decodeBitmapSampled(textureFile, maxTextureDim) ?: return null
        return try {
            val texture = Texture.Builder()
                .width(bitmap.width)
                .height(bitmap.height)
                .levels(0xFF) // Filament clamps to max valid mip levels automatically
                .sampler(Texture.Sampler.SAMPLER_2D)
                .format(Texture.InternalFormat.SRGB8_A8)
                .build(engine)
            TextureHelper.setBitmap(engine, texture, 0, bitmap)
            texture.generateMipmaps(engine)
            bitmap.recycle()

            val sampler = TextureSampler(
                TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
                TextureSampler.MagFilter.LINEAR,
                TextureSampler.WrapMode.REPEAT
            )
            val matInstance = materialLoader.createImageInstance(texture, sampler)

            val vertCount = mesh.vertexCount
            val posBuf = floatArrayToDirectBuffer(mesh.positions)
            val uvBuf = floatArrayToDirectBuffer(mesh.uvs)
            val tangentBuf = floatArrayToDirectBuffer(buildTangentQuatsFromNormals(mesh.normals))
            val idxBuf = intArrayToDirectBuffer(mesh.indices)

            val vb = VertexBuffer.Builder()
                .vertexCount(vertCount)
                .bufferCount(3)
                .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 12)
                .attribute(VertexBuffer.VertexAttribute.UV0, 1, VertexBuffer.AttributeType.FLOAT2, 0, 8)
                .attribute(VertexBuffer.VertexAttribute.TANGENTS, 2, VertexBuffer.AttributeType.FLOAT4, 0, 16)
                .build(engine)
            vb.setBufferAt(engine, 0, posBuf)
            vb.setBufferAt(engine, 1, uvBuf)
            vb.setBufferAt(engine, 2, tangentBuf)

            val ib = IndexBuffer.Builder()
                .indexCount(mesh.indices.size)
                .bufferType(IndexBuffer.Builder.IndexType.UINT)
                .build(engine)
            ib.setBuffer(engine, idxBuf)

            val bbox = computeBoundingBox(mesh.positions)
            val entity = EntityManager.get().create()
            RenderableManager.Builder(1)
                .boundingBox(bbox)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vb, ib, 0, mesh.indices.size)
                .material(0, matInstance)
                .castShadows(false)
                .receiveShadows(true)
                .culling(true)
                .build(engine, entity)

            FilamentTexturedMeshHandle(
                entity = entity,
                engine = engine,
                vertexBuffer = vb,
                indexBuffer = ib,
                texture = texture,
                materialInstance = matInstance,
                materialLoader = materialLoader
            )
        } catch (_: Exception) {
            if (!bitmap.isRecycled) bitmap.recycle()
            null
        }
    }

    /**
     * Computes uniform scale factor and vertical ground offset so any third-party .glb/.gltf
     * rests flush on terrain Y with the desired real-world height in meters.
     */
    fun computeModelFit(instance: FilamentInstance, targetHeightMeters: Float): Pair<Float, Float> {
        return try {
            val box = instance.asset.boundingBox
            val halfH = box.halfExtent[1]
            val rawHeight = (halfH * 2f).coerceAtLeast(0.05f)
            val scale = (targetHeightMeters / rawHeight).coerceIn(0.005f, 50f)
            val minY = box.center[1] - halfH
            val yOffset = -minY * scale
            scale to yOffset
        } catch (_: Exception) {
            1f to 0f
        }
    }

    private fun buildTangentQuatsFromNormals(normals: FloatArray): FloatArray {
        val count = normals.size / 3
        val quats = FloatArray(count * 4)
        for (i in 0 until count) {
            val nx = normals[i * 3]
            val ny = normals[i * 3 + 1]
            val nz = normals[i * 3 + 2]
            // Build orthonormal basis (t, b, n)
            val refX = if (abs(ny) < 0.99f) 0f else 1f
            val refY = if (abs(ny) < 0.99f) 1f else 0f
            val refZ = 0f
            var tx = refY * nz - refZ * ny
            var ty = refZ * nx - refX * nz
            var tz = refX * ny - refY * nx
            val tLen = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
            tx /= tLen; ty /= tLen; tz /= tLen

            val bx = ny * tz - nz * ty
            val by = nz * tx - nx * tz
            val bz = nx * ty - ny * tx

            // Convert 3x3 rotation matrix [t, b, n] to quaternion (x, y, z, w)
            val trace = tx + by + nz
            val qx: Float; val qy: Float; val qz: Float; val qw: Float
            if (trace > 0f) {
                val s = sqrt(trace + 1f) * 2f
                qw = 0.25f * s
                qx = (bz - ny) / s
                qy = (nx - tz) / s
                qz = (ty - bx) / s
            } else if (tx > by && tx > nz) {
                val s = sqrt(1f + tx - by - nz) * 2f
                qw = (bz - ny) / s
                qx = 0.25f * s
                qy = (bx + ty) / s
                qz = (nx + tz) / s
            } else if (by > nz) {
                val s = sqrt(1f + by - tx - nz) * 2f
                qw = (nx - tz) / s
                qx = (bx + ty) / s
                qy = 0.25f * s
                qz = (ny + bz) / s
            } else {
                val s = sqrt(1f + nz - tx - by) * 2f
                qw = (ty - bx) / s
                qx = (nx + tz) / s
                qy = (ny + bz) / s
                qz = 0.25f * s
            }
            val invQ = 1f / max(1e-5f, sqrt(qx * qx + qy * qy + qz * qz + qw * qw))
            quats[i * 4] = qx * invQ
            quats[i * 4 + 1] = qy * invQ
            quats[i * 4 + 2] = qz * invQ
            quats[i * 4 + 3] = qw * invQ
        }
        return quats
    }

    private fun computeBoundingBox(positions: FloatArray): Box {
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY
        var i = 0
        while (i + 2 < positions.size) {
            val x = positions[i]
            val y = positions[i + 1]
            val z = positions[i + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
            i += 3
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        return Box(
            cx, cy, cz,
            ((maxX - minX) * 0.5f).coerceAtLeast(0.5f),
            ((maxY - minY) * 0.5f).coerceAtLeast(0.5f),
            ((maxZ - minZ) * 0.5f).coerceAtLeast(0.5f)
        )
    }

    private fun floatArrayToDirectBuffer(data: FloatArray): ByteBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .apply {
                asFloatBuffer().put(data)
                rewind()
            }

    private fun intArrayToDirectBuffer(data: IntArray): ByteBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .apply {
                asIntBuffer().put(data)
                rewind()
            }
}
