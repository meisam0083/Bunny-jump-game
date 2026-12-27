package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.SkyDayBottom
import com.example.ui.theme.SkyDayTop
import com.example.ui.theme.SkyDeepBottom
import com.example.ui.theme.SkyDeepTop
import com.example.ui.theme.SkyDuskBottom
import com.example.ui.theme.SkyDuskTop
import com.example.ui.theme.SkyMintBottom
import com.example.ui.theme.SkyMintTop

object GameConfig {
    const val WORLD_W = 240f
    const val WORLD_H = 384f

    const val PIXELS_PER_METER = 18f
    const val STAGE_METERS = 120

    const val GRAVITY = 720f
    const val JUMP_VEL = -328f
    const val SPRING_VEL = -555f
    const val STOMP_VEL = -375f
    const val MAX_FALL_SPEED = 490f

    // Exact physics apex: v^2 / (2g) ~= 74.7f virtual units
    const val MAX_JUMP_HEIGHT = (JUMP_VEL * JUMP_VEL) / (2f * GRAVITY)

    const val MAX_RUN_SPEED = 166f
    const val RUN_ACCEL = 1480f
    const val RUN_DRAG = 940f

    const val PLAYER_W = 16f
    const val PLAYER_H = 22f
    const val LEDGE_H = 8f

    const val FIXED_DT = 1f / 120f
    const val MAX_FRAME_DT = 0.05f
    const val REVIVE_DURATION_SEC = 4
    const val REVIVE_INVULN_SEC = 2.6f
    const val CALM_STRETCH_METERS = 30f
}

enum class GameMode {
    TITLE,
    PLAYING,
    PAUSED,
    GAME_OVER,
    REVIVE_AD
}

enum class LedgeKind {
    GRASS,
    MOVING,
    CRUMBLE
}

enum class PickupKind {
    COIN,
    CARROT
}

enum class DeathReason {
    FELL,
    BIRD
}

class Ledge(
    var x: Float,
    var y: Float,
    var w: Float,
    val kind: LedgeKind,
    var hasSpring: Boolean = false,
    var springCompress: Float = 0f,
    var moveSpeed: Float = 0f,
    var moveDir: Float = 1f,
    var minX: Float = 6f,
    var maxX: Float = GameConfig.WORLD_W - 6f,
    var crumbled: Boolean = false,
    var crumbling: Boolean = false,
    var crumbleTimer: Float = 0f,
    var bounceDip: Float = 0f
)

class Pickup(
    var x: Float,
    var y: Float,
    val kind: PickupKind,
    var phase: Float = 0f,
    var collected: Boolean = false
)

class Bird(
    var x: Float,
    var y: Float,
    var vx: Float,
    var warningTimer: Float,
    var wingPhase: Float = 0f,
    val isFast: Boolean = false,
    var squashed: Boolean = false,
    var squashTimer: Float = 0f
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val gravityScale: Float = 1f
)

class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    var life: Float,
    val maxLife: Float,
    val color: Color
)

class Cloud(
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val speed: Float,
    val alpha: Float
)

data class StarDot(
    val x: Float,
    val y: Float,
    val size: Float,
    val phase: Float
)

data class GameHudState(
    val mode: GameMode = GameMode.TITLE,
    val score: Int = 0,
    val bestScore: Int = 0,
    val heightMeters: Int = 0,
    val stage: Int = 1,
    val combo: Int = 0,
    val isNewBest: Boolean = false,
    val isMuted: Boolean = false,
    val reviveUsed: Boolean = false,
    val reviveSecondsLeft: Int = GameConfig.REVIVE_DURATION_SEC,
    val reviveProgress: Float = 0f,
    val stageBannerText: String? = null,
    val stageBannerSubtext: String? = null,
    val stageBannerAlpha: Float = 0f,
    val deathReason: DeathReason = DeathReason.FELL
)

data class SkyPalette(
    val top: Color,
    val bottom: Color,
    val starAlpha: Float,
    val sunAlpha: Float
)

fun computeSkyPalette(heightMeters: Float): SkyPalette {
    val t = (heightMeters / 480f).coerceIn(0f, 1f)
    return when {
        t < 0.33f -> {
            val k = t / 0.33f
            SkyPalette(
                top = lerp(SkyMintTop, SkyDayTop, k),
                bottom = lerp(SkyMintBottom, SkyDayBottom, k),
                starAlpha = 0f,
                sunAlpha = 1f - k * 0.25f
            )
        }
        t < 0.68f -> {
            val k = (t - 0.33f) / 0.35f
            SkyPalette(
                top = lerp(SkyDayTop, SkyDuskTop, k),
                bottom = lerp(SkyDayBottom, SkyDuskBottom, k),
                starAlpha = k * 0.45f,
                sunAlpha = (0.75f * (1f - k)).coerceAtLeast(0f)
            )
        }
        else -> {
            val k = (t - 0.68f) / 0.32f
            SkyPalette(
                top = lerp(SkyDuskTop, SkyDeepTop, k),
                bottom = lerp(SkyDuskBottom, SkyDeepBottom, k),
                starAlpha = 0.45f + k * 0.55f,
                sunAlpha = 0f
            )
        }
    }
}
