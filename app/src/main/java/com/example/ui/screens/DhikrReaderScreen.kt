package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.OpenDuaMapping
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.InlineDhikrAudioBar
import com.example.ui.components.PlayAllSessionBar
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    onOpenPictureStudio: (DhikrItem) -> Unit = {},
    onDismissBanner: () -> Unit,
    onOpenManage: (DhikrCategory) -> Unit = {},
    onSaveCustomDhikr: (
        existingId: Long?,
        folderId: Long?,
        title: String,
        arabic: String,
        transliteration: String,
        translation: String,
        benefits: String,
        reference: String,
        targetCount: Int,
        assignedCategory: DhikrCategory?,
        includeInStreak: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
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

    var isAdvancing by remember(currentIndex) { mutableStateOf(false) }
    var editingCustomDhikr by remember { mutableStateOf<DhikrItem?>(null) }
    var benefitsDialogItem by remember { mutableStateOf<DhikrItem?>(null) }
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size.coerceAtLeast(1) },
    )

    // Keep currentIndex synced with HorizontalPager swipes
    LaunchedEffect(pagerState.currentPage) {
        if (items.isNotEmpty() && pagerState.currentPage != currentIndex) {
            currentIndex = pagerState.currentPage.coerceIn(0, items.lastIndex)
        }
    }

    // Keep pager synced when currentIndex changes programmatically (Dots scrub / Next / Prev / Auto-advance / Play All)
    LaunchedEffect(currentIndex) {
        if (items.isEmpty()) return@LaunchedEffect
        val target = currentIndex.coerceIn(0, items.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Keep visible card synced as Play All advances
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
                AutoSizeText(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText,
                    minFontSize = 11.sp,
                )
                if (items.isNotEmpty()) {
                    AutoSizeText(
                        text = DhikrTranslations.uiFormat("reader_of_total", lang, "{0} of {1}", currentIndex + 1, items.size) +
                            if (!route.category.includedInStreak && !route.bookmarksOnly && route.folderId == null) {
                                " · ${DhikrTranslations.ui("not_in_streak", lang, "not in streak")}"
                            } else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        minFontSize = 8.sp,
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
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("session_complete_title", lang, "MashaAllah! {0} complete", catShort),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 2,
                            minFontSize = 10.sp,
                        )
                        AutoSizeText(
                            text = DhikrTranslations.ui("session_complete_body", lang, "Your streak dot for today has been filled."),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xE6FFFFFF),
                            maxLines = 2,
                            minFontSize = 8.5.sp,
                        )
                    }
                    TextButton(onClick = onDismissBanner) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("ok", lang, "OK"),
                            color = palette.streakMorning,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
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

        fun tapForItem(item: DhikrItem, index: Int) {
            val count = state.currentCountFor(item)
            val done = count >= item.targetCount
            if (isAdvancing) return
            if (!done) {
                if (state.settings.hapticFeedback) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val isFinalTap = (count + 1) >= item.targetCount
                onIncrement(item)
                if (isFinalTap && index < items.lastIndex) {
                    isAdvancing = true
                    scope.launch {
                        delay(280L)
                        if (index < items.lastIndex) {
                            currentIndex = index + 1
                        }
                        isAdvancing = false
                    }
                }
            } else if (index < items.lastIndex) {
                currentIndex = index + 1
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("reader_horizontal_pager"),
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) { pageIndex ->
            val pageItem = items[pageIndex]
            val pageCount = state.currentCountFor(pageItem)
            val pageDone = pageCount >= pageItem.targetCount
            DhikrCardContent(
                item = pageItem,
                state = state,
                lang = lang,
                audioState = audioState,
                cachedAudioKeys = cachedAudioKeys,
                activeAudioDownloads = activeAudioDownloads,
                currentCount = pageCount,
                isDone = pageDone,
                onIncrementTap = { tapForItem(pageItem, pageIndex) },
                onResetTap = { onResetSingle(pageItem) },
                onOpenBenefits = { benefitsDialogItem = pageItem },
                onToggleBookmark = { onToggleBookmark(pageItem.id) },
                onPinToWidget = { onPinToWidget(pageItem) },
                onOpenPictureStudio = { onOpenPictureStudio(pageItem) },
                onEditCustom = { editingCustomDhikr = pageItem },
                onToggleAudioPlayPause = { onToggleAudioPlayPause(pageItem) },
                onReplayAudio = onReplayAudio,
                onStopAudio = onStopAudio,
                onSeekAudioTo = onSeekAudioTo,
                onDownloadOrDeleteAudio = { onDownloadOrDeleteAudio(pageItem) },
            )
        }

        // Interactive sideways scroll dots map strip (tap or drag to scrub through cards)
        SidewaysScrollDotsMap(
            items = items,
            currentIndex = currentIndex,
            isCompleted = { state.isCompleted(it) },
            onSelectIndex = { targetIdx ->
                if (targetIdx != currentIndex) {
                    if (state.settings.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = targetIdx
                }
            },
            onScrubIndex = { targetIdx ->
                val clamped = targetIdx.coerceIn(0, items.lastIndex)
                if (clamped != currentIndex) {
                    if (state.settings.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = clamped
                    scope.launch { pagerState.scrollToPage(clamped) }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )

        if (audioState.uiMode == AudioPlayerUiMode.MINI_BAR) {
            Spacer(Modifier.height(66.dp))
        }
    }

    benefitsDialogItem?.let { dialogItem ->
        BenefitsPopupDialog(
            item = dialogItem,
            lang = lang,
            onDismiss = { benefitsDialogItem = null },
        )
    }

    editingCustomDhikr?.let { editItem ->
        val initCat = state.settings.customDhikrPeriodMap[editItem.id]?.let { catId ->
            DhikrCategory.entries.firstOrNull { it.id == catId }
        }
        val initStreak = state.settings.isDhikrIncludedInStreak(editItem)
        CustomDhikrEditorDialog(
            folders = state.folders,
            lang = lang,
            initial = editItem,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            onDismiss = { editingCustomDhikr = null },
            onSave = { folderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = editItem.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                onSaveCustomDhikr(rawId, folderId, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                editingCustomDhikr = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DhikrCardContent(
    item: DhikrItem,
    state: MainUiState,
    lang: AppLanguage,
    audioState: AudioPlaybackState,
    cachedAudioKeys: Set<String>,
    activeAudioDownloads: Set<String>,
    currentCount: Int,
    isDone: Boolean,
    onIncrementTap: () -> Unit,
    onResetTap: () -> Unit,
    onOpenBenefits: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPinToWidget: () -> Unit,
    onOpenPictureStudio: () -> Unit,
    onEditCustom: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onReplayAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onSeekAudioTo: (Int) -> Unit,
    onDownloadOrDeleteAudio: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val context = LocalContext.current
    val hideTranslationAndTranslit = lang.hidesTranslationAndTransliteration
    val showTranslitEffective = state.settings.showTransliteration && !hideTranslationAndTranslit
    val showTranslationEffective = state.settings.showTranslation && !hideTranslationAndTranslit
    val isPinned = state.settings.pinnedWidgetDhikrIds.contains(item.id)
    val cardScrollState = rememberScrollState()

    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_dhikr_card"),
        shape = RoundedCornerShape(24.dp),
        borderColor = if (isDone) palette.accent.copy(alpha = 0.72f) else palette.cardBorder,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(cardScrollState)
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 114.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            val displayTitle = remember(item.id, item.title, lang) {
                DhikrTranslations.titleFor(item.id, lang, item.title)
            }
            val recitePrefix = remember(lang) { DhikrTranslations.ui("recite_prefix", lang, "Recite") }

            // 1. Center-justified Title (scales down smoothly without splitting words mid-word on narrow screens)
            CompositionLocalProvider(
                LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                AutoSizeText(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.headerText,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis,
                    minFontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 2. Action row below title: Share / Pin / Bookmark / Picture left-justified, Recite xx right-justified
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Share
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
                            contentDescription = DhikrTranslations.ui("share_dhikr", lang, "Share dhikr"),
                            tint = palette.secondaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Pin
                    IconButton(
                        onClick = onPinToWidget,
                        modifier = Modifier.testTag("reader_pin_widget_button"),
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin to Custom Dua widget",
                            tint = if (isPinned) palette.streakBedtime else palette.secondaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Bookmark
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("reader_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (item.isBookmarked) "Remove bookmark" else "Bookmark dhikr",
                            tint = if (item.isBookmarked) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Add Picture (Share Card Studio with 12 Islamic frames)
                    IconButton(
                        onClick = onOpenPictureStudio,
                        modifier = Modifier.testTag("reader_picture_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = DhikrTranslations.ui("create_picture_btn", lang, "Create dua picture"),
                            tint = palette.accent,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    if (item.isCustom) {
                        IconButton(
                            onClick = onEditCustom,
                            modifier = Modifier.testTag("reader_edit_custom_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit custom dhikr",
                                tint = palette.accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                // Right-justified Recite xx pill
                val recitePillText = if (item.id == "m_la_ilaha_10") {
                    DhikrTranslations.ui("tahlil_recite_range", lang, "Recite 10× or 100×")
                } else {
                    "$recitePrefix ${item.targetCount}×"
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.accent.copy(alpha = 0.2f),
                ) {
                    AutoSizeText(
                        text = recitePillText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                        maxLines = 1,
                        minFontSize = 8.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            HorizontalDivider(color = palette.divider)

            // OpenDua audio playback bar
            val openDuaRef = OpenDuaMapping.refFor(item.id)
            if (openDuaRef != null) {
                InlineDhikrAudioBar(
                    item = item,
                    ref = openDuaRef,
                    audioState = audioState,
                    isCached = cachedAudioKeys.contains(openDuaRef.storageKey),
                    isDownloading = activeAudioDownloads.contains(openDuaRef.storageKey),
                    lang = lang,
                    onPlayPause = onToggleAudioPlayPause,
                    onReplay = onReplayAudio,
                    onStop = onStopAudio,
                    onSeekTo = onSeekAudioTo,
                    onDownloadOrDelete = onDownloadOrDeleteAudio,
                )
            }

            // Arabic Text / Word-by-Word (uses dedicated wbwFontSizeSp!)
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
                                        Spacer(Modifier.height(2.dp))
                                        if (showTranslitEffective) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = word.transliteration,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontStyle = FontStyle.Italic,
                                                        fontSize = state.settings.wbwFontSizeSp.sp,
                                                        lineHeight = (state.settings.wbwFontSizeSp * 1.25f).sp,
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
                                                        fontSize = state.settings.wbwFontSizeSp.sp,
                                                        lineHeight = (state.settings.wbwFontSizeSp * 1.25f).sp,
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

            val localizedTranslation = remember(item.id, item.translation, lang) {
                DhikrTranslations.translationFor(item.id, lang, item.translation)
            }
            if (showTranslationEffective && localizedTranslation.isNotBlank()) {
                val trLabel = remember(lang) {
                    val base = DhikrTranslations.ui("translation_label", lang, "TRANSLATION")
                    if (lang == AppLanguage.ENGLISH) base else "$base · ${lang.nativeName}"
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

            if (item.reference.isNotBlank()) {
                val srcLabel = remember(lang) { DhikrTranslations.ui("source_label", lang, "Source") }
                Text(
                    text = "$srcLabel: ${item.reference}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                )
            }
        }

            // Docked bottom bar overlaying the bottom ~1/5 of the card so scrolling text emerges cleanly above it
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    palette.cardBgElevated.copy(alpha = 0.94f),
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .background(palette.cardBgElevated.copy(alpha = 0.97f)),
                ) {
                    HorizontalDivider(
                        color = palette.divider.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Left: Benefits & Virtues pop-up trigger
                        if (item.benefits.isNotBlank()) {
                            Surface(
                                onClick = onOpenBenefits,
                                shape = RoundedCornerShape(16.dp),
                                color = palette.accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.32f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("benefits_popup_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AutoSizeText(
                                        text = DhikrTranslations.ui("benefits_btn_short", lang, "Benefits & Virtues"),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primaryText,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        minFontSize = 9.sp,
                                    )
                                }
                            }
                        } else if (item.reference.isNotBlank()) {
                            AutoSizeText(
                                text = item.reference,
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedText,
                                maxLines = 2,
                                minFontSize = 9.sp,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }

                        Spacer(Modifier.width(12.dp))
                        VerticalDivider(
                            color = palette.divider.copy(alpha = 0.8f),
                            modifier = Modifier.height(42.dp),
                        )
                        Spacer(Modifier.width(10.dp))

                        // Right: optional reset + original Daily Dhikr circular tap counter ring
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (currentCount > 0 && !isDone) {
                                IconButton(
                                    onClick = onResetTap,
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

                            Surface(
                                onClick = onIncrementTap,
                                shape = CircleShape,
                                color = if (isDone) palette.accent.copy(alpha = 0.22f) else palette.accent.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reader_count_button"),
                            ) {
                                CircularProgressRing(
                                    progress = (currentCount.toFloat() / item.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                                    size = 64.dp,
                                    strokeWidth = 4.dp,
                                    trackColor = palette.mutedText.copy(alpha = 0.24f),
                                    progressColor = palette.accent,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                    ) {
                                        if (isDone) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = DhikrTranslations.ui("done", lang, "Done"),
                                                tint = palette.accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            AutoSizeText(
                                                text = "$currentCount/${item.targetCount}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.accent,
                                                maxLines = 1,
                                                minFontSize = 7.sp,
                                            )
                                        } else {
                                            AutoSizeText(
                                                text = currentCount.toString(),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 20.sp,
                                                ),
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                minFontSize = 11.sp,
                                            )
                                            AutoSizeText(
                                                text = DhikrTranslations.uiFormat("counter_of_fmt", lang, "of {0}", item.targetCount),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = palette.mutedText,
                                                maxLines = 1,
                                                minFontSize = 7.sp,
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
    }
}

@Composable
private fun SidewaysScrollDotsMap(
    items: List<DhikrItem>,
    currentIndex: Int,
    isCompleted: (DhikrItem) -> Boolean,
    onSelectIndex: (Int) -> Unit,
    onScrubIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.size <= 1) return
    val palette = LocalDhikrPalette.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var stripWidthPx by remember { mutableIntStateOf(1) }

    fun indexAtX(x: Float): Int {
        val w = stripWidthPx.coerceAtLeast(1).toFloat()
        val rawFraction = (x / w).coerceIn(0f, 0.9999f)
        val fraction = if (isRtl) 1f - rawFraction else rawFraction
        return (fraction * items.size).toInt().coerceIn(0, items.lastIndex)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = { if (currentIndex > 0) onSelectIndex(currentIndex - 1) },
            enabled = currentIndex > 0,
            modifier = Modifier.testTag("reader_prev_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous dhikr",
                tint = if (currentIndex > 0) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .onSizeChanged { stripWidthPx = it.width }
                .pointerInput(items.size, isRtl) {
                    detectTapGestures { offset ->
                        onScrubIndex(indexAtX(offset.x))
                    }
                }
                .pointerInput(items.size, isRtl) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onScrubIndex(indexAtX(change.position.x))
                    }
                }
                .testTag("reader_dots_map"),
            contentAlignment = Alignment.Center,
        ) {
            val dotSpacing = when {
                items.size > 20 -> 3.dp
                items.size > 14 -> 4.dp
                else -> 6.dp
            }
            val baseDotSize = when {
                items.size > 20 -> 5.dp
                items.size > 14 -> 6.dp
                else -> 7.dp
            }
            val activeWidth by animateDpAsState(
                targetValue = if (items.size > 20) 14.dp else 18.dp,
                label = "active_dot_width",
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(dotSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { idx, item ->
                    val isActive = idx == currentIndex
                    val done = isCompleted(item)
                    Box(
                        modifier = Modifier
                            .size(
                                width = if (isActive) activeWidth else baseDotSize,
                                height = baseDotSize,
                            )
                            .clip(CircleShape)
                            .background(
                                when {
                                    isActive -> palette.accent
                                    done -> palette.accent.copy(alpha = 0.55f)
                                    else -> palette.mutedText.copy(alpha = 0.34f)
                                }
                            )
                    )
                }
            }
        }

        IconButton(
            onClick = { if (currentIndex < items.lastIndex) onSelectIndex(currentIndex + 1) },
            enabled = currentIndex < items.lastIndex,
            modifier = Modifier.testTag("reader_next_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next dhikr",
                tint = if (currentIndex < items.lastIndex) palette.primaryText else palette.mutedText.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun BenefitsPopupDialog(
    item: DhikrItem,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val localizedTitle = remember(item.id, item.title, lang) {
        DhikrTranslations.titleFor(item.id, lang, item.title)
    }
    val localizedBenefits = remember(item.id, lang, item.benefits) {
        DhikrTranslations.benefitsFor(item.id, lang, item.benefits)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .testTag("benefits_popup_dialog"),
                shape = RoundedCornerShape(24.dp),
                containerColor = palette.cardBgElevated,
                borderColor = palette.accent.copy(alpha = 0.4f),
                contentPadding = PaddingValues(20.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("benefits_title", lang, "Benefits & Virtues"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("benefits_dialog_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = DhikrTranslations.ui("close_btn", lang, "Close"),
                                tint = palette.secondaryText,
                            )
                        }
                    }

                    Text(
                        text = localizedTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accent,
                    )

                    HorizontalDivider(color = palette.divider)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = localizedBenefits,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = palette.primaryText,
                            textAlign = if (lang.isRtl) TextAlign.Right else TextAlign.Left,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (item.reference.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.accent.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "${DhikrTranslations.ui("source_label", lang, "Source")}: ${item.reference}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("benefits_dialog_ok"),
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("close_btn", lang, "Close"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
