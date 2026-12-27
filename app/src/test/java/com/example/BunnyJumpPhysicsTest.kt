package com.example

import com.example.game.GameConfig
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.Ledge
import com.example.game.LedgeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BunnyJumpPhysicsTest {

    @Test
    fun edgeWrapBehavesIdenticallyInBothDirections() {
        val engine = GameEngine(audio = null, initialBestScore = 0)
        engine.startNewRun()
        engine.playerX = 1f
        engine.playerVx = -160f
        engine.moveLeft = true
        engine.update(0.05f)
        assertTrue("Expected wrap from left edge to right side, got ${engine.playerX}", engine.playerX > GameConfig.WORLD_W - 25f)

        engine.moveLeft = false
        engine.playerX = GameConfig.WORLD_W - 1f
        engine.playerVx = 160f
        engine.moveRight = true
        engine.update(0.05f)
        assertTrue("Expected wrap from right edge to left side, got ${engine.playerX}", engine.playerX < 25f)
    }

    @Test
    fun generatedLedgeGapsAreAlwaysReachable() {
        val engine = GameEngine(audio = null, initialBestScore = 0)
        engine.startNewRun()
        val sorted = engine.ledges.sortedByDescending { it.y }
        assertTrue(sorted.size >= 5)
        for (i in 0 until sorted.size - 1) {
            val gap = sorted[i].y - sorted[i + 1].y
            assertTrue(
                "Gap $gap exceeds max jump height ${GameConfig.MAX_JUMP_HEIGHT}",
                gap <= GameConfig.MAX_JUMP_HEIGHT * 0.82f
            )
        }
    }

    @Test
    fun rabbitBouncesAndNeverTunnelsThroughSolidLedge() {
        val engine = GameEngine(audio = null, initialBestScore = 0)
        engine.startNewRun()
        engine.ledges.clear()
        val ledge = Ledge(x = 80f, y = 240f, w = 80f, kind = LedgeKind.GRASS)
        engine.ledges.add(ledge)
        engine.playerX = 120f
        engine.playerY = 215f
        engine.playerVy = GameConfig.MAX_FALL_SPEED // extreme falling speed test
        engine.update(0.04f)
        assertTrue("Rabbit should bounce upward off ledge, vy=${engine.playerVy}", engine.playerVy < 0f)
        assertTrue("Rabbit should remain above ledge bottom, y=${engine.playerY}", engine.playerY < ledge.y)
    }

    @Test
    fun restartResetsScoreHeightAndComboCleanly() {
        val engine = GameEngine(audio = null, initialBestScore = 0)
        engine.startNewRun()
        repeat(60) { engine.update(0.016f) }
        engine.startNewRun()
        assertEquals(0, engine.heightMeters)
        assertEquals(0, engine.bonusPoints)
        assertEquals(1, engine.stage)
        assertEquals(0, engine.combo)
        assertEquals(GameMode.PLAYING, engine.mode)
        assertFalse(engine.reviveUsed)
    }

    @Test
    fun cancelReviveGrantsNothingAndCompleteReviveWorksOnce() {
        val engine = GameEngine(audio = null, initialBestScore = 0)
        engine.startNewRun()
        // Force fall off bottom
        engine.playerY = engine.cameraY + GameConfig.WORLD_H + 50f
        engine.update(0.02f)
        assertEquals(GameMode.GAME_OVER, engine.mode)

        engine.beginReviveAd()
        assertEquals(GameMode.REVIVE_AD, engine.mode)
        engine.cancelReviveAd()
        assertEquals(GameMode.GAME_OVER, engine.mode)
        assertFalse(engine.reviveUsed)

        engine.beginReviveAd()
        engine.completeRevive()
        assertEquals(GameMode.PLAYING, engine.mode)
        assertTrue(engine.reviveUsed)
        assertTrue(engine.invulnTimer > 1.5f)
    }
}
