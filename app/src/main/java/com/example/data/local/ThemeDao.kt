package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ThemeDao {
    @Query("SELECT * FROM themes ORDER BY isInstalled DESC, createdAt DESC")
    fun observeAllThemes(): Flow<List<ThemeEntity>>

    @Query("SELECT * FROM themes WHERE id = :id LIMIT 1")
    fun observeThemeById(id: String): Flow<ThemeEntity?>

    @Query("SELECT * FROM themes WHERE id = :id LIMIT 1")
    suspend fun getThemeById(id: String): ThemeEntity?

    @Query("SELECT COUNT(*) FROM themes")
    suspend fun countThemes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTheme(theme: ThemeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThemes(themes: List<ThemeEntity>)

    @Query("UPDATE themes SET isInstalled = 0")
    suspend fun clearInstalledFlags()

    @Query("UPDATE themes SET isInstalled = 1, installedAt = :timestamp WHERE id = :id")
    suspend fun markInstalled(id: String, timestamp: Long)

    @Transaction
    suspend fun setActiveTheme(id: String, timestamp: Long = System.currentTimeMillis()) {
        clearInstalledFlags()
        markInstalled(id, timestamp)
    }

    @Query("DELETE FROM themes WHERE id = :id")
    suspend fun deleteById(id: String)
}
