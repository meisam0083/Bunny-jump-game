package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.BunnyJumpViewModel
import com.example.game.GameMode
import com.example.game.PixelArtRenderer
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentMint
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.BackdropGridLine
import com.example.ui.theme.BackdropNearBlack
import com.example.ui.theme.PhoneBottomBar
import com.example.ui.theme.PhoneNavyBezel
import com.example.ui.theme.PhoneNavyBody
import com.example.ui.theme.PhoneNavyHighlight
import com.example.ui.theme.PhoneScreenBorder
import com.example.ui.theme.SilkscreenFont
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BunnyJumpScreen(viewModel: BunnyJumpViewModel) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    val renderer = remember(context) {
        val tf = runCatching { ResourcesCompat.getFont(context, R.font.silkscreen) }.getOrNull()
        PixelArtRenderer(tf)
    }

    // Single high-precision frame clock (never doubles on restart!)
    val frameTick = remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    viewModel.tickFrame(dt)
                }
                lastNanos = now
                frameTick.intValue = frameTick.intValue + 1
            }
        }
    }

    // Grab focus for immediate keyboard responsiveness
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val nudgeLeft = {
        viewModel.setMoveLeft(true)
        scope.launch {
            delay(180)
            viewModel.setMoveLeft(false)
        }
        Unit
    }
    val nudgeRight = {
        viewModel.setMoveRight(true)
        scope.launch {
            delay(180)
            viewModel.setMoveRight(false)
        }
        Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackdropNearBlack)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                when (event.type) {
                    KeyEventType.KeyDown -> when (event.key) {
                        Key.DirectionLeft, Key.A -> {
                            viewModel.setMoveLeft(true); true
                        }
                        Key.DirectionRight, Key.D -> {
                            viewModel.setMoveRight(true); true
                        }
                        Key.Spacebar, Key.Enter -> {
                            viewModel.startOrResumeFromSpace(); true
                        }
                        Key.P -> {
                            viewModel.togglePause(); true
                        }
                        Key.M -> {
                            viewModel.toggleMute(); true
                        }
                        Key.R -> {
                            viewModel.startOrRestart(); true
                        }
                        else -> false
                    }
                    KeyEventType.KeyUp -> when (event.key) {
                        Key.DirectionLeft, Key.A -> {
                            viewModel.setMoveLeft(false); true
                        }
                        Key.DirectionRight, Key.D -> {
                            viewModel.setMoveRight(false); true
                        }
                        else -> false
                    }
                    else -> false
                }
            }
    ) {
        // Near-black gridded backdrop scattered with small colored pixel squares
        ArcadeGridBackdrop(modifier = Modifier.fillMaxSize())

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth >= 700.dp

            if (isWide) {
                // Wide screens: phone slightly left of center, info column on the right
                val phoneH = (maxHeight * 0.95f).coerceIn(480.dp, 760.dp)
                val phoneW = (phoneH * 0.56f).coerceAtMost(maxWidth * 0.44f)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    PhoneFrame(
                        hud = hud,
                        renderer = renderer,
                        viewModel = viewModel,
                        frameTick = frameTick.intValue,
                        modifier = Modifier
                            .width(phoneW)
                            .height(phoneH)
                    )
                    Spacer(Modifier.width(34.dp))
                    InfoColumn(
                        isMuted = hud.isMuted,
                        onStartOrResume = viewModel::startOrResumeFromSpace,
                        onTogglePause = viewModel::togglePause,
                        onToggleMute = viewModel::toggleMute,
                        onRestart = viewModel::startOrRestart,
                        onNudgeLeft = nudgeLeft,
                        onNudgeRight = nudgeRight,
                        modifier = Modifier
                            .widthIn(max = 400.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                // Narrow screens: phone fits cleanly inside the initial viewport without clipping,
                // info column stacks neatly below when scrolling outside active gameplay
                val scrollEnabled = hud.mode != GameMode.PLAYING
                val maxPhoneW = (maxWidth - 4.dp).coerceAtMost(420.dp)
                val maxPhoneH = (maxHeight - 8.dp).coerceAtLeast(440.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState(), enabled = scrollEnabled),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PhoneFrame(
                        hud = hud,
                        renderer = renderer,
                        viewModel = viewModel,
                        frameTick = frameTick.intValue,
                        modifier = Modifier
                            .width(maxPhoneW)
                            .height(maxPhoneH)
                    )
                    Spacer(Modifier.height(22.dp))
                    InfoColumn(
                        isMuted = hud.isMuted,
                        onStartOrResume = viewModel::startOrResumeFromSpace,
                        onTogglePause = viewModel::togglePause,
                        onToggleMute = viewModel::toggleMute,
                        onRestart = viewModel::startOrRestart,
                        onNudgeLeft = nudgeLeft,
                        onNudgeRight = nudgeRight,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .padding(bottom = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhoneFrame(
    hud: com.example.game.GameHudState,
    renderer: PixelArtRenderer,
    viewModel: BunnyJumpViewModel,
    frameTick: Int,
    modifier: Modifier = Modifier
) {
    val canvasCd = stringResource(R.string.cd_game_canvas)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .background(PhoneNavyBody)
            .border(3.dp, PhoneNavyBezel, RoundedCornerShape(30.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Subtle top phone bezel notch bar
        Box(
            modifier = Modifier
                .padding(top = 2.dp, bottom = 7.dp)
                .width(56.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(PhoneNavyHighlight.copy(alpha = 0.65f))
        )

        // Inner pixel game viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(2.5.dp, PhoneScreenBorder, RoundedCornerShape(16.dp))
                .semantics { contentDescription = canvasCd }
                .pointerInput(hud.mode) {
                    if (hud.mode == GameMode.PLAYING) {
                        awaitEachGesture {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    viewModel.setMoveLeft(false)
                                    viewModel.setMoveRight(false)
                                    break
                                }
                                val mid = size.width * 0.5f
                                var left = false
                                var right = false
                                for (p in pressed) {
                                    if (p.position.x < mid) left = true else right = true
                                    p.consume()
                                }
                                viewModel.setMoveLeft(left)
                                viewModel.setMoveRight(right)
                            }
                        }
                    }
                }
        ) {
            // Game Canvas reading frameTick inside draw lambda for zero-overhead 60/120fps rendering
            Canvas(modifier = Modifier.fillMaxSize()) {
                val _tick = frameTick // subscribe draw scope to frame clock
                with(renderer) {
                    if (_tick >= 0) render(viewModel.engine)
                }
            }

            // Screen overlays inside the phone frame
            when (hud.mode) {
                GameMode.TITLE -> TitleOverlay(
                    bestScore = hud.bestScore,
                    onStart = viewModel::startOrRestart
                )
                GameMode.PLAYING -> PlayingHudOverlay(
                    hud = hud,
                    onPause = viewModel::togglePause,
                    onToggleMute = viewModel::toggleMute,
                    onRestart = viewModel::startOrRestart
                )
                GameMode.PAUSED -> {
                    PlayingHudOverlay(
                        hud = hud,
                        onPause = viewModel::togglePause,
                        onToggleMute = viewModel::toggleMute,
                        onRestart = viewModel::startOrRestart
                    )
                    PausedOverlay(
                        onResume = viewModel::resumeGame,
                        onRestart = viewModel::startOrRestart
                    )
                }
                GameMode.GAME_OVER -> GameOverOverlay(
                    hud = hud,
                    onPlayAgain = viewModel::startOrRestart,
                    onRevive = viewModel::startReviveFlow
                )
                GameMode.REVIVE_AD -> ReviveAdOverlay(
                    hud = hud,
                    onCancel = viewModel::cancelReviveFlow
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Slim bottom bar inside the phone frame
        PhoneBottomControlBar(
            isPaused = hud.mode == GameMode.PAUSED,
            isMuted = hud.isMuted,
            onPauseToggle = viewModel::togglePause,
            onMuteToggle = viewModel::toggleMute,
            onRestart = viewModel::startOrRestart
        )
    }
}

@Composable
private fun PhoneBottomControlBar(
    isPaused: Boolean,
    isMuted: Boolean,
    onPauseToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onRestart: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PhoneBottomBar)
            .border(1.dp, PhoneNavyBezel, RoundedCornerShape(12.dp))
            .padding(start = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Touch · Move · Start (Space) · Pause (P) · Sound (M)",
            fontFamily = SilkscreenFont,
            fontSize = 7.2.sp,
            lineHeight = 9.5.sp,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp, horizontal = 2.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            BarActionButton(
                onClick = onPauseToggle,
                contentDescription = stringResource(if (isPaused) R.string.cd_resume else R.string.cd_pause),
                testTag = "bar_pause_button"
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.size(16.dp)
                )
            }
            BarActionButton(
                onClick = onMuteToggle,
                contentDescription = stringResource(if (isMuted) R.string.cd_sound_off else R.string.cd_sound_on),
                testTag = "bar_sound_button"
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = if (isMuted) AccentRed else AccentGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
            BarActionButton(
                onClick = onRestart,
                contentDescription = stringResource(R.string.cd_restart),
                testTag = "bar_restart_button"
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = AccentYellow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun BarActionButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClickLabel = contentDescription, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(PhoneNavyBody)
                .border(1.dp, PhoneNavyBezel, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ArcadeGridBackdrop(modifier: Modifier = Modifier) {
    val scatteredPixels = remember {
        listOf(
            Triple(0.06f, 0.08f, AccentYellow),
            Triple(0.14f, 0.22f, AccentBlue),
            Triple(0.08f, 0.44f, AccentRed),
            Triple(0.12f, 0.72f, AccentGreen),
            Triple(0.05f, 0.88f, AccentMint),
            Triple(0.28f, 0.11f, AccentGreen),
            Triple(0.36f, 0.90f, AccentYellow),
            Triple(0.52f, 0.06f, AccentRed),
            Triple(0.64f, 0.15f, AccentBlue),
            Triple(0.78f, 0.09f, AccentYellow),
            Triple(0.91f, 0.18f, AccentMint),
            Triple(0.86f, 0.36f, AccentRed),
            Triple(0.94f, 0.56f, AccentGreen),
            Triple(0.82f, 0.74f, AccentBlue),
            Triple(0.92f, 0.88f, AccentYellow),
            Triple(0.70f, 0.92f, AccentRed),
            Triple(0.45f, 0.84f, AccentMint),
            Triple(0.22f, 0.62f, AccentBlue)
        )
    }

    Canvas(modifier = modifier) {
        val step = 28.dp.toPx()
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = BackdropGridLine,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1f
            )
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = BackdropGridLine,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }

        val sq = 7.dp.toPx()
        for ((fx, fy, col) in scatteredPixels) {
            drawRect(
                color = col.copy(alpha = 0.72f),
                topLeft = Offset(fx * size.width, fy * size.height),
                size = Size(sq, sq)
            )
        }
    }
}
