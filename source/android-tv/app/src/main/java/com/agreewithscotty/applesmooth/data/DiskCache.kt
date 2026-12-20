package com.agreewithscotty.applesmooth.data

import android.content.Context
import java.io.File
import java.security.MessageDigest

class DiskCache(context: Context) {
    private val dir = File(context.cacheDir, "catalog").apply { mkdirs() }

    fun read(key: String): String? {
        val file = fileFor(key)
        if (!file.exists()) return null
        return runCatching { file.readText() }.getOrNull()
    }

    fun write(key: String, body: String) {
        val file = fileFor(key)
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(body)
        tmp.renameTo(file)
    }

    private fun fileFor(key: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        val name = digest.joinToString("") { "%02x".format(it) }
        return File(dir, name)
    }
}
