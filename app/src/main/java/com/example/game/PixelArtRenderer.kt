package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.AccentYellowShadow
import com.example.ui.theme.BirdBeak
import com.example.ui.theme.BirdFastPurple
import com.example.ui.theme.BirdFastWing
import com.example.ui.theme.BirdRed
import com.example.ui.theme.BirdWing
import com.example.ui.theme.BunnyCream
import com.example.ui.theme.BunnyEarPink
import com.example.ui.theme.BunnyOutline
import com.example.ui.theme.BunnyWhite
import com.example.ui.theme.CrumbleLedgeBody
import com.example.ui.theme.CrumbleLedgeTop
import com.example.ui.theme.DirtDark
import com.example.ui.theme.DirtMain
import com.example.ui.theme.GrassDark
import com.example.ui.theme.GrassHighlight
import com.example.ui.theme.GrassMain
import com.example.ui.theme.MovingLedgeBody
import com.example.ui.theme.MovingLedgeTop
import com.example.ui.theme.SpringCap
import com.example.ui.theme.SpringMetal
import com.example.ui.theme.SunCore
import com.example.ui.theme.SunGlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class PixelArtRenderer(
    private val pixelTypeface: Typeface? = null
) {
    private val textPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        typeface = pixelTypeface ?: Typeface.MONOSPACE
    }
    private val outlinePaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        color = android.graphics.Color.rgb(16, 23, 42)
        typeface = pixelTypeface ?: Typeface.MONOSPACE
    }

    fun DrawScope.render(engine: GameEngine) {
        val sx = size.width / GameConfig.WORLD_W
        val sy = size.height / GameConfig.WORLD_H
        val unit = minOf(sx, sy)

        // Subtle screen shake
        val shakeX = if (engine.shakeTimer > 0f) {
            sin(engine.worldTime * 85f) * engine.shakeIntensity * (engine.shakeTimer / 0.24f).coerceAtMost(1f)
        } else 0f
        val shakeY = if (engine.shakeTimer > 0f) {
            cos(engine.worldTime * 95f) * engine.shakeIntensity * 0.7f * (engine.shakeTimer / 0.24f).coerceAtMost(1f)
        } else 0f

        val sky = computeSkyPalette(engine.heightMeters.toFloat())

        // 1. Dynamic sky gradient (Mint -> Day Blue -> Dusk -> Deep Night Blue)
        drawRect(
            brush = Brush.verticalGradient(listOf(sky.top, sky.bottom)),
            size = size
        )

        // 2. Twinkling pixel stars high up
        if (sky.starAlpha > 0.02f) {
            for (star in engine.stars) {
                val tw = 0.5f + 0.5f * sin(engine.worldTime * 3.2f + star.phase)
                val alpha = (sky.starAlpha * (0.35f + 0.65f * tw)).coerceIn(0f, 1f)
                drawRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(star.x * sx, star.y * sy),
                    size = Size(star.size * unit, star.size * unit)
                )
            }
        }

        // 3. Warm glowing sun disc behind the title (and gently sinking during climb)
        if (sky.sunAlpha > 0.02f) {
            val sunY = if (engine.mode == GameMode.TITLE) 96f else 82f + (engine.heightMeters * 0.45f)
            val sunCenter = Offset(GameConfig.WORLD_W * 0.5f * sx, sunY * sy)
            drawCircle(
                color = SunGlow.copy(alpha = 0.16f * sky.sunAlpha),
                radius = 68f * unit,
                center = sunCenter
            )
            drawCircle(
                color = SunGlow.copy(alpha = 0.30f * sky.sunAlpha),
                radius = 50f * unit,
                center = sunCenter
            )
            // Stepped pixel-style sun disc
            drawCircle(
                color = SunCore.copy(alpha = 0.92f * sky.sunAlpha),
                radius = 36f * unit,
                center = sunCenter
            )
            drawCircle(
                color = SunGlow.copy(alpha = 0.25f * sky.sunAlpha),
                radius = 36f * unit,
                center = sunCenter,
                style = Stroke(width = 3f * unit)
            )
        }

        // 4. Soft white chunky pixel clouds
        for (c in engine.clouds) {
            val parallaxY = ((c.y - engine.cameraY * 0.18f) % GameConfig.WORLD_H + GameConfig.WORLD_H) % GameConfig.WORLD_H
            drawPixelCloud(c.x * sx, parallaxY * sy, c.w * sx, c.h * sy, c.alpha * (1f - sky.starAlpha * 0.45f))
        }

        // 5. Distant subtle mint/blue pixel hills at bottom when near start
        val hillOffset = engine.cameraY * 0.28f
        if (hillOffset > -180f) {
            val hy = (368f - hillOffset) * sy
            val hillColor = Color(0xFF66C9A9).copy(alpha = 0.42f)
            drawRect(hillColor, Offset(0f, hy - 14f * sy), Size(54f * sx, 60f * sy))
            drawRect(hillColor, Offset(44f * sx, hy - 28f * sy), Size(68f * sx, 74f * sy))
            drawRect(hillColor, Offset(112f * sx, hy - 18f * sy), Size(62f * sx, 64f * sy))
            drawRect(hillColor, Offset(174f * sx, hy - 32f * sy), Size(72f * sx, 78f * sy))
        }

        translate(left = shakeX * sx, top = shakeY * sy) {
            // 6. Ledges
            for (l in engine.ledges) {
                val screenY = l.y - engine.cameraY + l.bounceDip
                if (l.crumbled || screenY < -28f || screenY > GameConfig.WORLD_H + 28f) continue
                val wobbleX = if (l.crumbling) sin(engine.worldTime * 75f) * 2.2f else 0f
                drawLedge(l, (l.x + wobbleX) * sx, screenY * sy, l.w * sx, GameConfig.LEDGE_H * sy, unit)
            }

            // 7. Pickups (coins & carrots)
            for (p in engine.pickups) {
                if (p.collected) continue
                val bob = sin(p.phase) * 3.2f
                val screenY = p.y - engine.cameraY + bob
                if (screenY < -24f || screenY > GameConfig.WORLD_H + 24f) continue
                if (p.kind == PickupKind.COIN) {
                    drawCoin(p.x * sx, screenY * sy, unit, p.phase)
                } else {
                    drawCarrot(p.x * sx, screenY * sy, unit, p.phase)
                }
            }

            // 8. Birds & telegraph warnings
            for (b in engine.birds) {
                val screenY = b.y - engine.cameraY
                if (screenY < -30f || screenY > GameConfig.WORLD_H + 30f) continue
                if (b.warningTimer > 0f && !b.squashed) {
                    drawBirdWarning(b, screenY * sy, sx, sy, unit, engine.worldTime)
                } else {
                    drawBird(b, b.x * sx, screenY * sy, unit)
                }
            }

            // 9. Particles (feathers, crumbs, sparkles, dust)
            for (pt in engine.particles) {
                val screenY = pt.y - engine.cameraY
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val s = pt.size * unit * (0.55f + 0.45f * alpha)
                drawRect(
                    color = pt.color.copy(alpha = alpha),
                    topLeft = Offset(pt.x * sx - s * 0.5f, screenY * sy - s * 0.5f),
                    size = Size(s, s)
                )
            }

            // 10. Rabbit (brightest element on screen!) + seamless edge-wrap ghost copy
            val playerScreenY = engine.playerY - engine.cameraY
            val flicker = engine.invulnTimer > 0f && ((engine.worldTime * 18f).toInt() % 2 == 0)
            if (!flicker) {
                drawBunny(engine, engine.playerX * sx, playerScreenY * sy, unit)
                if (engine.playerX < 20f) {
                    drawBunny(engine, (engine.playerX + GameConfig.WORLD_W) * sx, playerScreenY * sy, unit)
                } else if (engine.playerX > GameConfig.WORLD_W - 20f) {
                    drawBunny(engine, (engine.playerX - GameConfig.WORLD_W) * sx, playerScreenY * sy, unit)
                }
            }

            // 11. Floating popups
            for (pop in engine.popups) {
                val screenY = pop.y - engine.cameraY
                val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val fontPx = 9.5f * unit
                outlinePaint.textSize = fontPx
                outlinePaint.strokeWidth = 2.6f * unit
                outlinePaint.alpha = (alpha * 255).toInt()
                textPaint.textSize = fontPx
                textPaint.color = android.graphics.Color.argb(
                    (alpha * 255).toInt(),
                    (pop.color.red * 255).toInt(),
                    (pop.color.green * 255).toInt(),
                    (pop.color.blue * 255).toInt()
                )
                drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x * sx, screenY * sy, outlinePaint)
                drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x * sx, screenY * sy, textPaint)
            }
        }
    }

    private fun DrawScope.drawPixelCloud(x: Float, y: Float, w: Float, h: Float, alpha: Float) {
        val col = Color.White.copy(alpha = alpha.coerceIn(0f, 1f))
        val shade = Color(0xFFE4F4FF).copy(alpha = (alpha * 0.65f).coerceIn(0f, 1f))
        drawRect(col, Offset(x, y), Size(w, h * 0.68f))
        drawRect(col, Offset(x + w * 0.16f, y - h * 0.42f), Size(w * 0.42f, h * 0.55f))
        drawRect(col, Offset(x + w * 0.48f, y - h * 0.28f), Size(w * 0.34f, h * 0.42f))
        drawRect(shade, Offset(x + w * 0.06f, y + h * 0.52f), Size(w * 0.88f, h * 0.24f))
    }

    private fun DrawScope.drawLedge(
        l: Ledge,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        u: Float
    ) {
        val outline = 1.15f * u
        when (l.kind) {
            LedgeKind.GRASS -> {
                // Dark pixel outline shell
                drawRect(BunnyOutline, Offset(x - outline, y - outline), Size(w + outline * 2f, h + 3f * u + outline * 2f))
                // Dirt body
                drawRect(DirtMain, Offset(x, y + h * 0.42f), Size(w, h * 0.85f))
                drawRect(DirtDark, Offset(x, y + h * 0.92f), Size(w, h * 0.36f))
                // Little pebbles
                val pebbleStep = 10f * u
                var px = x + 4f * u
                while (px < x + w - 5f * u) {
                    drawRect(DirtDark, Offset(px, y + h * 0.62f), Size(2.2f * u, 2f * u))
                    px += pebbleStep
                }
                // Bright grass cap
                drawRect(GrassMain, Offset(x, y), Size(w, h * 0.52f))
                drawRect(GrassHighlight, Offset(x + 1f * u, y), Size(w - 2f * u, h * 0.25f))
                // Scalloped hanging blades
                var gx = x + 2f * u
                while (gx < x + w - 4f * u) {
                    drawRect(GrassDark, Offset(gx, y + h * 0.45f), Size(2.8f * u, 2.2f * u))
                    gx += 6.5f * u
                }
            }
            LedgeKind.MOVING -> {
                drawRect(BunnyOutline, Offset(x - outline, y - outline), Size(w + outline * 2f, h + 2.5f * u + outline * 2f))
                drawRect(MovingLedgeBody, Offset(x, y + h * 0.35f), Size(w, h * 0.9f))
                drawRect(MovingLedgeTop, Offset(x, y), Size(w, h * 0.45f))
                // Animated slider pips
                val pipX = x + 4f * u
                val pipStep = 8f * u
                var i = 0
                var cx = pipX
                while (cx < x + w - 5f * u) {
                    val lit = ((l.x.toInt() / 6 + i) % 3 == 0)
                    drawRect(if (lit) AccentYellow else Color(0xFF90E0EF), Offset(cx, y + h * 0.62f), Size(3f * u, 2.2f * u))
                    cx += pipStep
                    i++
                }
            }
            LedgeKind.CRUMBLE -> {
                val crackColor = Color(0xFF4A2E1A)
                drawRect(BunnyOutline, Offset(x - outline, y - outline), Size(w + outline * 2f, h + 2.5f * u + outline * 2f))
                drawRect(CrumbleLedgeBody, Offset(x, y + h * 0.3f), Size(w, h * 0.95f))
                drawRect(CrumbleLedgeTop, Offset(x, y), Size(w, h * 0.40f))
                // Cracked vertical zig-zags
                drawRect(crackColor, Offset(x + w * 0.28f, y + 1f * u), Size(1.6f * u, h * 0.95f))
                drawRect(crackColor, Offset(x + w * 0.64f, y + 1f * u), Size(1.6f * u, h * 0.95f))
                drawRect(crackColor, Offset(x + w * 0.44f, y + 3f * u), Size(4.2f * u, 1.5f * u))
            }
        }

        // Optional attached spring
        if (l.hasSpring) {
            val springW = 14f * u
            val springH = (8.5f - l.springCompress * 4.5f) * u
            val sx = x + w * 0.5f - springW * 0.5f
            val sy = y - springH
            // Coils
            drawRect(BunnyOutline, Offset(sx + 2f * u, sy + 2.5f * u), Size(springW - 4f * u, springH - 2f * u))
            drawRect(SpringMetal, Offset(sx + 3f * u, sy + 3f * u), Size(springW - 6f * u, 1.6f * u))
            drawRect(SpringMetal, Offset(sx + 3f * u, sy + springH - 2.6f * u), Size(springW - 6f * u, 1.6f * u))
            // Red bouncy cap
            drawRect(BunnyOutline, Offset(sx - 1f * u, sy - 1f * u), Size(springW + 2f * u, 4.5f * u))
            drawRect(SpringCap, Offset(sx, sy), Size(springW, 3.0f * u))
            drawRect(Color(0xFFFFA5B8), Offset(sx + 1.5f * u, sy + 0.5f * u), Size(springW - 3f * u, 1.0f * u))
        }
    }

    private fun DrawScope.drawCoin(cx: Float, cy: Float, u: Float, phase: Float) {
        val spinW = (0.45f + 0.55f * abs(cos(phase * 1.4f))).coerceAtLeast(0.32f)
        val w = 11f * u * spinW
        val h = 11f * u
        drawRect(BunnyOutline, Offset(cx - w / 2f - u, cy - h / 2f - u), Size(w + u * 2f, h + u * 2f))
        drawRect(AccentYellowShadow, Offset(cx - w / 2f, cy - h / 2f), Size(w, h))
        drawRect(AccentYellow, Offset(cx - w / 2f + u * 0.8f, cy - h / 2f + u * 0.8f), Size((w - u * 1.6f).coerceAtLeast(u), h - u * 1.6f))
        if (spinW > 0.6f) {
            drawRect(Color(0xFFFFF8D6), Offset(cx - u * 0.8f, cy - h * 0.25f), Size(1.8f * u, 4.5f * u))
        }
    }

    private fun DrawScope.drawCarrot(cx: Float, cy: Float, u: Float, phase: Float) {
        val tilt = sin(phase) * 0.8f * u
        // Leafy green top
        drawRect(BunnyOutline, Offset(cx - 4f * u + tilt, cy - 8.5f * u), Size(8f * u, 4.5f * u))
        drawRect(AccentGreen, Offset(cx - 3f * u + tilt, cy - 7.5f * u), Size(2.5f * u, 3f * u))
        drawRect(GrassHighlight, Offset(cx + 0.5f * u + tilt, cy - 7.5f * u), Size(2.5f * u, 3f * u))
        // Orange chunky carrot body
        drawRect(BunnyOutline, Offset(cx - 4.5f * u, cy - 4.5f * u), Size(9f * u, 7f * u))
        drawRect(BunnyOutline, Offset(cx - 3f * u, cy + 2f * u), Size(6f * u, 4.5f * u))
        drawRect(BunnyOutline, Offset(cx - 1.5f * u, cy + 6f * u), Size(3f * u, 2.8f * u))
        drawRect(AccentOrange, Offset(cx - 3.5f * u, cy - 3.5f * u), Size(7f * u, 5.5f * u))
        drawRect(AccentOrange, Offset(cx - 2f * u, cy + 1.5f * u), Size(4f * u, 3.8f * u))
        drawRect(AccentOrange, Offset(cx - 0.8f * u, cy + 5f * u), Size(1.6f * u, 2.2f * u))
        // Shine pixel
        drawRect(Color(0xFFFFCF86), Offset(cx - 2.2f * u, cy - 2.2f * u), Size(1.8f * u, 3.5f * u))
    }

    private fun DrawScope.drawBirdWarning(
        b: Bird,
        screenY: Float,
        sx: Float,
        sy: Float,
        u: Float,
        worldTime: Float
    ) {
        val fromLeft = b.vx > 0f
        val flash = (sin(worldTime * 28f) > -0.25f)
        if (!flash) return
        val edgeX = if (fromLeft) 13f * sx else (GameConfig.WORLD_W - 13f) * sx
        val bg = if (b.isFast) BirdFastPurple else AccentRed

        // Warning pill badge
        drawRoundRect(
            color = BunnyOutline,
            topLeft = Offset(edgeX - 10f * u, screenY - 9f * u),
            size = Size(20f * u, 18f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
        drawRoundRect(
            color = bg,
            topLeft = Offset(edgeX - 8.5f * u, screenY - 7.5f * u),
            size = Size(17f * u, 15f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u)
        )
        // Little exclamation bar inside
        drawRect(Color.White, Offset(edgeX - 1.3f * u, screenY - 4.8f * u), Size(2.6f * u, 5.5f * u))
        drawRect(AccentYellow, Offset(edgeX - 1.3f * u, screenY + 2f * u), Size(2.6f * u, 2.6f * u))

        // Direction arrow chevron pointing into screen
        val dir = if (fromLeft) 1f else -1f
        val ax = edgeX + dir * 13f * u
        val path = Path().apply {
            moveTo(ax, screenY - 5f * u)
            lineTo(ax + dir * 6f * u, screenY)
            lineTo(ax, screenY + 5f * u)
            close()
        }
        drawPath(path, AccentYellow)
    }

    private fun DrawScope.drawBird(b: Bird, cx: Float, cy: Float, u: Float) {
        val dir = if (b.vx >= 0f) 1f else -1f
        val bodyCol = if (b.isFast) BirdFastPurple else BirdRed
        val wingCol = if (b.isFast) BirdFastWing else BirdWing
        val flapOffset = if (b.squashed) 0f else sin(b.wingPhase) * 4.5f * u
        val syScale = if (b.squashed) 0.42f else 1f
        val bh = 12f * u * syScale
        val bw = 18f * u

        // Outline body
        drawRect(BunnyOutline, Offset(cx - bw / 2f - u, cy - bh / 2f - u), Size(bw + 2f * u, bh + 2f * u))
        drawRect(bodyCol, Offset(cx - bw / 2f, cy - bh / 2f), Size(bw, bh))
        // Belly highlight
        drawRect(Color.White.copy(alpha = 0.25f), Offset(cx - bw * 0.35f, cy + bh * 0.08f), Size(bw * 0.65f, bh * 0.32f))
        // Flapping wing
        drawRect(BunnyOutline, Offset(cx - 5f * u, cy - 3f * u + flapOffset - u), Size(9f * u, 5.5f * u * syScale + 2f * u))
        drawRect(wingCol, Offset(cx - 4f * u, cy - 2f * u + flapOffset), Size(7f * u, 4f * u * syScale))
        // Beak
        val beakX = if (dir > 0f) cx + bw / 2f else cx - bw / 2f - 5f * u
        drawRect(BunnyOutline, Offset(beakX - 0.5f * u, cy - 2.5f * u), Size(6f * u, 5f * u * syScale))
        drawRect(BirdBeak, Offset(beakX, cy - 1.5f * u), Size(4.8f * u, 3.2f * u * syScale))
        // Eye
        val eyeX = if (dir > 0f) cx + 3.5f * u else cx - 6f * u
        drawRect(Color.White, Offset(eyeX, cy - 3.6f * u * syScale), Size(3.4f * u, 3.4f * u * syScale))
        drawRect(BunnyOutline, Offset(eyeX + (if (dir > 0f) 1.4f * u else 0.4f * u), cy - 2.8f * u * syScale), Size(1.8f * u, 1.8f * u * syScale))
        // Angry eyebrow
        if (!b.squashed) {
            drawRect(BunnyOutline, Offset(eyeX - 0.5f * u, cy - 4.6f * u), Size(4.5f * u, 1.5f * u))
        }
    }

    private fun DrawScope.drawBunny(engine: GameEngine, cx: Float, cy: Float, u: Float) {
        val sx = engine.scaleX
        val sy = engine.scaleY
        val dir = if (engine.facingRight) 1f else -1f
        val earBob = engine.earBounce * u

        // Subtle bright halo so rabbit is ALWAYS the brightest hero element on screen
        drawCircle(
            color = Color.White.copy(alpha = 0.20f),
            radius = 17f * u,
            center = Offset(cx, cy)
        )

        // Revive shield bubble
        if (engine.invulnTimer > 0f) {
            drawCircle(
                color = AccentMint.copy(alpha = 0.30f),
                radius = 17.5f * u,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = AccentMint.copy(alpha = 0.85f),
                radius = 17.5f * u,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f * u)
            )
        }

        // Anchor squash/stretch from the rabbit's feet so landings glue crisply onto ledges!
        val footY = cy + (GameConfig.PLAYER_H * 0.5f) * u
        fun px(ox: Float): Float = cx + ox * u * sx
        fun py(oy: Float): Float = footY + oy * u * sy
        fun sz(w: Float, h: Float): Size = Size(w * u * sx, h * u * sy)

        // Fluffy tail behind
        val tailX = if (dir > 0f) -9.5f else 5.5f
        drawRect(BunnyOutline, Offset(px(tailX - 1f), py(-9.5f)), sz(6f, 6f))
        drawRect(BunnyWhite, Offset(px(tailX), py(-8.5f)), sz(4f, 4f))

        // Tall bouncy ears (outer dark outline -> bright white -> pink inner)
        val leftEarX = -6.2f
        val rightEarX = 1.4f
        drawRect(BunnyOutline, Offset(px(leftEarX - 0.8f), py(-29f) + earBob), sz(5.6f, 12.5f))
        drawRect(BunnyOutline, Offset(px(rightEarX - 0.8f), py(-29.5f) + earBob * 0.75f), sz(5.6f, 13f))
        drawRect(BunnyWhite, Offset(px(leftEarX), py(-28f) + earBob), sz(4f, 10.5f))
        drawRect(BunnyWhite, Offset(px(rightEarX), py(-28.5f) + earBob * 0.75f), sz(4f, 11f))
        drawRect(BunnyEarPink, Offset(px(leftEarX + 1.1f), py(-26.2f) + earBob), sz(1.9f, 7f))
        drawRect(BunnyEarPink, Offset(px(rightEarX + 1.1f), py(-26.6f) + earBob * 0.75f), sz(1.9f, 7.2f))

        // Body + Head chunky pixel block
        drawRect(BunnyOutline, Offset(px(-8.2f), py(-19f)), sz(16.4f, 17f))
        drawRect(BunnyWhite, Offset(px(-7.2f), py(-18f)), sz(14.4f, 15f))
        // Subtle cream belly shadow for depth
        drawRect(BunnyCream, Offset(px(-6.2f), py(-7f)), sz(12.4f, 4f))

        // Feet (tuck when rising fast, drop ready to land when falling)
        val footDrop = if (engine.playerVy > 30f) 1.5f else 0f
        drawRect(BunnyOutline, Offset(px(-6.8f), py(-3f + footDrop)), sz(5.4f, 3.8f))
        drawRect(BunnyOutline, Offset(px(1.4f), py(-3f + footDrop)), sz(5.4f, 3.8f))
        drawRect(BunnyWhite, Offset(px(-5.8f), py(-2.2f + footDrop)), sz(3.4f, 2.2f))
        drawRect(BunnyWhite, Offset(px(2.4f), py(-2.2f + footDrop)), sz(3.4f, 2.2f))

        // Cute face shifted slightly toward facing direction
        val faceShift = dir * 1.4f
        val blinking = engine.blinkTimer > 3.68f
        if (blinking) {
            drawRect(BunnyOutline, Offset(px(-4.4f + faceShift), py(-13.2f)), sz(2.8f, 1.1f))
            drawRect(BunnyOutline, Offset(px(1.6f + faceShift), py(-13.2f)), sz(2.8f, 1.1f))
        } else {
            // Expressive dark eyes with bright catchlight
            drawRect(BunnyOutline, Offset(px(-4.2f + faceShift), py(-14.6f)), sz(2.6f, 3.2f))
            drawRect(BunnyOutline, Offset(px(1.6f + faceShift), py(-14.6f)), sz(2.6f, 3.2f))
            drawRect(Color.White, Offset(px(-3.8f + faceShift), py(-14.2f)), sz(1.1f, 1.1f))
            drawRect(Color.White, Offset(px(2.0f + faceShift), py(-14.2f)), sz(1.1f, 1.1f))
        }
        // Rosy cheeks
        drawRect(BunnyEarPink, Offset(px(-6.0f + faceShift), py(-10.8f)), sz(2.2f, 1.5f))
        drawRect(BunnyEarPink, Offset(px(3.8f + faceShift), py(-10.8f)), sz(2.2f, 1.5f))
        // Tiny pink nose
        drawRect(BunnyEarPink, Offset(px(-0.9f + faceShift), py(-11.2f)), sz(1.8f, 1.4f))
    }
}

/**
 * Small crisp pixel rabbit icon used inside the "BUNNY JUMP" info badge.
 */
fun DrawScope.drawMiniBunnyBadge() {
    val u = minOf(size.width, size.height) / 20f
    val cx = size.width / 2f
    val cy = size.height / 2f + 2f * u
    drawRect(BunnyOutline, Offset(cx - 5.5f * u, cy - 9f * u), Size(4f * u, 7f * u))
    drawRect(BunnyOutline, Offset(cx + 1.5f * u, cy - 9f * u), Size(4f * u, 7f * u))
    drawRect(BunnyWhite, Offset(cx - 4.7f * u, cy - 8.2f * u), Size(2.4f * u, 5.4f * u))
    drawRect(BunnyWhite, Offset(cx + 2.3f * u, cy - 8.2f * u), Size(2.4f * u, 5.4f * u))
    drawRect(BunnyEarPink, Offset(cx - 4.1f * u, cy - 7.3f * u), Size(1.2f * u, 3.6f * u))
    drawRect(BunnyEarPink, Offset(cx + 2.9f * u, cy - 7.3f * u), Size(1.2f * u, 3.6f * u))

    drawRect(BunnyOutline, Offset(cx - 6.5f * u, cy - 3f * u), Size(13f * u, 9.5f * u))
    drawRect(BunnyWhite, Offset(cx - 5.5f * u, cy - 2f * u), Size(11f * u, 7.5f * u))
    drawRect(BunnyOutline, Offset(cx - 3.2f * u, cy + 0.3f * u), Size(1.8f * u, 2.2f * u))
    drawRect(BunnyOutline, Offset(cx + 1.4f * u, cy + 0.3f * u), Size(1.8f * u, 2.2f * u))
    drawRect(BunnyEarPink, Offset(cx - 0.8f * u, cy + 2.5f * u), Size(1.6f * u, 1.3f * u))
}
