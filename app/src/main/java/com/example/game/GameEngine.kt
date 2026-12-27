package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.BirdFastPurple
import com.example.ui.theme.BirdFastWing
import com.example.ui.theme.BirdRed
import com.example.ui.theme.BirdWing
import com.example.ui.theme.BunnyWhite
import com.example.ui.theme.CrumbleLedgeBody
import com.example.ui.theme.GrassMain
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin game simulation engine with fixed-timestep sub-stepping,
 * continuous swept ledge collisions (zero tunneling/sticking),
 * mathematically reachable gap generation, and stage pacing.
 */
class GameEngine(
    private val audio: ChiptuneAudioEngine? = null,
    initialBestScore: Int = 0
) {
    private val rng = Random(System.nanoTime())

    var mode: GameMode = GameMode.TITLE
        private set

    // Player state
    var playerX: Float = GameConfig.WORLD_W / 2f
    var playerY: Float = 266f
    var playerPrevBottom: Float = 266f + GameConfig.PLAYER_H / 2f
    var playerVx: Float = 0f
    var playerVy: Float = 0f
    var facingRight: Boolean = true
    var scaleX: Float = 1f
    var scaleY: Float = 1f
    var invulnTimer: Float = 0f
    var blinkTimer: Float = 0f
    var earBounce: Float = 0f

    // Camera & world progress
    var cameraY: Float = 0f
    private var baseY: Float = 290f
    private var highestY: Float = 290f
    private var lastLedgeY: Float = 290f
    private var lastLedgeX: Float = GameConfig.WORLD_W / 2f
    private var lastCrumbleInRow: Int = 0
    private var nextBirdSpawnTimer: Float = 3.2f
    private var accumulator: Float = 0f
    var worldTime: Float = 0f
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f

    // Scoring & progression
    var heightMeters: Int = 0
        private set
    private var heightFloat: Float = 0f
    var bonusPoints: Int = 0
        private set
    var bestScore: Int = initialBestScore
        private set
    var isNewBest: Boolean = false
        private set
    private var bestCelebrated: Boolean = false
    var stage: Int = 1
        private set
    var combo: Int = 0
        private set
    var comboTimer: Float = 0f
    var reviveUsed: Boolean = false
        private set
    var deathReason: DeathReason = DeathReason.FELL
        private set

    // Stage banner state
    var stageBannerText: String? = null
        private set
    var stageBannerSubtext: String? = null
        private set
    private var stageBannerTimer: Float = 0f
    private var stageBannerTotal: Float = 2.6f

    // Input state
    var moveLeft: Boolean = false
    var moveRight: Boolean = false

    // World entities
    val ledges = mutableListOf<Ledge>()
    val pickups = mutableListOf<Pickup>()
    val birds = mutableListOf<Bird>()
    val particles = mutableListOf<Particle>()
    val popups = mutableListOf<FloatingText>()
    val clouds = mutableListOf<Cloud>()
    val stars = mutableListOf<StarDot>()

    val currentScore: Int
        get() = heightMeters * 2 + bonusPoints

    val stageBannerAlpha: Float
        get() {
            if (stageBannerTimer <= 0f || stageBannerText == null) return 0f
            val elapsed = stageBannerTotal - stageBannerTimer
            return when {
                elapsed < 0.25f -> elapsed / 0.25f
                stageBannerTimer < 0.45f -> stageBannerTimer / 0.45f
                else -> 1f
            }.coerceIn(0f, 1f)
        }

    init {
        initAtmosphere()
        setupTitleScene()
    }

    private fun initAtmosphere() {
        clouds.clear()
        for (i in 0 until 8) {
            clouds.add(
                Cloud(
                    x = rng.nextFloat() * GameConfig.WORLD_W,
                    y = rng.nextFloat() * GameConfig.WORLD_H,
                    w = 28f + rng.nextFloat() * 34f,
                    h = 10f + rng.nextFloat() * 8f,
                    speed = 6f + rng.nextFloat() * 10f,
                    alpha = 0.55f + rng.nextFloat() * 0.35f
                )
            )
        }
        stars.clear()
        for (i in 0 until 42) {
            stars.add(
                StarDot(
                    x = rng.nextFloat() * GameConfig.WORLD_W,
                    y = rng.nextFloat() * GameConfig.WORLD_H,
                    size = if (i % 5 == 0) 2.5f else 1.5f,
                    phase = rng.nextFloat() * 6.28f
                )
            )
        }
    }

    fun setupTitleScene() {
        mode = GameMode.TITLE
        resetWorldState()
        // Frame a bright cheerful grassy ledge right under the idling rabbit
        val heroLedge = Ledge(
            x = GameConfig.WORLD_W / 2f - 44f,
            y = 304f,
            w = 88f,
            kind = LedgeKind.GRASS,
            hasSpring = false
        )
        ledges.add(heroLedge)
        ledges.add(Ledge(26f, 248f, 54f, LedgeKind.GRASS))
        ledges.add(Ledge(154f, 210f, 58f, LedgeKind.GRASS, hasSpring = true))
        ledges.add(Ledge(68f, 148f, 52f, LedgeKind.MOVING, moveSpeed = 24f, minX = 16f, maxX = GameConfig.WORLD_W - 68f))
        ledges.add(Ledge(142f, 92f, 48f, LedgeKind.GRASS))
        pickups.add(Pickup(52f, 232f, PickupKind.COIN, 0f))
        pickups.add(Pickup(178f, 174f, PickupKind.CARROT, 1.2f))
        playerX = GameConfig.WORLD_W / 2f
        playerY = heroLedge.y - GameConfig.PLAYER_H / 2f - 18f
        playerVy = -140f
        cameraY = 0f
    }

    fun startNewRun() {
        audio?.stopCurrent()
        mode = GameMode.PLAYING
        resetWorldState()

        // Generous starting floor/ledge so player always lands cleanly on frame 1
        val startLedge = Ledge(
            x = GameConfig.WORLD_W / 2f - 52f,
            y = baseY,
            w = 104f,
            kind = LedgeKind.GRASS
        )
        ledges.add(startLedge)
        // Friendly flanking starter ledges
        ledges.add(Ledge(18f, baseY - 40f, 56f, LedgeKind.GRASS))
        ledges.add(Ledge(162f, baseY - 76f, 54f, LedgeKind.GRASS))
        lastLedgeY = baseY - 76f
        lastLedgeX = 189f
        pickups.add(Pickup(46f, baseY - 58f, PickupKind.COIN, 0.3f))

        while (lastLedgeY > cameraY - 240f) {
            spawnNextLedge()
        }

        playerX = GameConfig.WORLD_W / 2f
        playerY = baseY - GameConfig.PLAYER_H / 2f - 4f
        playerPrevBottom = playerY + GameConfig.PLAYER_H / 2f
        playerVx = 0f
        playerVy = GameConfig.JUMP_VEL
        scaleX = 0.80f
        scaleY = 1.24f
        audio?.playJump()
    }

    private fun resetWorldState() {
        ledges.clear()
        pickups.clear()
        birds.clear()
        particles.clear()
        popups.clear()

        moveLeft = false
        moveRight = false
        accumulator = 0f
        worldTime = 0f
        shakeTimer = 0f
        shakeIntensity = 0f

        baseY = 304f
        highestY = baseY
        cameraY = 0f
        lastLedgeY = baseY
        lastLedgeX = GameConfig.WORLD_W / 2f
        lastCrumbleInRow = 0
        nextBirdSpawnTimer = 4.2f

        heightMeters = 0
        heightFloat = 0f
        bonusPoints = 0
        isNewBest = false
        bestCelebrated = false
        stage = 1
        combo = 0
        comboTimer = 0f
        reviveUsed = false
        invulnTimer = 0f
        deathReason = DeathReason.FELL
        stageBannerText = null
        stageBannerSubtext = null
        stageBannerTimer = 0f

        playerVx = 0f
        playerVy = 0f
        scaleX = 1f
        scaleY = 1f
        facingRight = true
    }

    fun pause() {
        if (mode == GameMode.PLAYING) {
            mode = GameMode.PAUSED
            moveLeft = false
            moveRight = false
            audio?.stopCurrent()
        }
    }

    fun resume() {
        if (mode == GameMode.PAUSED) {
            mode = GameMode.PLAYING
            accumulator = 0f
        }
    }

    fun beginReviveAd() {
        if (mode == GameMode.GAME_OVER && !reviveUsed) {
            mode = GameMode.REVIVE_AD
            audio?.stopCurrent()
        }
    }

    fun cancelReviveAd() {
        if (mode == GameMode.REVIVE_AD) {
            // Cancelling grants nothing
            mode = GameMode.GAME_OVER
        }
    }

    fun completeRevive() {
        if (reviveUsed) {
            mode = GameMode.GAME_OVER
            return
        }
        reviveUsed = true
        mode = GameMode.PLAYING
        accumulator = 0f
        moveLeft = false
        moveRight = false

        // Place rabbit safely at the same max height reached with a sturdy rescue ledge & shield
        val rescueY = highestY + 6f
        val rescueLedge = Ledge(
            x = GameConfig.WORLD_W / 2f - 46f,
            y = rescueY + GameConfig.PLAYER_H / 2f + 4f,
            w = 92f,
            kind = LedgeKind.GRASS
        )
        // Clear any birds right on top of the revive spot
        birds.removeAll { abs(it.y - rescueY) < 95f }
        ledges.removeAll { it.y > rescueY + 140f }
        ledges.add(rescueLedge)

        playerX = GameConfig.WORLD_W / 2f
        playerY = rescueY
        playerPrevBottom = playerY + GameConfig.PLAYER_H / 2f
        playerVx = 0f
        playerVy = GameConfig.SPRING_VEL * 0.72f
        scaleX = 0.76f
        scaleY = 1.28f
        invulnTimer = GameConfig.REVIVE_INVULN_SEC
        cameraY = rescueY - GameConfig.WORLD_H * 0.52f

        spawnBurst(playerX, playerY, AccentMint, 14, speed = 90f)
        addPopup(playerX, playerY - 18f, "REVIVED!", AccentMint)
        audio?.playSpring()
    }

    fun syncBestScore(savedBest: Int) {
        if (savedBest > bestScore) {
            bestScore = savedBest
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, GameConfig.MAX_FRAME_DT)
        worldTime += dt

        // Update ambient drifting clouds regardless of play/title
        if (mode != GameMode.PAUSED && mode != GameMode.REVIVE_AD) {
            for (c in clouds) {
                c.x += c.speed * dt
                if (c.x - c.w > GameConfig.WORLD_W) {
                    c.x = -c.w
                }
            }
        }

        if (mode == GameMode.TITLE) {
            updateTitleIdle(dt)
            return
        }

        if (mode != GameMode.PLAYING) {
            // Let debris particles softly finish settling during game over
            if (mode == GameMode.GAME_OVER) {
                updateParticlesAndPopups(dt)
            }
            return
        }

        accumulator += dt
        while (accumulator >= GameConfig.FIXED_DT) {
            stepSimulation(GameConfig.FIXED_DT)
            accumulator -= GameConfig.FIXED_DT
            if (mode != GameMode.PLAYING) {
                accumulator = 0f
                break
            }
        }
    }

    private fun updateTitleIdle(dt: Float) {
        // Bouncy happy rabbit on the hero grassy ledge
        val heroY = 304f - GameConfig.PLAYER_H / 2f
        playerVy += GameConfig.GRAVITY * 0.85f * dt
        playerY += playerVy * dt
        if (playerY >= heroY) {
            playerY = heroY
            playerVy = -225f
            scaleX = 1.24f
            scaleY = 0.78f
            spawnDust(playerX, 304f, 4)
        }
        scaleX += (1f - scaleX) * (dt * 12f).coerceAtMost(1f)
        scaleY += (1f - scaleY) * (dt * 12f).coerceAtMost(1f)
        earBounce = sin(worldTime * 8f) * 1.4f
        for (l in ledges) {
            if (l.kind == LedgeKind.MOVING) {
                l.x += l.moveSpeed * l.moveDir * dt
                if (l.x < l.minX) {
                    l.x = l.minX; l.moveDir = 1f
                } else if (l.x > l.maxX) {
                    l.x = l.maxX; l.moveDir = -1f
                }
            }
        }
        for (p in pickups) p.phase += dt * 4f
        updateParticlesAndPopups(dt)
    }

    private fun stepSimulation(dt: Float) {
        // Timers
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (shakeTimer > 0f) shakeTimer = max(0f, shakeTimer - dt)
        if (stageBannerTimer > 0f) {
            stageBannerTimer = max(0f, stageBannerTimer - dt)
            if (stageBannerTimer == 0f) {
                stageBannerText = null
                stageBannerSubtext = null
            }
        }
        if (comboTimer > 0f) {
            comboTimer = max(0f, comboTimer - dt)
            if (comboTimer == 0f) combo = 0
        }

        // Smooth squash/stretch return
        scaleX += (1f - scaleX) * (dt * 13f).coerceAtMost(1f)
        scaleY += (1f - scaleY) * (dt * 13f).coerceAtMost(1f)
        earBounce = (-playerVy / 260f).coerceIn(-1.4f, 1.8f)

        // Blinking animation
        blinkTimer += dt
        if (blinkTimer > 3.8f) blinkTimer = 0f

        // 1. Horizontal controls with generous air control & slight momentum
        val inputDir = when {
            moveLeft && !moveRight -> -1f
            moveRight && !moveLeft -> 1f
            else -> 0f
        }
        if (inputDir != 0f) {
            playerVx += inputDir * GameConfig.RUN_ACCEL * dt
            playerVx = playerVx.coerceIn(-GameConfig.MAX_RUN_SPEED, GameConfig.MAX_RUN_SPEED)
            facingRight = inputDir > 0f
        } else {
            val drag = GameConfig.RUN_DRAG * dt
            playerVx = when {
                playerVx > drag -> playerVx - drag
                playerVx < -drag -> playerVx + drag
                else -> 0f
            }
        }

        playerX += playerVx * dt
        // Symmetric edge wrap in BOTH directions
        while (playerX < 0f) playerX += GameConfig.WORLD_W
        while (playerX >= GameConfig.WORLD_W) playerX -= GameConfig.WORLD_W

        // 2. Vertical motion
        playerPrevBottom = playerY + GameConfig.PLAYER_H / 2f
        playerVy = min(GameConfig.MAX_FALL_SPEED, playerVy + GameConfig.GRAVITY * dt)
        playerY += playerVy * dt
        val playerBottom = playerY + GameConfig.PLAYER_H / 2f

        // 3. Update moving & crumbling ledges
        for (l in ledges) {
            if (l.bounceDip > 0f) {
                l.bounceDip = max(0f, l.bounceDip - dt * 24f)
            }
            if (l.springCompress > 0f) {
                l.springCompress = max(0f, l.springCompress - dt * 6f)
            }
            if (l.kind == LedgeKind.MOVING) {
                l.x += l.moveSpeed * l.moveDir * dt
                if (l.x < l.minX) {
                    l.x = l.minX
                    l.moveDir = 1f
                } else if (l.x > l.maxX) {
                    l.x = l.maxX
                    l.moveDir = -1f
                }
            }
            if (l.crumbling && !l.crumbled) {
                l.crumbleTimer += dt
                if (l.crumbleTimer >= 0.22f) {
                    l.crumbled = true
                    spawnBurst(l.x + l.w / 2f, l.y + 4f, CrumbleLedgeBody, 10, speed = 75f)
                }
            }
        }

        // 4. Swept one-way ledge landing collision (prevents tunneling or sticking!)
        if (playerVy >= 0f) {
            val halfW = GameConfig.PLAYER_W * 0.42f
            for (l in ledges) {
                if (l.crumbled) continue
                val crossedTop = playerPrevBottom <= l.y + 4.5f && playerBottom >= l.y - 1.5f
                if (!crossedTop) continue

                val horizontalHit = checkWrapHorizontalOverlap(playerX, halfW, l.x, l.x + l.w)
                if (horizontalHit) {
                    // Check spring bounce first
                    val springCenter = l.x + l.w * 0.5f
                    val hitSpring = l.hasSpring && absWrapDist(playerX, springCenter) <= 13f
                    playerY = l.y - GameConfig.PLAYER_H / 2f
                    playerPrevBottom = l.y
                    l.bounceDip = 3.5f

                    if (hitSpring) {
                        playerVy = GameConfig.SPRING_VEL
                        scaleX = 0.68f
                        scaleY = 1.38f
                        l.springCompress = 1f
                        triggerShake(0.14f, 2.8f)
                        spawnBurst(springCenter, l.y - 4f, AccentRed, 9, speed = 85f)
                        spawnBurst(springCenter, l.y - 4f, AccentYellow, 6, speed = 65f)
                        addPopup(playerX, l.y - 14f, "BOING!", AccentYellow)
                        audio?.playSpring()
                    } else {
                        playerVy = GameConfig.JUMP_VEL
                        scaleX = 1.28f
                        scaleY = 0.74f
                        spawnDust(playerX, l.y, 5)
                        audio?.playLand()
                        audio?.playJump()
                    }

                    if (l.kind == LedgeKind.CRUMBLE && !l.crumbling) {
                        l.crumbling = true
                        l.crumbleTimer = 0f
                    }
                    break
                }
            }
        }

        // 5. Pickups collection (handles wrap cleanly)
        for (p in pickups) {
            if (p.collected) continue
            p.phase += dt * 4.5f
            val dx = absWrapDist(playerX, p.x)
            val dy = abs(playerY - p.y)
            if (dx < 14f && dy < 16f) {
                p.collected = true
                if (p.kind == PickupKind.COIN) {
                    bonusPoints += 25
                    spawnBurst(p.x, p.y, AccentYellow, 8, speed = 70f)
                    addPopup(p.x, p.y - 6f, "+25", AccentYellow)
                    audio?.playCoin()
                } else {
                    bonusPoints += 40
                    spawnBurst(p.x, p.y, AccentOrange, 10, speed = 80f)
                    addPopup(p.x, p.y - 6f, "+40", AccentOrange)
                    audio?.playCarrot()
                }
            }
        }

        // 6. Birds: warning flap telegraph -> fly -> stomp vs hurt
        updateBirds(dt)

        // 7. Camera: smooth upward chase + constant gentle rise so player must climb
        val metersIntoStage = heightFloat % GameConfig.STAGE_METERS
        val inCalmStretch = stage > 1 && metersIntoStage < GameConfig.CALM_STRETCH_METERS
        val constantRiseBase = if (heightMeters < 6) 0f else 11f + (stage - 1) * 3.4f
        val constantRise = if (inCalmStretch) constantRiseBase * 0.72f else constantRiseBase
        cameraY -= constantRise * dt

        val followTarget = playerY - GameConfig.WORLD_H * 0.44f
        if (followTarget < cameraY) {
            val chase = 1f - kotlin.math.exp((-10.5f * dt).toDouble()).toFloat()
            cameraY += (followTarget - cameraY) * chase
        }

        // 8. Height & Score & Stage tracking
        if (playerY < highestY) {
            highestY = playerY
            heightFloat = max(0f, (baseY - highestY) / GameConfig.PIXELS_PER_METER)
            heightMeters = heightFloat.toInt()
        }
        val scoreNow = currentScore
        if (scoreNow > bestScore) {
            bestScore = scoreNow
            isNewBest = true
            if (!bestCelebrated && heightMeters > 3) {
                bestCelebrated = true
                addPopup(playerX, playerY - 24f, "NEW BEST!", AccentYellow)
                spawnBurst(playerX, playerY - 12f, AccentYellow, 16, speed = 110f)
                audio?.playNewBest()
            }
        }

        val targetStage = 1 + (heightMeters / GameConfig.STAGE_METERS)
        if (targetStage > stage) {
            stage = targetStage
            stageBannerText = "STAGE $stage"
            stageBannerSubtext = when (stage) {
                2 -> "Moving ledges & brisker birds"
                3 -> "Crumbling ledges ahead!"
                4 -> "Wider hops & faster flocks"
                else -> "Sky climbs steeper!"
            }
            stageBannerTimer = stageBannerTotal
            nextBirdSpawnTimer = max(nextBirdSpawnTimer, 2.6f) // calm stretch after announcement
            audio?.playStageUp()
        }

        // 9. Procedural ledge spawning & cleanup
        while (lastLedgeY > cameraY - 260f) {
            spawnNextLedge()
        }
        val cullY = cameraY + GameConfig.WORLD_H + 56f
        ledges.removeAll { it.y > cullY }
        pickups.removeAll { it.collected || it.y > cullY }
        birds.removeAll { (it.squashed && it.squashTimer > 0.35f) || it.y > cullY + 24f }

        // 10. Particles & popups
        updateParticlesAndPopups(dt)

        // 11. Defeat check (fell off bottom)
        if (playerY - GameConfig.PLAYER_H / 2f > cameraY + GameConfig.WORLD_H + 14f) {
            triggerGameOver(DeathReason.FELL)
        }
    }

    private fun updateBirds(dt: Float) {
        val metersIntoStage = heightFloat % GameConfig.STAGE_METERS
        val inCalmStretch = stage > 1 && metersIntoStage < GameConfig.CALM_STRETCH_METERS
        val birdsAllowed = heightMeters >= 18

        if (birdsAllowed) {
            nextBirdSpawnTimer -= dt
            val maxConcurrent = when {
                inCalmStretch -> 1
                stage == 1 -> 1
                stage <= 3 -> 2
                else -> 3
            }
            if (nextBirdSpawnTimer <= 0f && birds.count { !it.squashed } < maxConcurrent) {
                spawnBird()
                val baseInterval = (5.4f - stage * 0.52f).coerceAtLeast(1.9f)
                nextBirdSpawnTimer = if (inCalmStretch) baseInterval * 1.45f else baseInterval + rng.nextFloat() * 1.6f
            }
        }

        for (b in birds) {
            if (b.squashed) {
                b.squashTimer += dt
                b.y += 95f * dt
                continue
            }
            b.wingPhase += dt * (if (b.isFast) 16f else 11f)
            if (b.warningTimer > 0f) {
                b.warningTimer -= dt
                // Keep bird just off-screen until warning finishes
                continue
            }
            b.x += b.vx * dt
            if (b.vx > 0 && b.x > GameConfig.WORLD_W + 24f) {
                b.y = cameraY + GameConfig.WORLD_H + 100f // mark for cull
                continue
            }
            if (b.vx < 0 && b.x < -24f) {
                b.y = cameraY + GameConfig.WORLD_H + 100f
                continue
            }

            // Collision with rabbit
            val dx = abs(playerX - b.x)
            val dy = abs(playerY - b.y)
            if (dx < 14f && dy < 13f) {
                // Generous stomp check: falling and feet are above bird's lower belly
                val playerFeetPrev = playerPrevBottom
                val isStomp = playerVy >= -15f && playerFeetPrev <= b.y + 4.5f
                if (isStomp) {
                    b.squashed = true
                    b.squashTimer = 0f
                    playerVy = GameConfig.STOMP_VEL
                    scaleX = 0.74f
                    scaleY = 1.32f
                    combo += 1
                    comboTimer = 4.2f
                    val pts = 50 * combo
                    bonusPoints += pts
                    triggerShake(0.16f, 3.2f)
                    spawnBurst(b.x, b.y, if (b.isFast) BirdFastWing else BirdWing, 12, speed = 110f)
                    spawnBurst(b.x, b.y, if (b.isFast) BirdFastPurple else BirdRed, 6, speed = 75f)
                    spawnBurst(b.x, b.y, BunnyWhite, 5, speed = 60f)
                    val label = if (combo > 1) "+$pts x$combo!" else "+$pts!"
                    addPopup(b.x, b.y - 10f, label, AccentPink)
                    audio?.playSquash()
                } else if (invulnTimer <= 0f) {
                    triggerGameOver(DeathReason.BIRD)
                    return
                }
            }
        }
    }

    private fun spawnBird() {
        val fromLeft = rng.nextBoolean()
        val isFast = stage >= 2 && rng.nextFloat() < (0.2f + stage * 0.1f).coerceAtMost(0.65f)
        val baseSpeed = (56f + stage * 11f).coerceAtMost(132f)
        val speed = if (isFast) baseSpeed * 1.32f else baseSpeed
        val y = cameraY + 62f + rng.nextFloat() * (GameConfig.WORLD_H * 0.48f)
        birds.add(
            Bird(
                x = if (fromLeft) -14f else GameConfig.WORLD_W + 14f,
                y = y,
                vx = if (fromLeft) speed else -speed,
                warningTimer = 1.05f,
                isFast = isFast
            )
        )
        audio?.playBirdWarning()
    }

    private fun spawnNextLedge() {
        val metersAtNewY = max(0f, (baseY - lastLedgeY) / GameConfig.PIXELS_PER_METER)
        val genStage = 1 + (metersAtNewY / GameConfig.STAGE_METERS).toInt()
        val stageLocalMeters = metersAtNewY % GameConfig.STAGE_METERS
        val calm = genStage > 1 && stageLocalMeters < GameConfig.CALM_STRETCH_METERS

        // Guaranteed reachable vertical gap strictly below MAX_JUMP_HEIGHT (~74.7)
        val minGap = (30f + genStage * 2.1f).coerceAtMost(44f)
        val maxGap = if (calm) {
            (46f + genStage * 1.2f).coerceAtMost(54f)
        } else {
            (48f + genStage * 2.6f).coerceAtMost(GameConfig.MAX_JUMP_HEIGHT * 0.78f)
        }
        val dy = minGap + rng.nextFloat() * (maxGap - minGap)
        val y = lastLedgeY - dy

        // Ledge width gently narrows at higher stages while remaining fair
        val minW = (44f - genStage * 2.2f).coerceAtLeast(32f)
        val maxW = (68f - genStage * 3.0f).coerceAtLeast(46f)
        val w = minW + rng.nextFloat() * (maxW - minW)

        // Pick ledge kind with calm stretches introducing new types smoothly
        val movingChance = when {
            genStage == 1 && metersAtNewY < 55f -> 0f
            calm -> 0.14f
            genStage == 1 -> 0.12f
            genStage == 2 -> 0.24f
            else -> (0.26f + genStage * 0.04f).coerceAtMost(0.46f)
        }
        val crumbleChance = when {
            genStage == 1 && metersAtNewY < 85f -> 0f
            lastCrumbleInRow >= 1 -> 0f // Never stack two crumbling ledges consecutively
            calm -> 0.10f
            genStage == 1 -> 0.08f
            genStage == 2 -> 0.18f
            else -> (0.20f + genStage * 0.03f).coerceAtMost(0.34f)
        }

        val roll = rng.nextFloat()
        val kind = when {
            roll < crumbleChance -> LedgeKind.CRUMBLE
            roll < crumbleChance + movingChance -> LedgeKind.MOVING
            else -> LedgeKind.GRASS
        }
        lastCrumbleInRow = if (kind == LedgeKind.CRUMBLE) lastCrumbleInRow + 1 else 0

        // Position x fairly across the screen (avoid clustering directly above last ledge only)
        val pad = 8f
        var x = pad + rng.nextFloat() * (GameConfig.WORLD_W - w - pad * 2f)
        if (abs((x + w / 2f) - lastLedgeX) < 28f && rng.nextFloat() < 0.7f) {
            x = (x + GameConfig.WORLD_W * 0.42f) % (GameConfig.WORLD_W - w - pad * 2f) + pad
        }

        val hasSpring = kind == LedgeKind.GRASS && rng.nextFloat() < 0.16f
        val moveSpeed = if (kind == LedgeKind.MOVING) {
            (28f + genStage * 9f + rng.nextFloat() * 14f).coerceAtMost(84f)
        } else 0f

        val ledge = Ledge(
            x = x,
            y = y,
            w = w,
            kind = kind,
            hasSpring = hasSpring,
            moveSpeed = moveSpeed,
            moveDir = if (rng.nextBoolean()) 1f else -1f,
            minX = 6f,
            maxX = GameConfig.WORLD_W - w - 6f
        )
        ledges.add(ledge)

        // Optional coin or carrot floating above ledge
        if (!hasSpring && rng.nextFloat() < 0.34f) {
            val pickupKind = if (rng.nextFloat() < 0.32f) PickupKind.CARROT else PickupKind.COIN
            pickups.add(
                Pickup(
                    x = x + w * 0.5f,
                    y = y - 18f - rng.nextFloat() * 8f,
                    kind = pickupKind,
                    phase = rng.nextFloat() * 6.28f
                )
            )
        }

        lastLedgeY = y
        lastLedgeX = x + w / 2f
    }

    private fun triggerGameOver(reason: DeathReason) {
        mode = GameMode.GAME_OVER
        deathReason = reason
        moveLeft = false
        moveRight = false
        triggerShake(0.24f, 4.5f)
        if (reason == DeathReason.BIRD) {
            spawnBurst(playerX, playerY, AccentRed, 14, speed = 100f)
        }
        audio?.playDefeat()
    }

    private fun updateParticlesAndPopups(dt: Float) {
        val pit = particles.iterator()
        while (pit.hasNext()) {
            val p = pit.next()
            p.life -= dt
            if (p.life <= 0f) {
                pit.remove()
                continue
            }
            p.vy += GameConfig.GRAVITY * 0.45f * p.gravityScale * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
        }
        val tit = popups.iterator()
        while (tit.hasNext()) {
            val t = tit.next()
            t.life -= dt
            if (t.life <= 0f) {
                tit.remove()
                continue
            }
            t.y -= 28f * dt
        }
    }

    private fun spawnDust(x: Float, y: Float, count: Int) {
        for (i in 0 until count) {
            val ang = (rng.nextFloat() - 0.5f) * 2f
            particles.add(
                Particle(
                    x = x + ang * 6f,
                    y = y - 1f,
                    vx = ang * (26f + rng.nextFloat() * 28f),
                    vy = -12f - rng.nextFloat() * 24f,
                    life = 0.25f + rng.nextFloat() * 0.12f,
                    maxLife = 0.37f,
                    size = 2.5f,
                    color = AccentMint,
                    gravityScale = 0.35f
                )
            )
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, speed: Float) {
        for (i in 0 until count) {
            val angle = rng.nextFloat() * 6.283f
            val mag = (0.35f + rng.nextFloat() * 0.75f) * speed
            val maxLife = 0.35f + rng.nextFloat() * 0.30f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * mag,
                    vy = kotlin.math.sin(angle) * mag - 25f,
                    life = maxLife,
                    maxLife = maxLife,
                    size = if (i % 3 == 0) 3.5f else 2.5f,
                    color = color,
                    gravityScale = 0.7f
                )
            )
        }
    }

    private fun addPopup(x: Float, y: Float, text: String, color: Color) {
        popups.add(
            FloatingText(
                x = x.coerceIn(28f, GameConfig.WORLD_W - 28f),
                y = y,
                text = text,
                life = 0.75f,
                maxLife = 0.75f,
                color = color
            )
        )
    }

    private fun triggerShake(duration: Float, intensity: Float) {
        shakeTimer = max(shakeTimer, duration)
        shakeIntensity = max(shakeIntensity, intensity)
    }

    private fun absWrapDist(a: Float, b: Float): Float {
        val raw = abs(a - b)
        return min(raw, GameConfig.WORLD_W - raw)
    }

    private fun checkWrapHorizontalOverlap(px: Float, halfW: Float, lx1: Float, lx2: Float): Boolean {
        val pMin = px - halfW
        val pMax = px + halfW
        if (pMax >= lx1 && pMin <= lx2) return true
        if (pMax + GameConfig.WORLD_W >= lx1 && pMin + GameConfig.WORLD_W <= lx2) return true
        if (pMax - GameConfig.WORLD_W >= lx1 && pMin - GameConfig.WORLD_W <= lx2) return true
        return false
    }

    fun snapshotHud(reviveSecondsLeft: Int, reviveProgress: Float): GameHudState = GameHudState(
        mode = mode,
        score = currentScore,
        bestScore = bestScore,
        heightMeters = heightMeters,
        stage = stage,
        combo = combo,
        isNewBest = isNewBest,
        isMuted = audio?.isMuted() ?: false,
        reviveUsed = reviveUsed,
        reviveSecondsLeft = reviveSecondsLeft,
        reviveProgress = reviveProgress,
        stageBannerText = stageBannerText,
        stageBannerSubtext = stageBannerSubtext,
        stageBannerAlpha = stageBannerAlpha,
        deathReason = deathReason
    )
}
