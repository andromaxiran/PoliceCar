package com.example.data.local

import com.example.data.model.ControlMode
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.MissionsCatalog
import com.example.data.model.PoliceVehicleDef
import com.example.data.model.StoreBundle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

enum class UpgradeType(val titleFa: String, val descFa: String) {
    ENGINE("موتور و حداکثر سرعت", "افزایش شتاب اولیه و سقف سرعت خودرو"),
    NITRO("توربو و نیترو", "ظرفیت بیشتر و بازیابی سریع‌تر کپسول نیترو"),
    ARMOR("سپر و استحکام بدنه", "قدرت ضربه‌زنی بیشتر به مجرم و مقاومت در تصادف"),
    HANDLING("فرمان‌پذیری و لاستیک", "کنترل دقیق‌تر سر پیچ‌ها و جاده بارانی"),
}

data class VehicleWithState(
    val def: PoliceVehicleDef,
    val state: VehicleStateEntity,
) {
    val effectiveSpeed: Int get() = (def.baseSpeed + (state.engineLevel - 1) * 4).coerceAtMost(100)
    val effectiveAcceleration: Int get() = (def.baseAcceleration + (state.engineLevel - 1) * 4).coerceAtMost(100)
    val effectiveHandling: Int get() = (def.baseHandling + (state.handlingLevel - 1) * 4).coerceAtMost(100)
    val effectiveDurability: Int get() = (def.baseDurability + (state.armorLevel - 1) * 4).coerceAtMost(100)
    val effectiveNitro: Int get() = (def.baseNitro + (state.nitroLevel - 1) * 5).coerceAtMost(100)

    fun levelFor(type: UpgradeType): Int = when (type) {
        UpgradeType.ENGINE -> state.engineLevel
        UpgradeType.NITRO -> state.nitroLevel
        UpgradeType.ARMOR -> state.armorLevel
        UpgradeType.HANDLING -> state.handlingLevel
    }

    fun upgradeCost(type: UpgradeType): Int {
        val current = levelFor(type)
        val tierFactor = 1 + GameCatalog.policeVehicles.indexOfFirst { it.id == def.id }.coerceAtLeast(0)
        return current * 240 * tierFactor
    }
}

data class GameSnapshot(
    val profile: PlayerProfileEntity,
    val vehicles: List<VehicleWithState>,
    val missionProgress: Map<Int, MissionProgressEntity>,
) {
    val selectedVehicle: VehicleWithState
        get() = vehicles.firstOrNull { it.def.id == profile.selectedVehicleId } ?: vehicles.first()

    val unlockedLiveries: Set<String>
        get() = profile.unlockedLiveriesCsv.split(',').filter { it.isNotBlank() }.toSet()

    val claimedBundles: Set<String>
        get() = profile.claimedBundlesCsv.split(',').filter { it.isNotBlank() }.toSet()
}

class GameRepository(private val dao: GameDao) {

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val initialVehicles = GameCatalog.policeVehicles.mapIndexed { idx, v ->
            VehicleStateEntity(vehicleId = v.id, unlocked = idx == 0)
        }
        dao.insertVehiclesIfMissing(initialVehicles)
    }

    fun observeSnapshot(): Flow<GameSnapshot> {
        return combine(
            dao.observeProfile().map { it ?: PlayerProfileEntity() },
            dao.observeVehicles(),
            dao.observeMissions(),
        ) { profile, vehicleRows, missionRows ->
            val rowMap = vehicleRows.associateBy { it.vehicleId }
            val mergedVehicles = GameCatalog.policeVehicles.mapIndexed { idx, def ->
                val state = rowMap[def.id] ?: VehicleStateEntity(
                    vehicleId = def.id,
                    unlocked = idx == 0,
                )
                VehicleWithState(def, state)
            }
            GameSnapshot(
                profile = profile,
                vehicles = mergedVehicles,
                missionProgress = missionRows.associateBy { it.missionNumber },
            )
        }
    }

    suspend fun selectVehicle(vehicleId: String) {
        val state = dao.getVehicleOnce(vehicleId) ?: return
        if (!state.unlocked) return
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(selectedVehicleId = vehicleId))
    }

    suspend fun purchaseOrSelectVehicle(vehicleId: String): Boolean {
        val def = GameCatalog.policeVehicles.firstOrNull { it.id == vehicleId } ?: return false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val state = dao.getVehicleOnce(vehicleId) ?: VehicleStateEntity(vehicleId, unlocked = false)
        if (state.unlocked) {
            dao.upsertProfile(profile.copy(selectedVehicleId = vehicleId))
            return true
        }
        if (profile.coins < def.unlockPrice) return false
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - def.unlockPrice,
                selectedVehicleId = vehicleId,
            ),
        )
        dao.upsertVehicle(state.copy(unlocked = true))
        return true
    }

    suspend fun upgradeVehicle(vehicleId: String, type: UpgradeType): Boolean {
        val def = GameCatalog.policeVehicles.firstOrNull { it.id == vehicleId } ?: return false
        val state = dao.getVehicleOnce(vehicleId) ?: return false
        if (!state.unlocked) return false
        val wrapper = VehicleWithState(def, state)
        val currentLevel = wrapper.levelFor(type)
        if (currentLevel >= 5) return false
        val cost = wrapper.upgradeCost(type)
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.coins < cost) return false

        val updated = when (type) {
            UpgradeType.ENGINE -> state.copy(engineLevel = currentLevel + 1)
            UpgradeType.NITRO -> state.copy(nitroLevel = currentLevel + 1)
            UpgradeType.ARMOR -> state.copy(armorLevel = currentLevel + 1)
            UpgradeType.HANDLING -> state.copy(handlingLevel = currentLevel + 1)
        }
        dao.upsertVehicle(updated)
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        return true
    }

    suspend fun purchaseOrSelectLivery(liveryId: String): Boolean {
        val livery = GameCatalog.liveries.firstOrNull { it.id == liveryId } ?: return false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = profile.unlockedLiveriesCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (liveryId in unlocked) {
            dao.upsertProfile(profile.copy(selectedLiveryId = liveryId))
            return true
        }
        if (profile.coins < livery.price) return false
        unlocked.add(liveryId)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - livery.price,
                selectedLiveryId = liveryId,
                unlockedLiveriesCsv = unlocked.joinToString(","),
            ),
        )
        return true
    }

    suspend fun claimBundle(bundle: StoreBundle): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val today = System.currentTimeMillis() / 86_400_000L
        if (bundle.isDailyReward) {
            if (profile.lastDailyClaimEpochDay >= today) return false
            dao.upsertProfile(
                profile.copy(
                    coins = profile.coins + bundle.coinBonus,
                    lastDailyClaimEpochDay = today,
                ),
            )
            return true
        }

        val claimed = profile.claimedBundlesCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (bundle.id in claimed) return false
        if (profile.coins < bundle.unlockCoinCost) return false

        claimed.add(bundle.id)
        val unlockedLiveries = profile.unlockedLiveriesCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        bundle.unlocksLiveryId?.let { unlockedLiveries.add(it) }

        bundle.unlocksVehicleId?.let { vId ->
            val vState = dao.getVehicleOnce(vId) ?: VehicleStateEntity(vId, unlocked = true)
            dao.upsertVehicle(vState.copy(unlocked = true))
        }

        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - bundle.unlockCoinCost + bundle.coinBonus,
                claimedBundlesCsv = claimed.joinToString(","),
                unlockedLiveriesCsv = unlockedLiveries.joinToString(","),
                selectedVehicleId = bundle.unlocksVehicleId ?: profile.selectedVehicleId,
                selectedLiveryId = bundle.unlocksLiveryId ?: profile.selectedLiveryId,
            ),
        )
        return true
    }

    suspend fun recordMissionResult(
        missionNumber: Int,
        won: Boolean,
        timeRemainingSec: Int,
        score: Int,
        earnedCoins: Int,
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val existing = dao.getMissionOnce(missionNumber)
        val mission = MissionsCatalog.getMission(missionNumber)
        val stars = if (!won) {
            0
        } else {
            val ratio = timeRemainingSec.toFloat() / mission.timeLimitSeconds.toFloat()
            when {
                ratio >= 0.35f -> 3
                ratio >= 0.15f -> 2
                else -> 1
            }
        }

        if (won) {
            val bestStars = maxOf(existing?.stars ?: 0, stars)
            val bestTime = maxOf(existing?.bestTimeRemainingSec ?: 0, timeRemainingSec)
            val bestScore = maxOf(existing?.bestScore ?: 0, score)
            dao.upsertMission(
                MissionProgressEntity(
                    missionNumber = missionNumber,
                    completed = true,
                    stars = bestStars,
                    bestTimeRemainingSec = bestTime,
                    bestScore = bestScore,
                ),
            )
            val nextUnlock = maxOf(
                profile.highestUnlockedMission,
                (missionNumber + 1).coerceAtMost(MissionsCatalog.allMissions.size),
            )
            dao.upsertProfile(
                profile.copy(
                    coins = profile.coins + earnedCoins,
                    highestUnlockedMission = nextUnlock,
                    totalArrests = profile.totalArrests + 1,
                ),
            )
        } else {
            dao.upsertProfile(
                profile.copy(
                    coins = profile.coins + earnedCoins,
                ),
            )
        }
    }

    suspend fun updateSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        voiceRadioEnabled: Boolean? = null,
        graphicsQuality: GraphicsQuality? = null,
        controlMode: ControlMode? = null,
        cameraShakeEnabled: Boolean? = null,
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                musicVolume = musicVolume ?: profile.musicVolume,
                sfxVolume = sfxVolume ?: profile.sfxVolume,
                voiceRadioEnabled = voiceRadioEnabled ?: profile.voiceRadioEnabled,
                graphicsQuality = graphicsQuality?.name ?: profile.graphicsQuality,
                controlMode = controlMode?.name ?: profile.controlMode,
                cameraShakeEnabled = cameraShakeEnabled ?: profile.cameraShakeEnabled,
            ),
        )
    }
}
