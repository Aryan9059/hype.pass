package com.pass.hype.data.room.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pass.hype.data.room.model.Passwords
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordDao {

    @Upsert
    suspend fun upsertPassword(passwords: Passwords)

    @Query("SELECT * FROM Passwords WHERE passwordId = :passwordId")
    suspend fun getPasswordById(passwordId: Int): Passwords?

    @Query("DELETE FROM Passwords WHERE passwordId = :passwordId")
    suspend fun deletePassword(passwordId: Int)

    /** Clears the passwords in use; Trash is left alone. */
    @Query("DELETE FROM Passwords WHERE deletedAt IS NULL")
    suspend fun deleteAllPasswords()

    // Trash
    @Query("UPDATE Passwords SET deletedAt = :timestamp WHERE passwordId = :passwordId")
    suspend fun moveToTrash(passwordId: Int, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE Passwords SET deletedAt = NULL WHERE passwordId = :passwordId")
    suspend fun restore(passwordId: Int)

    @Query("SELECT * FROM Passwords WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun getTrash(): Flow<List<Passwords>>

    @Query("DELETE FROM Passwords WHERE deletedAt < :cutoff")
    suspend fun deleteTrashedBefore(cutoff: Long)

    @Query("DELETE FROM Passwords WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("SELECT * FROM Passwords WHERE deletedAt IS NULL")
    fun getAllPasswords(): Flow<List<Passwords>>

    @Query("SELECT * FROM Passwords WHERE deletedAt IS NULL AND appName LIKE '%' || :searchQuery || '%'")
    fun searchUsersByName(searchQuery: String): Flow<List<Passwords>>

    @Query("SELECT * FROM Passwords WHERE deletedAt IS NULL ORDER BY editTime DESC")
    suspend fun getAllPasswordsSync(): List<Passwords>

    @Query("SELECT * FROM Passwords WHERE deletedAt IS NULL AND appName = :appName")
    suspend fun getPasswordsByAppName(appName: String): List<Passwords>
}