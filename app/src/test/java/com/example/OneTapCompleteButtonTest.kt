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
}
