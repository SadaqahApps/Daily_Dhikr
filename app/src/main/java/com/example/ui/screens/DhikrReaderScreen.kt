package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import kotlin.math.roundToInt
import com.example.data.ApproxLocationProvider
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.HisnulCategory
import com.example.data.model.SalahPrayer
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import com.example.ui.theme.salahStreakColor
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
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
    activeTourTarget: GuidedTourTargetId? = null,
    shouldRequestApproxLocation: Boolean = false,
    onApproxLocationPermissionResult: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onIncrement: (DhikrItem) -> Unit,
    onMarkComplete: (DhikrItem) -> Unit = {},
    onResetSingle: (DhikrItem) -> Unit,
    onResetSession: (DhikrCategory) -> Unit,
    onIncrementForKey: (DhikrItem, String) -> Unit = { item, _ -> onIncrement(item) },
    onMarkCompleteForKey: (DhikrItem, String) -> Unit = { item, _ -> onMarkComplete(item) },
    onResetSingleForKey: (DhikrItem, String) -> Unit = { item, _ -> onResetSingle(item) },
    onResetSalahPrayer: (SalahPrayer) -> Unit = { onResetSession(DhikrCategory.AFTER_SALAH) },
    onToggleBookmark: (String) -> Unit,
    onSetDhikrFolders: (dhikrId: String, folderIds: Set<Long>) -> Unit = { _, _ -> },
    onCreateFolder: (name: String, desc: String, iconKey: String, colorIndex: Int, parentFolderId: Long?) -> Unit = { _, _, _, _, _ -> },
    onOpenPictureStudio: (DhikrItem) -> Unit = {},
    onDismissBanner: () -> Unit,
    onOpenManage: (DhikrCategory) -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onOpenStreakHistory: () -> Unit = {},
    onSaveCustomDhikr: (
        existingId: Long?,
        folderIds: Set<Long>,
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
    val hisnulCategory = remember(route.hisnulCategoryId) { HisnulCategory.byId(route.hisnulCategoryId) }
    val isMoreAdhkarNonSalah = hisnulCategory != null && hisnulCategory != HisnulCategory.SALAH_DUAS
    val showCounter = !isMoreAdhkarNonSalah
    val isSalahTabbedView = route.category == DhikrCategory.AFTER_SALAH &&
        !route.bookmarksOnly && route.folderId == null && hisnulCategory == null
    val context = LocalContext.current
    val approxLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onApproxLocationPermissionResult(granted)
    }
    LaunchedEffect(isSalahTabbedView, shouldRequestApproxLocation) {
        if (isSalahTabbedView &&
            shouldRequestApproxLocation &&
            !ApproxLocationProvider.hasCoarseLocationPermission(context)
        ) {
            approxLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    var selectedSalahPrayer by remember(route) {
        mutableStateOf(
            if (route.initialDhikrId != null) BuiltInAfterSalah.prayerForDhikrId(route.initialDhikrId)
            else state.currentSalahPrayer
        )
    }
    var lastAutoSalahPrayer by remember(route) { mutableStateOf(state.currentSalahPrayer) }
    val rawItems = state.itemsForReader(route)
    val items = remember(rawItems, isSalahTabbedView, selectedSalahPrayer, state.settings.dhikrOrderMap) {
        if (isSalahTabbedView) {
            state.settings.orderedItems(
                BuiltInAfterSalah.orderKey(selectedSalahPrayer),
                BuiltInAfterSalah.itemsFor(selectedSalahPrayer, rawItems),
            )
        } else {
            rawItems
        }
    }
    fun progressKeyFor(item: DhikrItem, prayer: SalahPrayer = selectedSalahPrayer): String =
        if (isSalahTabbedView) BuiltInAfterSalah.progressKey(prayer, item.id) else item.id
    val shouldAutoResume = route.initialDhikrId == null &&
        !route.bookmarksOnly &&
        route.folderId == null &&
        hisnulCategory == null &&
        (route.category == DhikrCategory.MORNING ||
            route.category == DhikrCategory.EVENING ||
            route.category == DhikrCategory.BEDTIME ||
            isSalahTabbedView)

    fun firstIncompleteIndex(list: List<DhikrItem>, prayer: SalahPrayer = selectedSalahPrayer): Int {
        val idx = list.indexOfFirst { !state.isCompleted(it, progressKeyFor(it, prayer)) }
        return if (idx >= 0) idx else 0
    }

    val initialIndex = remember(route) {
        when {
            route.initialDhikrId != null ->
                items.indexOfFirst { it.id == route.initialDhikrId }.coerceAtLeast(0)
            shouldAutoResume -> firstIncompleteIndex(items, selectedSalahPrayer)
            else -> 0
        }
    }
    var currentIndex by remember(route) { mutableIntStateOf(initialIndex) }
    var hasAppliedInitialResume by remember(route) {
        mutableStateOf(!shouldAutoResume || state.progressByDhikrId.isNotEmpty())
    }
    var pendingTabScroll by remember(route) { mutableStateOf(false) }
    if (currentIndex >= items.size && items.isNotEmpty()) {
        currentIndex = items.lastIndex
    }

    // Automatically advance to the next prayer tab when its window begins (30 min before prayer),
    // regardless of whether the previous prayer's cards were completed.
    LaunchedEffect(state.currentSalahPrayer, isSalahTabbedView, route.initialDhikrId) {
        if (isSalahTabbedView && route.initialDhikrId == null && state.currentSalahPrayer != lastAutoSalahPrayer) {
            val nextPrayer = state.currentSalahPrayer
            lastAutoSalahPrayer = nextPrayer
            selectedSalahPrayer = nextPrayer
            val nextItems = state.settings.orderedItems(
                BuiltInAfterSalah.orderKey(nextPrayer),
                BuiltInAfterSalah.itemsFor(nextPrayer, rawItems),
            )
            currentIndex = firstIncompleteIndex(nextItems, nextPrayer)
            pendingTabScroll = true
        }
    }

    var isAdvancing by remember(currentIndex, selectedSalahPrayer) { mutableStateOf(false) }
    var editingCustomDhikr by remember { mutableStateOf<DhikrItem?>(null) }
    var benefitsDialogItem by remember { mutableStateOf<DhikrItem?>(null) }
    var folderAssignItem by remember { mutableStateOf<DhikrItem?>(null) }
    var isScrubbingDots by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size.coerceAtLeast(1) },
    )

    // After switching Salah tabs, scroll immediately once the new prayer's pageCount is active
    LaunchedEffect(selectedSalahPrayer, items, pendingTabScroll) {
        if (pendingTabScroll && items.isNotEmpty()) {
            pendingTabScroll = false
            val target = currentIndex.coerceIn(0, items.lastIndex)
            pagerState.scrollToPage(target)
        }
    }

    // If Room progress arrived right after entering the reader, jump once to the first incomplete item
    LaunchedEffect(state.progressByDhikrId, items) {
        if (!hasAppliedInitialResume && state.progressByDhikrId.isNotEmpty() && items.isNotEmpty()) {
            hasAppliedInitialResume = true
            if (pagerState.currentPage == 0 && !pagerState.isScrollInProgress && !isScrubbingDots) {
                val targetIdx = firstIncompleteIndex(items, selectedSalahPrayer)
                if (targetIdx != currentIndex) {
                    currentIndex = targetIdx
                    pagerState.scrollToPage(targetIdx)
                }
            }
        }
    }

    // Keep currentIndex synced with HorizontalPager swipes
    LaunchedEffect(pagerState.currentPage, isScrubbingDots) {
        if (!pendingTabScroll && !isScrubbingDots && items.isNotEmpty() && pagerState.currentPage != currentIndex) {
            currentIndex = pagerState.currentPage.coerceIn(0, items.lastIndex)
        }
    }

    // Keep pager synced when currentIndex changes programmatically (Tap dot / Next / Prev / Auto-advance / Play All)
    LaunchedEffect(currentIndex, isScrubbingDots) {
        if (pendingTabScroll || isScrubbingDots || items.isEmpty()) return@LaunchedEffect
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

    // Ensure an audio-enabled card is visible when spotlighting reader audio
    LaunchedEffect(activeTourTarget, items) {
        if (activeTourTarget == GuidedTourTargetId.READER_AUDIO && items.isNotEmpty()) {
            val currentHasAudio = items.getOrNull(currentIndex)?.let { OpenDuaMapping.refFor(it.id) != null } == true
            if (!currentHasAudio) {
                val audioIdx = items.indexOfFirst { OpenDuaMapping.refFor(it.id) != null }
                if (audioIdx >= 0) currentIndex = audioIdx
            }
        }
    }

    val lang = state.settings.selectedLanguage
    val headerTitle = when {
        hisnulCategory != null -> DhikrTranslations.ui(hisnulCategory.titleKey, lang, hisnulCategory.defaultTitle)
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
                    if (!isMoreAdhkarNonSalah) {
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("reader_of_total", lang, "{0} of {1}", currentIndex + 1, items.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                            minFontSize = 8.sp,
                        )
                    }
                } else if (hisnulCategory != null) {
                    AutoSizeText(
                        text = DhikrTranslations.ui("hisnul_header_sub", lang, "Hisnul Muslim categories"),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        minFontSize = 8.sp,
                    )
                }
            }
            if (!route.bookmarksOnly && route.folderId == null && route.category != DhikrCategory.CUSTOM && showCounter) {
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
                    onClick = {
                        if (isSalahTabbedView) onResetSalahPrayer(selectedSalahPrayer)
                        else onResetSession(route.category)
                    },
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

        // 5-Prayer selector tabs at the top of After Salah page (Fajr, Dhuhr, Asr, Maghrib, Isha)
        if (isSalahTabbedView) {
            // Fire + Trophy link & History link above the 5 prayer names
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("salah_streak_links_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onOpenAchievements,
                    shape = RoundedCornerShape(50),
                    color = palette.cardBg,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("salah_streak_summary_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = DhikrTranslations.ui("current_streak", lang, "Current streak"),
                                tint = salahStreakColor(SalahPrayer.FAJR, palette.isLightContainer),
                                modifier = Modifier.size(16.dp),
                            )
                            AutoSizeText(
                                text = "${state.salahStreakStats.currentStreakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryText,
                                minFontSize = 9.sp,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = DhikrTranslations.ui("longest_streak", lang, "Longest streak"),
                                tint = salahStreakColor(SalahPrayer.ISHA, palette.isLightContainer),
                                modifier = Modifier.size(16.dp),
                            )
                            AutoSizeText(
                                text = "${state.salahStreakStats.longestStreakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primaryText,
                                minFontSize = 9.sp,
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenStreakHistory,
                    shape = RoundedCornerShape(50),
                    color = palette.cardBg,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("salah_history_link"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("history", lang, "History"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accent,
                            minFontSize = 9.sp,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open streak history",
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            val selectedTabIdx = SalahPrayer.entries.indexOf(selectedSalahPrayer).coerceAtLeast(0)
            ScrollableTabRow(
                selectedTabIndex = selectedTabIdx,
                containerColor = Color.Transparent,
                contentColor = palette.primaryText,
                edgePadding = 16.dp,
                divider = {},
                indicator = { tabPositions ->
                    if (selectedTabIdx < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier
                                .tabIndicatorOffset(tabPositions[selectedTabIdx])
                                .clip(RoundedCornerShape(50)),
                            height = 3.dp,
                            color = palette.accent,
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("salah_prayer_tabs"),
            ) {
                SalahPrayer.entries.forEach { prayer ->
                    val isSelected = prayer == selectedSalahPrayer
                    val tabItems = remember(rawItems, prayer) {
                        BuiltInAfterSalah.itemsFor(prayer, rawItems)
                    }
                    val tabCompleted = tabItems.isNotEmpty() && tabItems.all {
                        state.isCompleted(it, BuiltInAfterSalah.progressKey(prayer, it.id))
                    }
                    Tab(
                        selected = isSelected,
                        onClick = {
                            if (selectedSalahPrayer != prayer) {
                                val nextItems = state.settings.orderedItems(
                                    BuiltInAfterSalah.orderKey(prayer),
                                    BuiltInAfterSalah.itemsFor(prayer, rawItems),
                                )
                                val resumeIdx = firstIncompleteIndex(nextItems, prayer)
                                hasAppliedInitialResume = true
                                pendingTabScroll = true
                                selectedSalahPrayer = prayer
                                currentIndex = resumeIdx
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("salah_tab_${prayer.id}"),
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui(prayer.titleKey, lang, prayer.defaultTitle),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) palette.accent else palette.secondaryText,
                                    maxLines = 1,
                                    minFontSize = 10.sp,
                                )
                                if (tabCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        // Thin session progress line
        if (items.isNotEmpty() && showCounter) {
            val doneItems = items.count { state.isCompleted(it, progressKeyFor(it)) }
            LinearProgressIndicator(
                progress = { doneItems.toFloat() / items.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = palette.accent,
                trackColor = palette.trackColor,
            )
        }

        // Play All feature across Morning, Evening, Bedtime, After Salah, and Hisnul Muslim readers (never auto-plays)
        val supportsPlayAll = !route.bookmarksOnly && route.folderId == null &&
            (route.category == DhikrCategory.MORNING ||
                route.category == DhikrCategory.EVENING ||
                route.category == DhikrCategory.BEDTIME ||
                route.category == DhikrCategory.AFTER_SALAH ||
                hisnulCategory != null)
        if (supportsPlayAll && items.isNotEmpty()) {
            val playableCount = remember(items) { OpenDuaMapping.buildPlayAllQueue(items).size }
            if (playableCount > 0) {
                PlayAllSessionBar(
                    category = route.category,
                    audioState = audioState,
                    playableCount = playableCount,
                    lang = lang,
                    customLabel = when {
                        hisnulCategory != null -> DhikrTranslations.ui(
                            hisnulCategory.titleKey,
                            lang,
                            hisnulCategory.defaultTitle,
                        )
                        isSalahTabbedView -> DhikrTranslations.ui(
                            selectedSalahPrayer.titleKey,
                            lang,
                            selectedSalahPrayer.defaultTitle,
                        )
                        else -> null
                    },
                    onStartPlayAll = { onStartPlayAll(route.category, items) },
                    onTogglePauseResume = onTogglePauseResumeAudio,
                    onPrev = onSkipPrevAudio,
                    onNext = onSkipNextAudio,
                    onStop = onStopAudio,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
        }

        // Celebration banner when a Morning/Evening/Bedtime or After Salah prayer session finishes
        val showRegularBanner = !isSalahTabbedView && state.sessionCompletedBanner == route.category
        val showSalahBanner = isSalahTabbedView && state.salahCompletedBanner == selectedSalahPrayer
        AnimatedVisibility(visible = showRegularBanner || showSalahBanner) {
            val bannerAccent = if (showSalahBanner) {
                salahStreakColor(selectedSalahPrayer, palette.isLightContainer)
            } else {
                palette.streakMorning
            }
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                containerColor = palette.cardBgElevated,
                borderColor = bannerAccent,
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
                        tint = bannerAccent,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val completedLabel = if (showSalahBanner) {
                            DhikrTranslations.ui(selectedSalahPrayer.titleKey, lang, selectedSalahPrayer.defaultTitle)
                        } else {
                            DhikrTranslations.ui("cat_${route.category.id}", lang, route.category.shortTitle)
                        }
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("session_complete_title", lang, "MashaAllah! {0} complete", completedLabel),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText,
                            maxLines = 2,
                            minFontSize = 10.sp,
                        )
                    }
                    TextButton(onClick = onDismissBanner) {
                        AutoSizeText(
                            text = DhikrTranslations.ui("ok", lang, "OK"),
                            color = bannerAccent,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            if (hisnulCategory != null) {
                // Identical Morning & Evening reader setup ready for future Hisnul Muslim adhkar
                LinearProgressIndicator(
                    progress = { 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = hisnulCategory.accentColor,
                    trackColor = palette.trackColor,
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hisnul_empty_reader_card"),
                        shape = RoundedCornerShape(24.dp),
                        borderColor = hisnulCategory.accentColor.copy(alpha = 0.35f),
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            HisnulCategoryIconBadge(
                                category = hisnulCategory,
                                size = 108.dp,
                                language = lang,
                            )
                            Spacer(Modifier.height(18.dp))
                            AutoSizeText(
                                text = DhikrTranslations.ui(
                                    hisnulCategory.titleKey,
                                    lang,
                                    hisnulCategory.defaultTitle,
                                ),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.headerText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minFontSize = 13.sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = hisnulCategory.accentColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, hisnulCategory.accentColor.copy(alpha = 0.35f)),
                            ) {
                                AutoSizeText(
                                    text = DhikrTranslations.ui("hisnul_empty_title", lang, "Ready for adhkar"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = hisnulCategory.accentColor,
                                    maxLines = 1,
                                    minFontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = DhikrTranslations.ui(
                                    "hisnul_empty_body",
                                    lang,
                                    "No adhkar have been added to this category yet. Authentic supplications from Hisnul Muslim will appear here soon.",
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = palette.secondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                // Subtle placeholder dot bar mirroring Morning/Evening bottom structure
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 18.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(hisnulCategory.accentColor.copy(alpha = 0.45f))
                    )
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.mutedText.copy(alpha = 0.25f))
                        )
                    }
                }
            } else {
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
            }
            return@Column
        }

        fun tapForItem(item: DhikrItem, index: Int, completeAllAtOnce: Boolean = false) {
            val key = progressKeyFor(item)
            val count = state.currentCountFor(item, key)
            val done = count >= item.targetCount
            if (isAdvancing) return
            if (!done) {
                if (state.settings.hapticFeedback) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                val isFinalTap = completeAllAtOnce || (count + 1) >= item.targetCount
                if (completeAllAtOnce) {
                    onMarkCompleteForKey(item, key)
                } else {
                    onIncrementForKey(item, key)
                }
                if (isFinalTap && index < items.lastIndex) {
                    val originPrayer = selectedSalahPrayer
                    isAdvancing = true
                    scope.launch {
                        delay(280L)
                        if (originPrayer == selectedSalahPrayer && index < items.lastIndex) {
                            currentIndex = index + 1
                        }
                        if (originPrayer == selectedSalahPrayer) {
                            isAdvancing = false
                        }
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
                .tourTarget(GuidedTourTargetId.READER_PAGER)
                .testTag("reader_horizontal_pager"),
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) { pageIndex ->
            val pageItem = items[pageIndex]
            val pageKey = progressKeyFor(pageItem)
            val pageCount = state.currentCountFor(pageItem, pageKey)
            val pageDone = pageCount >= pageItem.targetCount
            val useOneTapComplete = showCounter && state.settings.isOneTapComplete(pageItem.id)
            DhikrCardContent(
                item = pageItem,
                state = state,
                lang = lang,
                audioState = audioState,
                cachedAudioKeys = cachedAudioKeys,
                activeAudioDownloads = activeAudioDownloads,
                currentCount = pageCount,
                isDone = if (showCounter) pageDone else false,
                showCounter = showCounter,
                useOneTapComplete = useOneTapComplete,
                isCurrentPage = pageIndex == currentIndex,
                inFolderCount = state.folderIdsForDhikr(pageItem).size,
                onIncrementTap = { tapForItem(pageItem, pageIndex, completeAllAtOnce = useOneTapComplete) },
                onResetTap = { onResetSingleForKey(pageItem, pageKey) },
                onOpenBenefits = { benefitsDialogItem = pageItem },
                onToggleBookmark = { onToggleBookmark(pageItem.id) },
                onManageFolders = { folderAssignItem = pageItem },
                onOpenPictureStudio = { onOpenPictureStudio(pageItem) },
                onEditCustom = { editingCustomDhikr = pageItem },
                onToggleAudioPlayPause = { onToggleAudioPlayPause(pageItem) },
                onReplayAudio = onReplayAudio,
                onStopAudio = onStopAudio,
                onSeekAudioTo = onSeekAudioTo,
                onDownloadOrDeleteAudio = { onDownloadOrDeleteAudio(pageItem) },
            )
        }

        // Interactive sideways scroll dots map strip (drag to scrub cards live in 1:1 sync, tap to jump)
        SidewaysScrollDotsMap(
            items = items,
            currentIndex = currentIndex,
            pagerProgressProvider = {
                pagerState.currentPage + pagerState.currentPageOffsetFraction
            },
            isCompleted = { if (showCounter) state.isCompleted(it, progressKeyFor(it)) else false },
            isTourDotsHighlighted = activeTourTarget == GuidedTourTargetId.READER_DOTS_MAP,
            onSelectIndex = { targetIdx ->
                val clamped = targetIdx.coerceIn(0, items.lastIndex)
                if (clamped != currentIndex) {
                    if (state.settings.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = clamped
                }
            },
            onScrubStart = {
                isScrubbingDots = true
            },
            onScrubFraction = { fraction ->
                val last = items.lastIndex.coerceAtLeast(0)
                val exactPage = (fraction.coerceIn(0f, 1f) * last).coerceIn(0f, last.toFloat())
                val nearestPage = exactPage.roundToInt().coerceIn(0, last)
                val offsetFraction = (exactPage - nearestPage.toFloat()).coerceIn(-0.5f, 0.5f)
                if (nearestPage != currentIndex) {
                    if (state.settings.hapticFeedback) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentIndex = nearestPage
                }
                scope.launch {
                    pagerState.scrollToPage(nearestPage, offsetFraction)
                }
            },
            onScrubEnd = { targetIdx ->
                val clamped = targetIdx.coerceIn(0, items.lastIndex)
                currentIndex = clamped
                isScrubbingDots = false
                scope.launch {
                    pagerState.animateScrollToPage(clamped)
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

    folderAssignItem?.let { targetItem ->
        AssignFoldersDialog(
            dhikrTitle = DhikrTranslations.titleFor(targetItem.id, lang, targetItem.title),
            folders = state.folders,
            initialSelectedIds = state.folderIdsForDhikr(targetItem),
            lang = lang,
            onCreateFolder = onCreateFolder,
            onDismiss = { folderAssignItem = null },
            onSave = { nextIds ->
                onSetDhikrFolders(targetItem.id, nextIds)
                folderAssignItem = null
            },
        )
    }

    editingCustomDhikr?.let { editItem ->
        val initCat = state.settings.customDhikrPeriodMap[editItem.id]?.let { catId ->
            DhikrCategory.entries.firstOrNull { it.id == catId }
        }
        val initStreak = state.settings.isDhikrIncludedInStreak(editItem)
        val initFolders = state.folderIdsForDhikr(editItem)
        CustomDhikrEditorDialog(
            folders = state.folders,
            initialFolderIds = initFolders,
            lang = lang,
            initial = editItem,
            initialAssignedCategory = initCat,
            initialIncludeInStreak = initStreak,
            onDismiss = { editingCustomDhikr = null },
            onSave = { folderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak ->
                val rawId = editItem.id.removePrefix(DhikrRepository.CUSTOM_PREFIX).toLongOrNull()
                onSaveCustomDhikr(rawId, folderIds, title, arabic, translit, translat, benefits, ref, count, nextCat, incStreak)
                editingCustomDhikr = null
            },
        )
    }
}
