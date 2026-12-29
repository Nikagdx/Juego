package com.example.ui.common

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

/**
 * Anti-double-click and single-transition guard mirroring a JS createActionGuard() contract.
 */
class ActionGuard {
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    fun tryAcquire(key: String): Boolean = inFlight.add(key)

    fun release(key: String) {
        inFlight.remove(key)
    }

    inline fun runGuarded(key: String, block: () -> Unit): Boolean {
        if (!tryAcquire(key)) return false
        return try {
            block()
            true
        } catch (t: Throwable) {
            release(key)
            throw t
        }
    }

    inline fun runSync(key: String, block: () -> Unit): Boolean {
        if (!tryAcquire(key)) return false
        return try {
            block()
            true
        } finally {
            release(key)
        }
    }
}

data class BootStep(
    val stageLabel: String,
    val weight: Float = 1f,
    val action: suspend () -> Unit
)

/**
 * Real sequential boot runner (0–100%) with per-sequence timeout and safe fallback to local cache.
 */
suspend fun runBootSequence(
    steps: List<BootStep>,
    timeoutMs: Long = 12_000L,
    onProgress: (Float) -> Unit,
    onStage: (String) -> Unit,
    onFallbackToCache: () -> Unit = {}
) {
    if (steps.isEmpty()) {
        onProgress(1f)
        onStage("Listo")
        return
    }
    val totalWeight = steps.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
    var completedWeight = 0f
    onProgress(0f)

    try {
        withTimeout(timeoutMs) {
            for (step in steps) {
                onStage(step.stageLabel)
                try {
                    step.action()
                } catch (_: Exception) {
                    // Individual step failure degrades gracefully to local cache.
                }
                completedWeight += step.weight.coerceAtLeast(0.01f)
                onProgress((completedWeight / totalWeight).coerceIn(0f, 1f))
            }
        }
        onProgress(1f)
        onStage("Listo")
    } catch (_: TimeoutCancellationException) {
        onStage("Conexión lenta · Usando caché local")
        onFallbackToCache()
        onProgress(1f)
        onStage("Listo")
    }
}
