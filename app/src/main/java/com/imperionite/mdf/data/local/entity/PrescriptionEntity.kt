package com.imperionite.mdf.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "prescriptions",
    indices = [
        Index(value = ["syncId"], unique = true),
        Index(value = ["ownerAccountId", "isDemoData"])
    ]
)
data class PrescriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    // Stable identity shared by this record across installations/devices.
    @ColumnInfo(defaultValue = "''")
    val syncId: String = UUID.randomUUID().toString(),

    /** Local account partition; replaced by the authenticated account UUID after sign-in. */
    @ColumnInfo(defaultValue = "'local'")
    val ownerAccountId: String = "local",

    /** Bundled evaluation data must never be uploaded. */
    @ColumnInfo(defaultValue = "0")
    val isDemoData: Boolean = false,

    val physicianName: String,

    // Store dates in ISO format, for example 2026-10-09.
    val prescriptionDate: String,

    val notes: String = "",

    // Optional URI from Android's document picker. This is device-local;
    // a future cloud-storage implementation must upload the file separately.
    val attachmentUri: String? = null
)
