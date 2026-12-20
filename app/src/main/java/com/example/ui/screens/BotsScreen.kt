package com.example.ui.screens

import com.example.ui.components.common.BayanCard
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BotIconOption
import com.example.data.model.BotKnowledgeSource
import com.example.data.model.BotGroupItem
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem
import com.example.ui.AppStrings.pick
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.UUID

fun botIconVector(option: BotIconOption): ImageVector = when (option) {
    BotIconOption.BOT_CHAT -> Icons.Rounded.SmartToy
    BotIconOption.CONTENT_CREATOR -> Icons.Rounded.EditNote
    BotIconOption.CODE_DEV -> Icons.Rounded.Code
    BotIconOption.SALES_PRO -> Icons.AutoMirrored.Rounded.TrendingUp
    BotIconOption.TEACHER -> Icons.Rounded.School
    BotIconOption.TRANSLATOR -> Icons.Rounded.Translate
    BotIconOption.SUPPORT -> Icons.Rounded.SupportAgent
    BotIconOption.SOCIAL -> Icons.Rounded.Campaign
    BotIconOption.LEGAL -> Icons.Rounded.Gavel
    BotIconOption.IDEA_SPARK -> Icons.Rounded.Lightbulb
    BotIconOption.RESEARCH -> Icons.Rounded.Science
    BotIconOption.PSYCHOLOGY -> Icons.Rounded.Psychology
    BotIconOption.DESIGN -> Icons.Rounded.Brush
    BotIconOption.FINANCE -> Icons.Rounded.Savings
    BotIconOption.DATA_ANALYST -> Icons.Rounded.Analytics
    BotIconOption.HEALTH -> Icons.Rounded.HealthAndSafety
    BotIconOption.TRAVEL -> Icons.Rounded.TravelExplore
    BotIconOption.FITNESS -> Icons.Rounded.FitnessCenter
    BotIconOption.CHEF -> Icons.Rounded.Restaurant
    BotIconOption.MUSIC -> Icons.Rounded.MusicNote
    BotIconOption.GAMING -> Icons.Rounded.SportsEsports
    BotIconOption.SECURITY -> Icons.Rounded.Security
    BotIconOption.PHOTOGRAPHY -> Icons.Rounded.CameraAlt
    BotIconOption.NATURE -> Icons.Rounded.Park
    BotIconOption.SHOPPING -> Icons.Rounded.ShoppingBag
    BotIconOption.PLANNER -> Icons.Rounded.Checklist
    BotIconOption.CLOUD_TOOLS -> Icons.Rounded.Cloud
    BotIconOption.SPACE -> Icons.Rounded.RocketLaunch
    BotIconOption.HOME -> Icons.Rounded.HomeRepairService
    BotIconOption.CALCULATOR -> Icons.Rounded.Calculate
    BotIconOption.CAREER -> Icons.Rounded.Work
    BotIconOption.PETS -> Icons.Rounded.Pets
    BotIconOption.AUTOMATION -> Icons.Rounded.QueryStats
}

private val BotSealShape = GenericShape { size, _ ->
    val cut = size.minDimension * 0.22f
    moveTo(size.width / 2f, 0f)
    lineTo(size.width - cut, cut * 0.4f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width - cut, size.height - cut * 0.4f)
    lineTo(size.width / 2f, size.height)
    lineTo(cut, size.height - cut * 0.4f)
    lineTo(0f, size.height / 2f)
    lineTo(cut, cut * 0.4f)
    close()
}

@Composable
private fun BotIconPickerGlyph(
    option: BotIconOption,
    contentDescription: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val visualStyle = option.ordinal % 5
    val containerShape = when (visualStyle) {
        1 -> RoundedCornerShape(15.dp)
        3 -> BotSealShape
        else -> CircleShape
    }
    val iconTint = if (selected) Color.White else accent

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(containerShape)
            .background(
                Brush.linearGradient(
                    if (selected) listOf(accent, accent.copy(alpha = 0.78f))
                    else listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.10f))
                )
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onSurface else accent.copy(alpha = 0.65f),
                shape = containerShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when (visualStyle) {
            0 -> Box(
                Modifier
                    .size(26.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(iconTint.copy(alpha = 0.16f))
            )
            1 -> {
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, iconTint.copy(alpha = 0.36f), CircleShape)
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.8f))
                )
            }
            2 -> Icon(
                imageVector = botIconVector(option),
                contentDescription = null,
                tint = iconTint.copy(alpha = 0.22f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 3.dp)
                    .size(27.dp)
            )
            3 -> {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.dp, iconTint.copy(alpha = 0.35f), CircleShape)
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(iconTint)
                )
            }
            else -> {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 7.dp, bottom = 7.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.8f))
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 7.dp, end = 7.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.65f))
                )
            }
        }
        Icon(
            imageVector = botIconVector(option),
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(21.dp)
        )
    }
}

fun builtinBotActionIcon(action: BuiltinBotAction): ImageVector = when (action) {
    BuiltinBotAction.GRAMMAR -> Icons.Rounded.Spellcheck
    BuiltinBotAction.TRANSLATE -> Icons.Rounded.Translate
    BuiltinBotAction.REPHRASE -> Icons.AutoMirrored.Rounded.Article
    BuiltinBotAction.CHANGE_TONE -> Icons.Rounded.Sync
    BuiltinBotAction.ENHANCE_WORDS -> Icons.Rounded.AutoFixHigh
    BuiltinBotAction.ASK_AI -> Icons.AutoMirrored.Rounded.HelpOutline
    BuiltinBotAction.TO_EMOJI -> Icons.Rounded.EmojiEmotions
    BuiltinBotAction.REPLY -> Icons.AutoMirrored.Rounded.Reply
    BuiltinBotAction.PROOFREAD -> Icons.Rounded.SmartToy
    BuiltinBotAction.CONTINUE_WRITING -> Icons.Rounded.Edit
}

@Composable
fun BotAssistantHubScreen(
    isAr: Boolean,
    customBots: List<CustomBotItem>,
    botGroups: List<BotGroupItem> = emptyList(),
    botTestBusy: Boolean,
    botTestResult: Result<String>?,
    onBack: () -> Unit,
    onCreateBotClick: (Long?) -> Unit,
    onEditBotClick: (CustomBotItem) -> Unit,
    onTogglePinBot: (CustomBotItem) -> Unit,
    onDeleteBot: (Long) -> Unit,
    onCreateBotGroup: suspend (String) -> Long,
    onDeleteBotGroup: suspend (Long) -> Unit,
    onChangeBotGroup: suspend (Long, Long?) -> Unit,
    onToggleBotVisibility: suspend (Long) -> Unit,
    onToggleGroupVisibility: suspend (Long) -> Unit,
    onReorderGroupBots: suspend (Long, List<Long>) -> Unit,
    onCreateWritingGroup: suspend (Boolean) -> Long,
    onTestBot: (CustomBotItem, String) -> Unit,
    onClearBotTestResult: () -> Unit,
    onRunBuiltinActionInPlayground: (BuiltinBotAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var testingBot by remember { mutableStateOf<CustomBotItem?>(null) }
    var testInput by remember { mutableStateOf("") }
    var showCreateGroup by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }
    var showCreateOptions by remember { mutableStateOf(false) }
    var selectedGroupId by rememberSaveable { mutableStateOf<Long?>(null) }
    var managingGroup by remember { mutableStateOf<BotGroupItem?>(null) }
    var deletingGroup by remember { mutableStateOf<BotGroupItem?>(null) }
    var groupBusy by remember { mutableStateOf(false) }
    var groupError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val selectedGroup = botGroups.firstOrNull { it.id == selectedGroupId }
    val visibleBots = if (selectedGroupId == null) customBots.filter { it.groupId == null } else customBots.filter { it.groupId == selectedGroupId }.sortedWith(compareBy({ it.sortOrder }, { -it.updatedAt }))
    BackHandler(enabled = selectedGroupId != null && !showCreateGroup && managingGroup == null && deletingGroup == null && testingBot == null) { selectedGroupId = null }

    fun runGroupOperation(operation: suspend () -> Unit) {
        if (groupBusy) return
        groupBusy = true
        scope.launch {
            try {
                operation()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                groupError = true
            } finally {
                groupBusy = false
            }
        }
    }

    testingBot?.let { bot ->
        AlertDialog(
            onDismissRequest = {
                testingBot = null
                onClearBotTestResult()
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(bot.accentArgb)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = botIconVector(bot.iconOption),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(bot.name, style = MaterialTheme.typography.titleMedium)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        label = { Text(pick(isAr, "نص التجربة (اختياري)", "Test input (optional)")) },
                        placeholder = {
                            Text(pick(isAr, "أدخل نصاً أو اتركه فارغاً للتوليد المباشر", "Enter text or leave empty"))
                        },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (botTestBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                pick(isAr, "جاري المعالجة بواسطة ${bot.name}...", "Running ${bot.name}..."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    botTestResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = res.getOrElse { it.message ?: "Error" },
                                color = if (res.isSuccess) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onTestBot(bot, testInput) },
                    enabled = !botTestBusy
                ) {
                    Text(pick(isAr, "تشغيل البوت", "Run Bot"))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        testingBot = null
                        onClearBotTestResult()
                    }
                ) {
                    Text(pick(isAr, "إغلاق", "Close"))
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("bots_hub_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (selectedGroup != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedGroupId = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = pick(isAr, "رجوع", "Back")) }
                    Text(selectedGroup.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { managingGroup = selectedGroup }, modifier = Modifier.testTag("manage_bot_group_${selectedGroup.id}")) { Icon(Icons.Rounded.Add, contentDescription = pick(isAr, "إدارة أعضاء المجموعة", "Manage group members")) }
                }
            }
            item {
                Text(pick(isAr, "اضغط مطولاً واسحب لإعادة ترتيب البوتات", "Touch and hold to reorder bots"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (visibleBots.isEmpty()) {
                item { Text(pick(isAr, "المجموعة فارغة. أضف بوتاً جديداً أو اختر من البوتات الموجودة.", "This group is empty. Create a bot or add an existing one.")) }
            }
            items(visibleBots, key = { it.id }) { bot ->
                val index = visibleBots.indexOfFirst { it.id == bot.id }
                GroupBotCard(
                    isAr = isAr, bot = bot,
                    onToggleVisibility = { runGroupOperation { onToggleBotVisibility(bot.id) } },
                    onEdit = { onEditBotClick(bot) },
                    onTest = { testInput = ""; onClearBotTestResult(); testingBot = bot },
                    onRemove = { runGroupOperation { onChangeBotGroup(bot.id, null) } },
                    onMove = { delta ->
                        val target = (index + delta).coerceIn(0, visibleBots.lastIndex)
                        if (target != index) {
                            val ids = visibleBots.map { it.id }.toMutableList()
                            ids.add(target, ids.removeAt(index))
                            runGroupOperation { onReorderGroupBots(selectedGroup.id, ids) }
                        }
                    },
                    canMoveUp = index > 0, canMoveDown = index < visibleBots.lastIndex
                )
            }
            item {
                Button(onClick = { onCreateBotClick(selectedGroup.id) }, modifier = Modifier.testTag("create_bot_in_group")) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text(pick(isAr, "إنشاء بوت", "Create bot"))
                }
            }
        } else {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("bots_hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = pick(isAr, "رجوع", "Back")
                    )
                }
                Text(
                    text = pick(isAr, "مساعد روبوت", "Bot Assistant"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showCreateOptions = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("create_bot_open_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "إنشاء بوت", "Create Bot"))
                }
                OutlinedButton(onClick = { groupName = ""; showCreateGroup = true }, modifier = Modifier.testTag("create_bot_group_button")) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "مجموعة", "Group"))
                }
            }
        }

        // Hero Banner Card matching Reference Image 2
        item {
            BotAssistantPromoCard(
                isAr = isAr,
                botCount = customBots.size,
                onClick = { onCreateBotClick(null) }
            )
        }

        if (botGroups.isNotEmpty()) {
            item {
                Text(pick(isAr, "مجموعات البوتات", "Bot groups"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(botGroups, key = { "group_${it.id}" }) { group ->
                val count = customBots.count { it.groupId == group.id }
                BotGroupCard(
                    isAr = isAr, group = group, count = count, busy = groupBusy,
                    onOpen = { selectedGroupId = group.id },
                    onToggleVisibility = { runGroupOperation { onToggleGroupVisibility(group.id) } },
                    onManage = { managingGroup = group }, onDelete = { deletingGroup = group }
                )
            }
        }

        // User's Custom Bots Section
        item {
            Column {
                Text(
                    text = if (selectedGroupId == null) pick(isAr, "البوتات الخاصة بي (${customBots.size})", "My Bots (${customBots.size})")
                    else "${selectedGroup?.name ?: groupName} (${visibleBots.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (selectedGroupId != null) {
                    TextButton(onClick = { selectedGroupId = null }) { Text(pick(isAr, "عرض جميع البوتات", "Show all bots")) }
                }
            }
        }

        if (customBots.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = pick(
                                isAr,
                                "لم تقم بإنشاء أي بوت مخصص بعد",
                                "No custom bots created yet"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = pick(
                                isAr,
                                "أنشئ بوتاً بدور مخصص وقاعدة معرفة ليظهر بأيقونته الخاصة في شريط لوحة المفاتيح.",
                                "Create a custom bot with tailored instructions and knowledge base to appear with its own icon on the keyboard."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { onCreateBotClick(null) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(pick(isAr, "إضافة بوت الآن", "Create Your First Bot"))
                        }
                    }
                }
            }
        } else if (visibleBots.isEmpty()) {
            item { Text(pick(isAr, "لا توجد بوتات خارج المجموعات.", "No ungrouped bots.")) }
        } else {
            items(visibleBots, key = { it.id }) { bot ->
                CustomBotManageCard(
                    isAr = isAr,
                    bot = bot,
                    groups = botGroups,
                    onRunTest = {
                        testInput = ""
                        onClearBotTestResult()
                        testingBot = bot
                    },
                    onEdit = { onEditBotClick(bot) },
                    onTogglePin = { onTogglePinBot(bot) },
                    onToggleVisibility = { runGroupOperation { onToggleBotVisibility(bot.id) } },
                    onDelete = { onDeleteBot(bot.id) },
                    onChangeGroup = { groupId -> runGroupOperation { onChangeBotGroup(bot.id, groupId) } }
                )
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pick(isAr, "استكشاف: كتابة", "Explore: Writing"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(pick(isAr, "إعادة صياغة، تقصير، توسيع، تدقيق، تغيير النغمة وتلخيص", "Rephrase, shorten, expand, grammar, tone and summary"), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { runGroupOperation { selectedGroupId = onCreateWritingGroup(isAr) } }, enabled = !groupBusy) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text(pick(isAr, "إضافة مجموعة", "Add group"))
                    }
                }
            }
        }

        // Built-in 2-Column Smart AI Tools Grid matching Reference Image 3
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = pick(isAr, "أدوات الذكاء السريعة في اللوحة", "Quick Keyboard AI Tools"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            val chunked = BuiltinBotAction.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chunked.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { action ->
                            Surface(
                                onClick = { onRunBuiltinActionInPlayground(action) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("hub_builtin_${action.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = builtinBotActionIcon(action),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isAr) action.labelAr else action.labelEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        }
    }

    if (showCreateOptions) {
        AlertDialog(onDismissRequest = { showCreateOptions = false }, title = { Text(pick(isAr, "إنشاء", "Create")) }, text = {
            Column {
                TextButton(onClick = { showCreateOptions = false; onCreateBotClick(null) }, modifier = Modifier.fillMaxWidth()) { Text(pick(isAr, "إضافة روبوت", "Add bot")) }
                TextButton(onClick = { showCreateOptions = false; groupName = ""; showCreateGroup = true }, modifier = Modifier.fillMaxWidth()) { Text(pick(isAr, "إضافة مجموعة روبوتات", "Add bot group")) }
            }
        }, confirmButton = { TextButton(onClick = { showCreateOptions = false }) { Text(pick(isAr, "إغلاق", "Close")) } })
    }

    if (showCreateGroup) {
        AlertDialog(
            onDismissRequest = { if (!groupBusy) showCreateGroup = false },
            title = { Text(pick(isAr, "إنشاء مجموعة بوتات", "Create bot group")) },
            text = {
                OutlinedTextField(value = groupName, onValueChange = { groupName = it }, enabled = !groupBusy, singleLine = true, label = { Text(pick(isAr, "اسم المجموعة", "Group name")) }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    runGroupOperation {
                        selectedGroupId = onCreateBotGroup(groupName.trim())
                        showCreateGroup = false
                    }
                }, enabled = !groupBusy && groupName.trim().isNotBlank()) { Text(pick(isAr, "إنشاء", "Create")) }
            },
            dismissButton = { TextButton(onClick = { showCreateGroup = false }, enabled = !groupBusy) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    managingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { if (!groupBusy) managingGroup = null },
            title = { Text(pick(isAr, "أعضاء ${group.name}", "Members of ${group.name}")) },
            text = {
                if (customBots.isEmpty()) {
                    Text(pick(isAr, "أنشئ بوتاً أولاً لإضافته إلى المجموعة.", "Create a bot first to add it to the group."))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(customBots, key = { it.id }) { bot ->
                            val selected = bot.groupId == group.id
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("group_member_${bot.id}").clickable(enabled = !groupBusy) {
                                    runGroupOperation { onChangeBotGroup(bot.id, if (selected) null else group.id) }
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = selected, onCheckedChange = null, enabled = !groupBusy)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bot.name)
                                    if (!selected && bot.groupId != null) {
                                        botGroups.firstOrNull { it.id == bot.groupId }?.let { previous ->
                                            Text(pick(isAr, "سينتقل من ${previous.name}", "Moves from ${previous.name}"), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { managingGroup = null }, enabled = !groupBusy) { Text(pick(isAr, "تم", "Done")) } }
        )
    }

    deletingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { if (!groupBusy) deletingGroup = null },
            title = { Text(pick(isAr, "حذف المجموعة؟", "Delete group?")) },
            text = { Text(pick(isAr, "ستبقى البوتات المحفوظة، وستُزال من المجموعة فقط.", "The saved bots will remain and will be removed from this group.")) },
            confirmButton = {
                TextButton(onClick = {
                    runGroupOperation {
                        onDeleteBotGroup(group.id)
                        if (selectedGroupId == group.id) selectedGroupId = null
                        deletingGroup = null
                    }
                }, enabled = !groupBusy) { Text(pick(isAr, "حذف", "Delete")) }
            },
            dismissButton = { TextButton(onClick = { deletingGroup = null }, enabled = !groupBusy) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    if (groupError) {
        AlertDialog(
            onDismissRequest = { groupError = false },
            title = { Text(pick(isAr, "تعذر حفظ التغيير", "Could not save change")) },
            text = { Text(pick(isAr, "حاول مجدداً وتأكد من وجود البوت والمجموعة.", "Try again and make sure the bot and group still exist.")) },
            confirmButton = { TextButton(onClick = { groupError = false }) { Text(pick(isAr, "حسناً", "OK")) } }
        )
    }
}

@Composable
private fun BotGroupCard(
    isAr: Boolean,
    group: BotGroupItem,
    count: Int,
    busy: Boolean,
    onOpen: () -> Unit,
    onToggleVisibility: () -> Unit,
    onManage: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember(group.id) { mutableStateOf(false) }
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().testTag("bot_group_${group.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)
                .background(Brush.horizontalGradient(listOf(Color(0xFF515FA5), Color(0xFF669B9C))))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(painterResource(com.example.R.drawable.ic_bot_group), contentDescription = null, tint = Color(0xFF638FDC), modifier = Modifier.size(29.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(group.name, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pick(isAr, "$count بوت", "$count bots"), color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onToggleVisibility, enabled = !busy, modifier = Modifier.testTag("toggle_group_visibility_${group.id}")) {
                Icon(if (group.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = if (group.isVisible) pick(isAr, "إخفاء المجموعة من لوحة المفاتيح", "Hide group from keyboard") else pick(isAr, "إظهار المجموعة في لوحة المفاتيح", "Show group on keyboard"), tint = Color(0xFFD4D4D4))
            }
            Box {
                IconButton(onClick = { menuOpen = true }, enabled = !busy, modifier = Modifier.testTag("bot_group_menu_${group.id}")) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = pick(isAr, "خيارات المجموعة", "Group options"), tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(pick(isAr, "إدارة أعضاء المجموعة", "Manage group members")) }, onClick = { menuOpen = false; onManage() })
                    DropdownMenuItem(text = { Text(pick(isAr, "حذف المجموعة", "Delete group")) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun GroupBotCard(
    isAr: Boolean,
    bot: CustomBotItem,
    onToggleVisibility: () -> Unit,
    onEdit: () -> Unit,
    onTest: () -> Unit,
    onRemove: () -> Unit,
    onMove: (Int) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean
) {
    var menuOpen by remember { mutableStateOf(false) }
    var heightPx by remember { mutableStateOf(1) }
    var dragY by remember { mutableStateOf(0f) }
    val currentOnMove by rememberUpdatedState(onMove)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF333333) else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().testTag("custom_bot_card_${bot.id}")
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(bot.id, canMoveUp, canMoveDown) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragY = 0f },
                    onDragEnd = { currentOnMove((dragY / heightPx).roundToInt()); dragY = 0f },
                    onDragCancel = { dragY = 0f },
                    onDrag = { change, amount -> change.consume(); dragY += amount.y }
                )
            }
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Color(bot.accentArgb)), contentAlignment = Alignment.Center) {
                Icon(botIconVector(bot.iconOption), contentDescription = null, tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(bot.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(bot.prompt, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onToggleVisibility, modifier = Modifier.testTag("toggle_bot_visibility_${bot.id}")) {
                Icon(if (bot.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = if (bot.isVisible) pick(isAr, "إخفاء البوت من لوحة المفاتيح", "Hide bot from keyboard") else pick(isAr, "إظهار البوت في لوحة المفاتيح", "Show bot on keyboard"))
            }
            Box {
                IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = pick(isAr, "خيارات البوت", "Bot options")) }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(pick(isAr, "تعديل", "Edit")) }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text(pick(isAr, "تجربة", "Test")) }, onClick = { menuOpen = false; onTest() })
                    DropdownMenuItem(text = { Text(pick(isAr, "إزالة من المجموعة", "Remove from group")) }, onClick = { menuOpen = false; onRemove() })
                }
            }
            Column {
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp, modifier = Modifier.size(30.dp).testTag("move_bot_up_${bot.id}")) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = pick(isAr, "نقل لأعلى", "Move up")) }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown, modifier = Modifier.size(30.dp).testTag("move_bot_down_${bot.id}")) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = pick(isAr, "نقل لأسفل", "Move down")) }
            }
        }
    }
}

@Composable
fun BotAssistantPromoCard(
    isAr: Boolean,
    botCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("bot_assistant_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SmartToy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pick(isAr, "مساعد روبوت", "Bot Assistant"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (botCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "$botCount",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = pick(
                        isAr,
                        "أنشئ مساعدك الخاص للتعامل مع جميع متطلباتك الشخصية",
                        "Create your own assistant to handle all your personal tasks"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CustomBotManageCard(
    isAr: Boolean,
    bot: CustomBotItem,
    groups: List<BotGroupItem> = emptyList(),
    onRunTest: () -> Unit,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleVisibility: () -> Unit,
    onDelete: () -> Unit,
    onChangeGroup: (Long?) -> Unit = {}
) {
    var showGroupDialog by remember(bot.id) { mutableStateOf(false) }
    val botAccent = Color(bot.accentArgb)
    BayanCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_bot_card_${bot.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(botAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = botIconVector(bot.iconOption),
                        contentDescription = bot.name,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bot.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isAr) bot.iconOption.labelAr else bot.iconOption.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = botAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (bot.knowledgeSources.isNotEmpty()) {
                            Text(
                                text = "• ${bot.knowledgeSources.size} ${pick(isAr, "مصدر معرفة", "knowledge")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                IconButton(onClick = onToggleVisibility, modifier = Modifier.testTag("toggle_bot_visibility_${bot.id}")) {
                    Icon(
                        imageVector = if (bot.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (bot.isVisible) pick(isAr, "إخفاء البوت من لوحة المفاتيح", "Hide bot from keyboard") else pick(isAr, "إظهار البوت في لوحة المفاتيح", "Show bot on keyboard")
                    )
                }
                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = pick(isAr, "تثبيت في الشريط", "Pin to toolbar"),
                        tint = if (bot.isPinnedToToolbar) botAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = bot.prompt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            OutlinedButton(onClick = { showGroupDialog = true }, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(bot.groupId?.let { id -> groups.firstOrNull { it.id == id }?.name } ?: pick(isAr, "إضافة إلى مجموعة", "Add to group"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRunTest,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "تجربة", "Test"))
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(pick(isAr, "تعديل", "Edit"))
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = pick(isAr, "حذف", "Delete"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (showGroupDialog) {
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text(pick(isAr, "مجموعة البوت", "Bot group")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onChangeGroup(null); showGroupDialog = false }, modifier = Modifier.fillMaxWidth()) { Text(pick(isAr, "بدون مجموعة", "No group")) }
                    groups.forEach { group ->
                        TextButton(onClick = { onChangeGroup(group.id); showGroupDialog = false }, modifier = Modifier.fillMaxWidth()) { Text(group.name) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showGroupDialog = false }) { Text(pick(isAr, "إغلاق", "Close")) } }
        )
    }
}

@Composable
fun CreateOrEditBotScreen(
    isAr: Boolean,
    editingBot: CustomBotItem?,
    onBack: () -> Unit,
    onSaveBot: (
        id: Long,
        name: String,
        prompt: String,
        iconOption: BotIconOption,
        accentArgb: Long,
        knowledgeSources: List<BotKnowledgeSource>,
        isPinnedToToolbar: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var name by remember(editingBot?.id) { mutableStateOf(editingBot?.name ?: "") }
    var prompt by remember(editingBot?.id) { mutableStateOf(editingBot?.prompt ?: "") }
    var selectedIcon by remember(editingBot?.id) {
        mutableStateOf(editingBot?.iconOption ?: BotIconOption.BOT_CHAT)
    }
    var selectedColorArgb by remember(editingBot?.id) {
        mutableStateOf(editingBot?.accentArgb ?: BotIconOption.BOT_CHAT.accentArgb)
    }
    var isPinnedToToolbar by remember(editingBot?.id) {
        mutableStateOf(editingBot?.isPinnedToToolbar ?: true)
    }
    val knowledgeSources = remember(editingBot?.id) {
        mutableStateListOf<BotKnowledgeSource>().apply {
            editingBot?.knowledgeSources?.let(::addAll)
        }
    }

    var showIconPicker by remember { mutableStateOf(false) }
    var showPromptHelp by remember { mutableStateOf(false) }
    var showKnowledgeChooser by remember { mutableStateOf(false) }
    var showAddTextKnowledgeDialog by remember { mutableStateOf(false) }
    var knowledgeTitle by remember { mutableStateOf("") }
    var knowledgeContent by remember { mutableStateOf("") }
    var knowledgeError by remember { mutableStateOf<String?>(null) }

    // Zero-permission SAF document picker for Knowledge Base files
    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }.orEmpty()
                if (content.isNotBlank()) {
                    val fileName = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringAfterLast(':')
                        ?.ifBlank { "Document" }
                        ?: "Document"
                    knowledgeSources.add(
                        BotKnowledgeSource(
                            id = UUID.randomUUID().toString(),
                            title = fileName,
                            content = content.take(12000),
                            sourceType = "file"
                        )
                    )
                    knowledgeError = null
                } else {
                    knowledgeError = pick(isAr, "الملف فارغ أو غير نصي", "File is empty or unsupported")
                }
            } catch (_: Exception) {
                knowledgeError = pick(isAr, "تعذر قراءة الملف المحدد", "Unable to read selected file")
            }
        }
    }

    if (showIconPicker) {
        AlertDialog(
            onDismissRequest = { showIconPicker = false },
            title = { Text(pick(isAr, "اختر أيقونة ولون البوت", "Choose Bot Icon & Color")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(176.dp)
                    ) {
                        items(BotIconOption.entries) { option ->
                            val isSelected = selectedIcon == option
                            val bg = Color(option.accentArgb)
                            BotIconPickerGlyph(
                                option = option,
                                contentDescription = if (isAr) option.labelAr else option.labelEn,
                                selected = isSelected,
                                accent = bg,
                                onClick = {
                                    selectedIcon = option
                                    selectedColorArgb = option.accentArgb
                                }
                            )
                        }
                    }
                    Text(
                        text = if (isAr) selectedIcon.labelAr else selectedIcon.labelEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(selectedColorArgb),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showIconPicker = false }) {
                    Text(pick(isAr, "اعتماد الأيقونة", "Done"))
                }
            }
        )
    }

    if (showPromptHelp) {
        AlertDialog(
            onDismissRequest = { showPromptHelp = false },
            title = { Text(pick(isAr, "نصائح لكتابة مطالب البوت", "Bot Prompt Tips")) },
            text = {
                Text(
                    text = pick(
                        isAr,
                        "• حدد دور البوت بدقة (مثلاً: خبير تسويق، مساعد بريد رسمي، مبرمج كوتلن).\n• اذكر الأسلوب المطلوب (مختصر، احترافي، بالعامية أو الفصحى).\n• أضف مصادر معرفة عند الحاجة ليلتزم بها في كل إجابة.",
                        "• Define the bot's role clearly (e.g., Marketing Expert, Email Assistant, Kotlin Dev).\n• Specify tone & output structure.\n• Attach knowledge sources when the bot needs product or project context."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPromptHelp = false }) {
                    Text(pick(isAr, "فهمت", "Got it"))
                }
            }
        )
    }

    if (showKnowledgeChooser) {
        AlertDialog(
            onDismissRequest = { showKnowledgeChooser = false },
            title = { Text(pick(isAr, "إضافة مصدر للمعرفة", "Add Knowledge Source")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            showKnowledgeChooser = false
                            knowledgeTitle = ""
                            knowledgeContent = ""
                            showAddTextKnowledgeDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(pick(isAr, "كتابة أو لصق نص معرفي", "Write or Paste Notes"), fontWeight = FontWeight.Bold)
                                Text(
                                    pick(isAr, "وصف منتجات، تعليمات عمل، أمثلة ردود", "Product details, guidelines, FAQs"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            showKnowledgeChooser = false
                            documentLauncher.launch(arrayOf("text/*", "application/json"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(pick(isAr, "استيراد ملف نصي (TXT / MD / JSON)", "Import Text Document"), fontWeight = FontWeight.Bold)
                                Text(
                                    pick(isAr, "اختيار آمن عبر مدير ملفات النظام", "Secure system document picker"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showKnowledgeChooser = false }) {
                    Text(pick(isAr, "إلغاء", "Cancel"))
                }
            }
        )
    }

    if (showAddTextKnowledgeDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextKnowledgeDialog = false },
            title = { Text(pick(isAr, "إضافة نص لقاعدة المعرفة", "Add Text Knowledge")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = knowledgeTitle,
                        onValueChange = { knowledgeTitle = it },
                        label = { Text(pick(isAr, "عنوان المصدر", "Source Title")) },
                        placeholder = { Text(pick(isAr, "مثال: سياسة المتجر", "e.g., Store Policy")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = knowledgeContent,
                        onValueChange = { knowledgeContent = it },
                        label = { Text(pick(isAr, "المحتوى المعرفي", "Knowledge Content")) },
                        placeholder = { Text(pick(isAr, "الصق المعلومات التي سيتذكرها البوت...", "Paste context for the bot...")) },
                        minLines = 4,
                        maxLines = 7,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (knowledgeTitle.isNotBlank() && knowledgeContent.isNotBlank()) {
                            knowledgeSources.add(
                                BotKnowledgeSource(
                                    id = UUID.randomUUID().toString(),
                                    title = knowledgeTitle.trim(),
                                    content = knowledgeContent.trim().take(12000),
                                    sourceType = "text"
                                )
                            )
                            knowledgeError = null
                            showAddTextKnowledgeDialog = false
                        }
                    },
                    enabled = knowledgeTitle.isNotBlank() && knowledgeContent.isNotBlank()
                ) {
                    Text(pick(isAr, "إضافة", "Add"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextKnowledgeDialog = false }) {
                    Text(pick(isAr, "إلغاء", "Cancel"))
                }
            }
        )
    }

    val canSave = name.isNotBlank() && prompt.isNotBlank()

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar matching Reference Image 1
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("create_bot_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = pick(isAr, "رجوع", "Back")
                        )
                    }
                    Text(
                        text = if (editingBot != null) {
                            pick(isAr, "تعديل البوت", "Edit Bot")
                        } else {
                            pick(isAr, "إنشاء بوت", "Create Bot")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Name * + Bot Icon Picker (Image 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = pick(isAr, "الاسم", "Name"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "*",
                            color = Color(0xFFEF4444),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            placeholder = {
                                Text(pick(isAr, "على سبيل المثال: مُنشئ محتوى", "e.g., Content Creator"))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_bot_name_input")
                        )

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(selectedColorArgb).copy(alpha = 0.16f))
                                .border(1.5.dp, Color(selectedColorArgb), CircleShape)
                                .clickable { showIconPicker = true }
                                .testTag("create_bot_icon_picker"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = botIconVector(selectedIcon),
                                contentDescription = pick(isAr, "اختيار أيقونة البوت", "Pick Bot Icon"),
                                tint = Color(selectedColorArgb),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // Prompt * + Help icon + Explanation + Multiline field (Image 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = pick(isAr, "أدخل مطالبك", "Enter your prompt"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "*",
                                color = Color(0xFFEF4444),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { showPromptHelp = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = pick(isAr, "مساعدة", "Help"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = pick(
                            isAr,
                            "قل للروبوت ما هو دوره (مثل: خبير في المبيعات، مُنشئ محتوى..) وما المهام التي سيقوم بها لك. لاحظ أنه كلما كانت التعليمات أوضح وأكثر تفصيلاً، كان الروبوت أكثر دقة في معالجة طلباتك.",
                            "Tell the bot its role (e.g., Sales Expert, Content Creator) and what tasks it should do. Clearer, detailed instructions yield more accurate results."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )

                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = {
                            Text(
                                pick(
                                    isAr,
                                    "على سبيل المثال: أنت مُنشئ محتوى محترف، اكتب منشورًا اجتماعيًا بأسلوب احترافي، يشمل: افتتاح جذاب، محتوى رئيسي، واستنتاج بدعوة للعمل.",
                                    "Example: You are a professional content creator. Write an engaging social post with a hook, body, and call to action."
                                )
                            )
                        },
                        minLines = 6,
                        maxLines = 10,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_bot_prompt_input")
                    )
                }
            }

            // Knowledge Base (Optional) (Image 1)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = pick(isAr, "قاعدة المعرفة (اختياري)", "Knowledge Base (Optional)"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        onClick = { showKnowledgeChooser = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_knowledge_source_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = pick(isAr, "إضافة مصدر للمعرفة", "Add knowledge source"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    knowledgeError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    knowledgeSources.forEach { src ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (src.sourceType == "file") Icons.Rounded.UploadFile else Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = src.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${src.content.length} ${pick(isAr, "حرف", "chars")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { knowledgeSources.remove(src) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = pick(isAr, "إزالة", "Remove"),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = pick(
                            isAr,
                            "قدّم المستندات التي تريد أن يتذكرها البوت — مثل وصف المنتجات، تفاصيل المشاريع، سير العمل، أو أهداف العمل. هذا يساعد البوت على الاستجابة بدقة والبقاء متوافقًا مع احتياجاتك الواقعية.",
                            "Provide documents you want the bot to remember — such as product descriptions, project specs, workflows, or business goals."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }

            // Pin to Keyboard Toolbar toggle
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pick(
                                    isAr,
                                    "إظهار أيقونة البوت في شريط لوحة المفاتيح",
                                    "Show bot icon directly in keyboard bar"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = pick(
                                    isAr,
                                    "يتيح تشغيل هذا البوت بضغطة واحدة عبر أيقونته المخصصة",
                                    "Run this bot in one tap from its dedicated toolbar icon"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPinnedToToolbar,
                            onCheckedChange = { isPinnedToToolbar = it },
                            modifier = Modifier.testTag("create_bot_pin_switch")
                        )
                    }
                }
            }
        }

        // Bottom CTA Button ("إضافة إلى الروبوت الخاص بي") matching Image 1
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = {
                    onSaveBot(
                        editingBot?.id ?: 0L,
                        name,
                        prompt,
                        selectedIcon,
                        selectedColorArgb,
                        knowledgeSources.toList(),
                        isPinnedToToolbar
                    )
                },
                enabled = canSave,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(52.dp)
                    .testTag("save_bot_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (editingBot != null) {
                        pick(isAr, "حفظ التعديلات", "Save Bot Changes")
                    } else {
                        pick(isAr, "إضافة إلى الروبوت الخاص بي", "Add to My Bots")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
