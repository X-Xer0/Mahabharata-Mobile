package com.continuity.mahabharata.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.continuity.mahabharata.ui.theme.Leaf

/** The web reader's lotus ornament, redrawn in Canvas: gold line, lotus,
 *  gold line. Calm, small, and reused on home/reader/empty states. */
@Composable
fun LotusDivider(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.outline) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(color.copy(alpha = 0.65f)))
        Canvas(
            Modifier.padding(horizontal = 10.dp).size(width = 34.dp, height = 22.dp)
                .semantics { contentDescription = "Lotus ornament" }
        ) {
            val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            val cx = size.width / 2f
            val baseY = size.height * 0.92f
            fun petal(angle: Float, len: Float, wid: Float) {
                rotate(degrees = angle, pivot = Offset(cx, baseY)) {
                    val p = Path().apply {
                        moveTo(cx, baseY)
                        quadraticTo(cx - wid, baseY - len * 0.55f, cx, baseY - len)
                        quadraticTo(cx + wid, baseY - len * 0.55f, cx, baseY)
                        close()
                    }
                    drawPath(p, color, style = stroke)
                }
            }
            petal(-38f, size.height * 0.78f, size.width * 0.20f)
            petal(38f, size.height * 0.78f, size.width * 0.20f)
            petal(0f, size.height * 1.02f, size.width * 0.22f)
            val arc = Path().apply {
                moveTo(cx - size.width * 0.42f, baseY - size.height * 0.16f)
                quadraticTo(cx, baseY + size.height * 0.18f, cx + size.width * 0.42f, baseY - size.height * 0.16f)
            }
            drawPath(arc, color, style = stroke)
        }
        Box(Modifier.weight(1f).height(1.dp).background(color.copy(alpha = 0.65f)))
    }
}

/** A parchment leaf: the web reader's page card (gold rule). */
@Composable
fun LeafCard(modifier: Modifier = Modifier, plain: Boolean = false, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = scheme.surface,
        contentColor = scheme.onSurface,
        shape = RoundedCornerShape(if (plain) 0.dp else 4.dp),
        shadowElevation = if (plain) 0.dp else 6.dp,
        border = if (plain) null else BorderStroke(1.5.dp, scheme.outline),
    ) {
        Box(
            Modifier.padding(6.dp)
        ) { content() }
    }
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Column(modifier) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = androidx.compose.ui.unit.TextUnit(1.2f, androidx.compose.ui.unit.TextUnitType.Sp),
            ),
            color = Leaf.GoldSoft,
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onBackground.copy(alpha = .85f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun PageChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
    }
}

enum class AppIcon { BACK, MUSIC, PLAY, PAUSE, HOME, BOOK, SEARCH, LIBRARY, SETTINGS, BOOKMARK, BOOKMARK_FILLED, CLOSE, MENU }

/** Quiet line icons drawn to match the book's ornament language. */
@Composable
fun AppIconView(icon: AppIcon, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current, size: Dp = 24.dp) {
    Canvas(modifier.size(size)) {
        val sw = 1.9.dp.toPx()
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        val w = this.size.width; val h = this.size.height
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(x1 * w, y1 * h), Offset(x2 * w, y2 * h), sw, StrokeCap.Round)
        when (icon) {
            AppIcon.BACK -> {
                line(.63f, .19f, .32f, .5f)
                line(.32f, .5f, .63f, .81f)
            }
            AppIcon.MUSIC -> {
                line(.32f, .70f, .32f, .27f)
                line(.32f, .27f, .81f, .15f)
                line(.81f, .15f, .81f, .60f)
                drawCircle(tint, .135f * w, Offset(.21f * w, .74f * h))
                drawCircle(tint, .135f * w, Offset(.70f * w, .64f * h))
            }
            AppIcon.PLAY -> drawPath(Path().apply {
                moveTo(.28f * w, .15f * h)
                lineTo(.83f * w, .5f * h)
                lineTo(.28f * w, .85f * h)
                close()
            }, tint)
            AppIcon.PAUSE -> {
                line(.34f, .20f, .34f, .8f)
                line(.66f, .20f, .66f, .8f)
            }
            AppIcon.HOME -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.52f); lineTo(w * 0.5f, h * 0.20f); lineTo(w * 0.82f, h * 0.52f)
                    moveTo(w * 0.27f, h * 0.45f); lineTo(w * 0.27f, h * 0.84f); lineTo(w * 0.73f, h * 0.84f); lineTo(w * 0.73f, h * 0.45f)
                }
                drawPath(p, tint, style = stroke)
            }
            AppIcon.BOOK -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.28f)
                    quadraticTo(w * 0.34f, h * 0.16f, w * 0.16f, h * 0.20f)
                    lineTo(w * 0.16f, h * 0.82f)
                    quadraticTo(w * 0.34f, h * 0.78f, w * 0.5f, h * 0.86f)
                    quadraticTo(w * 0.66f, h * 0.78f, w * 0.84f, h * 0.82f)
                    lineTo(w * 0.84f, h * 0.20f)
                    quadraticTo(w * 0.66f, h * 0.16f, w * 0.5f, h * 0.28f)
                }
                drawPath(p, tint, style = stroke)
                line(0.5f, 0.28f, 0.5f, 0.86f)
            }
            AppIcon.SEARCH -> {
                drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                line(0.62f, 0.62f, 0.84f, 0.84f)
            }
            AppIcon.LIBRARY -> {
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.14f); lineTo(w * 0.76f, h * 0.14f)
                    lineTo(w * 0.76f, h * 0.86f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.24f, h * 0.86f); close()
                }
                drawPath(p, tint, style = stroke)
            }
            AppIcon.SETTINGS -> {
                drawCircle(tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                for (i in 0 until 8) {
                    val a = (Math.PI * i / 4.0)
                    val x1 = 0.5f + (0.20f * kotlin.math.cos(a)).toFloat()
                    val y1 = 0.5f + (0.20f * kotlin.math.sin(a)).toFloat()
                    val x2 = 0.5f + (0.30f * kotlin.math.cos(a)).toFloat()
                    val y2 = 0.5f + (0.30f * kotlin.math.sin(a)).toFloat()
                    line(x1, y1, x2, y2)
                }
            }
            AppIcon.BOOKMARK, AppIcon.BOOKMARK_FILLED -> {
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.12f); lineTo(w * 0.72f, h * 0.12f)
                    lineTo(w * 0.72f, h * 0.88f); lineTo(w * 0.5f, h * 0.68f); lineTo(w * 0.28f, h * 0.88f); close()
                }
                if (icon == AppIcon.BOOKMARK_FILLED) drawPath(p, tint) else drawPath(p, tint, style = stroke)
            }
            AppIcon.CLOSE -> { line(0.25f, 0.25f, 0.75f, 0.75f); line(0.75f, 0.25f, 0.25f, 0.75f) }
            AppIcon.MENU -> { line(0.2f, 0.3f, 0.8f, 0.3f); line(0.2f, 0.5f, 0.8f, 0.5f); line(0.2f, 0.7f, 0.8f, 0.7f) }
        }
    }
}
