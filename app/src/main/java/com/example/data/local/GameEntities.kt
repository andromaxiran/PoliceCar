package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 600,
    val selectedVehicleId: String = "samand_saaegheh",
    val selectedLiveryId: String = "classic_white",
    val unlockedLiveriesCsv: String = "classic_white",
    val claimedBundlesCsv: String = "",
    val lastDailyClaimEpochDay: Long = 0L,
    val highestUnlockedMission: Int = 1,
    val totalArrests: Int = 0,
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 0.85f,
    val voiceRadioEnabled: Boolean = true,
    val graphicsQuality: String = "HIGH",
    val controlMode: String = "BUTTONS",
    val cameraShakeEnabled: Boolean = true,
)

@Entity(tableName = "vehicle_states")
data class VehicleStateEntity(
    @PrimaryKey val vehicleId: String,
    val unlocked: Boolean,
    val engineLevel: Int = 1,     // 1..5
    val nitroLevel: Int = 1,      // 1..5
    val armorLevel: Int = 1,      // 1..5
    val handlingLevel: Int = 1,   // 1..5
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionNumber: Int,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestTimeRemainingSec: Int = 0,
    val bestScore: Int = 0,
)
