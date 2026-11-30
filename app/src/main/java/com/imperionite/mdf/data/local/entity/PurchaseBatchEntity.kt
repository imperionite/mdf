package com.imperionite.mdf.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "purchase_batches",
    foreignKeys = [
        ForeignKey(
            entity = PrescriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["prescriptionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("prescriptionId"),
        Index(value = ["syncId"], unique = true)
    ]
)
data class PurchaseBatchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(defaultValue = "''")
    val syncId: String = UUID.randomUUID().toString(),

    val prescriptionId: Long,
    // ISO date, for example 2026-10-10.
    val purchaseDate: String,
    val notes: String = ""
)
