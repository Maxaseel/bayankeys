package com.example.bubble

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BubbleSettingsCard(isAr: Boolean, bots: List<CustomBotItem>, openBots: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { BubblePreferences.get(context) }
    fun label(ar: String, en: String) = if (isAr) ar else en
    fun serviceEnabled(): Boolean {
        val component = ComponentName(context, AiBubbleService::class.java)
        return context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { ComponentName(it.resolveInfo.serviceInfo.packageName, it.resolveInfo.serviceInfo.name) == component }
    }

    var approved by remember { mutableStateOf(prefs.getBoolean(BubblePreferences.ENABLED, false)) }
    var systemEnabled by remember { mutableStateOf(serviceEnabled()) }
    var disclosure by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var color by remember { mutableIntStateOf(prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor)) }
    var size by remember { mutableIntStateOf(BubblePreferences.size(prefs)) }
    var opacity by remember { mutableIntStateOf(prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity)) }
    var tools by remember { mutableStateOf(prefs.getStringSet(BubblePreferences.TOOLS, BubblePreferences.defaultTools).orEmpty().toSet()) }
    var selectedBots by remember { mutableStateOf(prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { systemEnabled = serviceEnabled() }

    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(label("كيف تصل الفقاعة إلى النص؟", "How the bubble accesses text")) },
            text = {
                Text(label(
                    "تستخدم فقاعة بيان خدمة تسهيل الوصول لقراءة الحقل النشط أو النص الذي تختاره بالعدسة. لا يقرأ التطبيق ما تكتبه باستمرار ولا يحفظ النص في سجل الفقاعة. إذا لم يوفّر التطبيق النص، تقرأ الفقاعة المنطقة حول العدسة باستخدام لقطة مؤقتة تُحلّل على الجهاز دون حفظ الصورة. يؤدي اختيار أداة ذكية إلى إرسال النص المعروض فورًا إلى مزوّدك لإنتاج النتيجة، ويخضع النص لسياسة المزوّد. قد تُرسل أيضًا مراجع البوت المخصص التي أضفتها إليه. تُتجاهل حقول كلمات المرور، ولا يُستبدل النص إلا عندما تضغط «تطبيق».",
                    "Bayan Bubble uses Accessibility to read the focused field or text you select with the lens. It does not monitor typing or keep a bubble history. If an app does not expose text, a temporary screenshot around the lens is processed on-device without saving the image. Choosing an AI tool immediately sends the displayed text to your provider to produce a result, subject to that provider’s policy. References you added to a custom bot may also be sent. Password fields are skipped; text changes only when you tap Apply."
                ))
            },
            confirmButton = {
                TextButton({
                    disclosure = false
                    approved = true
                    prefs.edit().putBoolean(BubblePreferences.ENABLED, true).apply()
                    if (!systemEnabled) context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text(label("أوافق، متابعة", "Agree and continue")) }
            },
            dismissButton = { TextButton({ disclosure = false }) { Text(label("إلغاء", "Cancel")) } }
        )
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val chipColor = Color(color)
                Box(Modifier.size(44.dp).background(chipColor.copy(alpha = opacity / 100f), CircleShape), contentAlignment = Alignment.Center) {
                    Text("AI", color = if (chipColor.luminance() > .46f) Color.Black else Color.White, style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f)) {
                    Text(label("فقاعة الذكاء الاصطناعي", "AI Bubble"), style = MaterialTheme.typography.titleMedium)
                    Text(label("أدوات الكتابة فوق التطبيقات", "Writing tools over other apps"), style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = approved && systemEnabled, onCheckedChange = {
                    if (it) disclosure = true else {
                        approved = false
                        prefs.edit().putBoolean(BubblePreferences.ENABLED, false).apply()
                    }
                })
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) label("إخفاء التخصيص", "Hide customization") else label("تخصيص الفقاعة", "Customize bubble"))
            }
            if (expanded) {
                Text(label("اللون", "Color"), style = MaterialTheme.typography.labelLarge)
                val colorNames = listOf(
                    label("أزرق", "Blue"), label("سماوي", "Cyan"), label("أخضر", "Green"),
                    label("برتقالي", "Orange"), label("بنفسجي", "Purple"), label("وردي", "Pink")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BubblePreferences.colors.forEachIndexed { index, argb ->
                        FilterChip(color == argb.toInt(), {
                            color = argb.toInt()
                            prefs.edit().putInt(BubblePreferences.COLOR, color).apply()
                        }, label = { Text(colorNames[index]) }, leadingIcon = {
                            Box(Modifier.size(14.dp).background(Color(argb), CircleShape))
                        })
                    }
                }
                Text(label("حجم الفقاعة: $size dp", "Bubble size: $size dp"), style = MaterialTheme.typography.labelLarge)
                Box(
                    Modifier.fillMaxWidth().height((BubblePreferences.maxSize + 8).dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewColor = Color(color)
                    Box(
                        Modifier.size(size.dp).alpha(opacity / 100f)
                            .background(previewColor, CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 155f / 255f), CircleShape)
                            .testTag("bubble_size_preview"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "AI",
                            color = if (previewColor.luminance() > .46f) Color.Black else Color.White,
                            fontSize = bubbleLabelSize(size.toFloat()).sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Slider(
                    value = size.toFloat(),
                    onValueChange = {
                        val next = it.roundToInt().coerceIn(BubblePreferences.minSize, BubblePreferences.maxSize)
                        if (size != next) {
                            size = next
                            prefs.edit().putInt(BubblePreferences.SIZE, size).apply()
                        }
                    },
                    valueRange = BubblePreferences.minSize.toFloat()..BubblePreferences.maxSize.toFloat(),
                    modifier = Modifier.testTag("bubble_size_slider").semantics {
                        contentDescription = label("حجم الفقاعة", "Bubble size")
                    }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BubblePreferences.sizes.forEachIndexed { index, value ->
                        FilterChip(size == value, {
                            size = value
                            prefs.edit().putInt(BubblePreferences.SIZE, size).apply()
                        }, label = { Text(listOf(label("صغير", "Small"), label("متوسط", "Medium"), label("كبير", "Large"))[index]) })
                    }
                }
                Text(label("عتامة الفقاعة: $opacity٪", "Bubble opacity: $opacity%"))
                Slider(value = opacity.toFloat(), onValueChange = { opacity = it.toInt() },
                    onValueChangeFinished = { prefs.edit().putInt(BubblePreferences.OPACITY, opacity).apply() },
                    valueRange = 40f..100f)
                Text(label("الأدوات الظاهرة", "Visible tools"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (BuiltinBotAction.entries.map { it.id to label(it.labelAr, it.labelEn) } +
                        BubbleExtraTool.entries.map { it.id to label(it.ar, it.en) }
                    ).forEach { (id, name) ->
                        FilterChip(id in tools, {
                            tools = if (id in tools) tools - id else tools + id
                            prefs.edit().putStringSet(BubblePreferences.TOOLS, tools).apply()
                        }, label = { Text(name) })
                    }
                }
                Text(label("أدواتك المخصصة", "Your custom tools"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bots.forEach { bot ->
                        val id = bot.id.toString()
                        FilterChip(id in selectedBots, {
                            selectedBots = if (id in selectedBots) selectedBots - id else selectedBots + id
                            prefs.edit().putStringSet(BubblePreferences.CUSTOM_BOTS, selectedBots).apply()
                        }, label = { Text(bot.name) })
                    }
                }
                TextButton(openBots) { Text(label("إدارة البوتات المخصصة", "Manage custom bots")) }
            }
        }
    }
}
