package com.bhc.sandesi.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database upgrade steps. Each Migration(from, to) rewrites an existing user's database in place
 * so no data is lost. Add a new one here every time AppDatabase.version is bumped.
 */
object Migrations {
    /** v2: scheduled payments can store the payee's UPI id (for the "Pay via UPI" notification action). */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE scheduled_payments ADD COLUMN payeeUpi TEXT")
        }
    }

    // A getter (not an initialiser) so it is built on use, after both migrations exist.
    val ALL: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

    /** v4: transactions gain banking details (bank, account/card, balance, category) for the Banking page. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN bankName TEXT")
            db.execSQL("ALTER TABLE transactions ADD COLUMN accountType TEXT")
            db.execSQL("ALTER TABLE transactions ADD COLUMN accountLast4 TEXT")
            db.execSQL("ALTER TABLE transactions ADD COLUMN balancePaise INTEGER")
            db.execSQL("ALTER TABLE transactions ADD COLUMN category TEXT")
        }
    }

    /** v3: scheduled payments remember their Google Calendar event id (for later update/delete). */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE scheduled_payments ADD COLUMN calendarEventId TEXT")
        }
    }
}
