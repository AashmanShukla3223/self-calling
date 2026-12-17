package com.parallax.selfcalling.util

import java.io.File

/**
 * Collision-free file naming for app-private media (recordings, imported audio).
 *
 * <p>Call recordings and imported voice files are referenced by path from preset
 * chains. Reusing a name (the recorder's fixed "recording.m4a", an imported file
 * with the same display name) would overwrite audio an existing chain still
 * points at, so new files always get a fresh name.
 */
object UniqueNames {

    /**
     * A file in [dir] named like [desiredName] which does not exist yet. When the
     * name is taken, "_1", "_2", ... is inserted before the extension.
     */
    @JvmStatic
    fun uniqueFile(dir: File, desiredName: String): File {
        val first = File(dir, desiredName)
        if (!first.exists()) return first
        val dot = desiredName.lastIndexOf('.')
        val base = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var i = 1
        var candidate = File(dir, base + "_" + i + ext)
        while (candidate.exists()) {
            i++
            candidate = File(dir, base + "_" + i + ext)
        }
        return candidate
    }
}
