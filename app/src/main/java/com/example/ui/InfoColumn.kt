package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.drawMiniBunnyBadge
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentYellow
import com.example.ui.theme.CardSurfaceBorder
import com.example.ui.theme.CardSurfaceDark
import com.example.ui.theme.KeyBadgeBg
import com.example.ui.theme.KeyBadgeBorder
import com.example.ui.theme.PressStartFont
import com.example.ui.theme.SilkscreenFont
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InfoColumn(
    isMuted: Boolean,
    onStartOrResume: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onRestart: () -> Unit,
    onNudgeLeft: () -> Unit,
    onNudgeRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Small rabbit logo badge reading "BUNNY JUMP"
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(CardSurfaceDark)
                .border(1.5.dp, AccentYellow.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(26.dp)
            ) {
                drawMiniBunnyBadge()
            }
            Text(
                text = stringResource(R.string.badge_title),
                fontFamily = SilkscreenFont,
                fontSize = 11.sp,
                color = AccentYellow
            )
        }

        // Bold title
        Text(
            text = "Bunny Jump",
            fontFamily = PressStartFont,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            color = TextPrimary
        )

        // Two-line description
        Text(
            text = stringResource(R.string.info_description),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            lineHeight = 20.sp
        )

        // Feature list with yellow, red, green and blue square markers
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureRow(color = AccentYellow, text = stringResource(R.string.feature_bounce))
            FeatureRow(color = AccentRed, text = stringResource(R.string.feature_birds))
            FeatureRow(color = AccentGreen, text = stringResource(R.string.feature_ledges))
            FeatureRow(color = AccentBlue, text = stringResource(R.string.feature_stages))
        }

        // Keyboard guide card with live working key badges
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CardSurfaceDark)
                .border(1.5.dp, CardSurfaceBorder, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.keyboard_guide_title),
                fontFamily = SilkscreenFont,
                fontSize = 12.sp,
                color = TextPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyBadge(
                    keyLabel = "← / A",
                    actionLabel = "Left",
                    onClick = onNudgeLeft,
                    testTag = "key_badge_left"
                )
                KeyBadge(
                    keyLabel = "→ / D",
                    actionLabel = "Right",
                    onClick = onNudgeRight,
                    testTag = "key_badge_right"
                )
                KeyBadge(
                    keyLabel = "SPACE",
                    actionLabel = "Start / Resume",
                    onClick = onStartOrResume,
                    testTag = "key_badge_space"
                )
                KeyBadge(
                    keyLabel = "P",
                    actionLabel = "Pause",
                    onClick = onTogglePause,
                    testTag = "key_badge_pause"
                )
                KeyBadge(
                    keyLabel = "M",
                    actionLabel = if (isMuted) "Sound Off" else "Sound On",
                    onClick = onToggleMute,
                    accent = if (isMuted) AccentRed else AccentGreen,
                    testTag = "key_badge_mute"
                )
                KeyBadge(
                    keyLabel = "R",
                    actionLabel = "Restart",
                    onClick = onRestart,
                    accent = AccentYellow,
                    testTag = "key_badge_restart"
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary.copy(alpha = 0.92f),
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun KeyBadge(
    keyLabel: String,
    actionLabel: String,
    onClick: () -> Unit,
    accent: Color = AccentBlue,
    testTag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(KeyBadgeBg)
            .border(1.dp, KeyBadgeBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = keyLabel,
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = accent
            )
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}
