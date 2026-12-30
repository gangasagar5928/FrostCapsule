package com.frostcapsule.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.frostcapsule.data.model.AllowedAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AllowedAppDao {

    @Query("SELECT * FROM allowed_apps ORDER BY displayLabel COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AllowedAppEntity>>

    @Query("SELECT packageName FROM allowed_apps")
    suspend fun getAllPackages(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: AllowedAppEntity)

    @Query("DELETE FROM allowed_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}
