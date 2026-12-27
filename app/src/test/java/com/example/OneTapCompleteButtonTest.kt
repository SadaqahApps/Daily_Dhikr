package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.opendua.AudioPlaybackState
import com.example.data.model.BuiltInDhikrs
import com.example.data.model.DhikrPeriod
import com.example.ui.screens.DhikrCardContent
import com.example.ui.theme.DailyDhikrTheme
import com.example.ui.viewmodel.MainUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OneTapCompleteButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `one-tap complete button displays Tap to Complete initially and Completed after tap`() {
        val sampleItem = BuiltInDhikrs.all.first { it.targetCount >= 10 }

        composeRule.setContent {
            var completed by remember { mutableStateOf(false) }
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrCardContent(
                    item = sampleItem,
                    state = MainUiState(),
                    lang = com.example.data.model.AppLanguage.ENGLISH,
                    audioState = AudioPlaybackState(),
                    cachedAudioKeys = emptySet(),
                    activeAudioDownloads = emptySet(),
                    currentCount = if (completed) sampleItem.targetCount else 0,
                    isDone = completed,
                    showCounter = true,
                    useOneTapComplete = true,
                    isCurrentPage = true,
                    onIncrementTap = { completed = true },
                    onResetTap = {},
                    onOpenBenefits = {},
                    onToggleBookmark = {},
                    onOpenPictureStudio = {},
                    onEditCustom = {},
                    onToggleAudioPlayPause = {},
                    onReplayAudio = {},
                    onStopAudio = {},
                    onSeekAudioTo = {},
                    onDownloadOrDeleteAudio = {},
                )
            }
        }

        val beforeBounds = composeRule.onNodeWithTag("reader_complete_button").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithText("Tap to Complete").assertIsDisplayed()
        org.junit.Assert.assertEquals(beforeBounds.width, beforeBounds.height, 1f)

        composeRule.onNodeWithTag("reader_complete_button").performClick()
        composeRule.waitForIdle()

        val afterBounds = composeRule.onNodeWithTag("reader_complete_button").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        org.junit.Assert.assertEquals(afterBounds.width, afterBounds.height, 1f)
    }

    @Test
    fun `standard counter button displays when one-tap complete is disabled`() {
        val sampleItem = BuiltInDhikrs.all.first { it.targetCount >= 10 }

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrCardContent(
                    item = sampleItem,
                    state = MainUiState(),
                    lang = com.example.data.model.AppLanguage.ENGLISH,
                    audioState = AudioPlaybackState(),
                    cachedAudioKeys = emptySet(),
                    activeAudioDownloads = emptySet(),
                    currentCount = 0,
                    isDone = false,
                    showCounter = true,
                    useOneTapComplete = false,
                    isCurrentPage = true,
                    onIncrementTap = {},
                    onResetTap = {},
                    onOpenBenefits = {},
                    onToggleBookmark = {},
                    onOpenPictureStudio = {},
                    onEditCustom = {},
                    onToggleAudioPlayPause = {},
                    onReplayAudio = {},
                    onStopAudio = {},
                    onSeekAudioTo = {},
                    onDownloadOrDeleteAudio = {},
                )
            }
        }

        composeRule.onNodeWithTag("reader_count_button").assertIsDisplayed()
        composeRule.onNodeWithTag("reader_complete_button").assertDoesNotExist()
    }

    @Test
    fun `tapping anywhere on card body completes dhikr when one-tap complete is enabled`() {
        val sampleItem = BuiltInDhikrs.all.first { it.targetCount >= 10 }

        composeRule.setContent {
            var completed by remember { mutableStateOf(false) }
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrCardContent(
                    item = sampleItem,
                    state = MainUiState(),
                    lang = com.example.data.model.AppLanguage.ENGLISH,
                    audioState = AudioPlaybackState(),
                    cachedAudioKeys = emptySet(),
                    activeAudioDownloads = emptySet(),
                    currentCount = if (completed) sampleItem.targetCount else 0,
                    isDone = completed,
                    showCounter = true,
                    useOneTapComplete = true,
                    isCurrentPage = true,
                    onIncrementTap = { completed = true },
                    onResetTap = {},
                    onOpenBenefits = {},
                    onToggleBookmark = {},
                    onOpenPictureStudio = {},
                    onEditCustom = {},
                    onToggleAudioPlayPause = {},
                    onReplayAudio = {},
                    onStopAudio = {},
                    onSeekAudioTo = {},
                    onDownloadOrDeleteAudio = {},
                )
            }
        }

        composeRule.onNodeWithText("Tap to Complete").assertIsDisplayed()
        // Tap the card title text outside the circle button
        composeRule.onNodeWithText(sampleItem.title).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Completed").assertIsDisplayed()
    }

    @Test
    fun `tapping unrelated card actions does not trigger one-tap completion`() {
        val sampleItem = com.example.data.model.BuiltInDhikrs.all.first {
            it.targetCount >= 10 &&
                it.benefits.isNotBlank() &&
                com.example.data.opendua.OpenDuaMapping.refFor(it.id) != null
        }
        var completedCount = 0
        var bookmarkTaps = 0
        var folderTaps = 0
        var pictureTaps = 0
        var benefitsTaps = 0
        var audioTaps = 0

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                DhikrCardContent(
                    item = sampleItem,
                    state = MainUiState(),
                    lang = com.example.data.model.AppLanguage.ENGLISH,
                    audioState = AudioPlaybackState(),
                    cachedAudioKeys = emptySet(),
                    activeAudioDownloads = emptySet(),
                    currentCount = 0,
                    isDone = false,
                    showCounter = true,
                    useOneTapComplete = true,
                    isCurrentPage = true,
                    onIncrementTap = { completedCount++ },
                    onResetTap = {},
                    onOpenBenefits = { benefitsTaps++ },
                    onToggleBookmark = { bookmarkTaps++ },
                    onManageFolders = { folderTaps++ },
                    onOpenPictureStudio = { pictureTaps++ },
                    onEditCustom = {},
                    onToggleAudioPlayPause = { audioTaps++ },
                    onReplayAudio = {},
                    onStopAudio = {},
                    onSeekAudioTo = {},
                    onDownloadOrDeleteAudio = {},
                )
            }
        }

        composeRule.onNodeWithTag("reader_bookmark_button").performClick()
        composeRule.onNodeWithTag("reader_folders_button").performClick()
        composeRule.onNodeWithTag("reader_picture_button").performClick()
        composeRule.onNodeWithTag("benefits_popup_button").performClick()
        composeRule.onNodeWithTag("dhikr_audio_bar", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("audio_play_pause_button").performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals(1, bookmarkTaps)
        org.junit.Assert.assertEquals(1, folderTaps)
        org.junit.Assert.assertEquals(1, pictureTaps)
        org.junit.Assert.assertEquals(1, benefitsTaps)
        org.junit.Assert.assertEquals(1, audioTaps)
        org.junit.Assert.assertEquals(0, completedCount)

        // Now tapping the card surface completes the dhikr
        composeRule.onNodeWithText(sampleItem.title, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(1, completedCount)
    }

    @Test
    fun `reader screen routes card surface tap to onMarkCompleteForKey when one-tap complete is enabled`() {
        val targetItem = com.example.data.model.BuiltInDhikrs.byCategory(
            com.example.data.model.DhikrCategory.MORNING
        ).first { it.targetCount >= 10 }
        var markCompleteCalls = 0
        var incrementCalls = 0

        composeRule.setContent {
            DailyDhikrTheme(period = DhikrPeriod.MORNING, isDay = true) {
                com.example.ui.screens.DhikrReaderScreen(
                    route = com.example.ui.navigation.AppRoute.Reader(
                        category = com.example.data.model.DhikrCategory.MORNING,
                        initialDhikrId = targetItem.id,
                    ),
                    state = MainUiState(
                        settings = com.example.data.model.AppSettings(
                            oneTapCompleteDhikrIds = setOf(targetItem.id),
                        ),
                    ),
                    onBack = {},
                    onIncrement = { incrementCalls++ },
                    onIncrementForKey = { _, _ -> incrementCalls++ },
                    onMarkComplete = { markCompleteCalls++ },
                    onMarkCompleteForKey = { _, _ -> markCompleteCalls++ },
                    onResetSingle = {},
                    onResetSession = {},
                    onToggleBookmark = {},
                    onDismissBanner = {},
                )
            }
        }

        composeRule.onNodeWithText(targetItem.title, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        org.junit.Assert.assertEquals(1, markCompleteCalls)
        org.junit.Assert.assertEquals(0, incrementCalls)
    }
}
