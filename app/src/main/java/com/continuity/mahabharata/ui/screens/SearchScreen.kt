package com.continuity.mahabharata.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.domain.SearchHit
import com.continuity.mahabharata.domain.SearchScope
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.AppIcon
import com.continuity.mahabharata.ui.components.AppIconView
import com.continuity.mahabharata.ui.components.LeafCard
import com.continuity.mahabharata.ui.components.LotusDivider
import com.continuity.mahabharata.ui.components.SectionHeading
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    controller: AppController,
    onOpenPage: (Int, ReadMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ORIGINAL_TEXT) }
    var results by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var searchedFor by remember { mutableStateOf("") }

    val readyForScope = when (scope) {
        SearchScope.ORIGINAL_TEXT -> controller.textLoaded
        SearchScope.SUMMARIES -> controller.summariesLoaded
        SearchScope.LEDGER -> controller.ledgerLoaded
    }

    LaunchedEffect(query, scope, readyForScope) {
        searching = false
        searched = false
        if (query.trim().length < 2 || !readyForScope) { results = emptyList(); return@LaunchedEffect }
        delay(280)
        searching = true
        val q = query.trim()
        results = controller.search(scope, q)
        searchedFor = q
        searched = true
        searching = false
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) Box(Modifier.padding(top = 18.dp)) {
            SectionHeading(
                "Search the book",
                subtitle = when (scope) {
                    SearchScope.ORIGINAL_TEXT -> "The book's own words, across all 3,723 pages (2,202,361 words)."
                    SearchScope.SUMMARIES -> "This project's one-paragraph retelling of every page."
                    SearchScope.LEDGER -> "People, places and timeline of the continuity ledger."
                },
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search") },
            leadingIcon = { AppIconView(AppIcon.SEARCH, tint = scheme.onSurface) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    Box(
                        Modifier.clickable { query = "" }.padding(8.dp)
                            .semantics { contentDescription = "Clear search" },
                    ) { AppIconView(AppIcon.CLOSE, tint = scheme.onSurface, size = 20.dp) }
                }
            },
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
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                .semantics { contentDescription = "Search text" },
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScopeChip("Text", scope == SearchScope.ORIGINAL_TEXT) { scope = SearchScope.ORIGINAL_TEXT }
            ScopeChip("Summary", scope == SearchScope.SUMMARIES) { scope = SearchScope.SUMMARIES }
            ScopeChip("Ledger", scope == SearchScope.LEDGER) { scope = SearchScope.LEDGER }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                searching -> Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = scheme.onBackground)
                    Text("Searching 3,723 pages…", modifier = Modifier.padding(top = 12.dp), color = scheme.onBackground)
                }
                query.trim().length >= 2 && searched && results.isEmpty() -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    LotusDivider(color = scheme.outline)
                    Text(
                        "No page matches “$searchedFor”",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    Text(
                        "The book's spellings rule here: Droupadi (not Draupadi), Vaasudeva, Kounteya. Try a shorter word, or search the summaries instead.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                query.trim().length >= 2 && searched -> LazyColumn(
                    Modifier.fillMaxSize().padding(top = 14.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            if (results.size >= 200) "First 200 matching pages" else "${results.size} matching ${if (results.size == 1) "page" else "pages"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onBackground.copy(alpha = 0.85f),
                        )
                    }
                    items(results) { hit ->
                        LeafCard(
                            Modifier.fillMaxWidth().clickable {
                                val m = when (scope) {
                                    SearchScope.ORIGINAL_TEXT -> ReadMode.TEXT
                                    else -> ReadMode.SUMMARY
                                }
                                onOpenPage(hit.page, m)
                            }.semantics { contentDescription = "Open PDF page ${hit.page}" },
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "PDF p. ${hit.page}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = scheme.secondary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (hit.contextLabel.isNotBlank()) {
                                        Text(
                                            " · ${hit.contextLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Text(
                                    highlighted(hit.snippet, hit.matchStart, searchedFor.length),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurface,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                }
                else -> Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AppIconView(AppIcon.SEARCH, tint = scheme.outline, size = 44.dp)
                    Text(
                        if (!readyForScope) "Preparing the index…" else "Type at least two letters to search every page.",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                        color = scheme.onBackground.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Text(
                        "Try “Kurukshetra”, “Droupadi”, or a place from the war.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onBackground.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.ScopeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.weight(1f).heightIn(min = 48.dp)
            .background(if (selected) scheme.primary else scheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 6.dp)
            .semantics { contentDescription = "Search in $label" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
    }
}

@Composable
private fun highlighted(snippet: String, matchStart: Int, matchLen: Int) =
    buildAnnotatedString {
        val start = matchStart.coerceIn(0, snippet.length)
        val end = (start + matchLen).coerceAtMost(snippet.length)
        append(snippet.substring(0, start))
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
            append(snippet.substring(start, end))
        }
        append(snippet.substring(end))
    }
