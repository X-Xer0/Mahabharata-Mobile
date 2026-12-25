package com.continuity.mahabharata.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.continuity.mahabharata.domain.Book
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.domain.TOTAL_PAGES
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.AppIcon
import com.continuity.mahabharata.ui.components.AppIconView
import com.continuity.mahabharata.ui.components.LeafCard
import com.continuity.mahabharata.ui.components.LotusDivider
import com.continuity.mahabharata.ui.components.PageChip
import com.continuity.mahabharata.ui.components.SectionHeading

private val Tabs = listOf("Contents", "People", "Places", "Timeline", "Family", "Bookmarks")

@Composable
fun LibraryScreen(
    controller: AppController,
    onOpenPage: (Int, ReadMode) -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
) {
    val scheme = MaterialTheme.colorScheme
    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, Tabs.lastIndex)) }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
            val wide = LocalConfiguration.current.screenWidthDp >= 660
            if (!wide) SectionHeading("The library", modifier = Modifier.padding(top = 12.dp))
            Tabs.indices.chunked(if (wide) 6 else 3).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { i ->
                        val label = Tabs[i]
                        val selected = tab == i
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp)
                                .background(if (selected) scheme.primary else scheme.surface)
                                .clickable { tab = i }
                                .semantics { contentDescription = "$label tab" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                color = if (selected) scheme.onPrimary else scheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 14.dp, bottom = 16.dp)) {
            when (tab) {
                0 -> ContentsTab(controller, onOpenPage)
                1 -> PeopleTab(controller, onOpenPage)
                2 -> PlacesTab(controller, onOpenPage)
                3 -> TimelineTab(controller, onOpenPage)
                4 -> FamilyTab(controller, onOpenPage)
                else -> BookmarksTab(controller, onOpenPage)
            }
        }
    }
}

@Composable
private fun LoadingLeaf(message: String) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = scheme.onBackground)
        Text(message, modifier = Modifier.padding(top = 12.dp), color = scheme.onBackground)
    }
}

@Composable
private fun ContentsTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(Book.volumes) { v ->
            LeafCard(
                Modifier.fillMaxWidth().clickable { onOpenPage(v.startPage, ReadMode.ORIGINAL) }
                    .semantics { contentDescription = "Open Volume ${v.number} at PDF page ${v.startPage}" },
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Volume ${v.number}", style = MaterialTheme.typography.titleLarge, color = scheme.primary, modifier = Modifier.weight(1f))
                        Text("${v.startPage}–${v.endPage}", style = MaterialTheme.typography.titleSmall, color = scheme.secondary)
                    }
                    Text(v.sectionsLabel, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                    Text(v.frontRange, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    Text(v.storyRange, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    Text(v.backRange, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
        item {
            Column(Modifier.padding(top = 6.dp)) {
                Text("Landmarks", style = MaterialTheme.typography.titleLarge, color = scheme.onBackground)
                Book.landmarks.forEach { (label, p) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onOpenPage(p, ReadMode.ORIGINAL) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onBackground, modifier = Modifier.weight(1f))
                        Text("p. $p", style = MaterialTheme.typography.bodyMedium, color = scheme.onBackground)
                    }
                }
                Text(
                    "Story and back matter follow the printed volumes: preview, acknowledgements, endnotes and imprint close each volume. PDF page 3,723 is the final page of the set.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                )
            }
        }
        item { LotusDivider(color = scheme.outline) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageChipsRow(pages: List<Int>, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    if (pages.isEmpty()) return
    val shown = pages.take(8)
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        shown.forEach { p -> PageChip("p. $p") { onOpenPage(p, ReadMode.SUMMARY) } }
        if (pages.size > shown.size) {
            Text(
                "+${pages.size - shown.size} more pages",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically).padding(start = 2.dp),
            )
        }
    }
}

@Composable
private fun PeopleTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ledger = controller.ledgerStore.get()
    if (!controller.ledgerLoaded || ledger == null) { LoadingLeaf("Loading the people…"); return }
    var filter by remember { mutableStateOf("") }
    val people = remember(filter, ledger) {
        if (filter.isBlank()) ledger.people
        else ledger.people.filter {
            it.name.contains(filter, ignoreCase = true) || it.note.contains(filter, ignoreCase = true)
        }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            label = { Text("Filter people…") },
            singleLine = true,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surface,
                unfocusedContainerColor = scheme.surface,
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                focusedLabelColor = scheme.onSurfaceVariant,
                unfocusedLabelColor = scheme.onSurfaceVariant,
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline,
                cursorColor = scheme.primary,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Filter people" },
        )
        Text(
            "${people.size} of ${ledger.people.size} people",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onBackground.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        )
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(people) { person ->
                LeafCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                person.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            if (person.kind.isNotBlank()) {
                                Text(person.kind.uppercase(), style = MaterialTheme.typography.labelMedium, color = scheme.secondary)
                            }
                        }
                        if (person.note.isNotBlank()) {
                            Text(person.note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 6.dp))
                        }
                        PageChipsRow(person.on, onOpenPage)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacesTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ledger = controller.ledgerStore.get()
    if (!controller.ledgerLoaded || ledger == null) { LoadingLeaf("Loading the places…"); return }
    var filter by remember { mutableStateOf("") }
    val places = remember(filter, ledger) {
        if (filter.isBlank()) ledger.places
        else ledger.places.filter {
            it.name.contains(filter, ignoreCase = true) || it.note.contains(filter, ignoreCase = true)
        }
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            label = { Text("Filter places…") },
            singleLine = true,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = scheme.surface,
                unfocusedContainerColor = scheme.surface,
                focusedTextColor = scheme.onSurface,
                unfocusedTextColor = scheme.onSurface,
                focusedLabelColor = scheme.onSurfaceVariant,
                unfocusedLabelColor = scheme.onSurfaceVariant,
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = scheme.outline,
                cursorColor = scheme.primary,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Filter places" },
        )
        Text(
            "${places.size} of ${ledger.places.size} places",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onBackground.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
        )
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(places) { place ->
                LeafCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(place.name, style = MaterialTheme.typography.titleLarge, color = scheme.primary)
                        if (place.note.isNotBlank()) {
                            Text(place.note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 6.dp))
                        }
                        PageChipsRow(place.on, onOpenPage)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ledger = controller.ledgerStore.get()
    if (!controller.ledgerLoaded || ledger == null) { LoadingLeaf("Loading the timeline…"); return }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                "What the pages themselves state about order and dating. Legendary genealogy is shown as order, not as dated history.",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = scheme.onBackground,
            )
        }
        items(ledger.timeline) { entry ->
            LeafCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(11.dp).clip(CircleShape)
                                .border(2.dp, scheme.secondary, CircleShape)
                                .background(scheme.surface),
                        )
                        Text(
                            entry.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.primary,
                            modifier = Modifier.padding(start = 10.dp).weight(1f),
                        )
                    }
                    if (entry.detail.isNotBlank()) {
                        Text(entry.detail, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 6.dp, start = 21.dp))
                    }
                    Box(Modifier.padding(start = 21.dp)) { PageChipsRow(entry.on, onOpenPage) }
                }
            }
        }
    }
}

@Composable
private fun FamilyTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ledger = controller.ledgerStore.get()
    if (!controller.ledgerLoaded || ledger == null) { LoadingLeaf("Loading the family line…"); return }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                ledger.mainLineNote.ifBlank { "Main line as traced on PDF pages 14–15." },
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = scheme.onBackground,
            )
        }
        item {
            LeafCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ledger.mainLine.forEachIndexed { i, name ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape)
                                    .background(scheme.surfaceVariant)
                                    .border(1.dp, scheme.outline, CircleShape)
                                    .semantics { contentDescription = "Generation ${i + 1}" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = scheme.primary)
                            }
                            Text(
                                name,
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface,
                                modifier = Modifier.padding(start = 14.dp),
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (i < ledger.mainLine.lastIndex) {
                                Text("  ↓", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }
        }
        item {
            Column {
                Text(
                    "Full printed trees stand on PDF pages 9, 10 and 11 of Volume 1 — open them in Original to read every branch exactly as printed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onBackground,
                )
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(9, 10, 11).forEach { p ->
                        PageChip("Tree · p. $p") { onOpenPage(p, ReadMode.ORIGINAL) }
                    }
                }
                Text(
                    "Bridge facts: Krishna Dvaipayana fathered Dhritarashtra and Pandu on Vichitravirya's wives; Abhimanyu (Arjuna–Subhadra) stands between the Pandava generation and Parikshit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onBackground,
                    modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun BookmarksTab(controller: AppController, onOpenPage: (Int, ReadMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val marks = controller.bookmarks.sorted()
    if (marks.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIconView(AppIcon.BOOKMARK, tint = scheme.outline, size = 44.dp)
            Text(
                "No bookmarks yet",
                style = MaterialTheme.typography.titleLarge,
                color = scheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                "While reading, tap the bookmark ribbon at the top of the page. Marked pages stay here.\n\nThe book also remembers exactly where you stopped — the whole set is $TOTAL_PAGES PDF pages, from the cover to the final imprint.",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(marks) { p ->
            val v = Book.volumeOf(p)
            val heading = controller.summaries.of(p)?.heading
            LeafCard(
                Modifier.fillMaxWidth().clickable { onOpenPage(p, ReadMode.ORIGINAL) }
                    .semantics { contentDescription = "Bookmarked PDF page $p" },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIconView(AppIcon.BOOKMARK_FILLED, tint = scheme.primary, size = 26.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            heading ?: "PDF page $p",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                            maxLines = 2,
                        )
                        Text(
                            "Volume ${v.number} · PDF page $p",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Box(
                        Modifier.clip(CircleShape).clickable { controller.toggleBookmark(p) }.padding(10.dp)
                            .semantics { contentDescription = "Remove bookmark from PDF page $p" },
                    ) {
                        AppIconView(AppIcon.CLOSE, tint = scheme.onSurfaceVariant, size = 20.dp)
                    }
                }
            }
        }
    }
}
