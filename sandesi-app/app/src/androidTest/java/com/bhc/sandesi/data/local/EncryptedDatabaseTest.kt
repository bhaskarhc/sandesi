package com.bhc.sandesi.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bhc.sandesi.data.local.entity.ScheduledPaymentEntity
import com.bhc.sandesi.data.local.entity.TransactionEntity
import java.io.File
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs ON a device/emulator (SQLCipher is native code, so it cannot run in plain JVM tests).
 * Proves the DAOs work, duplicates are rejected, and the file on disk is really encrypted.
 */
@RunWith(AndroidJUnit4::class)
class EncryptedDatabaseTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dbName = "test-encrypted.db"
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
        System.loadLibrary("sqlcipher")
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .openHelperFactory(SupportOpenHelperFactory("test-passphrase".toByteArray()))
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun scheduledPayment_insertAndQuery() = runBlocking {
        val dao = db.scheduledPaymentDao()
        val id = dao.upsert(ScheduledPaymentEntity(title = "Rent", amountPaise = 2_000_000, recurrenceType = "MONTHLY", recurrenceDay = 1, dueAtMillis = 1L, status = "PENDING"))
        assertEquals("Rent", dao.getById(id)?.title)
        assertEquals(1, dao.getPending().size)
        dao.updateStatus(id, "PAID")
        assertTrue(dao.getPending().isEmpty())
    }

    @Test
    fun transaction_duplicateFingerprintIsIgnored() = runBlocking {
        val dao = db.transactionDao()
        fun tx() = TransactionEntity(fingerprint = "fp1", sourceId = "1", source = "SMS", direction = "DEBIT", amountPaise = 100, reference = null, counterparty = null, occurredAtMillis = 1L)
        assertTrue(dao.insert(tx()) != -1L)
        assertEquals(-1L, dao.insert(tx()))
    }

    @Test
    fun databaseFile_isNotPlainSqlite() {
        runBlocking { db.scheduledPaymentDao().getPending() } // forces the file to be created
        val header = File(context.getDatabasePath(dbName).path).inputStream().use { it.readNBytes(15) }
        assertFalse("DB must not start with the plain SQLite header", String(header) == "SQLite format 3")
    }
}
