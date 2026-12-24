package com.example.ui.tour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.BuiltInMorningPart1
import com.example.data.model.CustomFolder
import com.example.data.model.DhikrCategory
import com.example.data.model.DhikrItem
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.FolderIconHelper
import com.example.ui.components.GlassCard
import com.example.ui.screens.AddDhikrToFolderDialogCard
import com.example.ui.screens.CollectionFolderCard
import com.example.ui.screens.CustomDhikrEditorDialogCard
import com.example.ui.screens.CustomDhikrSummaryCard
import com.example.ui.screens.FolderActionButtonsBar
import com.example.ui.screens.FolderBreadcrumbRow
import com.example.ui.screens.FolderDetailHeaderRow
import com.example.ui.screens.FolderEditorDialogCard
import com.example.ui.theme.LocalDhikrPalette
import kotlinx.coroutines.delay

private enum class CollectionsSubPhase {
    CREATE_FOLDER,
    CREATE_SUBFOLDER,
    ADD_PRESET,
    CREATE_CUSTOM_DHIKR,
}

/**
 * Section 3 — Custom Folders and Dhikr overlay choreography layered over real [CollectionsScreen].
 * Reuses production [CollectionFolderCard], [FolderDetailHeaderRow], [FolderBreadcrumbRow],
 * [FolderActionButtonsBar], [CustomDhikrSummaryCard], and extracted dialog cards with temporary
 * isolated demo state only — zero writes to Room database or AppPreferences.
 */
@Composable
fun CollectionsFoldersTourDemo(
    runToken: Int,
    driver: TourDemoDriver,
    registry: TourTargetRegistry,
    lang: AppLanguage,
    rootWidthPx: Float,
    rootHeightPx: Float,
    overlayOrigin: Offset = Offset.Zero,
    onNavigateSubRoute: (com.example.ui.navigation.AppRoute) -> Unit = {},
) {
    val palette = LocalDhikrPalette.current
    val density = LocalDensity.current
    val padPx = with(density) { 8.dp.toPx() }

    var onCollectionsScreen by remember(runToken) { mutableStateOf(false) }
    var phase by remember(runToken) { mutableStateOf(CollectionsSubPhase.CREATE_FOLDER) }
    var showFolderDialog by remember(runToken) { mutableStateOf(false) }
    var folderDialogTitle by remember(runToken) { mutableStateOf("") }
    var typedName by remember(runToken) { mutableStateOf("") }
    var folderCreated by remember(runToken) { mutableStateOf(false) }
    var insideParentFolder by remember(runToken) { mutableStateOf(false) }
    var subfolderCreated by remember(runToken) { mutableStateOf(false) }
    var showPresetPicker by remember(runToken) { mutableStateOf(false) }
    var presetChecked by remember(runToken) { mutableStateOf(false) }
    var presetAdded by remember(runToken) { mutableStateOf(false) }
    var showCustomDialog by remember(runToken) { mutableStateOf(false) }
    var customTitleTyped by remember(runToken) { mutableStateOf("") }
    var customArabicTyped by remember(runToken) { mutableStateOf("") }
    var customDhikrAdded by remember(runToken) { mutableStateOf(false) }

    var simFolderCardRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simSubfolderCardRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simNewSubfolderBtnRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simAddPresetsBtnRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simFolderDialogCardRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simFolderCreateBtnRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simPresetDialogCardRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simPresetCheckboxRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simPresetSaveBtnRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simCustomDialogCardRect by remember(runToken) { mutableStateOf<Rect?>(null) }
    var simCustomSaveBtnRect by remember(runToken) { mutableStateOf<Rect?>(null) }

    val navCaption = DhikrTranslations.ui(
        "tour_custom_nav_caption",
        lang,
        stringResource(R.string.tour_custom_nav_caption),
    )
    val folderCaption = DhikrTranslations.ui(
        "tour_custom_folder_caption",
        lang,
        stringResource(R.string.tour_custom_folder_caption),
    )
    val subfolderCaption = DhikrTranslations.ui(
        "tour_custom_subfolder_caption",
        lang,
        stringResource(R.string.tour_custom_subfolder_caption),
    )
    val presetCaption = DhikrTranslations.ui(
        "tour_custom_preset_caption",
        lang,
        stringResource(R.string.tour_custom_preset_caption),
    )
    val customCaption = DhikrTranslations.ui(
        "tour_custom_create_caption",
        lang,
        stringResource(R.string.tour_custom_create_caption),
    )

    val demoFolderName = DhikrTranslations.ui("tour_demo_folder_name", lang, stringResource(R.string.tour_demo_folder_name))
    val demoSubfolderName = DhikrTranslations.ui("tour_demo_subfolder_name", lang, stringResource(R.string.tour_demo_subfolder_name))
    val demoCustomTitle = DhikrTranslations.ui("tour_demo_custom_title", lang, stringResource(R.string.tour_demo_custom_title))

    val demoPickerDhikrs = remember {
        val base = BuiltInMorningPart1.items
        val sayyid = base.firstOrNull { it.id == "m_sayyid_istighfar" }
        if (sayyid != null) {
            listOf(base.first(), sayyid) + base.filter { it.id != base.first().id && it.id != sayyid.id }
        } else {
            base
        }
    }
    val demoSayyidItem = remember(demoPickerDhikrs) {
        demoPickerDhikrs.firstOrNull { it.id == "m_sayyid_istighfar" } ?: demoPickerDhikrs.first()
    }

    LaunchedEffect(runToken, lang) {
        driver.resetVisuals()

        while (true) {
            // Reset temporary visual state at start of each loop
            onCollectionsScreen = false
            showFolderDialog = false
            typedName = ""
            folderCreated = false
            insideParentFolder = false
            subfolderCreated = false
            showPresetPicker = false
            presetChecked = false
            presetAdded = false
            showCustomDialog = false
            customTitleTyped = ""
            customArabicTyped = ""
            customDhikrAdded = false

            // ── 3.0: Start on Home -> Tap Custom & collections ───────────────
            onNavigateSubRoute(com.example.ui.navigation.AppRoute.Home)
            driver.preferCardAtTop = true
            driver.captionText = navCaption
            val homeCollectionsBounds = awaitSettledRect(timeoutMs = 2000L, settleDelayMs = 48L) {
                registry.boundsFor(GuidedTourTargetId.HOME_COLLECTIONS)
            } ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.72f, rootWidthPx * 0.95f, rootHeightPx * 0.82f)
            driver.spotlightRect = homeCollectionsBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 18f
            delay(650L)
            driver.performTap(homeCollectionsBounds.center)

            onNavigateSubRoute(com.example.ui.navigation.AppRoute.Collections)
            onCollectionsScreen = true

            // ── 3A: Creating a Folder ────────────────────────────────────────
            phase = CollectionsSubPhase.CREATE_FOLDER
            driver.preferCardAtTop = false
            driver.captionText = folderCaption
            val newFolderBounds = awaitSettledRect(timeoutMs = 1500L) {
                registry.boundsFor(GuidedTourTargetId.COLLECTIONS_NEW_FOLDER)
            } ?: Rect(rootWidthPx * 0.06f, rootHeightPx * 0.16f, rootWidthPx * 0.48f, rootHeightPx * 0.23f)
            driver.spotlightRect = newFolderBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.spotlightCornerDp = 16f
            delay(650L)

            driver.performTap(newFolderBounds.center)
            folderDialogTitle = DhikrTranslations.ui("dialog_new_folder", lang, "New Collection Folder")
            simFolderDialogCardRect = null
            simFolderCreateBtnRect = null
            showFolderDialog = true
            driver.preferCardAtTop = true
            val settledFolderDialogRect = awaitSettledRect(timeoutMs = 900L) { simFolderDialogCardRect }
            val settledFolderCreateRect = awaitSettledRect(timeoutMs = 800L) { simFolderCreateBtnRect }
            driver.spotlightRect = (settledFolderDialogRect
                ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.30f, rootWidthPx * 0.92f, rootHeightPx * 0.56f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(420L)
            for (i in 1..demoFolderName.length) {
                typedName = demoFolderName.substring(0, i)
                delay(38L)
            }
            delay(280L)
            driver.performTap(
                (simFolderCreateBtnRect ?: settledFolderCreateRect)?.center
                    ?: Offset(rootWidthPx * 0.76f, rootHeightPx * 0.51f),
            )
            showFolderDialog = false
            simFolderCardRect = null
            folderCreated = true
            driver.preferCardAtTop = false
            val settledFolderCardRect = awaitSettledRect(timeoutMs = 800L) { simFolderCardRect }
            driver.spotlightRect = (settledFolderCardRect
                ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.27f, rootWidthPx * 0.95f, rootHeightPx * 0.39f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(1350L)

            // ── 3B: Creating Subfolders ──────────────────────────────────────
            phase = CollectionsSubPhase.CREATE_SUBFOLDER
            driver.captionText = subfolderCaption
            delay(500L)
            driver.performTap(
                (simFolderCardRect ?: settledFolderCardRect)?.center
                    ?: Offset(rootWidthPx * 0.50f, rootHeightPx * 0.33f),
            )
            simNewSubfolderBtnRect = null
            simAddPresetsBtnRect = null
            insideParentFolder = true
            val settledSubBtnRect = awaitSettledRect(timeoutMs = 900L) { simNewSubfolderBtnRect }
            val settledAddPresetsRect = awaitSettledRect(timeoutMs = 800L) { simAddPresetsBtnRect }
            delay(520L)

            val subBtnBounds = simNewSubfolderBtnRect ?: settledSubBtnRect
                ?: Rect(rootWidthPx * 0.52f, rootHeightPx * 0.25f, rootWidthPx * 0.95f, rootHeightPx * 0.33f)
            driver.spotlightRect = subBtnBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.performTap(subBtnBounds.center)

            typedName = ""
            folderDialogTitle = DhikrTranslations.ui("new_subfolder", lang, "New Subfolder")
            simFolderDialogCardRect = null
            simFolderCreateBtnRect = null
            showFolderDialog = true
            driver.preferCardAtTop = true
            val settledSubDlgRect = awaitSettledRect(timeoutMs = 900L) { simFolderDialogCardRect }
            val settledSubCreateRect = awaitSettledRect(timeoutMs = 800L) { simFolderCreateBtnRect }
            driver.spotlightRect = (settledSubDlgRect
                ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.30f, rootWidthPx * 0.92f, rootHeightPx * 0.56f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(420L)
            for (i in 1..demoSubfolderName.length) {
                typedName = demoSubfolderName.substring(0, i)
                delay(44L)
            }
            delay(280L)
            driver.performTap(
                (simFolderCreateBtnRect ?: settledSubCreateRect)?.center
                    ?: Offset(rootWidthPx * 0.76f, rootHeightPx * 0.51f),
            )
            showFolderDialog = false
            simSubfolderCardRect = null
            subfolderCreated = true
            driver.preferCardAtTop = false
            val settledSubCardRect = awaitSettledRect(timeoutMs = 800L) { simSubfolderCardRect }
            driver.spotlightRect = (settledSubCardRect
                ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.36f, rootWidthPx * 0.95f, rootHeightPx * 0.48f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(1350L)

            // ── 3C: Adding Preset Adhkar ─────────────────────────────────────
            phase = CollectionsSubPhase.ADD_PRESET
            driver.captionText = presetCaption
            delay(500L)
            val addPresetsBounds = simAddPresetsBtnRect ?: settledAddPresetsRect
                ?: Rect(rootWidthPx * 0.05f, rootHeightPx * 0.25f, rootWidthPx * 0.49f, rootHeightPx * 0.33f)
            driver.spotlightRect = addPresetsBounds.padded(padPx, rootWidthPx, rootHeightPx)
            driver.performTap(addPresetsBounds.center)
            simPresetDialogCardRect = null
            simPresetCheckboxRect = null
            simPresetSaveBtnRect = null
            showPresetPicker = true
            driver.preferCardAtTop = true
            val settledPresetDlgRect = awaitSettledRect(timeoutMs = 900L) { simPresetDialogCardRect }
            val settledPresetChkRect = awaitSettledRect(timeoutMs = 800L) { simPresetCheckboxRect }
            val settledPresetSaveRect = awaitSettledRect(timeoutMs = 800L) { simPresetSaveBtnRect }
            driver.spotlightRect = (settledPresetDlgRect
                ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.29f, rootWidthPx * 0.92f, rootHeightPx * 0.59f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(520L)
            driver.performTap(
                (simPresetCheckboxRect ?: settledPresetChkRect)?.center
                    ?: Offset(rootWidthPx * 0.20f, rootHeightPx * 0.41f),
            )
            presetChecked = true
            delay(520L)
            driver.performTap(
                (simPresetSaveBtnRect ?: settledPresetSaveRect)?.center
                    ?: Offset(rootWidthPx * 0.76f, rootHeightPx * 0.54f),
            )
            showPresetPicker = false
            presetAdded = true
            driver.preferCardAtTop = false
            delay(1350L)

            // ── 3D: Creating Custom Dhikr ────────────────────────────────────
            phase = CollectionsSubPhase.CREATE_CUSTOM_DHIKR
            driver.captionText = customCaption
            delay(500L)
            val addDhikrBtn = awaitSettledRect(timeoutMs = 800L) {
                registry.boundsFor(GuidedTourTargetId.CUSTOM_DHIKR_ADD)
            } ?: Rect(rootWidthPx * 0.52f, rootHeightPx * 0.16f, rootWidthPx * 0.94f, rootHeightPx * 0.23f)
            driver.spotlightRect = addDhikrBtn.padded(padPx, rootWidthPx, rootHeightPx)
            driver.performTap(addDhikrBtn.center)

            simCustomDialogCardRect = null
            simCustomSaveBtnRect = null
            showCustomDialog = true
            driver.preferCardAtTop = true
            val settledCustomDlgRect = awaitSettledRect(timeoutMs = 900L) { simCustomDialogCardRect }
            val settledCustomSaveRect = awaitSettledRect(timeoutMs = 800L) { simCustomSaveBtnRect }
            driver.spotlightRect = (settledCustomDlgRect
                ?: Rect(rootWidthPx * 0.08f, rootHeightPx * 0.27f, rootWidthPx * 0.92f, rootHeightPx * 0.62f))
                .padded(padPx, rootWidthPx, rootHeightPx)
            delay(420L)
            for (i in 1..demoCustomTitle.length) {
                customTitleTyped = demoCustomTitle.substring(0, i)
                delay(34L)
            }
            customArabicTyped = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً"
            delay(560L)
            driver.performTap(
                (simCustomSaveBtnRect ?: settledCustomSaveRect)?.center
                    ?: Offset(rootWidthPx * 0.76f, rootHeightPx * 0.57f),
            )
            showCustomDialog = false
            customDhikrAdded = true
            driver.preferCardAtTop = false
            delay(1550L)
        }
    }

    val demoItemCount = (if (presetAdded) 1 else 0) + (if (customDhikrAdded) 1 else 0)
    val demoParentFolder = CustomFolder(
        id = -101L,
        name = demoFolderName,
        description = "",
        iconKey = "star",
        colorIndex = 0,
        createdAt = 0L,
        itemCount = demoItemCount,
        parentFolderId = null,
        subfolderCount = if (subfolderCreated) 1 else 0,
    )
    val demoSubfolder = CustomFolder(
        id = -102L,
        name = demoSubfolderName,
        description = "",
        iconKey = "star",
        colorIndex = 0,
        createdAt = 0L,
        itemCount = 0,
        parentFolderId = demoParentFolder.id,
        subfolderCount = 0,
    )

    // ── Temporary Overlay Demo Workspace (Reusing Production Components) ─────
    val anchorBottomLocalY = registry.boundsFor(GuidedTourTargetId.COLLECTIONS_NEW_FOLDER)
        ?.let { (it.bottom - overlayOrigin.y) + with(density) { 14.dp.toPx() } }
        ?: (rootHeightPx * 0.25f)
    val listStartY = with(density) { anchorBottomLocalY.toDp() }
    val workspaceScrollState = rememberScrollState()
    LaunchedEffect(presetAdded, customDhikrAdded) {
        if (presetAdded || customDhikrAdded) {
            delay(40L)
            workspaceScrollState.animateScrollTo(workspaceScrollState.maxValue)
        }
    }

    val maxWorkspaceHeightDp = with(density) {
        ((rootHeightPx - anchorBottomLocalY) * 0.62f).coerceAtLeast(220f).toDp()
    }

    if (onCollectionsScreen) {
    CompositionLocalProvider(
        LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .padding(horizontal = 18.dp)
            .absoluteOffset(y = listStartY),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!insideParentFolder && folderCreated) {
            CollectionFolderCard(
                folder = demoParentFolder,
                lang = lang,
                isSubfolder = false,
                onClick = {},
                onEdit = {},
                onDelete = {},
                containerColor = palette.cardBgElevated.copy(alpha = 1f),
                borderColor = palette.accent,
                modifier = Modifier
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) simFolderCardRect = coords.boundsInRoot()
                    }
                    .testTag("tour_sim_created_folder"),
            )
        }

        if (insideParentFolder) {
            val folderAccent = FolderIconHelper.colorFor(demoParentFolder.colorIndex)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxWorkspaceHeightDp)
                    .testTag("tour_sim_nested_folder_view"),
                shape = RoundedCornerShape(22.dp),
                containerColor = palette.cardBgElevated.copy(alpha = 1f),
                borderColor = palette.accent.copy(alpha = 0.65f),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(workspaceScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FolderDetailHeaderRow(
                        folder = demoParentFolder,
                        itemCount = demoItemCount,
                        lang = lang,
                        onBack = {},
                        onEdit = {},
                    )

                    FolderBreadcrumbRow(
                        breadcrumbs = listOf(demoParentFolder),
                        lang = lang,
                        onOpenCollectionsRoot = {},
                        onOpenFolder = {},
                    )

                    FolderActionButtonsBar(
                        accentColor = folderAccent,
                        hasItems = demoItemCount > 0,
                        lang = lang,
                        onAddExisting = {},
                        onNewCustom = {},
                        onNewSubfolder = {},
                        onReciteAll = {},
                        addExistingModifier = Modifier.onGloballyPositioned { coords ->
                            if (coords.isAttached) simAddPresetsBtnRect = coords.boundsInRoot()
                        },
                        newSubfolderModifier = Modifier.onGloballyPositioned { coords ->
                            if (coords.isAttached) simNewSubfolderBtnRect = coords.boundsInRoot()
                        },
                    )

                    if (subfolderCreated) {
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("subfolders_header_fmt", lang, "Subfolders ({0})", 1),
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                        )
                        CollectionFolderCard(
                            folder = demoSubfolder,
                            lang = lang,
                            isSubfolder = true,
                            onClick = {},
                            onEdit = {},
                            onDelete = {},
                            containerColor = palette.cardBg,
                            borderColor = palette.accent.copy(alpha = 0.55f),
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    if (coords.isAttached) simSubfolderCardRect = coords.boundsInRoot()
                                }
                                .testTag("tour_sim_subfolder_card"),
                        )
                    }

                    if (presetAdded || customDhikrAdded) {
                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("dhikrs_in_folder_fmt", lang, "Dhikrs ({0})", demoItemCount),
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                            color = palette.primaryText,
                        )
                    }

                    if (presetAdded) {
                        Box(modifier = Modifier.testTag("tour_sim_preset_dhikr_card")) {
                            CustomDhikrSummaryCard(
                                item = demoSayyidItem,
                                lang = lang,
                                inStreak = false,
                                sourceBadgeLabel = DhikrTranslations.ui("cat_morning", lang, "Morning"),
                                folderCount = 1,
                                onClick = {},
                                onToggleBookmark = {},
                                onManageFolders = {},
                                onRemoveFromFolder = {},
                            )
                        }
                    }

                    if (customDhikrAdded) {
                        val demoCustomItem = DhikrItem(
                            id = "custom_tour_demo",
                            title = demoCustomTitle,
                            arabic = customArabicTyped.ifBlank { "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً" },
                            transliteration = "",
                            translation = "",
                            benefits = "",
                            reference = "",
                            targetCount = 1,
                            category = DhikrCategory.CUSTOM,
                            isCustom = true,
                        )
                        Box(modifier = Modifier.testTag("tour_sim_custom_dhikr_card")) {
                            CustomDhikrSummaryCard(
                                item = demoCustomItem,
                                lang = lang,
                                inStreak = true,
                                assignedPeriodLabel = DhikrTranslations.ui("cat_morning", lang, "Morning"),
                                folderCount = 1,
                                onClick = {},
                                onToggleBookmark = {},
                                onToggleStreak = {},
                                onManageFolders = {},
                                onRemoveFromFolder = {},
                                onEdit = {},
                                onDelete = {},
                            )
                        }
                    }
                }
            }
        }
    }
    }

    val dialogTopDp = with(density) { (rootHeightPx * 0.27f).toDp() }
    val dialogMaxHeightDp = with(density) { (rootHeightPx * 0.65f).coerceAtLeast(260f).toDp() }

    // 3A/3B: Exact production FolderEditorDialogCard
    AnimatedVisibility(visible = showFolderDialog, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .navigationBarsPadding()
                .padding(top = dialogTopDp, start = 24.dp, end = 24.dp, bottom = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            FolderEditorDialogCard(
                titleText = folderDialogTitle,
                name = typedName,
                iconKey = "star",
                colorIndex = 0,
                allFolders = if (phase == CollectionsSubPhase.CREATE_SUBFOLDER) listOf(demoParentFolder) else emptyList(),
                selectedParentId = if (phase == CollectionsSubPhase.CREATE_SUBFOLDER) demoParentFolder.id else null,
                lang = lang,
                confirmLabel = DhikrTranslations.ui("create_btn", lang, "Create"),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxHeightDp)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) simFolderDialogCardRect = coords.boundsInRoot()
                    },
                confirmButtonModifier = Modifier.onGloballyPositioned { coords ->
                    if (coords.isAttached) simFolderCreateBtnRect = coords.boundsInRoot()
                },
            )
        }
    }

    // 3C: Exact production AddDhikrToFolderDialogCard
    AnimatedVisibility(visible = showPresetPicker, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .navigationBarsPadding()
                .padding(top = dialogTopDp, start = 24.dp, end = 24.dp, bottom = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            AddDhikrToFolderDialogCard(
                folderName = demoFolderName,
                allDhikrs = demoPickerDhikrs,
                memberIds = if (presetChecked) setOf(demoSayyidItem.id) else emptySet(),
                lang = lang,
                highlightItemId = demoSayyidItem.id,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxHeightDp)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) simPresetDialogCardRect = coords.boundsInRoot()
                    },
                confirmButtonModifier = Modifier.onGloballyPositioned { coords ->
                    if (coords.isAttached) simPresetSaveBtnRect = coords.boundsInRoot()
                },
                onHighlightCheckboxBounds = { simPresetCheckboxRect = it },
            )
        }
    }

    // 3D: Exact production CustomDhikrEditorDialogCard
    AnimatedVisibility(visible = showCustomDialog, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .navigationBarsPadding()
                .padding(top = dialogTopDp, start = 24.dp, end = 24.dp, bottom = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            CustomDhikrEditorDialogCard(
                title = customTitleTyped,
                arabic = customArabicTyped,
                folders = listOf(demoParentFolder),
                selectedFolderIds = setOf(demoParentFolder.id),
                assignedCategory = DhikrCategory.MORNING,
                includeInStreak = true,
                lang = lang,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = dialogMaxHeightDp)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) simCustomDialogCardRect = coords.boundsInRoot()
                    },
                confirmButtonModifier = Modifier.onGloballyPositioned { coords ->
                    if (coords.isAttached) simCustomSaveBtnRect = coords.boundsInRoot()
                },
            )
        }
    }
    }
    }
}
