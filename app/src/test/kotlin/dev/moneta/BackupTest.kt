package dev.moneta

import java.io.IOException
import java.security.MessageDigest
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class BackupTest {
    @get:Rule val folder = TemporaryFolder()
    private val plan = Plan(LocalDate.of(2028, 1, 1), setOf(0, 59, 127, 364))

    @Test fun transfersLegacySavingsAcrossInstallations() {
        val old = folder.newFolder()
        old.resolve("savings").writeText("2028-01-01\n" + (0..364).joinToString("") { if (it in plan.saved) "1" else "0" })
        val file = Backup.encode(SavingsStore(old).load()!!)
        val fresh = SavingsStore(folder.newFolder())
        fresh.save(Backup.decode(file.inputStream()))
        assertEquals(plan, fresh.load())
        assertEquals(plan.total, fresh.load()!!.total)
    }

    @Test fun olderBackupsDefaultToRupees() {
        val record = ("2027-01-01\n11" + "0".repeat(363)).toByteArray()
        val file = "MONETA-1\n".toByteArray() + record + MessageDigest.getInstance("SHA-256").digest(record)
        val restored = Backup.decode(file.inputStream())
        assertEquals(MoneyUnit.INR, restored.currency)
        assertEquals("₹366", restored.money(restored.total))
    }

    @Test fun preservesCurrencyAndSavingsAcrossStorageAndBackup() {
        val store = SavingsStore(folder.root)
        for ((currency, symbol) in MoneyUnit.entries.zip(listOf("₹", "$", "€", "£", "¥"))) {
            val selected = plan.copy(currency = currency)
            assertEquals("${symbol}66,795", selected.money(Plan.GOAL))
            assertEquals(plan.total, selected.total)
            store.save(selected)
            assertEquals(selected, store.load())
            assertEquals(selected, Backup.decode(Backup.encode(selected).inputStream()))
            assertEquals(currency, selected.toggle(1).currency)
        }
        assertThrows(IOException::class.java) { decodeRecord("2027-01-01\nABC\n" + "0".repeat(365)) }
    }

    @Test fun emptyAndCompletePlansRoundTrip() {
        for (saved in listOf(emptySet(), (0 until Plan.DAYS).toSet())) {
            val sample = plan.copy(saved = saved)
            assertEquals(sample, Backup.decode(Backup.encode(sample).inputStream()))
        }
    }

    @Test fun rejectsDamagedOrIncompatibleBackups() {
        val bytes = Backup.encode(plan)
        for (invalid in listOf(
            byteArrayOf(), bytes.copyOf(100), bytes + 1.toByte(),
            bytes.clone().apply { this[7] = '9'.code.toByte() },
            bytes.clone().apply { this[24] = '0'.code.toByte() },
            Backup.encode(plan.copy(start = plan.start.plusDays(1)))
        )) {
            assertThrows(IOException::class.java) { Backup.decode(invalid.inputStream()) }
        }
    }
}
