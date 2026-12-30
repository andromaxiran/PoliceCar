package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeSoundEngine
import com.example.data.local.GameDatabase
import com.example.data.local.GameRepository
import com.example.data.local.GameSnapshot
import com.example.data.local.UpgradeType
import com.example.data.model.ControlMode
import com.example.data.model.GameCatalog
import com.example.data.model.GraphicsQuality
import com.example.data.model.StoreBundle
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = GameDatabase.getInstance(application)
    private val repository = GameRepository(database.gameDao())
    val soundEngine = ArcadeSoundEngine(application)

    val gameState: StateFlow<GameSnapshot?> = repository.observeSnapshot()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        viewModelScope.launch {
            gameState.collect { snap ->
                if (snap != null) {
                    soundEngine.applySettings(
                        musicVol = snap.profile.musicVolume,
                        sfxVol = snap.profile.sfxVolume,
                        voiceEnabled = snap.profile.voiceRadioEnabled,
                    )
                }
            }
        }
        soundEngine.start()
    }

    fun selectOrBuyVehicle(vehicleId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrSelectVehicle(vehicleId)
            if (ok) {
                val name = GameCatalog.policeVehicles.firstOrNull { it.id == vehicleId }?.nameFa ?: ""
                _messages.emit("خودروی «$name» آماده عملیات شد!")
            } else {
                _messages.emit("سکه کافی برای خرید این خودرو ندارید.")
            }
        }
    }

    fun selectOrBuyLivery(liveryId: String) {
        viewModelScope.launch {
            val ok = repository.purchaseOrSelectLivery(liveryId)
            if (ok) {
                val name = GameCatalog.liveries.firstOrNull { it.id == liveryId }?.nameFa ?: ""
                _messages.emit("رنگ‌آمیزی «$name» اعمال شد.")
            } else {
                _messages.emit("سکه کافی برای این رنگ‌آمیزی ندارید.")
            }
        }
    }

    fun upgradeSelectedVehicle(vehicleId: String, type: UpgradeType) {
        viewModelScope.launch {
            val ok = repository.upgradeVehicle(vehicleId, type)
            if (ok) {
                _messages.emit("${type.titleFa} با موفقیت ارتقا یافت!")
            } else {
                _messages.emit("ارتقا انجام نشد؛ سکه کافی نیست یا به حداکثر سطح رسیده است.")
            }
        }
    }

    fun claimStoreBundle(bundle: StoreBundle) {
        viewModelScope.launch {
            val ok = repository.claimBundle(bundle)
            if (ok) {
                _messages.emit("«${bundle.titleFa}» دریافت شد! (+${bundle.coinBonus} سکه)")
            } else if (bundle.isDailyReward) {
                _messages.emit("پاداش امروز قبلاً دریافت شده است. فردا دوباره سر بزنید!")
            } else {
                _messages.emit("این بسته قبلاً دریافت شده یا سکه کافی ندارید.")
            }
        }
    }

    fun recordMissionOutcome(
        missionNumber: Int,
        won: Boolean,
        timeRemainingSec: Int,
        score: Int,
        earnedCoins: Int,
    ) {
        viewModelScope.launch {
            repository.recordMissionResult(
                missionNumber = missionNumber,
                won = won,
                timeRemainingSec = timeRemainingSec,
                score = score,
                earnedCoins = earnedCoins,
            )
        }
    }

    fun updateSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        voiceRadioEnabled: Boolean? = null,
        graphicsQuality: GraphicsQuality? = null,
        controlMode: ControlMode? = null,
        cameraShakeEnabled: Boolean? = null,
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                musicVolume = musicVolume,
                sfxVolume = sfxVolume,
                voiceRadioEnabled = voiceRadioEnabled,
                graphicsQuality = graphicsQuality,
                controlMode = controlMode,
                cameraShakeEnabled = cameraShakeEnabled,
            )
        }
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
