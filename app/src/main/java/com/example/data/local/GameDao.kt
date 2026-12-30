package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM vehicle_states")
    fun observeVehicles(): Flow<List<VehicleStateEntity>>

    @Query("SELECT * FROM vehicle_states WHERE vehicleId = :id")
    suspend fun getVehicleOnce(id: String): VehicleStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(vehicle: VehicleStateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVehiclesIfMissing(vehicles: List<VehicleStateEntity>)

    @Query("SELECT * FROM mission_progress ORDER BY missionNumber ASC")
    fun observeMissions(): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress WHERE missionNumber = :number")
    suspend fun getMissionOnce(number: Int): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(progress: MissionProgressEntity)
}
