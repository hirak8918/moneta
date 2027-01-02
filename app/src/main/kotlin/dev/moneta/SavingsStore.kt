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

    fun load(): Plan? = if (Files.notExists(file.toPath())) null else decodeRecord(file.readText())

    fun save(plan: Plan) {
        // A reminder may read the previous plan while this one is being written.
        val pending = File.createTempFile("savings", ".tmp", file.parentFile)
        try {
            pending.outputStream().use {
                it.write(plan.encodeRecord())
                it.fd.sync()
            }
            Files.move(pending.toPath(), file.toPath(), ATOMIC_MOVE)
        } finally {
            pending.delete()
        }
    }
}

internal fun Plan.encodeRecord(): ByteArray {
    val flags = CharArray(Plan.DAYS) { if (it in saved) '1' else '0' }
    return "$start\n${currency.name}\n${flags.concatToString()}".toByteArray()
}

internal fun decodeRecord(data: String): Plan {
    val fields = data.split('\n', limit = 3)
    val currency = when (fields.size) {
        2 -> MoneyUnit.INR // Earlier installations stored just the date and checkmarks.
        3 -> MoneyUnit.entries.find { it.name == fields[1] } ?: throw IOException("Invalid currency")
        else -> throw IOException("Invalid savings record")
    }
    val flags = fields.last()
    if (flags.length != Plan.DAYS || flags.any { it != '0' && it != '1' }) {
        throw IOException("Invalid savings record")
    }
    val start = try {
        LocalDate.parse(fields.first())
    } catch (error: DateTimeParseException) {
        throw IOException("Invalid start date", error)
    }
    return Plan(start, flags.indices.filterTo(mutableSetOf()) { flags[it] == '1' }, currency)
}
