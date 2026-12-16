package com.example.noai_test_app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseDao {
    @Query("SELECT * FROM houses")
    fun getAllHouses(): Flow<List<HouseEntity>>

    @Query("SELECT * FROM houses WHERE obtId = :obtId OR :obtId IS NULL OR :obtId = '' OR obtId IS NULL OR obtId = ''")
    fun getHousesByObtId(obtId: String?): Flow<List<HouseEntity>>

    @Query("SELECT * FROM houses WHERE houseNumber = :houseNumber")
    suspend fun getHouseByNumber(houseNumber: String): HouseEntity?

    @Query("SELECT * FROM houses WHERE isSynced = 0 AND (status = 'RECORDED' OR status = 'UNREADABLE')")
    suspend fun getUnsyncedHouses(): List<HouseEntity>

    @Query("UPDATE houses SET isSynced = 1 WHERE houseNumber IN (:houseNumbers)")
    suspend fun markAsSynced(houseNumbers: List<String>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHouse(house: HouseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(houses: List<HouseEntity>)

    @Update
    suspend fun updateHouse(house: HouseEntity)

    @Query("SELECT COUNT(*) FROM houses")
    suspend fun getCount(): Int

    @Query("DELETE FROM houses")
    suspend fun clearAllHouses()
}
