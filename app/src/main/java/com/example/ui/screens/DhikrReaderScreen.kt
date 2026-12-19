package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.OpenDuaMapping
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.InlineDhikrAudioBar
import com.example.ui.components.PlayAllSessionBar
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DhikrReaderScreen(
    route: AppRoute.Reader,
    state: MainUiState,
    audioState: AudioPlaybackState = AudioPlaybackState(),
    cachedAudioKeys: Set<String> = emptySet(),
    activeAudioDownloads: Set<String> = emptySet(),
    onBack: () -> Unit,
    onIncrement: (DhikrItem) -> Unit,
    onResetSingle: (DhikrItem) -> Unit,
    onResetSession: (DhikrCategory) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onPinToWidget: (DhikrItem) -> Unit,
    onDismissBanner: () -> Unit,
    onOpenManage: (DhikrCategory) -> Unit = {},
    onToggleAudioPlayPause: (DhikrItem) -> Unit = {},
    onStartPlayAll: (DhikrCategory, List<DhikrItem>) -> Unit = { _, _ -> },
    onTogglePauseResumeAudio: () -> Unit = {},
    onReplayAudio: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    onSeekAudioTo: (Int) -> Unit = {},
    onSkipPrevAudio: () -> Unit = {},
    onSkipNextAudio: () -> Unit = {},
    onDownloadOrDeleteAudio: (DhikrItem) -> Unit = {},
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val items = state.itemsForReader(route)
    val initialIndex = remember(route.initialDhikrId, items.size) {
        if (route.initialDhikrId != null) {
            items.indexOfFirst { it.id == route.initialDhikrId }.coerceAtLeast(0)
        } else {
            0
        }
    }
    var currentIndex by remember(route) { mutableIntStateOf(initialIndex) }
    if (currentIndex >= items.size && items.isNotEmpty()) {
        currentIndex = items.lastIndex
    }

    var benefitsExpanded by remember(currentIndex) { mutableStateOf(false) }
    var isAdvancing by remember(currentIndex) { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(currentIndex) {
        scrollState.scrollTo(0)
    }

    // Keep the visible card synced as Play All advances through Morning/Evening entries in order.
    LaunchedEffect(audioState.currentDhikrId, audioState.isPlayAllActive) {
        if (audioState.isPlayAllActive && audioState.playAllCategory == route.category) {
            val activeId = audioState.currentDhikrId ?: return@LaunchedEffect
            val targetIdx = items.indexOfFirst { it.id == activeId }
            if (targetIdx >= 0 && targetIdx != currentIndex) {
                currentIndex = targetIdx
            }
        }
    }

    val lang = state.settings.selectedLanguage
    val hideTranslationAndTranslit = lang.hidesTranslationAndTransliteration
    val showTranslitEffective = state.settings.showTransliteration && !hideTranslationAndTranslit
    val showTranslationEffective = state.settings.showTranslation && !hideTranslationAndTranslit

    val headerTitle = when {
        route.bookmarksOnly -> DhikrTranslations.ui("bookmarks_title", lang, "Bookmarked Dhikrs")
        route.folderId != null -> state.folders.firstOrNull { it.id == route.folderId }?.name
            ?: DhikrTranslations.ui("collections_title", lang, "Collection")
        route.category == DhikrCategory.MORNING -> DhikrTranslations.ui("morning_title", lang, route.category.displayTitle)
        route.category == DhikrCategory.EVENING -> DhikrTranslations.ui("evening_title", lang, route.category.displayTitle)
        route.category == DhikrCategory.BEDTIME -> DhikrTranslations.ui("bedtime_title", lang, route.category.displayTitle)
        route.category == DhikrCategory.AFTER_SALAH -> DhikrTranslations.ui("after_salah_title", lang, route.category.displayTitle)
        else -> DhikrTranslations.ui("cat_${route.category.id}", lang, route.category.displayTitle)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.cardBg)
                    .testTag("reader_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = palette.primaryText,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    maxLines = 1,
                )
                if (items.isNotEmpty()) {
                    Text(
                        text = DhikrTranslations.uiFormat("reader_of_total", lang, "{0} of {1}", currentIndex + 1, items.size) +
                            if (!route.category.includedInStreak && !route.bookmarksOnly && route.folderId == null) {
                                " · ${DhikrTranslations.ui("not_in_streak", lang, "not in streak")}"
                            } else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                    )
                }
            }
            if (!route.bookmarksOnly && route.folderId == null && route.category != DhikrCategory.CUSTOM) {
                if (route.category.includedInStreak) {
                    IconButton(
                        onClick = { onOpenManage(route.category) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("reader_manage_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Manage dhikr list",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(
                    onClick = { onResetSession(route.category) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("reader_reset_session_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset session progress",
                        tint = palette.primaryText,
                    )
                }
            }
        }

        // Thin session progress line
        if (items.isNotEmpty()) {
            val doneItems = items.count { state.isCompleted(it) }
            LinearProgressIndicator(
                progress = { doneItems.toFloat() / items.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = palette.accent,
                trackColor = Color(0x45FFFFFF),
            )
        }

        // Play All feature for Morning and Evening adhkar (never auto-plays)
        val supportsPlayAll = !route.bookmarksOnly && route.folderId == null &&
            (route.category == DhikrCategory.MORNING || route.category == DhikrCategory.EVENING)
        if (supportsPlayAll && items.isNotEmpty()) {
            val playableCount = remember(items) { OpenDuaMapping.buildPlayAllQueue(items).size }
            if (playableCount > 0) {
                PlayAllSessionBar(
                    category = route.category,
                    audioState = audioState,
                    playableCount = playableCount,
                    lang = lang,
                    onStartPlayAll = { onStartPlayAll(route.category, items) },
                    onTogglePauseResume = onTogglePauseResumeAudio,
                    onPrev = onSkipPrevAudio,
                    onNext = onSkipNextAudio,
                    onStop = onStopAudio,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        // Celebration banner when a streak session finishes
        AnimatedVisibility(visible = state.sessionCompletedBanner == route.category) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                containerColor = palette.streakMorning.copy(alpha = 0.25f),
                borderColor = palette.streakMorning,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.streakMorning,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val catShort = DhikrTranslations.ui("cat_${route.category.id}", lang, route.category.shortTitle)
                        Text(
                            text = DhikrTranslations.uiFormat("session_complete_title", lang, "MashaAllah! {0} complete", catShort),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = DhikrTranslations.ui("session_complete_body", lang, "Your streak dot for today has been filled."),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xE6FFFFFF),
                        )
                    }
                    TextButton(onClick = onDismissBanner) {
                        Text(DhikrTranslations.ui("ok", lang, "OK"), color = palette.streakMorning)
                    }
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(contentPadding = PaddingValues(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = DhikrTranslations.ui("no_dhikrs_yet", lang, "No dhikrs to display here yet."),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            return@Column
        }

        val item = items[currentIndex]
        val currentCount = state.currentCountFor(item)
        val isDone = currentCount >= item.targetCount
        val isPinned = state.settings.pinnedWidgetDhikrIds.contains(item.id)

        val handleTap: () -> Unit = {
            if (isAdvancing) {
                // ignore rapid extra taps during transition beat
            } else if (!isDone) {
                if (state.settings.hapticFeedback) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val isFinalTap = (currentCount + 1) >= item.targetCount
                onIncrement(item)
                if (isFinalTap && currentIndex < items.lastIndex) {
                    isAdvancing = true
                    scope.launch {
                        delay(280L)
                        if (currentIndex < items.lastIndex) {
                            currentIndex++
                        }
                        isAdvancing = false
                    }
                }
            } else if (currentIndex < items.lastIndex) {
                currentIndex++
            }
        }

        // Main scrollable dhikr card
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reader_dhikr_card"),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(20.dp),
                onClick = handleTap,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Title + actions row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val displayTitle = remember(item.id, item.title, lang) {
                            DhikrTranslations.titleFor(item.id, lang, item.title)
                        }
                        val recitePrefix = remember(lang) { DhikrTranslations.ui("recite_prefix", lang, "Recite") }
                        Column(modifier = Modifier.weight(1f)) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = displayTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.headerText,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.accent.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = "$recitePrefix ${item.targetCount}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleBookmark(item.id) },
                            modifier = Modifier.testTag("reader_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (item.isBookmarked) "Remove bookmark" else "Bookmark dhikr",
                                tint = if (item.isBookmarked) palette.accent else palette.secondaryText,
                            )
                        }

                        IconButton(
                            onClick = { onPinToWidget(item) },
                            modifier = Modifier.testTag("reader_pin_widget_button"),
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "Pin to Custom Dua widget",
                                tint = if (isPinned) palette.streakBedtime else palette.secondaryText,
                            )
                        }

                        IconButton(
                            onClick = {
                                val localizedTitle = DhikrTranslations.titleFor(item.id, lang, item.title)
                                val localizedTranslation = DhikrTranslations.translationFor(item.id, lang, item.translation)
                                val shareText = buildString {
                                    appendLine(localizedTitle)
                                    appendLine()
                                    appendLine(item.arabic)
                                    if (!hideTranslationAndTranslit && item.transliteration.isNotBlank()) {
                                        appendLine()
                                        appendLine(item.transliteration)
                                    }
                                    if (!hideTranslationAndTranslit && localizedTranslation.isNotBlank()) {
                                        appendLine()
                                        appendLine(localizedTranslation)
                                    }
                                    if (item.reference.isNotBlank()) {
                                        appendLine()
                                        append("— ${item.reference}")
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                val shareLabel = DhikrTranslations.ui("share_dhikr", lang, "Share dhikr")
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, shareLabel))
                                }
                            },
                            modifier = Modifier.testTag("reader_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share dhikr",
                                tint = palette.secondaryText,
                            )
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    // OpenDua audio playback bar (shown only when a verified Muhammad Jumah recording exists)
                    val openDuaRef = OpenDuaMapping.refFor(item.id)
                    if (openDuaRef != null) {
                        InlineDhikrAudioBar(
                            item = item,
                            ref = openDuaRef,
                            audioState = audioState,
                            isCached = cachedAudioKeys.contains(openDuaRef.storageKey),
                            isDownloading = activeAudioDownloads.contains(openDuaRef.storageKey),
                            lang = lang,
                            onPlayPause = { onToggleAudioPlayPause(item) },
                            onReplay = onReplayAudio,
                            onStop = onStopAudio,
                            onSeekTo = onSeekAudioTo,
                            onDownloadOrDelete = { onDownloadOrDeleteAudio(item) },
                        )
                    }

                    // Arabic Text (inline Word-by-Word directly beneath each Arabic word when enabled; pure Arabic in Arabic mode)
                    if (state.settings.showWordByWord && !hideTranslationAndTranslit && item.wordByWord.isNotEmpty()) {
                        val wordSections = remember(item.wordByWord) {
                            val sections = mutableListOf<List<com.example.data.model.WordMeaning>>()
                            val current = mutableListOf<com.example.data.model.WordMeaning>()
                            for (w in item.wordByWord) {
                                if (w.isSectionBreak) {
                                    if (current.isNotEmpty()) {
                                        sections += current.toList()
                                        current.clear()
                                    }
                                } else {
                                    current += w
                                }
                            }
                            if (current.isNotEmpty()) {
                                sections += current.toList()
                            }
                            sections
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            wordSections.forEachIndexed { sectionIndex, sectionWords ->
                                if (sectionIndex > 0) {
                                    HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.Start),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        sectionWords.forEach { word ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.padding(horizontal = 2.dp),
                                            ) {
                                                Text(
                                                    text = word.arabic,
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontFamily = ArabicFont,
                                                        fontSize = state.settings.arabicFontSizeSp.sp,
                                                        lineHeight = (state.settings.arabicFontSizeSp * 1.55f).sp,
                                                        fontWeight = FontWeight.Normal,
                                                    ),
                                                    color = palette.primaryText,
                                                    textAlign = TextAlign.Center,
                                                )
                                                if (!hideTranslationAndTranslit) {
                                                    Spacer(Modifier.height(2.dp))
                                                    if (showTranslitEffective) {
                                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                            Text(
                                                                text = word.transliteration,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontStyle = FontStyle.Italic,
                                                                    fontSize = (state.settings.transliterationFontSizeSp * 0.78f).coerceAtLeast(10f).sp,
                                                                    lineHeight = (state.settings.transliterationFontSizeSp * 1.0f).coerceAtLeast(13f).sp,
                                                                ),
                                                                color = palette.accent,
                                                                textAlign = TextAlign.Center,
                                                            )
                                                        }
                                                    }
                                                    val localizedWordMeaning = DhikrTranslations.wordMeaningFor(word.meaning, lang)
                                                    if (localizedWordMeaning.isNotBlank()) {
                                                        CompositionLocalProvider(
                                                            LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                                        ) {
                                                            Text(
                                                                text = localizedWordMeaning,
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontSize = (state.settings.translationFontSizeSp * 0.78f).coerceAtLeast(10f).sp,
                                                                    lineHeight = (state.settings.translationFontSizeSp * 1.05f).coerceAtLeast(13f).sp,
                                                                ),
                                                                color = palette.wbwText,
                                                                textAlign = TextAlign.Center,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (item.arabic.isNotBlank()) {
                        val arabicSections = remember(item.arabic) {
                            item.arabic.split("\n\n").filter { it.isNotBlank() }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            arabicSections.forEachIndexed { sectionIndex, paragraph ->
                                if (sectionIndex > 0) {
                                    HorizontalDivider(color = palette.divider.copy(alpha = 0.55f))
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = paragraph,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = ArabicFont,
                                            fontSize = state.settings.arabicFontSizeSp.sp,
                                            lineHeight = (state.settings.arabicFontSizeSp * 1.75f).sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        color = palette.primaryText,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // Complete Transliteration (hidden in Arabic mode and toggleable in Settings)
                    if (showTranslitEffective && item.transliteration.isNotBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = DhikrTranslations.ui("transliteration_label", lang, "TRANSLITERATION"),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = palette.accent,
                            )
                            Text(
                                text = item.transliteration,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = state.settings.transliterationFontSizeSp.sp,
                                    lineHeight = (state.settings.transliterationFontSizeSp * 1.48f).sp,
                                    fontStyle = FontStyle.Italic,
                                ),
                                color = palette.translitText,
                            )
                        }
                    }

                    // Complete Translation (localized; hidden in Arabic mode and toggleable in Settings)
                    val localizedTranslation = remember(item.id, item.translation, lang) {
                        DhikrTranslations.translationFor(item.id, lang, item.translation)
                    }
                    if (showTranslationEffective && localizedTranslation.isNotBlank()) {
                        val trLabel = remember(lang) {
                            val base = DhikrTranslations.ui("translation_label", lang, "TRANSLATION")
                            if (lang == com.example.data.model.AppLanguage.ENGLISH) base
                            else "$base · ${lang.nativeName}"
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Text(
                                    text = trLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                    color = palette.streakBedtime,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = localizedTranslation,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = state.settings.translationFontSizeSp.sp,
                                        lineHeight = (state.settings.translationFontSizeSp * 1.55f).sp,
                                    ),
                                    color = palette.primaryText,
                                    textAlign = if (lang.isRtl) TextAlign.Right else TextAlign.Left,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    // Reference badge
                    if (item.reference.isNotBlank()) {
                        val srcLabel = remember(lang) { DhikrTranslations.ui("source_label", lang, "Source") }
                        Text(
                            text = "$srcLabel: ${item.reference}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            // Collapsible Benefits / Virtues Dropdown
            if (item.benefits.isNotBlank()) {
                val chevronAngle by animateFloatAsState(
                    targetValue = if (benefitsExpanded) 180f else 0f,
                    label = "benefits_chevron",
                )
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("benefits_dropdown_card"),
                    shape = RoundedCornerShape(18.dp),
                    onClick = { benefitsExpanded = !benefitsExpanded },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = DhikrTranslations.ui("benefits_title", lang, "Benefits & Virtues"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (benefitsExpanded) "Collapse benefits" else "Expand benefits",
                                tint = palette.secondaryText,
                                modifier = Modifier.rotate(chevronAngle),
                            )
                        }
                        AnimatedVisibility(
                            visible = benefitsExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            Column(modifier = Modifier.padding(top = 12.dp)) {
                                HorizontalDivider(color = palette.divider)
                                Spacer(Modifier.height(10.dp))
                                val localizedBenefits = remember(item.id, lang, item.benefits) {
                                    DhikrTranslations.benefitsFor(item.id, lang, item.benefits)
                                }
                                Text(
                                    text = localizedBenefits,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryText,
                                    textAlign = if (lang.isRtl) TextAlign.Right else TextAlign.Left,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (item.reference.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = item.reference,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Compact Eloquent Tasbih Counter Dock
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { if (currentIndex > 0) currentIndex-- },
                    enabled = currentIndex > 0,
                    modifier = Modifier.testTag("reader_prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous dhikr",
                        tint = if (currentIndex > 0) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(26.dp),
                    )
                }

                // Compact, eloquent theme-colored tap pill (48dp touch zone preserved)
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        onClick = handleTap,
                        shape = RoundedCornerShape(50),
                        color = palette.accent,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.35f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(42.dp)
                            .testTag("reader_count_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            CircularProgressRing(
                                progress = currentCount.toFloat() / item.targetCount.toFloat(),
                                size = 24.dp,
                                strokeWidth = 2.6.dp,
                                trackColor = palette.onAccent.copy(alpha = 0.25f),
                                progressColor = palette.onAccent,
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Done",
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(13.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = if (isDone) {
                                    if (currentIndex < items.lastIndex) {
                                        DhikrTranslations.ui("next", lang, "Next")
                                    } else {
                                        DhikrTranslations.ui("done", lang, "Done")
                                    }
                                } else {
                                    "$currentCount / ${item.targetCount}"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.3.sp,
                                ),
                                color = palette.onAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (currentCount > 0 && !isDone) {
                    IconButton(
                        onClick = { onResetSingle(item) },
                        modifier = Modifier.testTag("reader_reset_item_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset counter",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = { if (currentIndex < items.lastIndex) currentIndex++ },
                    enabled = currentIndex < items.lastIndex,
                    modifier = Modifier.testTag("reader_next_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next dhikr",
                        tint = if (currentIndex < items.lastIndex) palette.primaryText else palette.mutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
        if (audioState.uiMode == com.example.data.opendua.AudioPlayerUiMode.MINI_BAR) {
            Spacer(Modifier.height(66.dp))
        }
    }
}
