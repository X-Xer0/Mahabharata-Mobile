package com.continuity.mahabharata.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.continuity.mahabharata.domain.Book
import com.continuity.mahabharata.domain.ReadMode
import com.continuity.mahabharata.domain.TOTAL_PAGES
import com.continuity.mahabharata.domain.footnotes
import com.continuity.mahabharata.domain.reflowText
import com.continuity.mahabharata.ui.AppController
import com.continuity.mahabharata.ui.components.AppIcon
import com.continuity.mahabharata.ui.components.AppIconView
import com.continuity.mahabharata.ui.components.LeafCard
import com.continuity.mahabharata.ui.components.LotusDivider
import com.continuity.mahabharata.ui.components.MusicButton
import com.continuity.mahabharata.ui.components.readingGestures
import com.continuity.mahabharata.ui.theme.Leaf
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    controller: AppController,
    immersive: Boolean,
    toggle: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    var showJump by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().background(scheme.background)) {
        if (!immersive) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Back to home" }) {
                    AppIconView(AppIcon.BACK, tint = scheme.onBackground)
                }
                MusicButton(controller.audio)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        Book.volumeOf(page).title,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "$page / $TOTAL_PAGES",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onBackground.copy(alpha = .8f),
                        textAlign = TextAlign.Center,
                    )
                }
                val marked = controller.isBookmarked(page)
                IconButton(
                    onClick = { controller.toggleBookmark(page) },
                    modifier = Modifier.semantics {
                        contentDescription = if (marked) "Remove bookmark from PDF page $page" else "Bookmark PDF page $page"
                    },
                ) {
                    AppIconView(
                        if (marked) AppIcon.BOOKMARK_FILLED else AppIcon.BOOKMARK,
                        tint = if (marked) Leaf.LampGold else scheme.onBackground,
                    )
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.semantics { contentDescription = "Settings" }) {
                    AppIconView(AppIcon.SETTINGS, tint = scheme.onBackground)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, scheme.outline, RoundedCornerShape(6.dp))
                    .background(scheme.surfaceVariant),
            ) {
                for (mode in ReadMode.entries) {
                    val label = mode.name.lowercase().replaceFirstChar { it.uppercase() }
                    val active = controller.mode == mode
                    Box(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .background(if (active) scheme.primary else scheme.surfaceVariant)
                            .selectable(active, role = Role.Tab) { controller.changeMode(mode) }
                            .semantics { contentDescription = "$label mode" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label, style = MaterialTheme.typography.labelLarge,
                            color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        val action = if (immersive) "Show reading controls" else "Read full screen"
        val gestures = if (controller.mode == ReadMode.ORIGINAL) Modifier else
            Modifier.readingGestures(page to controller.mode, toggle) { controller.goTo(page + it) }
        Box(
            Modifier.weight(1f).fillMaxWidth().clipToBounds().then(gestures)
                .semantics { customActions = listOf(CustomAccessibilityAction(action) { toggle(); true }) },
        ) {
            when (controller.mode) {
                ReadMode.ORIGINAL -> OriginalPage(controller, toggle)
                ReadMode.TEXT -> TextPage(controller)
                ReadMode.SUMMARY -> SummaryPage(controller, immersive)
            }
        }
        if (!immersive) {
            HorizontalDivider(color = scheme.outline.copy(alpha = .5f))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PageTurn("Previous", page > 1) { controller.previousPage() }
                Surface(
                    onClick = { showJump = true },
                    shape = RoundedCornerShape(6.dp),
                    color = scheme.surfaceVariant,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        .semantics { contentDescription = "Jump to a PDF page" },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Page $page", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, textAlign = TextAlign.Center)
                    }
                }
                PageTurn("Next", page < TOTAL_PAGES) { controller.nextPage() }
            }
        }
    }
    if (showJump) JumpSheet(controller, onDismiss = { showJump = false }, onDone = { showJump = false })
}

@Composable
private fun RowScope.PageTurn(label: String, enabled: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.onBackground
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = color, disabledContentColor = color.copy(alpha = .4f)),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OriginalPage(controller: AppController, toggle: () -> Unit) {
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
                val scaledW = minOf(containerW.toFloat(), containerH / aspect) * s
                val scaledH = scaledW * aspect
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
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page) {
                        detectTapGestures(
                            onTap = { pos ->
                                when {
                                    scaleState.floatValue <= 1f && pos.x < size.width * .14f -> controller.previousPage()
                                    scaleState.floatValue <= 1f && pos.x > size.width * .86f -> controller.nextPage()
                                    else -> toggle()
                                }
                            },
                            onDoubleTap = { pos ->
                                val target = if (scaleState.floatValue > 1f) 1f else 2.5f
                                scaleState.floatValue = target
                                offsetState.value = clampOffset(
                                    IntOffset(
                                        ((size.width / 2f - pos.x) * (target - 1f)).roundToInt(),
                                        ((size.height / 2f - pos.y) * (target - 1f)).roundToInt(),
                                    ), target,
                                )
                                if (target > 1f) controller.requestRender(page, 1920, prefetchAfter = false)
                            },
                        )
                    }
                    // Consume motion only after touch slop so a drag cancels tap detection.
                    .pointerInput(page) {
                        awaitEachGesture {
                            val start = awaitFirstDown(requireUnconsumed = false)
                            var transformed = false
                            var dragged = false
                            do {
                                val event = awaitPointerEvent()
                                val point = event.changes.first()
                                val delta = point.position - start.position
                                transformed = transformed || event.changes.size > 1
                                dragged = dragged || transformed || delta.getDistance() > viewConfiguration.touchSlop
                                if (dragged) {
                                    val old = scaleState.floatValue
                                    val scale = (old * event.calculateZoom()).coerceIn(1f, 5f)
                                    val center = event.calculateCentroid(useCurrent = false) - Offset(size.width / 2f, size.height / 2f)
                                    val offset = offsetState.value
                                    val pan = event.calculatePan()
                                    if (scale > 1f && center.isSpecified) {
                                        offsetState.value = clampOffset(
                                            IntOffset(
                                                (pan.x + center.x - (center.x - offset.x) * scale / old).roundToInt(),
                                                (pan.y + center.y - (center.y - offset.y) * scale / old).roundToInt(),
                                            ), scale,
                                        )
                                    } else offsetState.value = IntOffset.Zero
                                    scaleState.floatValue = scale
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) {
                                        if (transformed && scale > 1.5f) {
                                            controller.requestRender(page, 1920, prefetchAfter = false)
                                        } else if (!transformed && scale == 1f &&
                                            abs(delta.x) > size.width * .16f && abs(delta.x) > abs(delta.y)) {
                                            controller.goTo(page + if (delta.x < 0) 1 else -1)
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .graphicsLayer {
                        scaleX = scaleState.floatValue; scaleY = scaleState.floatValue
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
    Box(Modifier.fillMaxSize().background(scheme.surface), contentAlignment = Alignment.TopCenter) {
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
        val text = remember(page) { reflowText(controller.text.textOf(page)) }
        val textScroll = rememberSaveable(page, saver = ScrollState.Saver) { ScrollState(0) }
        if (text.isBlank()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(textScroll).padding(24.dp),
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
                    text = remember(text) {
                        buildAnnotatedString {
                            append(text)
                            for (note in footnotes.findAll(text)) {
                                addStyle(
                                    SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = .72.em),
                                    note.range.first, note.range.last + 1,
                                )
                            }
                        }
                    },
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.62f,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .widthIn(max = 720.dp).fillMaxSize()
                        .verticalScroll(textScroll)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryPage(controller: AppController, immersive: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val page = controller.currentPage
    val volume = Book.volumeOf(page)
    val fontSize = when (controller.textScaleStep) { 0 -> 17.sp; 2 -> 23.sp; else -> 20.sp }
    Box(Modifier.fillMaxSize().background(if (immersive) scheme.surface else scheme.background).padding(if (immersive) 0.dp else 8.dp), contentAlignment = Alignment.TopCenter) {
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
        val summaryScroll = rememberSaveable(page, saver = ScrollState.Saver) { ScrollState(0) }
        LeafCard(Modifier.widthIn(max = 720.dp).fillMaxSize(), plain = immersive) {
            Column(
                Modifier.fillMaxSize().verticalScroll(summaryScroll).padding(horizontal = 16.dp, vertical = 20.dp),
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
                Text(
                    "Volume ${volume.number} · PDF page $page",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 14.dp).width(120.dp))
                SelectionContainer {
                    Text(
                        s?.summary.orEmpty(),
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.55f,
                        color = scheme.onSurface,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 14.dp).width(120.dp))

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
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var scrub by remember { mutableFloatStateOf(controller.currentPage.toFloat()) }

    fun submit() {
        val n = input.toIntOrNull()
        if (n == null || n !in 1..TOTAL_PAGES) {
            error = "Enter a page between 1 and $TOTAL_PAGES"
        } else {
            controller.goTo(n)
            onDone()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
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
                    placeholder = { Text(controller.currentPage.toString()) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    isError = error != null,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = ::submit,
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
