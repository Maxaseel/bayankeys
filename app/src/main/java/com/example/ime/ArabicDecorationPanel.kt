package com.example.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.model.ResolvedKeyboardPalette
import com.example.ui.theme.LocalBayanFontFamily

@Composable
internal fun ArabicDecorationPanel(
    styles: List<String>,
    selectedIndex: Int,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    decorationEnabled: Boolean,
    onToggleDecorationEnabled: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth().height(38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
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
                            if (isArabicUi) "النمط $selectedIndex محفوظ — موقوف" else "Style $selectedIndex saved — paused"
                        } else {
                            if (isArabicUi) "النمط ${selectedIndex} مفعّل للكتابة التالية" else "Style $selectedIndex is active for new typing"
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

            LazyColumn(
                state = rememberLazyListState(
                    initialFirstVisibleItemIndex = selectedIndex.coerceIn(0, styles.lastIndex.coerceAtLeast(0))
                ),
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(styles, key = { index, _ -> index }) { index, label ->
                    val selected = selectedIndex == index
                    Surface(
                        onClick = {
                            onSelect(index)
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
                        modifier = Modifier.fillMaxWidth()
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
        }
    }
}
