package com.imperionite.mdf.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.imperionite.mdf.data.local.dao.DemoSeedMetadataDao
import com.imperionite.mdf.data.local.dao.PendingSyncOperationDao
import com.imperionite.mdf.data.local.dao.PrescriptionDao
import com.imperionite.mdf.data.local.dao.PrescriptionMedicineDao
import com.imperionite.mdf.data.local.dao.PurchaseBatchDao
import com.imperionite.mdf.data.local.dao.PurchaseBatchItemDao
import com.imperionite.mdf.data.local.entity.DemoSeedMetadata
import com.imperionite.mdf.data.local.entity.PendingSyncOperation
import com.imperionite.mdf.data.local.entity.PrescriptionEntity
import com.imperionite.mdf.data.local.entity.PrescriptionMedicineEntity
import com.imperionite.mdf.data.local.entity.PurchaseBatchEntity
import com.imperionite.mdf.data.local.entity.PurchaseBatchItemEntity

@Database(
    entities = [
        PrescriptionEntity::class,
        PrescriptionMedicineEntity::class,
        PurchaseBatchEntity::class,
        PurchaseBatchItemEntity::class,
        DemoSeedMetadata::class,
        PendingSyncOperation::class
    ],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun prescriptionDao(): PrescriptionDao

    abstract fun prescriptionMedicineDao(): PrescriptionMedicineDao

    abstract fun purchaseBatchDao(): PurchaseBatchDao

    abstract fun purchaseBatchItemDao(): PurchaseBatchItemDao

    abstract fun demoSeedMetadataDao(): DemoSeedMetadataDao

    abstract fun pendingSyncOperationDao(): PendingSyncOperationDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS prescription_medicines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        prescriptionId INTEGER NOT NULL,
                        medicineName TEXT NOT NULL,
                        prescribedQuantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        dosage TEXT NOT NULL,
                        frequency TEXT NOT NULL,
                        unitPriceCentavos INTEGER NOT NULL,
                        FOREIGN KEY (prescriptionId)
                            REFERENCES prescriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_prescription_medicines_prescriptionId
                    ON prescription_medicines(prescriptionId)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS prescription_medicines_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        prescriptionId INTEGER NOT NULL,
                        medicineName TEXT NOT NULL,
                        prescribedQuantity REAL NOT NULL,
                        unit TEXT NOT NULL,
                        dosage TEXT NOT NULL,
                        dosageRegimen TEXT NOT NULL,
                        unitPriceCentavos INTEGER NOT NULL,
                        FOREIGN KEY (prescriptionId)
                            REFERENCES prescriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO prescription_medicines_new (
                        id,
                        prescriptionId,
                        medicineName,
                        prescribedQuantity,
                        unit,
                        dosage,
                        dosageRegimen,
                        unitPriceCentavos
                    )
                    SELECT
                        id,
                        prescriptionId,
                        medicineName,
                        prescribedQuantity,
                        unit,
                        dosage,
                        frequency,
                        unitPriceCentavos
                    FROM prescription_medicines
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE prescription_medicines")

                db.execSQL(
                    """
                    ALTER TABLE prescription_medicines_new
                    RENAME TO prescription_medicines
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_prescription_medicines_prescriptionId
                    ON prescription_medicines(prescriptionId)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_batches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        prescriptionId INTEGER NOT NULL,
                        purchaseDate TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        FOREIGN KEY (prescriptionId)
                            REFERENCES prescriptions(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_purchase_batches_prescriptionId
                    ON purchase_batches(prescriptionId)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS purchase_batch_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        purchaseBatchId INTEGER NOT NULL,
                        prescriptionMedicineId INTEGER NOT NULL,
                        purchasedQuantity REAL NOT NULL,
                        unitPriceCentavos INTEGER NOT NULL,
                        FOREIGN KEY (purchaseBatchId)
                            REFERENCES purchase_batches(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY (prescriptionMedicineId)
                            REFERENCES prescription_medicines(id)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_purchase_batch_items_purchaseBatchId
                    ON purchase_batch_items(purchaseBatchId)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    index_purchase_batch_items_prescriptionMedicineId
                    ON purchase_batch_items(prescriptionMedicineId)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS demo_seed_metadata (
                        seedKey TEXT NOT NULL PRIMARY KEY,
                        seededAtEpochMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /** Adds stable cloud identities and a transactional synchronization outbox. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = listOf(
                    "prescriptions",
                    "prescription_medicines",
                    "purchase_batches",
                    "purchase_batch_items"
                )

                tables.forEach { table ->
                    db.execSQL(
                        "ALTER TABLE `$table` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''"
                    )
                    // Generate a distinct RFC-4122-shaped UUID for every existing row.
                    db.execSQL(
                        """
                        UPDATE `$table`
                        SET `syncId` = lower(
                            hex(randomblob(4)) || '-' ||
                            hex(randomblob(2)) || '-4' ||
                            substr(hex(randomblob(2)), 2) || '-a' ||
                            substr(hex(randomblob(2)), 2) || '-' ||
                            hex(randomblob(6))
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_syncId` " +
                                "ON `$table` (`syncId`)"
                    )
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pending_sync_operations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `operationId` TEXT NOT NULL,
                        `aggregateType` TEXT NOT NULL,
                        `aggregateSyncId` TEXT NOT NULL,
                        `operationType` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `retryCount` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    `index_pending_sync_operations_operationId`
                    ON `pending_sync_operations` (`operationId`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    `index_pending_sync_operations_aggregateType_aggregateSyncId`
                    ON `pending_sync_operations` (`aggregateType`, `aggregateSyncId`)
                    """.trimIndent()
                )
            }
        }

        /** Adds account partitioning while preserving all existing local records. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `prescriptions` ADD COLUMN `ownerAccountId` TEXT NOT NULL DEFAULT 'local'")
                db.execSQL("ALTER TABLE `prescriptions` ADD COLUMN `isDemoData` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `pending_sync_operations` ADD COLUMN `ownerAccountId` TEXT NOT NULL DEFAULT 'local'")

                // Identify only the bundled fixtures by their explicit marker text.
                db.execSQL(
                    "UPDATE `prescriptions` SET `isDemoData` = 1 " +
                            "WHERE `notes` LIKE 'Fictional evaluation scenario:%'"
                )

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_prescriptions_ownerAccountId_isDemoData` " +
                            "ON `prescriptions` (`ownerAccountId`, `isDemoData`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pending_sync_operations_ownerAccountId_id` " +
                            "ON `pending_sync_operations` (`ownerAccountId`, `id`)"
                )
            }
        }

    }
}