package com.deniscerri.ytdl.util

/**
 * w50: pure helpers behind the proxy presets settings screen.
 * Kept free of android types so they can be unit tested
 */
object ProxyUtil {

    /** Normalizes the raw preference set into a clean, sorted list */
    fun normalize(raw: Set<String>?): List<String> {
        return raw.orEmpty()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()
    }

    /** Adds a new url unless it is already known, ignoring case */
    fun addPreset(presets: List<String>, url: String): List<String> {
        val value = url.trim()
        if (value.isBlank()) return presets
        if (presets.any { it.equals(value, ignoreCase = true) }) return presets
        return (presets + value).sorted()
    }

    /** Drops the entries whose checkbox was ticked in the remove dialog */
    fun removePresets(presets: List<String>, checked: BooleanArray): List<String> {
        if (checked.size != presets.size) return presets
        return presets.filterIndexed { index, _ -> !checked[index] }
    }

    /** The active proxy must stay in the list, otherwise the setting falls back to no proxy */
    fun activePresetStillAvailable(active: String, presets: List<String>): Boolean {
        if (active.isBlank()) return true
        return presets.any { it == active }
    }
}