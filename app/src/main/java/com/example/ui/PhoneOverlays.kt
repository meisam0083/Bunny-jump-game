package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.DeathReason
import com.example.game.GameHudState
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.AccentYellowShadow
import com.example.ui.theme.BunnyOutline
import com.example.ui.theme.CardSurfaceBorder
import com.example.ui.theme.CardSurfaceDark
import com.example.ui.theme.PressStartFont
import com.example.ui.theme.SilkscreenFont
import com.example.ui.theme.TextDarkInk
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TitleOverlay(
    bestScore: Int,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onStart)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("title_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bestScore > 0) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(BunnyOutline.copy(alpha = 0.80f))
                        .border(1.5.dp, AccentYellow, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "BEST $bestScore",
                        fontFamily = SilkscreenFont,
                        fontSize = 10.sp,
                        color = AccentYellow
                    )
                }
            } else {
                Spacer(Modifier.height(18.dp))
            }

            Spacer(Modifier.height(14.dp))

            // Bold pixel title with heavy drop shadow sitting in front of the glowing sun disc
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.title_display),
                    fontFamily = PressStartFont,
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    textAlign = TextAlign.Center,
                    color = BunnyOutline,
                    modifier = Modifier.offset(x = 4.dp, y = 4.dp)
                )
                Text(
                    text = stringResource(R.string.title_display),
                    fontFamily = PressStartFont,
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BunnyOutline.copy(alpha = 0.62f))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.title_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.weight(1f))

            // Wide chunky yellow Start Game button
            ChunkyArcadeButton(
                label = stringResource(R.string.start_game),
                bgColor = AccentYellow,
                lipColor = AccentYellowShadow,
                contentColor = TextDarkInk,
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_game_button")
            )

            Spacer(Modifier.height(7.dp))

            Text(
                text = stringResource(R.string.tap_to_start),
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = Color.White,
                modifier = Modifier
                    .background(BunnyOutline.copy(alpha = 0.52f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Compact control cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniControlCard("TOUCH", "Hold L / R", AccentYellow, Modifier.weight(1f))
                MiniControlCard("KEYS", "← / →  A / D", AccentBlue, Modifier.weight(1f))
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.title_footer),
                fontFamily = SilkscreenFont,
                fontSize = 8.sp,
                color = AccentMint,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(BunnyOutline.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MiniControlCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(BunnyOutline.copy(alpha = 0.80f))
            .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
            .padding(vertical = 5.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontFamily = SilkscreenFont,
            fontSize = 8.sp,
            color = accent
        )
        Text(
            text = value,
            fontFamily = SilkscreenFont,
            fontSize = 8.5.sp,
            color = TextPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun PlayingHudOverlay(
    hud: GameHudState,
    onPause: () -> Unit,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        // Top-left score / best / height stack
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            HudPill(
                label = "SCORE",
                value = hud.score.toString(),
                valueColor = Color.White,
                borderColor = AccentYellow.copy(alpha = 0.85f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HudMiniPill("BEST ${hud.bestScore}", if (hud.isNewBest) AccentYellow else AccentMint)
                HudMiniPill("${hud.heightMeters}m", AccentBlue)
            }
            if (hud.combo > 1) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(AccentPink)
                        .border(1.5.dp, BunnyOutline, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "COMBO x${hud.combo}",
                        fontFamily = SilkscreenFont,
                        fontSize = 8.5.sp,
                        color = TextDarkInk
                    )
                }
            }
        }

        // Top-right corner buttons (48dp touch targets kept sleek visually)
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CornerIconButton(
                onClick = onPause,
                contentDescription = stringResource(R.string.cd_pause),
                testTag = "hud_pause_button"
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            CornerIconButton(
                onClick = onToggleMute,
                contentDescription = stringResource(if (hud.isMuted) R.string.cd_sound_off else R.string.cd_sound_on),
                testTag = "hud_sound_button"
            ) {
                Icon(
                    imageVector = if (hud.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = if (hud.isMuted) AccentRed else AccentGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            CornerIconButton(
                onClick = onRestart,
                contentDescription = stringResource(R.string.cd_restart),
                testTag = "hud_restart_button"
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = AccentYellow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Stage announcement banner every 120m
        if (hud.stageBannerText != null && hud.stageBannerAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
                    .alpha(hud.stageBannerAlpha)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BunnyOutline.copy(alpha = 0.90f))
                    .border(2.dp, AccentYellow, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = hud.stageBannerText,
                        fontFamily = PressStartFont,
                        fontSize = 14.sp,
                        color = AccentYellow
                    )
                    if (!hud.stageBannerSubtext.isNullOrBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = hud.stageBannerSubtext,
                            fontFamily = SilkscreenFont,
                            fontSize = 8.5.sp,
                            color = AccentMint,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPill(
    label: String,
    value: String,
    valueColor: Color,
    borderColor: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(BunnyOutline.copy(alpha = 0.80f))
            .border(1.5.dp, borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            fontFamily = SilkscreenFont,
            fontSize = 8.sp,
            color = TextSecondary
        )
        Text(
            text = value,
            fontFamily = PressStartFont,
            fontSize = 12.sp,
            color = valueColor
        )
    }
}

@Composable
private fun HudMiniPill(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(BunnyOutline.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontFamily = SilkscreenFont,
            fontSize = 8.sp,
            color = accent
        )
    }
}

@Composable
private fun CornerIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClickLabel = contentDescription, onClick = onClick)
            .padding(2.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(BunnyOutline.copy(alpha = 0.82f))
                .border(1.dp, CardSurfaceBorder, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
fun PausedOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BunnyOutline.copy(alpha = 0.68f))
            .testTag("paused_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardSurfaceDark)
                .border(2.dp, AccentBlue, RoundedCornerShape(12.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.paused_title),
                fontFamily = PressStartFont,
                fontSize = 18.sp,
                color = AccentYellow
            )
            ChunkyArcadeButton(
                label = stringResource(R.string.resume),
                bgColor = AccentGreen,
                lipColor = Color(0xFF28963B),
                contentColor = TextDarkInk,
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resume_button")
            )
            ChunkyArcadeButton(
                label = stringResource(R.string.restart),
                bgColor = AccentYellow,
                lipColor = AccentYellowShadow,
                contentColor = TextDarkInk,
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pause_restart_button")
            )
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: GameHudState,
    onPlayAgain: () -> Unit,
    onRevive: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BunnyOutline.copy(alpha = 0.72f))
            .testTag("game_over_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardSurfaceDark)
                .border(2.dp, if (hud.isNewBest) AccentYellow else AccentRed, RoundedCornerShape(12.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.game_over_title),
                fontFamily = PressStartFont,
                fontSize = 16.sp,
                color = AccentRed,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (hud.deathReason == DeathReason.BIRD) "Bonked by a bird!" else "Missed a ledge!",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Animated new best badge
            AnimatedVisibility(
                visible = hud.isNewBest,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AccentYellow)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = TextDarkInk,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.new_best_badge),
                        fontFamily = SilkscreenFont,
                        fontSize = 10.sp,
                        color = TextDarkInk
                    )
                }
            }

            // Stats card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(BunnyOutline)
                    .border(1.dp, CardSurfaceBorder, RoundedCornerShape(8.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatCell("SCORE", "${hud.score}", Color.White)
                StatCell("HEIGHT", "${hud.heightMeters}m", AccentBlue)
                StatCell("BEST", "${hud.bestScore}", AccentYellow)
            }

            Text(
                text = if (hud.isNewBest) {
                    "New high score saved!"
                } else {
                    "Best record: ${hud.bestScore}  •  Stage ${hud.stage}"
                },
                fontFamily = SilkscreenFont,
                fontSize = 8.5.sp,
                color = if (hud.isNewBest) AccentYellow else TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(2.dp))

            ChunkyArcadeButton(
                label = stringResource(R.string.play_again),
                bgColor = AccentYellow,
                lipColor = AccentYellowShadow,
                contentColor = TextDarkInk,
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_again_button")
            )

            ChunkyArcadeButton(
                label = if (hud.reviveUsed) stringResource(R.string.revive_used) else stringResource(R.string.revive),
                bgColor = if (hud.reviveUsed) Color(0xFF283552) else AccentGreen,
                lipColor = if (hud.reviveUsed) Color(0xFF1A2238) else Color(0xFF28963B),
                contentColor = if (hud.reviveUsed) TextSecondary else TextDarkInk,
                enabled = !hud.reviveUsed,
                leadingIcon = if (!hud.reviveUsed) {
                    {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = TextDarkInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                onClick = onRevive,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revive_button")
            )
        }
    }
}

@Composable
fun ReviveAdOverlay(
    hud: GameHudState,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xF0080C16))
            .testTag("revive_ad_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardSurfaceDark)
                .border(2.dp, AccentGreen, RoundedCornerShape(12.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = AccentGreen,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = stringResource(R.string.revive_ad_title),
                fontFamily = PressStartFont,
                fontSize = 12.sp,
                color = AccentGreen,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.revive_ad_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BunnyOutline)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${hud.reviveSecondsLeft}s",
                    fontFamily = PressStartFont,
                    fontSize = 20.sp,
                    color = AccentYellow
                )
            }
            LinearProgressIndicator(
                progress = { hud.reviveProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = AccentGreen,
                trackColor = BunnyOutline
            )
            ChunkyArcadeButton(
                label = stringResource(R.string.cancel),
                bgColor = Color(0xFF283552),
                lipColor = Color(0xFF172033),
                contentColor = TextPrimary,
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cancel_revive_button")
            )
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = SilkscreenFont,
            fontSize = 8.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = PressStartFont,
            fontSize = 11.sp,
            color = valueColor
        )
    }
}

@Composable
fun ChunkyArcadeButton(
    label: String,
    bgColor: Color,
    lipColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(lipColor)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(43.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .border(2.dp, BunnyOutline, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                fontFamily = SilkscreenFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
