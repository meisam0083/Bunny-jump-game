package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BunnyJumpViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePreferences(application.applicationContext)
    val audio = ChiptuneAudioEngine(initialMuted = prefs.isMuted)
    val engine = GameEngine(audio = audio, initialBestScore = prefs.bestScore)

    private val _hudState = MutableStateFlow(
        engine.snapshotHud(
            reviveSecondsLeft = GameConfig.REVIVE_DURATION_SEC,
            reviveProgress = 0f
        )
    )
    val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

    private var lastSyncedBest = prefs.bestScore
    private var reviveJob: Job? = null
    private var reviveSecondsLeft = GameConfig.REVIVE_DURATION_SEC
    private var reviveProgress = 0f

    fun startOrRestart() {
        cancelReviveJob()
        engine.startNewRun()
        pushHud()
    }

    fun startOrResumeFromSpace() {
        when (engine.mode) {
            GameMode.TITLE, GameMode.GAME_OVER -> startOrRestart()
            GameMode.PAUSED -> resumeGame()
            GameMode.PLAYING -> Unit
            GameMode.REVIVE_AD -> Unit
        }
    }

    fun togglePause() {
        when (engine.mode) {
            GameMode.PLAYING -> {
                engine.pause()
                pushHud()
            }
            GameMode.PAUSED -> resumeGame()
            else -> Unit
        }
    }

    fun resumeGame() {
        if (engine.mode == GameMode.PAUSED) {
            engine.resume()
            pushHud()
        }
    }

    fun toggleMute() {
        val next = !audio.isMuted()
        audio.setMuted(next)
        prefs.isMuted = next
        pushHud()
    }

    fun setMoveLeft(pressed: Boolean) {
        engine.moveLeft = pressed
    }

    fun setMoveRight(pressed: Boolean) {
        engine.moveRight = pressed
    }

    fun startReviveFlow() {
        if (engine.mode != GameMode.GAME_OVER || engine.reviveUsed) return
        engine.beginReviveAd()
        reviveSecondsLeft = GameConfig.REVIVE_DURATION_SEC
        reviveProgress = 0f
        pushHud()

        cancelReviveJob()
        reviveJob = viewModelScope.launch {
            val totalMs = GameConfig.REVIVE_DURATION_SEC * 1000L
            val stepMs = 50L
            var elapsed = 0L
            while (elapsed < totalMs && engine.mode == GameMode.REVIVE_AD) {
                delay(stepMs)
                elapsed += stepMs
                reviveProgress = (elapsed.toFloat() / totalMs).coerceIn(0f, 1f)
                reviveSecondsLeft = (((totalMs - elapsed) + 999L) / 1000L).toInt().coerceAtLeast(0)
                pushHud()
            }
            if (engine.mode == GameMode.REVIVE_AD) {
                engine.completeRevive()
                pushHud()
            }
        }
    }

    fun cancelReviveFlow() {
        cancelReviveJob()
        engine.cancelReviveAd()
        reviveSecondsLeft = GameConfig.REVIVE_DURATION_SEC
        reviveProgress = 0f
        pushHud()
    }

    fun tickFrame(dt: Float) {
        val prevMode = engine.mode
        val prevScore = engine.currentScore
        val prevHeight = engine.heightMeters
        val prevStage = engine.stage
        val prevCombo = engine.combo
        val prevBanner = engine.stageBannerAlpha

        engine.update(dt)

        if (engine.bestScore > lastSyncedBest) {
            lastSyncedBest = engine.bestScore
            prefs.bestScore = lastSyncedBest
        }

        if (engine.mode != prevMode ||
            engine.currentScore != prevScore ||
            engine.heightMeters != prevHeight ||
            engine.stage != prevStage ||
            engine.combo != prevCombo ||
            engine.stageBannerAlpha != prevBanner
        ) {
            pushHud()
        }
    }

    fun handleAppPaused() {
        if (engine.mode == GameMode.PLAYING) {
            engine.pause()
            pushHud()
        }
    }

    private fun cancelReviveJob() {
        reviveJob?.cancel()
        reviveJob = null
    }

    private fun pushHud() {
        _hudState.value = engine.snapshotHud(
            reviveSecondsLeft = reviveSecondsLeft,
            reviveProgress = reviveProgress
        )
    }

    override fun onCleared() {
        cancelReviveJob()
        audio.release()
        super.onCleared()
    }
}
