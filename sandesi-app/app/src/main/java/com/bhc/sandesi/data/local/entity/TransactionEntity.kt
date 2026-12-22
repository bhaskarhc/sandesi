package com.bhc.sandesi.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Database row for a parsed transaction. The UNIQUE index on [fingerprint] makes the database
 * itself reject duplicates, so deduplication stays correct even if two workers race.
 */
@Entity(
    tableName = "transactions",
    indices = [Index(value = ["fingerprint"], unique = true)],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fingerprint: String,
    val sourceId: String,
    val source: String,
    val direction: String,
    val amountPaise: Long,
    val reference: String?,
    val counterparty: String?,
    val occurredAtMillis: Long,
    val bankName: String? = null,
    val accountType: String? = null,
    val accountLast4: String? = null,
    val balancePaise: Long? = null,
    val category: String? = null,
)
