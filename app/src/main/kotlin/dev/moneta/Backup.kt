package dev.moneta

import android.content.ContentResolver
import android.net.Uri
import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

internal object Backup {
    private const val HEADER = "MONETA-2\n"
    private const val LEGACY_LENGTH = 11 + Plan.DAYS // ISO date, newline, then daily flags

    fun encode(plan: Plan): ByteArray {
        val record = plan.encodeRecord()
        return HEADER.toByteArray() + record + MessageDigest.getInstance("SHA-256").digest(record)
    }

    fun decode(input: InputStream): Plan {
        val source = DataInputStream(input.buffered())
        val header = ByteArray(HEADER.length)
        source.readFully(header)
        val length = when (header.decodeToString()) {
            "MONETA-1\n" -> LEGACY_LENGTH
            HEADER -> LEGACY_LENGTH + 4 // Three-letter currency code and a newline
            else -> throw IOException("Unsupported backup")
        }
        val record = ByteArray(length)
        source.readFully(record)
        val checksum = ByteArray(32)
        source.readFully(checksum)
        if (source.read() != -1 || !MessageDigest.isEqual(checksum, MessageDigest.getInstance("SHA-256").digest(record))) {
            throw IOException("Damaged backup")
        }
        val plan = decodeRecord(record.decodeToString())
        if (plan.start.dayOfYear != 1 || plan.start.year !in 1..9999) throw IOException("Invalid challenge year")
        return plan
    }

    fun read(resolver: ContentResolver, uri: Uri): Plan {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) throw IOException("Invalid file location")
        return resolver.openInputStream(uri)?.use(::decode) ?: throw IOException("Cannot read backup")
    }

    fun write(resolver: ContentResolver, uri: Uri, plan: Plan) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) throw IOException("Invalid file location")
        val output = resolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot write backup")
        output.use { it.write(encode(plan)) }
        // A transfer between signing keys requires uninstalling the original app.
        if (read(resolver, uri) != plan) throw IOException("Backup verification failed")
    }
}
