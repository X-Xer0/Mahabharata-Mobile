package com.continuity.mahabharata.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.domain.Book
import com.continuity.mahabharata.domain.TOTAL_PAGES
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.AppIcon
import com.continuity.mahabharata.ui.components.AppIconView
import com.continuity.mahabharata.ui.components.LeafCard
import com.continuity.mahabharata.ui.components.LotusDivider
import com.continuity.mahabharata.ui.components.PageChip
import com.continuity.mahabharata.ui.components.SectionHeading
import com.continuity.mahabharata.ui.theme.Leaf

@Composable
fun PreparingScreen(progress: Float) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(Leaf.BgDark).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LotusDivider(color = Leaf.GoldSoft)
        Text(
            "The Mahabharata",
            style = MaterialTheme.typography.displayLarge,
            color = Leaf.LeafLight,
            modifier = Modifier.padding(top = 24.dp),
            textAlign = TextAlign.Center,
        )
        Text(
            "Placing all 3,723 printed pages on this phone — once only.",
            style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
            color = Leaf.OnDarkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = Leaf.GoldSoft,
            trackColor = Leaf.LampLeaf,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp).height(6.dp).clip(RoundedCornerShape(3.dp)),
        )
        val placed = (progress * TOTAL_PAGES).toInt()
        Text(
            if (progress < 1f) "$placed of 3,723 pages placed…" else "Opening the book…",
            style = MaterialTheme.typography.bodyMedium,
            color = Leaf.OnDarkSoft,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "The book is the original 57 MB PDF, stored whole. Every page after this is rendered exactly as printed.",
            style = MaterialTheme.typography.bodySmall,
            color = Leaf.OnDarkSoft.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 18.dp),
        )
    }
}

@Composable
fun FatalErrorScreen(message: String, onRetry: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(Leaf.BgDark).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "The book could not be opened",
            style = MaterialTheme.typography.headlineMedium,
            color = Leaf.LeafLight,
            textAlign = TextAlign.Center,
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = Leaf.OnDarkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp),
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Leaf.Maroon, contentColor = Leaf.LeafLight),
        ) { Text("Try again") }
        Text(
            "Nothing on this phone has been changed. Reinstalling the app re-copies the book from scratch.",
            style = MaterialTheme.typography.bodySmall,
            color = Leaf.OnDarkSoft.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
fun HomeScreen(
    controller: AppController,
    onRead: () -> Unit,
    onSearch: () -> Unit,
    onLibraryBookmarks: () -> Unit,
    onLibrary: () -> Unit,
    onGita: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    val volume = Book.volumeOf(page)
    var thumb by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(page) {
        thumb = controller.pdf.cachedBitmap(page)
            ?: runCatching { controller.pdf.renderPage(page, 300) }.getOrNull()
    }

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButtonLike(onSettings)
                }
                Text(
                    "TRANSLATED BY BIBEK DEBROY",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onBackground.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Text(
                    "The Mahabharata",
                    style = MaterialTheme.typography.displayLarge,
                    color = scheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    "All 3,723 pages — word for word, picture for picture.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = scheme.onBackground.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
                LotusDivider(Modifier.padding(top = 16.dp), color = scheme.outline)
            }
        }

        item {
            val heading = if (controller.summariesLoaded) controller.summaries.of(page)?.heading else null
            LeafCard(Modifier.fillMaxWidth()) {
              Column(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (thumb != null) {
                        Image(
                            thumb!!.asImageBitmap(),
                            contentDescription = "Original printed page $page",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(58.dp).height(76.dp).clip(RoundedCornerShape(3.dp)),
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(
                            "CONTINUE READING",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.secondary,
                        )
                        Text(
                            heading?.replace("(part ", "(part\u00a0") ?: "PDF page $page",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Volume ${volume.number}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        LinearProgressIndicator(
                            progress = { page / TOTAL_PAGES.toFloat() },
                            color = scheme.primary,
                            trackColor = scheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                        )
                        Text(
                            "Page $page of $TOTAL_PAGES",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Button(
                    onClick = onRead,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
                        .semantics { contentDescription = "Open the book at PDF page $page" },
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                ) { Text("Open the book") }
              }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(Modifier.weight(1f), AppIcon.SEARCH, "Search", onSearch)
                QuickTile(Modifier.weight(1f), AppIcon.BOOKMARK, "Bookmarks", onLibraryBookmarks)
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile(Modifier.weight(1f), AppIcon.BOOK, "Gita", onGita)
                QuickTile(Modifier.weight(1f), AppIcon.LIBRARY, "Library", onLibrary)
            }
        }

        item { SectionHeading("The ten volumes", subtitle = "Tap a volume to continue where you reached in it.") }

        items(Book.volumes) { v ->
            val reached = controller.prefs.furthestInVolume(v.number)
            val fraction = if (v.pageCount == 0) 0f else reached / v.pageCount.toFloat()
            LeafCard(
                Modifier.fillMaxWidth().clickable {
                    val start = if (reached > 0) v.startPage + reached - 1 else v.startPage
                    controller.goTo(start.coerceIn(v.startPage, v.endPage))
                    onRead()
                }.semantics { contentDescription = "Volume ${v.number}, PDF pages ${v.startPage} to ${v.endPage}" },
            ) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Volume ${v.number}",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${v.startPage}–${v.endPage}",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.secondary,
                        )
                    }
                    Text(
                        "${v.sectionsLabel} · ${v.pageCount} pages",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    if (reached > 0) {
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            color = scheme.primary,
                            trackColor = scheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                        )
                        Text(
                            if (reached >= v.pageCount) "Finished this volume" else "Reached PDF page ${v.startPage + reached - 1} of this volume",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }

        item {
            Column {
                SectionHeading("Landmarks")
                LazyRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Book.landmarks) { (label, p) ->
                        PageChip("$label · p. $p") {
                            controller.goTo(p)
                            onRead()
                        }
                    }
                }
            }
        }

        item {
            LeafCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Three ways to read each page", style = MaterialTheme.typography.titleMedium, color = scheme.primary)
                    Text(
                        "Original shows the printed page exactly — paintings, trees, maps and all. Text gives the book's own words, reflowed for the phone. Summary gives this project's one-paragraph retelling of that page. Search reaches across all 3,723 pages of words.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        "Tap the middle of a page to read full screen. Tap again or press Back for controls. Swipe sideways to turn pages. Use the music note for a quiet accompaniment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TextButtonLike(onSettings: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).clickable(onClick = onSettings)
            .padding(10.dp)
            .semantics { contentDescription = "Settings" },
    ) {
        AppIconView(AppIcon.SETTINGS, tint = scheme.onBackground, size = 24.dp)
    }
}

@Composable
private fun QuickTile(modifier: Modifier, icon: AppIcon, label: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    LeafCard(modifier.clickable(onClick = onClick).semantics { contentDescription = label.replace("\n", " ") }) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIconView(icon, tint = scheme.primary, size = 28.dp)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
