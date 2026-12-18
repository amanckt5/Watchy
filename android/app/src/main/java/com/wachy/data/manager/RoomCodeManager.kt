package com.wachy.data.manager

import java.util.Locale

data class RoomCodeConfig(
    val prefix: String = "W",
    val digitsCount: Int = 4,
    val alphabet: String = "0123456789",
    val cooldownDurationMs: Long = 5 * 60 * 1000L // 5 minutes cooldown before destroyed code is reused
)

data class RoomCodeCooldownRecord(
    val roomCode: String,
    val releasedAtMs: Long,
    val availableAtMs: Long
)

/**
 * Allocates and recycles human-friendly public room codes (e.g., W0012).
 * Keeps public room codes strictly decoupled from internal room IDs and supports
 * configurable prefix, digit length, and post-destruction cooldown reuse.
 */
class RoomCodeManager(
    private var config: RoomCodeConfig = RoomCodeConfig(),
    initialReservedNumbers: Int = 15
) {
    private val cooldowns = mutableMapOf<String, RoomCodeCooldownRecord>()
    private var cursorSlot: Int = initialReservedNumbers

    fun updateConfig(newConfig: RoomCodeConfig) {
        config = newConfig
    }

    fun getConfig(): RoomCodeConfig = config

    fun normalizeCode(raw: String): String {
        val cleaned = raw.trim().uppercase(Locale.US)
        return cleaned.removePrefix("WACHY-").trim()
    }

    fun pruneExpiredCooldowns(nowMs: Long = System.currentTimeMillis()) {
        val expiredKeys = cooldowns.filterValues { nowMs >= it.availableAtMs }.keys.toList()
        expiredKeys.forEach { cooldowns.remove(it) }
    }

    fun allocateCode(
        activeRoomCodes: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        pruneExpiredCooldowns(nowMs)

        val normalizedActive = activeRoomCodes.map { normalizeCode(it) }.toSet()

        // Try reusing previously destroyed codes whose cooldown expired first, or walk forward slots
        val maxAttempts = 10_000
        for (offset in 1..maxAttempts) {
            val slotNumber = ((cursorSlot + offset - 1) % 9999) + 1
            val candidate = formatCode(slotNumber)
            if (candidate !in normalizedActive && candidate !in cooldowns) {
                cursorSlot = slotNumber
                return candidate
            }
        }

        // Fallback using timestamp suffix if entire range was exhausted
        return formatCode(((nowMs % 9000) + 1000).toInt())
    }

    fun releaseCodeOnDestroy(
        roomCode: String,
        nowMs: Long = System.currentTimeMillis()
    ): RoomCodeCooldownRecord {
        val normalized = normalizeCode(roomCode)
        val record = RoomCodeCooldownRecord(
            roomCode = normalized,
            releasedAtMs = nowMs,
            availableAtMs = nowMs + config.cooldownDurationMs
        )
        cooldowns[normalized] = record
        return record
    }

    fun isCodeInCooldown(roomCode: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        pruneExpiredCooldowns(nowMs)
        return cooldowns.containsKey(normalizeCode(roomCode))
    }

    fun getActiveCooldowns(nowMs: Long = System.currentTimeMillis()): List<RoomCodeCooldownRecord> {
        pruneExpiredCooldowns(nowMs)
        return cooldowns.values.toList()
    }

    private fun formatCode(slotNumber: Int): String {
        val alpha = config.alphabet.ifEmpty { "0123456789" }
        if (alpha == "0123456789") {
            return config.prefix + slotNumber.toString().padStart(config.digitsCount, '0')
        }
        val chars = CharArray(config.digitsCount)
        var value = slotNumber
        for (i in config.digitsCount - 1 downTo 0) {
            chars[i] = alpha[value % alpha.length]
            value /= alpha.length
        }
        return config.prefix + String(chars)
    }
}
