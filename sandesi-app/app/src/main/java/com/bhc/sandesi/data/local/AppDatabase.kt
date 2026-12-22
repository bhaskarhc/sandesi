package com.bhc.sandesi.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bhc.sandesi.data.local.dao.ScheduledPaymentDao
import com.bhc.sandesi.data.local.dao.TransactionDao
import com.bhc.sandesi.data.local.entity.ScheduledPaymentEntity
import com.bhc.sandesi.data.local.entity.TransactionEntity

/**
 * The app's single (encrypted) database. Listing every entity here is how Room knows the tables.
 *
 * IMPORTANT for future upgrades: whenever an entity changes, bump [version] and add a Migration
 * (see schemas/ for the exported history). Never use destructive migration: it would wipe the
 * user's payments.
 */
@Database(
    entities = [ScheduledPaymentEntity::class, TransactionEntity::class],
    version = 3,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scheduledPaymentDao(): ScheduledPaymentDao
    abstract fun transactionDao(): TransactionDao
}
