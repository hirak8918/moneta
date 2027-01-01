package dev.moneta

import android.content.Context
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.time.LocalDate
import java.time.format.DateTimeParseException

class SavingsStore internal constructor(directory: File) {
    constructor(context: Context) : this(context.filesDir)

    private val file = File(directory, "savings")

    fun load(): Plan? {
        if (Files.notExists(file.toPath())) return null
        val data = file.readText()
        val flags = data.substringAfter('\n', "")
        if (flags.length != Plan.DAYS || flags.any { it != '0' && it != '1' }) {
            throw IOException("Invalid savings record")
        }
        val start = try {
            LocalDate.parse(data.substringBefore('\n'))
        } catch (error: DateTimeParseException) {
            throw IOException("Invalid start date", error)
        }
        return Plan(start, flags.indices.filterTo(mutableSetOf()) { flags[it] == '1' })
    }

    fun save(plan: Plan) {
        val flags = CharArray(Plan.DAYS) { if (it in plan.saved) '1' else '0' }
        // A reminder may read the previous plan while this one is being written.
        val pending = File.createTempFile("savings", ".tmp", file.parentFile)
        try {
            pending.outputStream().use {
                it.write("${plan.start}\n${flags.concatToString()}".toByteArray())
                it.fd.sync()
            }
            Files.move(pending.toPath(), file.toPath(), ATOMIC_MOVE)
        } finally {
            pending.delete()
        }
    }
}
