package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.search.AdhkarSearchEngine
import com.example.data.search.AdhkarSearchResult
import com.example.data.search.SearchCategoryKind
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.ArabicFont
import com.example.ui.theme.LocalDhikrPalette
import com.example.ui.tour.GuidedTourTargetId
import com.example.ui.tour.tourTarget
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AdhkarSearchBarField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    language: AppLanguage,
    inputTag: String,
    submitTag: String,
    clearTag: String,
    modifier: Modifier = Modifier,
    submitModifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    readOnly: Boolean = false,
) {
    val palette = LocalDhikrPalette.current
    val focusManager = LocalFocusManager.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor ?: palette.cardBg,
        border = BorderStroke(1.dp, borderColor ?: palette.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = DhikrTranslations.ui(
                            "search_adhkar_hint",
                            language,
                            "Search word, \"phrase\", or topic…",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    readOnly = readOnly,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.primaryText),
                    cursorBrush = SolidColor(palette.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) {
                                focusManager.clearFocus()
                                onSubmit()
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(inputTag),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag(clearTag),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = DhikrTranslations.ui("clear_search", language, "Clear search"),
                        tint = palette.mutedText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            val canSubmit = query.isNotBlank()
            Surface(
                shape = CircleShape,
                color = if (canSubmit) palette.accent else palette.subtleChipBg,
                modifier = submitModifier
                    .clip(CircleShape)
                    .clickable(enabled = canSubmit) {
                        focusManager.clearFocus()
                        onSubmit()
                    }
                    .testTag(submitTag),
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = DhikrTranslations.ui("search_btn", language, "Search"),
                        tint = if (canSubmit) palette.onAccent else palette.mutedText,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AdhkarSearchResultsScreen(
    initialQuery: String,
    state: MainUiState,
    onBack: () -> Unit,
    onOpenResult: (AdhkarSearchResult) -> Unit,
) {
    BackHandler(onBack = onBack)
    val palette = LocalDhikrPalette.current
    val language = state.settings.selectedLanguage

    var draftQuery by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var activeQuery by rememberSaveable(initialQuery) { mutableStateOf(initialQuery.trim()) }
    var isSearching by remember { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<AdhkarSearchResult>>(emptyList()) }

    val parsedQuery = remember(activeQuery) { AdhkarSearchEngine.parseQuery(activeQuery) }

    LaunchedEffect(activeQuery, state.customDhikrs, state.settings.customDhikrPeriodMap, language) {
        if (activeQuery.isBlank()) {
            results = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        val found = withContext(Dispatchers.Default) {
            AdhkarSearchEngine.search(
                rawQuery = activeQuery,
                preferredLanguage = language,
                customDhikrs = state.customDhikrs,
                customDhikrPeriodMap = state.settings.customDhikrPeriodMap,
            )
        }
        results = found
        isSearching = false
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.cardBg)
                            .testTag("search_results_back_button"),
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
                            text = DhikrTranslations.ui("search_results_title", language, "Search Results"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 14.sp,
                        )
                        if (!isSearching) {
                            val totalText = when (results.size) {
                                0 -> DhikrTranslations.ui("search_found_none", language, "0 results found")
                                1 -> DhikrTranslations.ui("search_found_one", language, "1 result found")
                                else -> DhikrTranslations.uiFormat(
                                    "search_found_fmt",
                                    language,
                                    "{0} results found",
                                    results.size,
                                )
                            }
                            AutoSizeText(
                                text = totalText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 10.sp,
                                modifier = Modifier
                                    .tourTarget(GuidedTourTargetId.SEARCH_RESULTS_TOTAL)
                                    .testTag("search_results_total_count"),
                            )
                        }
                    }
                }

                // Editable search bar to refine query directly on results page
                AdhkarSearchBarField(
                    query = draftQuery,
                    onQueryChange = { draftQuery = it },
                    onSubmit = { activeQuery = draftQuery.trim() },
                    language = language,
                    inputTag = "search_results_input",
                    submitTag = "search_results_submit_button",
                    clearTag = "search_results_clear_button",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .tourTarget(GuidedTourTargetId.SEARCH_RESULTS_BAR),
                    submitModifier = Modifier.tourTarget(GuidedTourTargetId.SEARCH_RESULTS_SUBMIT),
                )

                // Query summary chip row (shows phrases / ignored stop words when helpful)
                if (activeQuery.isNotBlank() && (parsedQuery.phrases.isNotEmpty() || parsedQuery.ignoredStopWords.isNotEmpty())) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (parsedQuery.phrases.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = "“${parsedQuery.phrases.first()}”" +
                                        if (parsedQuery.phrases.size > 1) " +${parsedQuery.phrases.size - 1}" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (parsedQuery.ignoredStopWords.isNotEmpty()) {
                            Text(
                                text = "Ignored: ${parsedQuery.ignoredStopWords.take(4).joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                when {
                    isSearching -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp)
                                Text(
                                    text = DhikrTranslations.ui("searching_all_languages", language, "Searching all adhkar & languages…"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                    }

                    results.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_results_empty_state"),
                                shape = RoundedCornerShape(24.dp),
                                contentPadding = PaddingValues(24.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SearchOff,
                                        contentDescription = null,
                                        tint = palette.mutedText,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(
                                        text = if (parsedQuery.hasOnlyStopWords) {
                                            "No specific search words found"
                                        } else {
                                            DhikrTranslations.ui("search_no_matches_title", language, "No matching adhkar found")
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryText,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = if (parsedQuery.hasOnlyStopWords) {
                                            "Common words like \"a\", \"the\", \"of\", or \"if\" are skipped on their own. Try a meaningful word, a topic (like Travel), or put an exact phrase in quotes."
                                        } else {
                                            "Try another word, put an exact phrase in quotes (\"seek refuge\"), or search a topic in any language."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("search_results_list"),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(results, key = { it.stableKey }) { result ->
                                SearchResultCard(
                                    result = result,
                                    displayLanguage = language,
                                    onClick = { onOpenResult(result) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAccentColor(result: AdhkarSearchResult): Color = when (result.categoryKind) {
    SearchCategoryKind.MORNING -> Color(0xFFF5B041)
    SearchCategoryKind.EVENING -> Color(0xFF8E8CE8)
    SearchCategoryKind.BEDTIME -> Color(0xFF5FA8D3)
    SearchCategoryKind.AFTER_SALAH -> Color(0xFF47B881)
    SearchCategoryKind.HISNUL -> result.hisnulCategory?.accentColor ?: Color(0xFF38BDF8)
    SearchCategoryKind.CUSTOM -> Color(0xFFEC6B8F)
}

@Composable
private fun SearchResultCard(
    result: AdhkarSearchResult,
    displayLanguage: AppLanguage,
    onClick: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    val catColor = categoryAccentColor(result)
    val categoryLabel = result.localizedCategoryLabel(displayLanguage)
    val displayTitle = if (result.item.isCustom) {
        result.item.title
    } else {
        DhikrTranslations.titleFor(result.item.id, displayLanguage, result.item.title)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("search_result_${result.item.id}"),
        shape = RoundedCornerShape(20.dp),
        borderColor = catColor.copy(alpha = 0.28f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top row: category pill + target count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = catColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.42f)),
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(catColor),
                        )
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (result.item.targetCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.subtleChipBg,
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Text(
                            text = "×${result.item.targetCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondaryText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Title
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Arabic preview
            if (result.item.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = result.item.arabic,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = ArabicFont,
                            lineHeight = 26.sp,
                        ),
                        color = palette.primaryText.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Matched snippet with simple word highlight + language badge if matched in another language
            val snippet = result.matchedSnippet
            if (!snippet.isNullOrBlank()) {
                val matchedLang = result.matchedLanguage
                val showLangTag = matchedLang != null && matchedLang != displayLanguage && matchedLang != AppLanguage.ARABIC
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (showLangTag) {
                        Text(
                            text = "Matched in ${matchedLang.nativeName}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accent,
                        )
                    }
                    val highlightedText = remember(snippet, result.matchedHighlights, palette.accent) {
                        buildHighlightedSnippet(snippet, result.matchedHighlights, palette.accent)
                    }
                    Text(
                        text = highlightedText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = palette.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Reference footer
            if (result.item.reference.isNotBlank()) {
                Text(
                    text = DhikrTranslations.referenceFor(result.item.reference, displayLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun buildHighlightedSnippet(
    snippet: String,
    highlights: List<String>,
    highlightColor: Color,
) = buildAnnotatedString {
    append(snippet)
    if (highlights.isEmpty()) return@buildAnnotatedString
    val lowerSnippet = AdhkarSearchEngine.normalizeText(snippet)
    // Only apply direct spans when normalized length matches original (safe for Latin/unvoweled text)
    if (lowerSnippet.length != snippet.length) return@buildAnnotatedString
    for (needle in highlights) {
        if (needle.isBlank()) continue
        var startIndex = 0
        while (startIndex < lowerSnippet.length) {
            val found = lowerSnippet.indexOf(needle, startIndex)
            if (found < 0) break
            val beforeOk = found == 0 || !lowerSnippet[found - 1].isLetterOrDigit()
            val end = found + needle.length
            val afterOk = end >= lowerSnippet.length || !lowerSnippet[end].isLetterOrDigit()
            if (beforeOk && afterOk) {
                addStyle(
                    style = SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold,
                    ),
                    start = found,
                    end = end,
                )
            }
            startIndex = end
        }
    }
}
