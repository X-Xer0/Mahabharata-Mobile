package com.continuity.mahabharata.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.domain.GITA_END_PAGE
import com.continuity.mahabharata.domain.GITA_START_PAGE
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.LeafCard
import kotlinx.coroutines.launch

@Composable
fun GitaScreen(
    controller: AppController,
    onOpenPage: (Int, ReadMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    var chapterIndex by remember { mutableIntStateOf(0) }
    var hindi by remember { mutableStateOf(false) }
    var showTranslit by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val chapters = controller.gita.all()
    val chapter = chapters.getOrNull(chapterIndex)

    LaunchedEffect(chapterIndex) { listState.scrollToItem(0) }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(top = 18.dp)) {
            Text(
                "Bhagavad Gita",
                style = MaterialTheme.typography.headlineLarge,
                color = scheme.primary,
            )
            Text(
                chapter?.let { "Chapter ${it.n} · ${if (hindi) it.titleHi else it.titleEn}" }
                    ?: "The Song Celestial",
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                "In the printed translation this is Section 63 in Volume 5 (PDF pages $GITA_START_PAGE–$GITA_END_PAGE).",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        // controls
        Row(
            Modifier.padding(top = 14.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(false, true).forEach { hi ->
                val selected = hindi == hi
                Box(
                    Modifier.background(if (selected) scheme.primary else scheme.surface)
                        .clickable { hindi = hi }.padding(horizontal = 14.dp, vertical = 9.dp)
                        .semantics { contentDescription = if (hi) "Hindi translation" else "English translation" },
                ) {
                    Text(if (hi) "हिन्दी" else "English", style = MaterialTheme.typography.labelLarge, color = if (selected) scheme.onPrimary else scheme.onSurface)
                }
            }
            Row(
                Modifier.clickable { showTranslit = !showTranslit }.padding(start = 6.dp)
                    .semantics { contentDescription = "Toggle transliteration" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = showTranslit, onCheckedChange = { showTranslit = it })
                Text("Transliteration", style = MaterialTheme.typography.bodyMedium, color = scheme.onBackground)
            }
        }
        Row(
            Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            chapters.forEachIndexed { i, c ->
                val selected = i == chapterIndex
                Box(
                    Modifier.clip(RoundedCornerShape(6.dp))
                        .background(if (selected) scheme.primary else scheme.surfaceVariant)
                        .border(1.dp, scheme.outlineVariant, RoundedCornerShape(6.dp))
                        .clickable { chapterIndex = i }.padding(horizontal = 13.dp, vertical = 9.dp)
                        .semantics { contentDescription = "Chapter ${c.n}" },
                ) {
                    Text("${c.n}", style = MaterialTheme.typography.labelLarge, color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp, bottom = 12.dp)) {
            if (!controller.gitaLoaded || chapter == null) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = scheme.primary)
                    Text("Loading the Gita…", modifier = Modifier.padding(top = 12.dp), color = scheme.onSurfaceVariant)
                }
            } else {
                LeafCard(Modifier.fillMaxSize()) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)) {
                        item {
                            Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (chapter.titleSa.isNotBlank()) {
                                    Text(chapter.titleSa, style = MaterialTheme.typography.titleLarge, color = scheme.primary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                }
                                Text(
                                    if (hindi) chapter.titleHi else chapter.titleEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = scheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                                Text(
                                    "${chapter.verses.size} verses",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                        items(chapter.verses) { verse ->
                            Column(Modifier.padding(vertical = 12.dp)) {
                                val head = buildString {
                                    append("Verse ${chapter.n}.${verse.n}")
                                    if (verse.speaker.isNotBlank()) append(" · ${verse.speaker}")
                                }
                                Text(head.uppercase(), style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                                if (verse.sa.isNotBlank()) {
                                    Text(
                                        verse.sa,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.08f, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.25f),
                                        color = scheme.onSurface,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                                if (showTranslit && verse.tr.isNotBlank()) {
                                    Text(
                                        verse.tr,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                                val translation = if (hindi) verse.hi else verse.en
                                if (translation.isNotBlank()) {
                                    Text(
                                        translation,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = scheme.onSurface,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                                HorizontalDivider(color = scheme.outline.copy(alpha = 0.4f), modifier = Modifier.padding(top = 12.dp))
                            }
                        }
                        item {
                            Column(Modifier.padding(vertical = 16.dp)) {
                                Text(
                                    "Sanskrit: traditional public-domain text (dataset deepakrakshit/bhagavad-gita-dataset, MIT). Cross-checked against vedicscriptures/bhagavad-gita-data.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { onOpenPage(GITA_START_PAGE, ReadMode.ORIGINAL) },
                                    modifier = Modifier.padding(top = 14.dp).fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                                ) { Text("Read the printed Gita in the book (PDF $GITA_START_PAGE)") }
                            }
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            androidx.compose.material3.TextButton(
                onClick = { if (chapterIndex > 0) chapterIndex-- },
                enabled = chapterIndex > 0,
            ) { Text("← Previous chapter", color = if (chapterIndex > 0) scheme.onBackground else scheme.onBackground.copy(alpha = 0.35f)) }
            androidx.compose.material3.TextButton(
                onClick = { if (chapter != null && chapterIndex < chapters.lastIndex) chapterIndex++ },
                enabled = chapter != null && chapterIndex < chapters.lastIndex,
            ) { Text("Next chapter →", color = if (chapter != null && chapterIndex < chapters.lastIndex) scheme.onBackground else scheme.onBackground.copy(alpha = 0.35f)) }
        }
    }
}
