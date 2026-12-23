package com.example.ui.screens

import android.animation.ValueAnimator
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppStrings.pick
import kotlinx.coroutines.delay

internal const val STARTUP_INTRO_MILLIS = 10_000L

/** Shown for launcher starts. An explicit app destination can bypass it at any time. */
@Composable
internal fun StartupGate(
    showOnLaunch: Boolean,
    bypass: Boolean,
    isAr: Boolean,
    now: () -> Long = SystemClock::elapsedRealtime,
    content: @Composable () -> Unit
) {
    val startedAt = rememberSaveable { now() }
    var dismissed by rememberSaveable { mutableStateOf(!showOnLaunch) }
    var elapsed by remember { mutableLongStateOf(0L) }
    LaunchedEffect(dismissed, bypass) {
        if (!dismissed && !bypass) {
            while (true) {
                val time = now()
                // A restored timestamp from a previous boot is no longer meaningful.
                if (time < startedAt || time - startedAt >= STARTUP_INTRO_MILLIS) {
                    dismissed = true
                    break
                }
                elapsed = time - startedAt
                delay(minOf(32L, STARTUP_INTRO_MILLIS - elapsed))
            }
        }
    }
    if (!dismissed && !bypass) {
        BackHandler { dismissed = true }
        StartupScreen(isAr, elapsed.toFloat() / STARTUP_INTRO_MILLIS, onSkip = { dismissed = true })
    } else {
        content()
    }
}

private data class IntroFeature(val icon: ImageVector, val color: Color, val title: String, val description: String)

@Composable
private fun StartupScreen(isAr: Boolean, progress: Float, onSkip: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val features = listOf(
        IntroFeature(Icons.Rounded.AutoAwesome, Color(0xFF2875C7), pick(isAr, "ذكاء يساند كتابتك", "AI for your words"),
            pick(isAr, "صحّح وأعد صياغة أفكارك بسهولة", "Polish and rewrite your ideas")),
        IntroFeature(Icons.Rounded.Translate, Color(0xFF008679), pick(isAr, "ترجمة بين اللغات", "Translate across languages"),
            pick(isAr, "انقل المعنى إلى اللغة التي تختارها", "Express your ideas in another language")),
        IntroFeature(Icons.Rounded.Visibility, Color(0xFFB05B1C), pick(isAr, "عدسة بيان الذكية", "Bayan smart lens"),
            pick(isAr, "التقط النص المتاح على الشاشة وتعامل معه", "Capture and work with available screen text")),
        IntroFeature(Icons.Rounded.ContentPaste, Color(0xFF3371B2), pick(isAr, "ملاحظاتك وحافظتك", "Notes and clipboard"),
            pick(isAr, "احتفظ بما يهمك واستعده بسرعة", "Keep useful text close at hand")),
        IntroFeature(Icons.Rounded.Mic, Color(0xFF008579), pick(isAr, "من الصوت إلى النص", "Voice to text"),
            pick(isAr, "حوّل حديثك إلى كلمات", "Turn speech into words"))
    )
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.background, colors.surfaceContainerLow)))
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onSkip, modifier = Modifier.testTag("startup_skip")) {
                Text(pick(isAr, "تخطي", "Skip"))
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier.size(78.dp).clip(RoundedCornerShape(25.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF347FE0), Color(0xFF075B98)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(pick(isAr, "بيان كيز", "Bayan Keys"), color = colors.primary,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text(pick(isAr, "مساحتك للكتابة الذكية", "Your space for smarter writing"),
                style = MaterialTheme.typography.headlineSmall, color = colors.onBackground,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(7.dp))
            Text(pick(isAr, "اكتب بطريقتك، وأنجز أفكارك في مكان واحد.", "Write your way and bring your ideas together."),
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
                features.forEachIndexed { index, feature ->
                    val highlighted = index == (progress.coerceIn(0f, 0.999f) * features.size).toInt()
                    Surface(shape = RoundedCornerShape(16.dp),
                        color = if (highlighted) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
                        border = if (highlighted) BorderStroke(1.dp, feature.color) else null,
                        modifier = Modifier.fillMaxWidth().testTag("startup_feature_$index")
                            .semantics { selected = highlighted }) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(feature.color), contentAlignment = Alignment.Center) {
                                Icon(feature.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(feature.title, color = colors.onSurface, style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold)
                                Text(feature.description, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    .testTag("startup_progress").semantics { contentDescription = pick(isAr, "تقدم المقدمة", "Introduction progress") },
                color = colors.primary, trackColor = colors.primary.copy(alpha = 0.16f)
            )
            Spacer(Modifier.height(8.dp))
            Text(pick(isAr, "كل ما تحتاجه بين يديك", "Everything you need, within reach"),
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(10.dp))
            CreatorCredit(isAr, progress)
            TelegramChannelLink(isAr)
        }
    }
}

/** The original mark is placed on a pale disc to keep its fine blue strokes visible in either theme. */
@Composable
internal fun CreatorCredit(isAr: Boolean, progress: Float? = null, tagPrefix: String = "startup") {
    val context = LocalContext.current
    val animate = remember(context) {
        if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled()
        else Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradientColors = if (dark) {
        listOf(Color(0xFF9DD6FF), Color(0xFF92F0DC), Color.White, Color(0xFFFFDD9A), Color(0xFF9DD6FF))
    } else {
        listOf(Color(0xFF17539A), Color(0xFF00685F), Color(0xFF145191), Color(0xFF855000), Color(0xFF17539A))
    }
    var textWidth by remember { mutableIntStateOf(1) }
    val width = textWidth.coerceAtLeast(1).toFloat()
    val phase = if (progress == null && animate) {
        val transition = rememberInfiniteTransition(label = "creator credit")
        val value by transition.animateFloat(0f, 1f,
            animationSpec = infiniteRepeatable(animation = tween(5_000, easing = LinearEasing)), label = "credit shimmer")
        value
    } else progress ?: 0.5f
    val shift = if (animate) (phase.coerceIn(0f, 1f) * 2f - 1f) * width else 0f
    val gradient = Brush.linearGradient(gradientColors, start = Offset(shift, 0f),
        end = Offset(shift + width, 0f), tileMode = TileMode.Mirror)
    Row(
        modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_creator"),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(shape = CircleShape, color = Color(0xFFF8FBFF), border = BorderStroke(1.dp, Color(0xFFC6DDEC))) {
            Image(painter = painterResource(R.drawable.ic_startup_creator), contentDescription = null,
                modifier = Modifier.size(44.dp).padding(2.dp).testTag("${tagPrefix}_creator_icon"))
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = pick(isAr, "قام بإنشاء هذا التطبيق: الحر عبدالحق", "Created by الحر عبدالحق"),
            style = MaterialTheme.typography.labelMedium.copy(brush = gradient),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f, fill = false).onSizeChanged { textWidth = it.width }
                .testTag("${tagPrefix}_creator_text")
        )
    }
}

private const val BAYAN_TELEGRAM_CHANNEL = "https://t.me/bayankeys"

@Composable
internal fun TelegramChannelLink(isAr: Boolean, tag: String = "startup_telegram") {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    TextButton(
        onClick = {
            runCatching { uriHandler.openUri(BAYAN_TELEGRAM_CHANNEL) }.onFailure {
                Toast.makeText(context, pick(isAr, "تعذّر فتح قناة تيليجرام", "Could not open the Telegram channel"), Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.testTag(tag)
    ) {
        Icon(painterResource(R.drawable.ic_telegram_channel), contentDescription = null,
            tint = Color(0xFF229ED9), modifier = Modifier.size(23.dp).testTag("${tag}_icon"))
        Spacer(Modifier.width(7.dp))
        Text(pick(isAr, "قناتي على تيليجرام · @bayankeys", "Telegram channel · @bayankeys"),
            style = MaterialTheme.typography.labelLarge)
    }
}
