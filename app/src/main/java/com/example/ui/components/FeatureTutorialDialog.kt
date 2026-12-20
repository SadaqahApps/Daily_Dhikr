package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.theme.LocalDhikrPalette

enum class TutorialFeature(
    val key: String,
    val icon: ImageVector,
    val titleKey: String,
    val defaultTitle: String,
    val bodyKey: String,
    val defaultBody: String,
) {
    READER_SCROLL(
        key = "reader_scroll",
        icon = Icons.Rounded.Swipe,
        titleKey = "tut_reader_title",
        defaultTitle = "Swipe, Count & Virtues",
        bodyKey = "tut_reader_body",
        defaultBody = "Swipe left or right between cards, drag the dots below to jump quickly, and scroll down to read the full translation. Tap the bottom counter ring to count, or tap Benefits for virtues.",
    ),
    AUDIO_PLAYER(
        key = "audio_player",
        icon = Icons.Rounded.GraphicEq,
        titleKey = "tut_audio_title",
        defaultTitle = "Audio Player Controls",
        bodyKey = "tut_audio_body",
        defaultBody = "Recordings play 1× by default. Tap the upward arrow (Adjust) on the player bar to change playback speed, turn on repeat-to-count, set a sleep timer, or count toward your streak.",
    ),
    MANAGE_DHIKR(
        key = "manage_dhikr",
        icon = Icons.Rounded.Tune,
        titleKey = "tut_manage_title",
        defaultTitle = "Manage Your Dhikr",
        bodyKey = "tut_manage_body",
        defaultBody = "Reorder cards, hide or show items, choose which duas count in your daily streak, switch Morning Tahlil between 10× and 100×, and add or edit your own custom dhikrs.",
    );

    companion object {
        fun unseenFor(seenKeys: Set<String>): List<TutorialFeature> =
            entries.filter { it.key !in seenKeys }

        val allKeys: Set<String>
            get() = entries.map { it.key }.toSet()
    }
}

@Composable
fun FeatureTutorialDialog(
    features: List<TutorialFeature>,
    lang: AppLanguage,
    onFinish: (List<String>) -> Unit,
) {
    if (features.isEmpty()) return
    val palette = LocalDhikrPalette.current
    var stepIndex by remember(features) { mutableIntStateOf(0) }
    val safeIndex = stepIndex.coerceIn(0, features.lastIndex)
    val current = features[safeIndex]
    val isLast = safeIndex >= features.lastIndex
    val allFeatureKeys = remember(features) { features.map { it.key } }

    Dialog(
        onDismissRequest = { onFinish(allFeatureKeys) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (lang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .testTag("feature_tutorial_dialog"),
                shape = RoundedCornerShape(28.dp),
                containerColor = palette.cardBgElevated,
                borderColor = palette.accent.copy(alpha = 0.45f),
                contentPadding = PaddingValues(22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Header pill badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.accent.copy(alpha = 0.18f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            AutoSizeText(
                                text = DhikrTranslations.ui("tut_badge", lang, "Quick Tour"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 9.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = current,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tutorial_step",
                    ) { feature ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                palette.accent.copy(alpha = 0.34f),
                                                palette.accent.copy(alpha = 0.10f),
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = feature.icon,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            AutoSizeText(
                                text = DhikrTranslations.ui(feature.titleKey, lang, feature.defaultTitle),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                ),
                                color = palette.primaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minFontSize = 14.sp,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Spacer(Modifier.height(10.dp))

                            AutoSizeText(
                                text = DhikrTranslations.ui(feature.bodyKey, lang, feature.defaultBody),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = palette.secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 6,
                                minFontSize = 11.sp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    // Progress dots
                    if (features.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            features.forEachIndexed { idx, _ ->
                                val selected = idx == safeIndex
                                val width by animateDpAsState(
                                    targetValue = if (selected) 22.dp else 8.dp,
                                    label = "tut_dot_w",
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = width, height = 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) palette.accent
                                            else palette.mutedText.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }

                    // Bottom actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            onClick = { onFinish(allFeatureKeys) },
                            modifier = Modifier.testTag("tutorial_skip_button"),
                        ) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("tut_skip", lang, "Skip"),
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.mutedText,
                                maxLines = 1,
                                minFontSize = 10.sp,
                            )
                        }

                        Button(
                            onClick = {
                                if (isLast) {
                                    onFinish(allFeatureKeys)
                                } else {
                                    stepIndex = safeIndex + 1
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tutorial_next_button"),
                        ) {
                            AutoSizeText(
                                text = if (isLast) {
                                    DhikrTranslations.ui("tut_got_it", lang, "Got it")
                                } else {
                                    DhikrTranslations.ui("tut_next", lang, "Next")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.onAccent,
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
