package com.imperionite.mdf.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Durable local outbox entry. It is written in the same Room transaction as
 * the aggregate mutation and will be consumed by a future synchronization worker.
 */
@Entity(
    tableName = "pending_sync_operations",
    indices = [
        Index(value = ["operationId"], unique = true),
        Index(value = ["aggregateType", "aggregateSyncId"]),
        Index(value = ["ownerAccountId", "id"])
    ]
)
data class PendingSyncOperation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val operationId: String = UUID.randomUUID().toString(),
    /** Account whose credentials are required to submit this operation. */
    @androidx.room.ColumnInfo(defaultValue = "'local'")
    val ownerAccountId: String = "local",
    val aggregateType: String,
    val aggregateSyncId: String,
    val operationType: String,
    val createdAt: Long = System.currentTimeMillis(),
    val retryCount: Int = 0
) {
    companion object {
        const val AGGREGATE_PRESCRIPTION = "PRESCRIPTION"
        const val AGGREGATE_PURCHASE_BATCH = "PURCHASE_BATCH"
        const val UPSERT = "UPSERT"
        const val DELETE = "DELETE"
    }
}
