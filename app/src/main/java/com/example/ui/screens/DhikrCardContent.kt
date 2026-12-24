package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Folder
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInAfterSalah
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.model.HisnulCategory
import com.example.data.model.SalahPrayer
import com.example.data.model.WordByWordCompleter
import com.example.data.opendua.AudioPlaybackState
import com.example.data.opendua.AudioPlayerUiMode
import com.example.data.opendua.OpenDuaMapping
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.data.translations.TransliterationLocalizer
import com.example.ui.components.AutoSizeText
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.GlassCard
import com.example.ui.components.InlineDhikrAudioBar
import com.example.ui.components.PlayAllSessionBar
import com.example.ui.navigation.AppRoute
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DhikrCardContent(
    item: DhikrItem,
    state: MainUiState,
    lang: AppLanguage,
    audioState: AudioPlaybackState,
    cachedAudioKeys: Set<String>,
    activeAudioDownloads: Set<String>,
    currentCount: Int,
    isDone: Boolean,
    showCounter: Boolean = true,
    useOneTapComplete: Boolean = false,
    isCurrentPage: Boolean = false,
    inFolderCount: Int = 0,
    containerColorOverride: Color? = null,
    onIncrementTap: () -> Unit,
    onResetTap: () -> Unit,
    onOpenBenefits: () -> Unit,
    onToggleBookmark: () -> Unit,
    onManageFolders: () -> Unit = {},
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
    val cardScrollState = rememberScrollState()

    val hasBottomBar = showCounter || item.benefits.isNotBlank() || item.reference.isNotBlank()
    val cardBottomPadding = when {
        showCounter -> 114.dp
        hasBottomBar -> 98.dp
        else -> 20.dp
    }

    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_dhikr_card"),
        shape = RoundedCornerShape(24.dp),
        containerColor = containerColorOverride ?: palette.cardBg,
        borderColor = if (isDone) palette.accent.copy(alpha = 0.72f) else palette.cardBorder,
        contentPadding = PaddingValues(0.dp),
    ) {
        val tapAnywhereEnabled = showCounter && !useOneTapComplete
        val cardTapInteraction = remember { MutableInteractionSource() }
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (tapAnywhereEnabled) {
                            Modifier.clickable(
                                interactionSource = cardTapInteraction,
                                indication = ripple(color = palette.accent.copy(alpha = 0.14f)),
                                onClick = onIncrementTap,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .verticalScroll(cardScrollState)
                    .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = cardBottomPadding),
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

            // 2. Action row below title: Share / Bookmark / Folders / Picture left-justified, Recite xx right-justified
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
                                val localizedTranslit = TransliterationLocalizer.localize(
                                    item.transliteration,
                                    lang,
                                    item.arabic,
                                )
                                if (!hideTranslationAndTranslit && localizedTranslit.isNotBlank()) {
                                    appendLine()
                                    appendLine(localizedTranslit)
                                }
                                if (!hideTranslationAndTranslit && localizedTranslation.isNotBlank()) {
                                    appendLine()
                                    appendLine(localizedTranslation)
                                }
                                if (item.reference.isNotBlank()) {
                                    appendLine()
                                    append("— ${DhikrTranslations.referenceFor(item.reference, lang)}")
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

                    // Bookmark
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .tourTarget(GuidedTourTargetId.READER_BOOKMARK, enabled = isCurrentPage)
                            .testTag("reader_bookmark_button"),
                    ) {
                        Icon(
                            imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (item.isBookmarked) "Remove bookmark" else "Bookmark dhikr",
                            tint = if (item.isBookmarked) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    // Add to custom folders (supports multiple folders for any dhikr)
                    IconButton(
                        onClick = onManageFolders,
                        modifier = Modifier.testTag("reader_folders_button"),
                    ) {
                        Icon(
                            imageVector = if (inFolderCount > 0) Icons.Rounded.Folder else Icons.Outlined.Folder,
                            contentDescription = DhikrTranslations.ui("assign_folders_title", lang, "Add to Folders"),
                            tint = if (inFolderCount > 0) palette.accent else palette.secondaryText,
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

                // Right-justified Recite xx pill (hidden for 1× non-Salah More Adhkar items without counters)
                if (showCounter || item.targetCount > 1) {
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
                    tourEnabled = isCurrentPage,
                    modifier = Modifier.tourTarget(GuidedTourTargetId.READER_AUDIO, enabled = isCurrentPage),
                    onPlayPause = onToggleAudioPlayPause,
                    onReplay = onReplayAudio,
                    onStop = onStopAudio,
                    onSeekTo = onSeekAudioTo,
                    onDownloadOrDelete = onDownloadOrDeleteAudio,
                )
            }

            val completeWbw = remember(item.id, item.arabic, item.wordByWord) {
                if (item.wordByWord.isEmpty()) emptyList() else WordByWordCompleter.complete(item)
            }
            val translitIsRtl = TransliterationLocalizer.usesRtlScript(lang)
            val translitUsesArabicFont = TransliterationLocalizer.usesArabicFont(lang)
            val translitNonLatin = translitUsesArabicFont || lang == AppLanguage.BENGALI || lang == AppLanguage.RUSSIAN

            // Arabic Text / Word-by-Word (uses dedicated wbwFontSizeSp!)
            if (state.settings.showWordByWord && !hideTranslationAndTranslit && completeWbw.isNotEmpty()) {
                val wordSections = remember(completeWbw) {
                    val sections = mutableListOf<List<com.example.data.model.WordMeaning>>()
                    val current = mutableListOf<com.example.data.model.WordMeaning>()
                    for (w in completeWbw) {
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
                                            val localizedWordTranslit = TransliterationLocalizer.localize(
                                                word.transliteration,
                                                lang,
                                                word.arabic,
                                            )
                                            if (localizedWordTranslit.isNotBlank()) {
                                                CompositionLocalProvider(
                                                    LocalLayoutDirection provides if (translitIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                                                ) {
                                                    Text(
                                                        text = localizedWordTranslit,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = if (translitUsesArabicFont) ArabicFont else MaterialTheme.typography.labelSmall.fontFamily,
                                                            fontStyle = if (translitNonLatin) FontStyle.Normal else FontStyle.Italic,
                                                            fontSize = (if (translitUsesArabicFont) state.settings.wbwFontSizeSp + 2f else state.settings.wbwFontSizeSp).sp,
                                                            lineHeight = ((if (translitUsesArabicFont) state.settings.wbwFontSizeSp + 2f else state.settings.wbwFontSizeSp) * 1.3f).sp,
                                                        ),
                                                        color = palette.accent,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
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

            val localizedTransliteration = remember(item.id, item.transliteration, item.arabic, lang) {
                TransliterationLocalizer.localize(item.transliteration, lang, item.arabic)
            }
            if (showTranslitEffective && localizedTransliteration.isNotBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (translitIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = DhikrTranslations.ui("transliteration_label", lang, "TRANSLITERATION"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = palette.accent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = localizedTransliteration,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = if (translitUsesArabicFont) ArabicFont else MaterialTheme.typography.bodyLarge.fontFamily,
                                fontSize = (if (translitUsesArabicFont) state.settings.transliterationFontSizeSp + 3f else state.settings.transliterationFontSizeSp).sp,
                                lineHeight = ((if (translitUsesArabicFont) state.settings.transliterationFontSizeSp + 3f else state.settings.transliterationFontSizeSp) * 1.55f).sp,
                                fontStyle = if (translitNonLatin) FontStyle.Normal else FontStyle.Italic,
                            ),
                            color = palette.translitText,
                            textAlign = if (translitIsRtl) TextAlign.Right else TextAlign.Left,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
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
                val localizedRef = remember(item.reference, lang) {
                    DhikrTranslations.referenceFor(item.reference, lang)
                }
                Text(
                    text = "$srcLabel: $localizedRef",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                )
            }
        }

            // Docked bottom bar overlaying the bottom ~1/5 of the card so scrolling text emerges cleanly above it
            if (hasBottomBar) {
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
                    val bottomBarTapInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (showCounter) 84.dp else 68.dp)
                            .background(palette.cardBgElevated.copy(alpha = 0.97f))
                            .then(
                                if (tapAnywhereEnabled) {
                                    Modifier.clickable(
                                        interactionSource = bottomBarTapInteraction,
                                        indication = ripple(color = palette.accent.copy(alpha = 0.12f)),
                                        onClick = onIncrementTap,
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                    ) {
                        HorizontalDivider(
                            color = palette.divider.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val footerWidth = maxWidth
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = if (showCounter) Arrangement.SpaceBetween else Arrangement.Center,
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
                                            .tourTarget(GuidedTourTargetId.READER_BENEFITS, enabled = isCurrentPage)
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
                                    val localizedRef = remember(item.reference, lang) {
                                        DhikrTranslations.referenceFor(item.reference, lang)
                                    }
                                    AutoSizeText(
                                        text = localizedRef,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.mutedText,
                                        maxLines = 2,
                                        textAlign = if (showCounter) TextAlign.Start else TextAlign.Center,
                                        minFontSize = 9.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }

                                if (showCounter) {
                                    Spacer(Modifier.width(12.dp))
                                    VerticalDivider(
                                        color = palette.divider.copy(alpha = 0.8f),
                                        modifier = Modifier.height(42.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))

                                    // Right: optional reset + circular tap counter ring OR 1-tap Complete button (10+ mode)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (currentCount > 0 && !isDone && !useOneTapComplete) {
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

                                        if (useOneTapComplete) {
                                            val isCompactCircle = footerWidth < 330.dp
                                            val circleSize = if (isCompactCircle) 58.dp else 64.dp
                                            Surface(
                                                onClick = onIncrementTap,
                                                shape = CircleShape,
                                                color = if (isDone) palette.accent else palette.accent.copy(alpha = 0.08f),
                                                border = if (isDone) null else BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.6f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(circleSize)
                                                    .tourTarget(GuidedTourTargetId.READER_COUNTER, enabled = isCurrentPage)
                                                    .testTag("reader_complete_button"),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = if (isCompactCircle) 5.dp else 6.dp, vertical = 4.dp),
                                                ) {
                                                    if (isDone) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center,
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = palette.onAccent,
                                                                modifier = Modifier.size(if (isCompactCircle) 16.dp else 18.dp),
                                                            )
                                                            AutoSizeText(
                                                                text = DhikrTranslations.ui("completed_btn", lang, stringResource(R.string.completed_btn)),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = if (isCompactCircle) 8.sp else 8.5.sp,
                                                                    lineHeight = if (isCompactCircle) 8.5.sp else 9.sp,
                                                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                                ),
                                                                color = palette.onAccent,
                                                                maxLines = 2,
                                                                textAlign = TextAlign.Center,
                                                                minFontSize = 5.5.sp,
                                                                stepSp = 0.25f,
                                                            )
                                                        }
                                                    } else {
                                                        AutoSizeText(
                                                            text = DhikrTranslations.ui("tap_to_complete_btn", lang, stringResource(R.string.tap_to_complete_btn)),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontSize = if (isCompactCircle) 9.sp else 9.5.sp,
                                                                lineHeight = if (isCompactCircle) 9.5.sp else 10.sp,
                                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                            ),
                                                            color = palette.primaryText,
                                                            maxLines = 3,
                                                            textAlign = TextAlign.Center,
                                                            minFontSize = 5.5.sp,
                                                            stepSp = 0.25f,
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Surface(
                                                onClick = onIncrementTap,
                                                shape = CircleShape,
                                                color = if (isDone) palette.accent else palette.accent.copy(alpha = 0.12f),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .tourTarget(GuidedTourTargetId.READER_COUNTER, enabled = isCurrentPage)
                                                    .testTag("reader_count_button"),
                                            ) {
                                                CircularProgressRing(
                                                    progress = (currentCount.toFloat() / item.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                                                    size = 64.dp,
                                                    strokeWidth = 4.dp,
                                                    trackColor = if (isDone) palette.accent else palette.trackColor,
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
                                                                tint = palette.onAccent,
                                                                modifier = Modifier.size(22.dp),
                                                            )
                                                            AutoSizeText(
                                                                text = "$currentCount/${item.targetCount}",
                                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                color = palette.onAccent,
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
                }
            }
        }
    }
}
