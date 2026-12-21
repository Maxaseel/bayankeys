package com.example.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuickInputTool
import com.example.data.model.ResolvedKeyboardPalette
import com.example.ui.theme.LocalBayanFontFamily
import com.example.ui.theme.readableColor
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun KeyboardTextEditPanel(
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    onTool: (QuickInputTool, Boolean) -> Unit,
    onEnter: () -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    var selecting by remember { mutableStateOf(false) }
    val dispatch: (QuickInputTool) -> Unit = { onTool(it, selecting) }
    val latestDispatch by rememberUpdatedState(dispatch)
    val direction = if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
    val accent = if (palette.isDark) Color(0xFF5389F7) else Color(0xFF2159BA)
    val padColor = lerp(palette.background, if (palette.isDark) Color.Black else Color.White, 0.85f)
    val shape = RoundedCornerShape(5.dp)
    fun label(ar: String, en: String) = if (isArabicUi) ar else en

    Column(
        Modifier.fillMaxWidth().height(height).background(palette.background).padding(horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                EditIcon(Icons.AutoMirrored.Rounded.ArrowBack, label("رجوع", "Back"), palette.text,
                    Modifier.width(48.dp).fillMaxHeight(), onClose)
                EditLabel(label("تعديل النص", "Text Edit"), palette.text)
            }
        }
        // The pad is spatial: a left arrow always points and moves visually left.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(0.29f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(3f).fillMaxWidth().clip(shape).background(palette.key)) {
                        listOf(
                            QuickInputTool.CUT to label("قص", "Cut"),
                            QuickInputTool.COPY to label("نسخ", "Copy"),
                            QuickInputTool.PASTE to label("لصق", "Paste")
                        ).forEach { (tool, text) ->
                            Box(Modifier.weight(1f).fillMaxWidth().clickable(role = Role.Button) {
                                dispatch(tool)
                                if (tool != QuickInputTool.COPY) selecting = false
                            }, contentAlignment = Alignment.Center) { EditLabel(text, palette.text) }
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides direction) {
                        EditIcon(Icons.AutoMirrored.Rounded.KeyboardReturn, label("إدخال", "Enter"), palette.text,
                            Modifier.weight(1f).fillMaxWidth().clip(shape).background(palette.key)) {
                            selecting = false
                            onEnter()
                        }
                    }
                }
                Box(
                    Modifier.weight(0.71f).fillMaxHeight().clip(shape).background(padColor)
                        .pointerInput(Unit) {
                            var delta = Offset.Zero
                            val step = 17.dp.toPx()
                            detectDragGestures(onDragStart = { delta = Offset.Zero }) { change, amount ->
                                change.consume()
                                delta += amount
                                while (maxOf(abs(delta.x), abs(delta.y)) >= step) {
                                    if (abs(delta.x) >= abs(delta.y)) {
                                        val right = delta.x > 0
                                        latestDispatch(if (right) QuickInputTool.CURSOR_RIGHT else QuickInputTool.CURSOR_LEFT)
                                        delta = delta.copy(x = delta.x + if (right) -step else step)
                                    } else {
                                        val down = delta.y > 0
                                        latestDispatch(if (down) QuickInputTool.CURSOR_DOWN else QuickInputTool.CURSOR_UP)
                                        delta = delta.copy(y = delta.y + if (down) -step else step)
                                    }
                                }
                            }
                        }
                ) {
                    val arrows = listOf(
                        Triple(Alignment.TopCenter, Icons.Rounded.KeyboardArrowUp, QuickInputTool.CURSOR_UP),
                        Triple(Alignment.BottomCenter, Icons.Rounded.KeyboardArrowDown, QuickInputTool.CURSOR_DOWN),
                        Triple(Alignment.CenterStart, Icons.Rounded.ChevronLeft, QuickInputTool.CURSOR_LEFT),
                        Triple(Alignment.CenterEnd, Icons.Rounded.ChevronRight, QuickInputTool.CURSOR_RIGHT)
                    )
                    arrows.forEach { (alignment, icon, tool) ->
                        RepeatingArrow(icon, if (isArabicUi) tool.labelAr else tool.labelEn, accent,
                            Modifier.align(alignment).size(44.dp)) { dispatch(tool) }
                    }
                    Box(
                        Modifier.align(Alignment.Center).clip(CircleShape)
                            .background(if (selecting) accent else palette.key)
                            .clickable(role = Role.Button) { selecting = !selecting }
                            .semantics { selected = selecting }
                            .padding(horizontal = 21.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) { EditLabel(label("اختيار", "Select"), readableColor(if (selecting) Color.White else palette.text, if (selecting) accent else palette.key, palette.background)) }
                }
            }

            Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    EditIcon(Icons.AutoMirrored.Rounded.Backspace, label("حذف", "Backspace"), palette.text,
                        Modifier.weight(1f).fillMaxHeight()) {
                        selecting = false
                        onBackspace()
                    }
                }
                EditIcon(Icons.Rounded.FirstPage, label(if (isArabicUi) "نهاية السطر" else "بداية السطر", "Line start"),
                    palette.text, Modifier.weight(1f).fillMaxHeight()) {
                    dispatch(if (isArabicUi) QuickInputTool.LINE_END else QuickInputTool.LINE_START)
                }
                Box(Modifier.weight(1.5f).fillMaxHeight().clickable(role = Role.Button) {
                    selecting = false
                    dispatch(QuickInputTool.SELECT_ALL)
                }, contentAlignment = Alignment.Center) {
                    EditLabel(label("تحديد الكل", "Select All"), palette.text)
                }
                EditIcon(Icons.Rounded.LastPage, label(if (isArabicUi) "بداية السطر" else "نهاية السطر", "Line end"),
                    palette.text, Modifier.weight(1f).fillMaxHeight()) {
                    dispatch(if (isArabicUi) QuickInputTool.LINE_START else QuickInputTool.LINE_END)
                }
            }
        }
    }
}

@Composable
private fun EditLabel(label: String, color: Color) {
    Text(label, color = color, fontSize = 14.sp, fontFamily = LocalBayanFontFamily.current, maxLines = 1)
}

@Composable
private fun EditIcon(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(25.dp))
    }
}

@Composable
private fun RepeatingArrow(icon: ImageVector, label: String, color: Color, modifier: Modifier, onStep: () -> Unit) {
    val latestStep by rememberUpdatedState(onStep)
    Box(
        modifier
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick { latestStep(); true }
            }
            .pointerInput(Unit) {
                coroutineScope {
                    detectTapGestures(onPress = {
                        var repeated = false
                        val repeat = launch {
                            delay(330)
                            repeated = true
                            while (true) {
                                latestStep()
                                delay(65)
                            }
                        }
                        val released = try {
                            tryAwaitRelease()
                        } finally {
                            repeat.cancel()
                        }
                        if (released && !repeated) latestStep()
                    })
                }
            },
        contentAlignment = Alignment.Center
    ) { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(30.dp)) }
}
