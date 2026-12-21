package com.txtly.app.ui.screens.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.txtly.app.R
import kotlin.math.abs
import kotlin.math.roundToInt

private data class FormatAction(
    val iconRes: Int?,
    val label: String?,
    val description: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

@Composable
fun EditorFormattingBar(
    markdown: Boolean,
    twoRows: Boolean,
    onToggleRows: () -> Unit,
    canCutCopy: Boolean,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onHeading: () -> Unit,
    onBulletList: () -> Unit,
    onNumberedList: () -> Unit,
    onInlineCode: () -> Unit,
    onLink: () -> Unit,
    onStrike: () -> Unit,
    onQuote: () -> Unit,
    onCodeBlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cut = FormatAction(R.drawable.ic_cut, null, stringResource(R.string.cut), canCutCopy, onCut)
    val copy = FormatAction(R.drawable.ic_copy, null, stringResource(R.string.copy), canCutCopy, onCopy)
    val paste = FormatAction(R.drawable.ic_paste, null, stringResource(R.string.paste), true, onPaste)
    val row1 = if (!markdown) listOf(cut, copy, paste) else listOf(
        cut,
        copy,
        paste,
        FormatAction(R.drawable.ic_format_bold, null, stringResource(R.string.fmt_bold), true, onBold),
        FormatAction(R.drawable.ic_format_italic, null, stringResource(R.string.fmt_italic), true, onItalic),
        FormatAction(R.drawable.ic_format_heading, null, stringResource(R.string.fmt_heading), true, onHeading)
    )
    val row2 = listOf(
        FormatAction(R.drawable.ic_format_bullet, null, stringResource(R.string.fmt_bullet_list), true, onBulletList),
        FormatAction(R.drawable.ic_format_code, null, stringResource(R.string.fmt_inline_code), true, onInlineCode),
        FormatAction(R.drawable.ic_format_link, null, stringResource(R.string.fmt_link), true, onLink),
        FormatAction(R.drawable.ic_format_strike, null, stringResource(R.string.fmt_strike), true, onStrike),
        FormatAction(R.drawable.ic_format_numbered, null, stringResource(R.string.fmt_numbered_list), true, onNumberedList),
        FormatAction(R.drawable.ic_format_quote, null, stringResource(R.string.fmt_quote), true, onQuote),
        FormatAction(R.drawable.ic_format_code_block, null, stringResource(R.string.fmt_code_block), true, onCodeBlock)
    )
    val expandDesc = stringResource(R.string.fmt_expand_rows)
    val collapseDesc = stringResource(R.string.fmt_collapse_rows)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(4.dp)) {
            val cellWidth = maxWidth / 7
            val scrollState = rememberScrollState()
            val density = LocalDensity.current

            LaunchedEffect(scrollState.isScrollInProgress) {
                if (!scrollState.isScrollInProgress) {
                    kotlinx.coroutines.delay(40)
                    val cellPx = with(density) { cellWidth.toPx() }
                    if (cellPx > 0f) {
                        val target = (scrollState.value / cellPx).roundToInt() * cellPx
                        val clamped = target.coerceIn(0f, scrollState.maxValue.toFloat())
                        if (abs(clamped - scrollState.value) > 1f) {
                            scrollState.animateScrollTo(clamped.toInt())
                        }
                    }
                }
            }
            LaunchedEffect(twoRows) {
                if (twoRows) scrollState.scrollTo(0)
            }

            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(40.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.width(cellWidth * 6).height(40.dp).clipToBounds(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (markdown) {
                                Row(
                                    if (twoRows) Modifier else Modifier.horizontalScroll(scrollState)
                                ) {
                                    row1.forEach { action ->
                                        BarButton(action, cellWidth)
                                    }
                                }
                            } else {
                                Row {
                                    row1.forEach { action -> BarButton(action, cellWidth) }
                                }
                            }
                        }
                        Box(
                            Modifier.width(cellWidth).height(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (markdown) {
                                ToggleRowsButton(
                                    twoRows = twoRows,
                                    description = if (twoRows) collapseDesc else expandDesc,
                                    onClick = onToggleRows
                                )
                            }
                        }
                    }
                    if (markdown) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = cellWidth * 6)
                                .width(1.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        )
                    }
                }
                if (markdown) {
                    AnimatedVisibility(
                        visible = twoRows,
                        enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)) + fadeIn(tween(180)),
                        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(120))
                    ) {
                        Row(
                            Modifier.fillMaxWidth().height(40.dp).padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row2.forEach { action -> BarButton(action, cellWidth) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarButton(action: FormatAction, width: Dp) {
    val tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (action.enabled) 1f else 0.35f)
    Box(
        modifier = Modifier.width(width).height(40.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = action.onClick,
            enabled = action.enabled,
            modifier = Modifier
                .size(38.dp)
                .semantics { contentDescription = action.description }
        ) {
            if (action.iconRes != null) {
                Icon(
                    painterResource(action.iconRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    action.label ?: "",
                    color = tint,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ToggleRowsButton(twoRows: Boolean, description: String, onClick: () -> Unit) {
    val tint = if (twoRows) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(38.dp)
                .semantics { contentDescription = description }
        ) {
            Icon(
                painterResource(if (twoRows) R.drawable.ic_unfold_less else R.drawable.ic_unfold_more),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
