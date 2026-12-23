package com.example.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.model.ResolvedKeyboardPalette
import com.example.data.model.normalizeDecorationOrder
import com.example.ui.theme.readableColor
import com.example.ui.theme.LocalBayanFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun ArabicDecorationPanel(
    styles: List<String>,
    selectedIndex: Int,
    order: List<Int>,
    onMove: (Int, Int) -> Unit,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    decorationEnabled: Boolean,
    onToggleDecorationEnabled: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit
) {
    val ordered = remember(styles, order) { listOf(0) + normalizeDecorationOrder(order, styles.size) }
    val selectedPosition = ordered.indexOf(selectedIndex).coerceAtLeast(0)
    var movingStyle by remember { mutableStateOf<Int?>(null) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedPosition.coerceIn(0, styles.lastIndex.coerceAtLeast(0)))
    var draggedStyle by remember { mutableStateOf<Int?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragTarget by remember { mutableIntStateOf(0) }
    var hasDragged by remember { mutableStateOf(false) }
    val edge = with(LocalDensity.current) { 36.dp.toPx() }
    fun targetAt(y: Float): Int? = listState.layoutInfo.visibleItemsInfo
        .filter { it.index > 0 }
        .minByOrNull { abs(it.offset + it.size / 2f - y) }?.index
    LaunchedEffect(draggedStyle) {
        while (draggedStyle != null) {
            val heightPx = listState.layoutInfo.viewportSize.height.toFloat()
            val amount = when {
                hasDragged && dragY < edge && listState.canScrollBackward -> -edge / 4
                hasDragged && dragY > heightPx - edge && listState.canScrollForward -> edge / 4
                else -> 0f
            }
            if (amount != 0f) {
                listState.scrollBy(amount)
                targetAt(dragY)?.let { dragTarget = it }
            }
            delay(16)
        }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .background(palette.background)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = if (isArabicUi) Alignment.End else Alignment.Start
                    ) {
                        Text(
                            text = if (isArabicUi) "زخرفة الكتابة" else "Text decoration",
                            color = palette.text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1
                        )
                        Text(
                            text = if (selectedIndex == 0) {
                                if (isArabicUi) "بدون زخرفة" else "No decoration"
                            } else if (!decorationEnabled) {
                                if (isArabicUi) "النمط $selectedPosition محفوظ — موقوف" else "Style $selectedPosition saved — paused"
                            } else {
                                if (isArabicUi) "النمط $selectedPosition مفعّل للكتابة التالية" else "Style $selectedPosition is active for new typing"
                            },
                            color = palette.text.copy(alpha = 0.68f),
                            fontSize = 9.sp,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isArabicUi) "إغلاق" else "Close",
                            tint = palette.text,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (decorationEnabled) {
                        if (isArabicUi) "إيقاف الزخرفة" else "Pause decoration"
                    } else {
                        if (isArabicUi) "تشغيل الزخرفة" else "Resume decoration"
                    },
                    color = palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = LocalBayanFontFamily.current,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = decorationEnabled,
                    onCheckedChange = onToggleDecorationEnabled
                )
            }

            if (movingStyle == null) {
                Text(
                    if (isArabicUi) "اضغط مطولاً على النمط واسحبه لتغيير ترتيبه" else "Touch and hold a style, then drag to reorder",
                    color = palette.text.copy(alpha = 0.75f), fontSize = 10.sp, maxLines = 1
                )
            }

            movingStyle?.let { styleId ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (isArabicUi) "انقل إلى:" else "Move to:",
                        color = palette.text, fontSize = 11.sp
                    )
                    LazyRow(
                        state = rememberLazyListState(initialFirstVisibleItemIndex = (ordered.indexOf(styleId) - 1).coerceAtLeast(0)),
                        modifier = Modifier.weight(1f).testTag("decoration_positions"),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(ordered.size - 1) { index ->
                            val position = index + 1
                            TextButton(
                                onClick = { onMove(styleId, position); movingStyle = null },
                                modifier = Modifier.testTag("decoration_position_$position"),
                                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                            ) {
                                Text("$position", color = readableColor(palette.accent, palette.background), fontSize = 12.sp)
                            }
                        }
                    }
                    IconButton(onClick = { movingStyle = null }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Close, if (isArabicUi) "إلغاء النقل" else "Cancel move", tint = palette.text)
                    }
                }
            }

            Box(
                Modifier.fillMaxWidth().weight(1f).testTag("decoration_drag_area")
                    .pointerInput(ordered) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val held = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                var valid = true
                                while (valid) {
                                    val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                        .firstOrNull { it.id == down.id }
                                    valid = change != null && change.pressed && !change.isConsumed &&
                                        (change.position - down.position).getDistance() <= viewConfiguration.touchSlop
                                }
                                false
                            } ?: true
                            if (!held) return@awaitEachGesture
                            val item = listState.layoutInfo.visibleItemsInfo.firstOrNull {
                                down.position.y >= it.offset && down.position.y < it.offset + it.size && it.index > 0
                            } ?: return@awaitEachGesture
                            draggedStyle = ordered.getOrNull(item.index)
                            dragY = down.position.y
                            dragTarget = item.index
                            hasDragged = false
                            movingStyle = null
                            var released = false
                            try {
                                while (true) {
                                    val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                        .firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        released = true
                                        break
                                    }
                                    dragY = change.position.y.coerceIn(0f, listState.layoutInfo.viewportSize.height.toFloat())
                                    if ((change.position - down.position).getDistance() > 0f) hasDragged = true
                                    targetAt(dragY)?.let { dragTarget = it }
                                    change.consume()
                                }
                            } finally {
                                if (released && hasDragged) {
                                    draggedStyle?.let { if (dragTarget in 1 until ordered.size) onMove(it, dragTarget) }
                                }
                                draggedStyle = null
                            }
                        }
                    }
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(ordered, key = { _, styleId -> styleId }) { position, styleId ->
                    val label = if (styleId == 0) styles[0] else
                        "$position- " + styles[styleId].replaceFirst(Regex("^\\s*\\d+\\s*[-–]\\s*"), "")
                    val selected = selectedIndex == styleId
                    Surface(
                        onClick = {
                            onSelect(styleId)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) palette.accent.copy(alpha = 0.17f) else palette.key,
                        contentColor = palette.text,
                        border = BorderStroke(
                            1.dp,
                            if (selected) palette.accent.copy(alpha = 0.95f)
                            else palette.specialKey.copy(alpha = 0.52f)
                        ),
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth().testTag("decoration_item_$styleId")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = label,
                                color = palette.text,
                                fontSize = 12.sp,
                                fontFamily = LocalBayanFontFamily.current,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (styleId != 0) {
                                TextButton(
                                    onClick = { movingStyle = styleId },
                                    modifier = Modifier.testTag("decoration_move_$styleId"),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text(if (isArabicUi) "نقل" else "Move", color = readableColor(palette.accent,
                                        if (selected) palette.accent.copy(alpha = .17f) else palette.key, palette.background), fontSize = 11.sp)
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = if (isArabicUi) "النمط الحالي" else "Current style",
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            draggedStyle?.let { styleId ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.key,
                    border = BorderStroke(2.dp, palette.accent),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                        .offset { IntOffset(0, (dragY - edge / 2).roundToInt().coerceAtLeast(0)) }
                        .testTag("decoration_drag_preview")
                ) {
                    Text("$dragTarget- " + styles[styleId].replaceFirst(Regex("^\\s*\\d+\\s*[-–]\\s*"), ""),
                        color = palette.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                }
            }
            }
        }
    }
}
