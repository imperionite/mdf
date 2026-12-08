package com.imperionite.mdf.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.imperionite.mdf.data.local.entity.PendingSyncOperation
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingSyncOperationDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(operation: PendingSyncOperation)

    @Query(
        """
        SELECT * FROM pending_sync_operations
        ORDER BY id ASC
        """
    )
    suspend fun getPendingOperations(): List<PendingSyncOperation>

    @Query("SELECT COUNT(*) FROM pending_sync_operations")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync_operations WHERE ownerAccountId = :accountId")
    fun observePendingCountForAccount(accountId: String): Flow<Int>

    @Query("SELECT * FROM pending_sync_operations WHERE ownerAccountId = :accountId ORDER BY id ASC")
    suspend fun getPendingOperationsForAccount(accountId: String): List<PendingSyncOperation>

    @Query("SELECT COUNT(*) FROM pending_sync_operations")
    suspend fun countPending(): Int

    @Query(
        """
        UPDATE pending_sync_operations
        SET retryCount = retryCount + 1
        WHERE operationId = :operationId
        """
    )
    suspend fun incrementRetryCount(operationId: String)

    @Query("DELETE FROM pending_sync_operations WHERE operationId = :operationId")
    suspend fun deleteByOperationId(operationId: String)
}
