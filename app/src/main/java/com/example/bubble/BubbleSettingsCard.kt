package com.example.bubble

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Intent
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.PowerManager
import android.widget.Toast
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem

internal fun overlaySettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.fromParts("package", packageName, null))

internal fun openOverlaySettings(context: android.content.Context): Boolean {
    fun launch(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
    return launch(overlaySettingsIntent(context.packageName)) ||
        launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
}

internal fun openBatterySettings(context: android.content.Context): Boolean {
    val intents = listOf(
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )
    return intents.any { intent ->
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

@Composable
internal fun BubbleBackgroundRow(isAr: Boolean, ignoringOptimizations: Boolean, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(if (isAr) "استمرار الفقاعة في الخلفية" else "Keep the bubble available in the background",
            style = MaterialTheme.typography.labelLarge)
        Text(
            if (ignoringOptimizations) {
                if (isAr) "استثناء تحسين البطارية مفعّل" else "Battery optimization exemption enabled"
            } else {
                if (isAr) "استثناء تحسين البطارية غير مفعّل" else "Battery optimization exemption not enabled"
            },
            modifier = Modifier.testTag("bubble_battery_status"),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            if (isAr) "من إعدادات البطارية، اعرض كل التطبيقات واختر بيان كيز وأوقف التحسين. قد تختلف الخيارات حسب الجهاز وقد يزيد استهلاك البطارية."
            else "In battery settings, show all apps, select Bayan Keys and turn off optimization. Options vary by device and may increase battery use.",
            style = MaterialTheme.typography.bodySmall
        )
        TextButton(onClick = onOpen, modifier = Modifier.testTag("bubble_battery_settings")) {
            Text(if (isAr) "فتح إعدادات البطارية" else "Open battery settings")
        }
    }
}

@Composable
internal fun OverlayPermissionRow(isAr: Boolean, granted: Boolean, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(if (isAr) "الظهور فوق التطبيقات الأخرى" else "Display over other apps",
            style = MaterialTheme.typography.labelLarge)
        Text(
            if (granted) {
                if (isAr) "مفعّل" else "Enabled"
            } else {
                if (isAr) "غير مفعّل" else "Not enabled"
            },
            modifier = Modifier.testTag("overlay_permission_status"),
            style = MaterialTheme.typography.bodySmall
        )
        if (!granted) {
            Text(
                if (isAr) "افتح الإعدادات واختر بيان كيز للسماح بالظهور."
                else "Open settings and select Bayan Keys to allow display.",
                style = MaterialTheme.typography.bodySmall
            )
        }
        TextButton(onClick = onOpen, modifier = Modifier.testTag("overlay_permission_settings")) {
            Text(if (isAr) "إعدادات الظهور" else "Overlay settings")
        }
    }
}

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
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var ignoringOptimizations by remember {
        mutableStateOf(context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName))
    }
    var disclosure by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var color by remember { mutableIntStateOf(prefs.getInt(BubblePreferences.COLOR, BubblePreferences.defaultColor)) }
    var size by remember { mutableIntStateOf(BubblePreferences.size(prefs)) }
    var opacity by remember { mutableIntStateOf(prefs.getInt(BubblePreferences.OPACITY, BubblePreferences.defaultOpacity)) }
    var tools by remember { mutableStateOf(prefs.getStringSet(BubblePreferences.TOOLS, BubblePreferences.defaultTools).orEmpty().toSet()) }
    var coloredCardIcons by remember(prefs) { mutableStateOf(prefs.getBoolean(BubblePreferences.COLORED_CARD_ICONS, false)) }
    var selectedBots by remember { mutableStateOf(prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()) }
    var previewBots by remember { mutableStateOf(prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).orEmpty().toSet()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        systemEnabled = serviceEnabled()
        overlayGranted = Settings.canDrawOverlays(context)
        ignoringOptimizations = context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == BubblePreferences.CUSTOM_BOTS) {
                selectedBots = prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().toSet()
            }
            if (key == BubblePreferences.PREVIEW_BOTS) {
                previewBots = prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).orEmpty().toSet()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    if (disclosure) {
        AlertDialog(
            onDismissRequest = { disclosure = false },
            title = { Text(label("كيف تصل الفقاعة إلى النص؟", "How the bubble accesses text")) },
            text = {
                Text(label(
                    "تستخدم فقاعة بيان خدمة تسهيل الوصول لقراءة الحقل النشط أو النص الذي تختاره بالعدسة أو نص النافذة الظاهر عند طلبك. لا يقرأ التطبيق ما تكتبه باستمرار ولا يحفظ النص في سجل الفقاعة. يؤدي اختيار أداة ذكية إلى إرسال النص المعروض فورًا إلى مزوّدك لإنتاج النتيجة، ويخضع النص لسياسة المزوّد. قد تُرسل أيضًا مراجع البوت المخصص التي أضفتها إليه. تُتجاهل حقول كلمات المرور، ولا يُستبدل النص إلا عندما تضغط «تطبيق».",
                    "Bayan Bubble uses Accessibility to read the focused field, text you select with the lens, or visible window text on request. It does not monitor typing or keep a bubble history. Choosing an AI tool immediately sends the displayed text to your provider to produce a result, subject to that provider’s policy. References you added to a custom bot may also be sent. Password fields are skipped; text changes only when you tap Apply."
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
                BubbleEmblem(Color(color), opacity, Modifier.size(44.dp))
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
                Text(if (expanded) label("طيّ إعدادات الفقاعة", "Hide bubble settings") else label("إعدادات الفقاعة", "Bubble settings"))
            }
            if (expanded) {
                com.example.ocr.LensOcrSettings(isAr)
                OverlayPermissionRow(isAr = isAr, granted = overlayGranted) {
                    if (!openOverlaySettings(context)) {
                        Toast.makeText(context, label("تعذّر فتح إعدادات الظهور.", "Could not open overlay settings."), Toast.LENGTH_SHORT).show()
                    }
                }
                BubbleBackgroundRow(isAr, ignoringOptimizations) {
                    if (!openBatterySettings(context)) {
                        Toast.makeText(context, label("تعذّر فتح إعدادات البطارية.", "Could not open battery settings."), Toast.LENGTH_SHORT).show()
                    }
                }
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
                Text(label("أيقونات بطاقات العدسة", "Lens card icons"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !coloredCardIcons, onClick = {
                        coloredCardIcons = false
                        prefs.edit().remove(BubblePreferences.COLORED_CARD_ICONS).apply()
                    }, label = { Text(label("افتراضية", "Default")) }, modifier = Modifier.testTag("lens_icons_default"))
                    FilterChip(selected = coloredCardIcons, onClick = {
                        coloredCardIcons = true
                        prefs.edit().putBoolean(BubblePreferences.COLORED_CARD_ICONS, true).apply()
                    }, label = { Text(label("ملوّنة", "Colored")) }, modifier = Modifier.testTag("lens_icons_colored"))
                }
                Text(label("حجم الفقاعة: $size dp", "Bubble size: $size dp"), style = MaterialTheme.typography.labelLarge)
                Box(
                    Modifier.fillMaxWidth().height((BubblePreferences.maxSize + 8).dp),
                    contentAlignment = Alignment.Center
                ) {
                    BubbleEmblem(Color(color), opacity, Modifier.size(size.dp).testTag("bubble_size_preview"))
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
                Text(label("بوتات بطاقة معاينة العدسة", "Lens preview bots"), style = MaterialTheme.typography.labelLarge)
                if (bots.isEmpty()) {
                    Text(label("أنشئ بوتًا لإضافته إلى بطاقة المعاينة.", "Create a bot to add it to the preview card."),
                        style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bots.forEach { bot ->
                        val id = bot.id.toString()
                        FilterChip(id in previewBots, {
                            previewBots = if (id in previewBots) previewBots - id else previewBots + id
                            prefs.edit().putStringSet(BubblePreferences.PREVIEW_BOTS, previewBots).apply()
                        }, modifier = Modifier.testTag("preview_bot_$id"), label = { Text(bot.name) })
                    }
                }
                TextButton(openBots) { Text(label("إدارة البوتات المخصصة", "Manage custom bots")) }
            }
        }
    }
}

@Composable
private fun BubbleEmblem(color: Color, opacity: Int, modifier: Modifier) {
    Box(
        modifier.alpha(opacity / 100f).background(color, CircleShape)
            .border(1.dp, Color.White.copy(alpha = .6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.bubble_emblem),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().padding(2.dp)
        )
    }
}
