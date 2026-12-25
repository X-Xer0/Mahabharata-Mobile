package com.continuity.mahabharata.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.domain.GITA_START_PAGE
import com.continuity.mahabharata.domain.Narration
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.*
import com.continuity.mahabharata.ui.theme.Leaf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitaScreen(
    controller: AppController,
    immersive: Boolean,
    toggle: () -> Unit,
    onOpenPage: (Int, ReadMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val audio = controller.audio
    val prefs = controller.prefs
    var chapterIndex by rememberSaveable { mutableIntStateOf(prefs.gitaChapter) }
    var hindi by rememberSaveable { mutableStateOf(prefs.hindi) }
    var translit by rememberSaveable { mutableStateOf(prefs.transliteration) }
    var chooseChapter by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val chapters = controller.gita.all()
    val chapter = chapters.getOrNull(chapterIndex)
    val current = audio.activeVerse
    DisposableEffect(audio) { onDispose { audio.leaveGita() } }

    if (!controller.gitaLoaded || chapter == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Leaf.GoldSoft)
        }
        return
    }

    fun openChapter(i: Int) {
        audio.stop()
        list.requestScrollToItem(0)
        chapterIndex = i
        prefs.gitaChapter = i
        chooseChapter = false
    }

    LaunchedEffect(current) {
        if (current != null) list.scrollToItem(current + 1)
    }
    Column(
        modifier.fillMaxSize().background(if (immersive) scheme.surface else scheme.background)
            .padding(horizontal = if (immersive) 0.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!immersive) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MusicButton(audio)
                Column(
                    Modifier.weight(1f).clickable { chooseChapter = true }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Bhagavad Gita", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                    Text("Chapter ${chapter.n} of ${chapters.size} ▾", style = MaterialTheme.typography.labelLarge, color = Leaf.GoldSoft)
                }
                IconButton(onClick = { options = true }, modifier = Modifier.semantics { contentDescription = "Gita reading and voice settings" }) {
                    AppIconView(AppIcon.SETTINGS, tint = scheme.onBackground)
                }
            }
            Surface(shape = MaterialTheme.shapes.small, color = scheme.surfaceVariant) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (current != null) audio.stop()
                            else audio.play(chapter, (list.firstVisibleItemIndex - 1).coerceIn(chapter.verses.indices))
                        },
                        modifier = Modifier.semantics { contentDescription = if (current == null) "Listen from this verse" else "Stop narration" },
                    ) {
                        AppIconView(if (current == null) AppIcon.PLAY else AppIcon.PAUSE, tint = scheme.primary)
                    }
                    Narration.entries.forEach { language ->
                        val active = language == audio.language
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp)
                                .background(if (active) scheme.primary else scheme.surfaceVariant)
                                .selectable(active, role = Role.Tab) {
                                    audio.choose(language)
                                    if (language != Narration.SANSKRIT) {
                                        hindi = language == Narration.HINDI
                                        prefs.hindi = hindi
                                    }
                                }.padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(language.title, color = if (active) scheme.onPrimary else scheme.onSurface, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            audio.error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onBackground, modifier = Modifier.padding(6.dp))
            }
            if (current != null) {
                val status = if (audio.preparing) "Preparing voice" else "Reading"
                Text("$status · ${chapter.n}.${chapter.verses[current].n}", style = MaterialTheme.typography.bodySmall, color = Leaf.GoldSoft)
            }
        }

        val spacing = if (immersive) 0.dp else 8.dp
        LeafCard(
            Modifier.weight(1f).widthIn(max = 720.dp).fillMaxWidth().padding(vertical = spacing)
                .readingGestures(chapter.n, toggle),
            plain = immersive,
        ) {
            LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(chapter.titleSa, style = MaterialTheme.typography.titleLarge, color = scheme.primary, textAlign = TextAlign.Center)
                        Text(if (hindi) chapter.titleHi else chapter.titleEn, style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Text("${chapter.verses.size} verses", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                itemsIndexed(chapter.verses, key = { _, verse -> chapter.n * 1000 + verse.n }) { i, verse ->
                    val playing = current == i
                    val number = "${chapter.n}.${verse.n}"
                    val font = MaterialTheme.typography.bodyLarge
                    val scale = 1f + (controller.textScaleStep - 1) * .14f
                    Column(
                        Modifier.fillMaxWidth().background(if (playing) scheme.primaryContainer else scheme.surface)
                            .padding(horizontal = 14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val speaker = if (verse.speaker.isBlank()) "" else " · ${verse.speaker}"
                            Text("Verse $number$speaker", style = MaterialTheme.typography.labelLarge, color = scheme.primary,
                                modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                            if (!immersive) {
                                IconButton(
                                    onClick = { if (playing) audio.stop() else audio.play(chapter, i) },
                                    modifier = Modifier.semantics { contentDescription = if (playing) "Stop narration" else "Listen from verse $number" },
                                ) { AppIconView(if (playing) AppIcon.PAUSE else AppIcon.PLAY, tint = scheme.primary, size = 20.dp) }
                            }
                        }
                        Text(verse.sa, style = font.copy(fontSize = font.fontSize * scale * 1.08f, lineHeight = font.lineHeight * scale * 1.25f), color = scheme.onSurface)
                        if (translit) Text(verse.tr, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                            fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 8.dp))
                        Text(if (hindi) verse.hi else verse.en, style = font.copy(fontSize = font.fontSize * scale, lineHeight = font.lineHeight * scale),
                            color = scheme.onSurface, modifier = Modifier.padding(top = 8.dp))
                        HorizontalDivider(color = scheme.outline.copy(alpha = .55f), modifier = Modifier.padding(top = 16.dp))
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Row {
                            TextButton(onClick = { openChapter(chapterIndex - 1) }, enabled = chapterIndex > 0, modifier = Modifier.weight(1f)) { Text("Previous chapter", textAlign = TextAlign.Center) }
                            TextButton(onClick = { openChapter(chapterIndex + 1) }, enabled = chapterIndex < chapters.lastIndex, modifier = Modifier.weight(1f)) { Text("Next chapter", textAlign = TextAlign.Center) }
                        }
                        Button(onClick = { onOpenPage(GITA_START_PAGE, ReadMode.ORIGINAL) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Printed Gita · Page $GITA_START_PAGE")
                        }
                        Text("Sanskrit text from deepakrakshit/bhagavad-gita-dataset (MIT), checked against vedicscriptures/bhagavad-gita-data.",
                            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
        }
    }
    if (chooseChapter) {
        ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { chooseChapter = false }, containerColor = scheme.surface) {
            LazyColumn {
                itemsIndexed(chapters) { i, c ->
                    Text("${c.n} · ${if (hindi) c.titleHi else c.titleEn}", color = if (i == chapterIndex) scheme.primary else scheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().clickable { openChapter(i) }.padding(16.dp))
                }
            }
        }
    }
    if (options) {
        ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismissRequest = { options = false }, containerColor = scheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Gita reading", style = MaterialTheme.typography.titleLarge, color = scheme.primary)
                SwitchRow("Hindi translation", "Show Hindi in place of English.", hindi) { hindi = it; prefs.hindi = it }
                SwitchRow("Transliteration", "Show Sanskrit in Roman letters.", translit) { translit = it; prefs.transliteration = it }
                Text("Narration speed · ${(audio.rate * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                Slider(audio.rate, onValueChange = audio::changeRate, valueRange = .8f..1.2f, steps = 3, onValueChangeFinished = audio::stop)
                Text("Choose a language and press play beside a verse to listen through the chapter. Play starts again at the beginning of the verse.",
                    style = MaterialTheme.typography.bodyMedium)
                Text("Sanskrit uses the built-in sntts neural voice. Hindi and English use installed offline voices, with a built-in Hindi backup. Pronunciation can vary.",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 10.dp))
            }
        }
    }
}
