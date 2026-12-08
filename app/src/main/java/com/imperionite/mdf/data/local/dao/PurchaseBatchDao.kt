package com.imperionite.mdf.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.imperionite.mdf.data.local.entity.PurchaseBatchEntity
import com.imperionite.mdf.data.local.entity.PurchaseBatchWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseBatchDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(batch: PurchaseBatchEntity): Long

    @Update
    suspend fun update(batch: PurchaseBatchEntity)

    @Query("DELETE FROM purchase_batches WHERE id = :batchId")
    suspend fun deleteById(batchId: Long)

    @Query(
        """
        SELECT MAX(id)
        FROM purchase_batches
        WHERE prescriptionId = :prescriptionId
        """
    )
    suspend fun getLatestBatchId(
        prescriptionId: Long
    ): Long?

    @Transaction
    @Query(
        """
        SELECT * FROM purchase_batches
        WHERE prescriptionId = :prescriptionId
        ORDER BY id DESC
        """
    )
    fun observeByPrescription(
        prescriptionId: Long
    ): Flow<List<PurchaseBatchWithItems>>

    @Transaction
    @Query("SELECT * FROM purchase_batches WHERE id = :batchId")
    suspend fun getWithItems(batchId: Long): PurchaseBatchWithItems?

    @Transaction
    @Query("SELECT purchase_batches.* FROM purchase_batches INNER JOIN prescriptions ON prescriptions.id = purchase_batches.prescriptionId WHERE purchase_batches.id = :batchId AND prescriptions.ownerAccountId = :accountId")
    suspend fun getWithItemsForAccount(batchId: Long, accountId: String): PurchaseBatchWithItems?
}
