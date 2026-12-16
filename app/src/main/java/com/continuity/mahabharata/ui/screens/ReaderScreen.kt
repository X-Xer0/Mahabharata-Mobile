package com.continuity.mahabharata.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import com.continuity.mahabharata.ui.theme.Leaf
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(controller: AppController, onBack: () -> Unit, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    val volume = Book.volumeOf(page)
    var showJump by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(scheme.background)) {
        // --- top bar ---
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.semantics { contentDescription = "Back to home" },
            ) {
                Text("‹", fontSize = 26.sp, color = scheme.onBackground)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Volume ${volume.number} · ${volume.sectionsLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onBackground,
                    maxLines = 1,
                )
                Text(
                    "PDF page $page of $TOTAL_PAGES",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onBackground.copy(alpha = 0.75f),
                )
            }
            TextButton(
                onClick = { controller.toggleBookmark(page) },
                modifier = Modifier.semantics {
                    contentDescription = if (controller.isBookmarked(page)) "Remove bookmark from PDF page $page" else "Bookmark PDF page $page"
                },
            ) {
                AppIconView(
                    icon = if (controller.isBookmarked(page)) AppIcon.BOOKMARK_FILLED else AppIcon.BOOKMARK,
                    tint = if (controller.isBookmarked(page)) scheme.secondary else scheme.onBackground,
                    size = 24.dp,
                )
            }
            TextButton(onClick = onOpenSettings) {
                AppIconView(AppIcon.SETTINGS, tint = scheme.onBackground, size = 24.dp)
            }
        }

        // --- mode segmented control ---
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, scheme.outline, RoundedCornerShape(6.dp))
                .background(scheme.surfaceVariant.copy(alpha = 0.35f)),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ModeButton("Original", controller.mode == ReadMode.ORIGINAL) { controller.changeMode(ReadMode.ORIGINAL) }
            ModeButton("Text", controller.mode == ReadMode.TEXT) { controller.changeMode(ReadMode.TEXT) }
            ModeButton("Summary", controller.mode == ReadMode.SUMMARY) { controller.changeMode(ReadMode.SUMMARY) }
        }

        // --- page content ---
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (controller.mode) {
                ReadMode.ORIGINAL -> OriginalPage(controller)
                ReadMode.TEXT -> TextPage(controller)
                ReadMode.SUMMARY -> SummaryPage(controller)
            }
        }

        // --- bottom controls (thumb zone) ---
        HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            var scrubbing by remember { mutableStateOf<Float?>(null) }
            Text(
                scrubbing?.let { "PDF page ${it.roundToInt()} — Volume ${Book.volumeOf(it.roundToInt().coerceIn(1, TOTAL_PAGES)).number}" }
                    ?: "Volume ${volume.number} · ${volume.storyRange}",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onBackground.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Slider(
                value = (scrubbing ?: page.toFloat()),
                onValueChange = { scrubbing = it },
                onValueChangeFinished = {
                    scrubbing?.let { controller.goTo(it.roundToInt()) }
                    scrubbing = null
                },
                valueRange = 1f..TOTAL_PAGES.toFloat(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Scrub through the book by PDF page" },
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { controller.previousPage() },
                    enabled = page > 1,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("← Previous", style = MaterialTheme.typography.titleMedium, color = if (page > 1) scheme.onBackground else scheme.onBackground.copy(alpha = 0.35f))
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = scheme.surfaceVariant,
                    modifier = Modifier.clickable { showJump = true }
                        .semantics { contentDescription = "Jump to a PDF page" },
                ) {
                    Text(
                        "Page $page",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                TextButton(
                    onClick = { controller.nextPage() },
                    enabled = page < TOTAL_PAGES,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Next →", style = MaterialTheme.typography.titleMedium, color = if (page < TOTAL_PAGES) scheme.onBackground else scheme.onBackground.copy(alpha = 0.35f))
                }
            }
        }
    }

    if (showJump) {
        JumpSheet(
            controller = controller,
            onDismiss = { showJump = false },
            onDone = { showJump = false },
        )
    }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) scheme.primary else scheme.surfaceVariant.copy(alpha = 0f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .semantics { contentDescription = "$label mode" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) scheme.onPrimary else scheme.onBackground.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun OriginalPage(controller: AppController) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    var containerW by remember { mutableIntStateOf(0) }
    var containerH by remember { mutableIntStateOf(0) }
    // Zoom state lives in snapshot states read inside gesture handlers, so
    // pointerInput blocks stay keyed only by page and never restart
    // mid-pinch when the scale changes.
    val scaleState = remember(page) { mutableFloatStateOf(1f) }
    val offsetState = remember(page) { mutableStateOf(IntOffset.Zero) }
    val animX = remember { Animatable(0f) }
    var lastPage by remember { mutableIntStateOf(page) }

    val fitWidth = remember(containerW, controller.highQuality) {
        if (containerW <= 0) 0 else (containerW * if (controller.highQuality) 1.5f else 1.0f).toInt()
    }

    LaunchedEffect(page, fitWidth) {
        if (fitWidth > 0) controller.requestRender(page, fitWidth)
    }
    LaunchedEffect(page) {
        if (controller.pageAnimations && lastPage != page && lastPage != 0) {
            val dir = if (page > lastPage) 1f else -1f
            animX.snapTo(dir * 70f)
            animX.animateTo(0f, tween(240))
        }
        lastPage = page
    }

    val bitmap: Bitmap? = controller.pageBitmap.takeIf { controller.bitmapPage == page }
        ?: controller.pdf.cachedBitmap(page)

    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { containerW = it.width; containerH = it.height }
            .semantics { contentDescription = "Original printed page, PDF page $page of $TOTAL_PAGES. Swipe or tap the edges to turn the page. Pinch or double-tap to zoom." },
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Leaf.GoldSoft)
                Text(
                    "Opening the printed page…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onBackground.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        } else {
            val aspect = remember(bitmap) { bitmap.height.toFloat() / bitmap.width.toFloat() }
            fun clampOffset(o: IntOffset, s: Float): IntOffset {
                if (containerW == 0 || containerH == 0) return o
                val scaledW = containerW * s
                val scaledH = containerW * aspect * s
                val maxX = ((scaledW - containerW) / 2f).coerceAtLeast(0f)
                val maxY = ((scaledH - containerH) / 2f).coerceAtLeast(0f)
                return IntOffset(
                    o.x.coerceIn(-maxX.roundToInt(), maxX.roundToInt()),
                    o.y.coerceIn(-maxY.roundToInt(), maxY.roundToInt()),
                )
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    // One hand-rolled gesture loop owns swipe, pinch, pan,
                    // double-tap zoom and edge taps — separate detectors race
                    // each other, this one cannot. Keyed only by page.
                    .pointerInput(page) {
                      awaitPointerEventScope {
                        var downPos = Offset.Zero
                        var downTime = 0L
                        var lastPos = Offset.Zero
                        var lastCentroid = Offset.Zero
                        var lastDist = 0f
                        var pinching = false
                        var wasPinchingGesture = false
                        var lastTapTime = 0L
                        var lastTapPos = Offset.Zero
                        while (true) {
                            val event = awaitPointerEvent()
                            val changes = event.changes
                            val pressed = changes.filter { it.pressed }
                            val now = changes.firstOrNull()?.uptimeMillis ?: 0L
                            when {
                                event.type == androidx.compose.ui.input.pointer.PointerEventType.Press && pressed.size == 1 -> {
                                    downPos = pressed[0].position
                                    lastPos = pressed[0].position
                                    downTime = now
                                    pinching = false
                                    wasPinchingGesture = false
                                }
                                event.type == androidx.compose.ui.input.pointer.PointerEventType.Move -> {
                                    if (pressed.size >= 2) {
                                        val a = pressed[0].position; val b = pressed[1].position
                                        val centroid = (a + b) / 2f
                                        val dist = (a - b).getDistance()
                                        if (pinching && lastDist > 0f) {
                                            val zoomFactor = dist / lastDist
                                            val oldScale = scaleState.value
                                            val newScale = (oldScale * zoomFactor).coerceIn(1f, 5f)
                                            val cx = size.width / 2f; val cy = size.height / 2f
                                            val c = Offset(centroid.x - cx, centroid.y - cy)
                                            val panDelta = centroid - lastCentroid
                                            val o = offsetState.value
                                            val nx = panDelta.x + c.x - (c.x - o.x) * (newScale / oldScale)
                                            val ny = panDelta.y + c.y - (c.y - o.y) * (newScale / oldScale)
                                            scaleState.value = newScale
                                            offsetState.value = clampOffset(IntOffset(nx.roundToInt(), ny.roundToInt()), newScale)
                                            if (newScale <= 1.01f) { scaleState.value = 1f; offsetState.value = IntOffset.Zero }
                                        }
                                        pinching = true
                                        wasPinchingGesture = true
                                        lastCentroid = centroid; lastDist = dist
                                        changes.forEach { it.consume() }
                                    } else if (pressed.size == 1) {
                                        val pos = pressed[0].position
                                        if (pinching) {
                                            // one finger lifted mid-pinch: re-anchor, no jump
                                            pinching = false
                                            lastPos = pos
                                        } else if (scaleState.value > 1.05f) {
                                            val o = offsetState.value
                                            offsetState.value = clampOffset(
                                                IntOffset(o.x + (pos.x - lastPos.x).roundToInt(), o.y + (pos.y - lastPos.y).roundToInt()),
                                                scaleState.value,
                                            )
                                            changes.forEach { it.consume() }
                                        }
                                        lastPos = pos
                                    }
                                }
                                event.type == androidx.compose.ui.input.pointer.PointerEventType.Release && pressed.isEmpty() -> {
                                    val upPos = changes.firstOrNull()?.position ?: downPos
                                    val dx = upPos.x - downPos.x
                                    val dy = upPos.y - downPos.y
                                    val isTap = now - downTime < 350L && kotlin.math.abs(dx) < 24f && kotlin.math.abs(dy) < 24f && !pinching && !wasPinchingGesture
                                    if (isTap) {
                                        val isDouble = now - lastTapTime < 320L &&
                                            (upPos - lastTapPos).getDistance() < 140f
                                        if (isDouble) {
                                            lastTapTime = 0L
                                            if (scaleState.value > 1.05f) {
                                                scaleState.value = 1f; offsetState.value = IntOffset.Zero
                                            } else {
                                                val target = 2.5f
                                                val cx = size.width / 2f; val cy = size.height / 2f
                                                offsetState.value = clampOffset(
                                                    IntOffset(((cx - upPos.x) * (target - 1f)).roundToInt(), ((cy - upPos.y) * (target - 1f)).roundToInt()),
                                                    target,
                                                )
                                                scaleState.value = target
                                                val fit = (containerW * if (controller.highQuality) 1.5f else 1.0f).toInt()
                                                if (fit > 0) controller.requestRender(page, (fit * target).roundToInt().coerceAtMost(1920), prefetchAfter = false)
                                            }
                                        } else {
                                            lastTapTime = now; lastTapPos = upPos
                                            if (scaleState.value <= 1.05f) {
                                                when {
                                                    upPos.x < size.width * 0.14f -> controller.previousPage()
                                                    upPos.x > size.width * 0.86f -> controller.nextPage()
                                                }
                                            }
                                        }
                                    } else if (!pinching && !wasPinchingGesture && scaleState.value <= 1.05f) {
                                        val threshold = size.width * 0.16f
                                        when {
                                            dx < -threshold -> controller.nextPage()
                                            dx > threshold -> controller.previousPage()
                                        }
                                    }
                                    if (pinching) {
                                        val fit = (containerW * if (controller.highQuality) 1.5f else 1.0f).toInt()
                                        if (fit > 0 && scaleState.value > 1.5f) {
                                            controller.requestRender(page, (fit * scaleState.value).roundToInt().coerceAtMost(1920), prefetchAfter = false)
                                        }
                                    }
                                    pinching = false
                                }
                            }
                        }
                      }
                    }
                    .graphicsLayer {
                        scaleX = scaleState.value; scaleY = scaleState.value
                        translationX = offsetState.value.x + animX.value
                        translationY = offsetState.value.y.toFloat()
                        clip = false
                    },
            )
        }
    }
}

@Composable
private fun TextPage(controller: AppController) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    val fontSize = when (controller.textScaleStep) { 0 -> 16.sp; 2 -> 22.sp; else -> 19.sp }
    Box(Modifier.fillMaxSize().background(scheme.surface)) {
        if (!controller.textLoaded) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = scheme.primary)
                Text("Loading the book's words…", modifier = Modifier.padding(top = 12.dp), color = scheme.onSurfaceVariant)
            }
            return@Box
        }
        val text = remember(page) { controller.text.textOf(page) }
        val textScroll = remember(page) { ScrollState(0) }
        if (text.isBlank()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                LotusDivider(color = scheme.outline)
                Text(
                    "No text layer on this page",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.primary,
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                )
                Text(
                    "This PDF page is a painting, map, family tree or blank in the printed book, so it carries no extractable words. Nothing is missing from the book — open Original to see the page exactly as printed.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Button(
                    onClick = { controller.changeMode(ReadMode.ORIGINAL) },
                    modifier = Modifier.padding(top = 20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                ) { Text("See the original page") }
            }
        } else {
            SelectionContainer {
                Text(
                    text = text,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.62f,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Justify,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(textScroll)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryPage(controller: AppController) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    val volume = Book.volumeOf(page)
    val fontSize = when (controller.textScaleStep) { 0 -> 17.sp; 2 -> 23.sp; else -> 20.sp }
    Box(Modifier.fillMaxSize().background(scheme.background).padding(14.dp)) {
        if (!controller.summariesLoaded) {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = Leaf.GoldSoft)
                Text("Loading this page's summary…", modifier = Modifier.padding(top = 12.dp), color = scheme.onBackground)
            }
            return@Box
        }
        val s = controller.summaries.of(page)
        LeafCard(Modifier.fillMaxSize()) {
            val summaryScroll = remember(page) { ScrollState(0) }
            Column(
                Modifier.fillMaxSize().verticalScroll(summaryScroll).padding(horizontal = 18.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LotusDivider(color = scheme.outline)
                Text(
                    s?.heading.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = scheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp),
                )
                val kindLabel = (s?.kind ?: "").replace('-', ' ').replaceFirstChar { it.uppercase() }
                Text(
                    "Volume ${volume.number} · PDF page $page · $kindLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 14.dp).width(120.dp))
                SelectionContainer {
                    Text(
                        s?.summary.orEmpty(),
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.7f,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 14.dp).width(120.dp))
                Text(
                    "One paragraph for this printed page, in the project's Style A retelling. For the book's own words and pictures, use Text or Original.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = { controller.changeMode(ReadMode.ORIGINAL) },
                    modifier = Modifier.padding(top = 14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                ) { Text("Open the original page") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JumpSheet(controller: AppController, onDismiss: () -> Unit, onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var input by remember { mutableStateOf(controller.currentPage.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var scrub by remember { mutableFloatStateOf(controller.currentPage.toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Go to PDF page", style = MaterialTheme.typography.titleLarge, color = scheme.primary)
            Text(
                "Pages are numbered by the PDF (1–$TOTAL_PAGES), the count behind every summary and ledger entry.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.filter { c -> c.isDigit() }; error = null },
                    label = { Text("PDF page") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val n = input.toIntOrNull()
                        if (n == null || n !in 1..TOTAL_PAGES) {
                            error = "Enter a page between 1 and $TOTAL_PAGES"
                        } else {
                            controller.goTo(n); onDone()
                        }
                    },
                    modifier = Modifier.padding(start = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                ) { Text("Go") }
            }
            if (error != null) {
                Text(error!!, color = scheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                "Or slide: PDF page ${scrub.roundToInt()}",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            Slider(
                value = scrub,
                onValueChange = { scrub = it },
                onValueChangeFinished = { controller.goTo(scrub.roundToInt()); onDone() },
                valueRange = 1f..TOTAL_PAGES.toFloat(),
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Volumes", style = MaterialTheme.typography.titleMedium, color = scheme.primary, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            LazyColumn(Modifier.height(170.dp)) {
                items(Book.volumes) { v ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { controller.goTo(v.startPage); onDone() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Volume ${v.number}", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface, modifier = Modifier.weight(1f))
                        Text("${v.startPage}–${v.endPage}", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                }
            }
            Text("Landmarks", style = MaterialTheme.typography.titleMedium, color = scheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
            LazyColumn(Modifier.height(150.dp).padding(bottom = 24.dp)) {
                items(Book.landmarks) { (label, page) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { controller.goTo(page); onDone() }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                        Text("p. $page", style = MaterialTheme.typography.bodyMedium, color = scheme.secondary)
                    }
                }
            }
        }
    }
}
