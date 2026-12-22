package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.abs
import kotlin.math.roundToInt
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
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.LocalTourRegistry
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun SidewaysScrollDotsMap(
    items: List<DhikrItem>,
    currentIndex: Int,
    pagerProgressProvider: () -> Float,
    isCompleted: (DhikrItem) -> Boolean,
    onSelectIndex: (Int) -> Unit,
    onScrubStart: () -> Unit,
    onScrubFraction: (Float) -> Unit,
    onScrubEnd: (Int) -> Unit,
    isTourDotsHighlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (items.size <= 1) return
    val palette = LocalDhikrPalette.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val tourRegistry = LocalTourRegistry.current
    val tourSwipeFraction = if (isTourDotsHighlighted) tourRegistry?.dotsMenuSwipeFraction else null
    val dotRootCenterXs = remember(items.size) { mutableStateMapOf<Int, Float>() }
    var viewportLeftRootPx by remember { mutableFloatStateOf(0f) }
    var viewportWidthPx by remember { mutableFloatStateOf(1f) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val latestItems by rememberUpdatedState(items)
    val latestCurrentIndex by rememberUpdatedState(currentIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubFraction by rememberUpdatedState(onScrubFraction)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val latestProgressProvider by rememberUpdatedState(pagerProgressProvider)

    val baseDotSize = if (items.size > 12) 10.dp else 8.dp
    val dotSpacing = if (items.size > 12) 18.dp else 9.dp
    val activeWidth by animateDpAsState(
        targetValue = if (items.size > 12) 26.dp else 20.dp,
        label = "active_dot_width",
    )

    // During Guided Tour horizontal swipe demonstration, scroll the real dot strip in 1:1 sync
    LaunchedEffect(tourSwipeFraction, scrollState.maxValue) {
        val frac = tourSwipeFraction ?: return@LaunchedEffect
        val target = (frac.coerceIn(0f, 1f) * scrollState.maxValue).roundToInt()
        scrollState.scrollTo(target)
    }

    // Keep dot strip synced 1:1 with live HorizontalPager card swipes and settled position
    LaunchedEffect(items.size, scrollState.maxValue, tourSwipeFraction != null, isScrubbing) {
        if (tourSwipeFraction != null || isScrubbing) return@LaunchedEffect
        snapshotFlow { latestProgressProvider() }.collect { progress ->
            val maxScroll = scrollState.maxValue
            if (maxScroll <= 0) return@collect
            val last = latestItems.lastIndex.coerceAtLeast(1).toFloat()
            val fraction = (progress / last).coerceIn(0f, 1f)
            val desired = (fraction * maxScroll).roundToInt().coerceIn(0, maxScroll)
            if (scrollState.value != desired) {
                scrollState.scrollTo(desired)
            }
        }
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

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        viewportLeftRootPx = coords.boundsInRoot().left
                        viewportWidthPx = coords.size.width.toFloat().coerceAtLeast(1f)
                    }
                }
                .pointerInput(items.size) {
                    detectTapGestures { offset ->
                        val tapRootX = viewportLeftRootPx + offset.x
                        val nearest = dotRootCenterXs.minByOrNull { (_, cx) -> abs(cx - tapRootX) }?.key
                        if (nearest != null) {
                            latestOnSelectIndex(nearest)
                        }
                    }
                }
                .pointerInput(items.size, isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            val last = latestItems.lastIndex.coerceAtLeast(1).toFloat()
                            scrubFraction = (latestProgressProvider() / last).coerceIn(0f, 1f)
                            isScrubbing = true
                            latestOnScrubStart()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val maxScroll = scrollState.maxValue
                            val effectiveSpanPx = if (maxScroll > 0) {
                                maxScroll.toFloat()
                            } else {
                                (viewportWidthPx - with(density) { 24.dp.toPx() }).coerceAtLeast(120f)
                            }
                            // Dragging left pulls both dots and cards leftward (advancing forward in LTR).
                            // Flip direction in RTL so dots and cards always move together naturally.
                            val directionSign = if (isRtl) 1f else -1f
                            val deltaFraction = (dragAmount * directionSign) / effectiveSpanPx
                            scrubFraction = (scrubFraction + deltaFraction).coerceIn(0f, 1f)
                            if (maxScroll > 0) {
                                val targetScroll = (scrubFraction * maxScroll).roundToInt().coerceIn(0, maxScroll)
                                scope.launch { scrollState.scrollTo(targetScroll) }
                            }
                            latestOnScrubFraction(scrubFraction)
                        },
                        onDragEnd = {
                            val last = latestItems.lastIndex.coerceAtLeast(0)
                            val targetIdx = (scrubFraction * last).roundToInt().coerceIn(0, last)
                            isScrubbing = false
                            latestOnScrubEnd(targetIdx)
                        },
                        onDragCancel = {
                            val last = latestItems.lastIndex.coerceAtLeast(0)
                            val targetIdx = latestCurrentIndex.coerceIn(0, last)
                            isScrubbing = false
                            latestOnScrubEnd(targetIdx)
                        },
                    )
                }
                .tourTarget(GuidedTourTargetId.READER_DOTS_MAP)
                .semantics {
                    stateDescription = "scroll=${scrollState.value}/${scrollState.maxValue}"
                }
                .testTag("reader_dots_map"),
            contentAlignment = Alignment.Center,
        ) {
            val viewportWidth = maxWidth
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState, enabled = false)
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(min = viewportWidth)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(dotSpacing, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { idx, item ->
                        val isActive = idx == currentIndex
                        val done = isCompleted(item)
                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) {
                                        dotRootCenterXs[idx] = coords.boundsInRoot().center.x
                                    }
                                }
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
internal fun BenefitsPopupDialog(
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
