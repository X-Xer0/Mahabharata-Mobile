package com.continuity.mahabharata.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.continuity.mahabharata.audio.ReadingAudio
import com.continuity.mahabharata.ui.theme.Leaf

@Composable
fun MusicButton(audio: ReadingAudio) {
    IconToggleButton(
        checked = audio.enabled,
        onCheckedChange = audio::changeMusic,
        modifier = Modifier.background(if (audio.enabled) Leaf.LampGold.copy(alpha = .18f) else Color.Transparent, CircleShape)
            .semantics { contentDescription = "Reading music" },
    ) {
        AppIconView(AppIcon.MUSIC, tint = if (audio.enabled) Leaf.LampGold else MaterialTheme.colorScheme.onBackground)
    }
}
