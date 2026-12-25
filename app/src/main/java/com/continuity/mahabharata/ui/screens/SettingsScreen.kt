package com.continuity.mahabharata.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.data.ThemeChoice
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.LeafCard
import com.continuity.mahabharata.ui.components.LotusDivider
import com.continuity.mahabharata.ui.components.SectionHeading

@Composable
fun SettingsScreen(controller: AppController, modifier: Modifier = Modifier) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionHeading("Settings", subtitle = "Your preferences are saved on this device.")

        LeafCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SettingTitle("Appearance")
                ThemeRow("Parchment", "The light leaf, as in the web reader.", controller.themeChoice == ThemeChoice.PARCHMENT) {
                    controller.changeTheme(ThemeChoice.PARCHMENT)
                }
                ThemeRow("Evening lamp", "A calm dark leaf for reading at night.", controller.themeChoice == ThemeChoice.LAMP) {
                    controller.changeTheme(ThemeChoice.LAMP)
                }
                ThemeRow("Follow the phone", "Match the system light/dark setting.", controller.themeChoice == ThemeChoice.SYSTEM) {
                    controller.changeTheme(ThemeChoice.SYSTEM)
                }
                Text(
                    "The printed pages themselves never change colour — only the room around them does.",
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        LeafCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SettingTitle("Reading")
                val audio = controller.audio
                SwitchRow(
                    "Reading music",
                    "Soft flute and tanpura while the book or Gita is open. Tap the music note to switch it on or off.",
                    audio.enabled,
                    audio::changeMusic,
                )
                Text("Music volume · ${(audio.level * 100).toInt()}%", color = scheme.onSurfaceVariant)
                Slider(
                    value = audio.level,
                    onValueChange = audio::changeLevel,
                    valueRange = .05f..1f,
                    modifier = Modifier.semantics { contentDescription = "Music volume" },
                )
                SwitchRow(
                    "Keep the screen on while reading",
                    "The lamp stays lit while the book is open.",
                    controller.keepScreenOn,
                ) { controller.changeKeepScreenOn(it) }
                SwitchRow(
                    "Page-turn movement",
                    "A short, gentle slide when pages turn (about a quarter of a second).",
                    controller.pageAnimations,
                ) { controller.changePageAnimations(it) }
                SwitchRow(
                    "Prepare the next pages",
                    "Render neighbouring pages in advance so turning feels instant. Uses a little memory, not traffic.",
                    controller.prefetch,
                ) { controller.changePrefetch(it) }
                SwitchRow(
                    "High-quality page pictures",
                    "Render pages at one-and-a-half times the screen width — sharper small print in trees, tables and endnotes.",
                    controller.highQuality,
                ) { controller.changeHighQuality(it) }

                Text(
                    "Text size · Text, Summary and Gita",
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = scheme.primary,
                    modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Small", "Medium", "Large").forEachIndexed { i, label ->
                        val selected = controller.textScaleStep == i
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(6.dp))
                                .background(if (selected) scheme.primary else scheme.surfaceVariant)
                                .clickable { controller.changeTextScaleStep(i) }
                                .padding(horizontal = 2.dp, vertical = 8.dp)
                                .semantics { contentDescription = "$label text size" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, style = androidx.compose.material3.MaterialTheme.typography.labelLarge, color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        LeafCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SettingTitle("About this book")
                AboutLine("The work", "The Mahabharata, Bibek Debroy's translation (Penguin Books), based on the Bhandarkar critical edition — the full set of 10 volumes as one 3,723-page PDF.")
                AboutLine("Pages", "3,723 PDF pages, cover to final imprint. Original mode renders pages exactly as printed.")
                AboutLine("Words", "2,202,361 words in the PDF text layer, searchable across every page. 100 painting/blank pages carry no text layer and are read in Original mode.")
                AboutLine("Summaries", "One Style-A paragraph for each of the 3,723 pages, from the Continuity project reader.")
                AboutLine("Ledger", "483 people · 186 places · 347 timeline entries · the 13-name main line, Soma to Janamejaya.")
                AboutLine("Privacy", "No network permission, no account, no analytics. The book, your place and your bookmarks never leave this phone.")
                AboutLine("Audio", "Dawn, an original instrumental loop created with Sound. Sanskrit and backup Hindi narration use gnumanth’s sntts model. English and Hindi can use offline voices installed on your phone.")
                AboutLine("Version", "1.1 · Android 8.0 and later")
            }
        }

        LotusDivider(color = scheme.outline)

        Text(
            "Continuity project: one calm page at a time.",
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
            color = scheme.onBackground.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun SettingTitle(text: String) {
    Text(
        text,
        style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
        color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun ThemeRow(label: String, caption: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.padding(start = 6.dp)) {
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Text(caption, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SwitchRow(label: String, caption: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Text(caption, style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    val scheme = androidx.compose.material3.MaterialTheme.colorScheme
    Column(Modifier.padding(top = 8.dp)) {
        Text(label.uppercase(), style = androidx.compose.material3.MaterialTheme.typography.labelMedium, color = scheme.secondary)
        Text(value, style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 2.dp))
    }
}
