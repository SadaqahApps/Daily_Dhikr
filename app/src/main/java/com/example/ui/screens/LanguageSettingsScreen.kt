package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

@Composable
fun LanguageSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val lang = settings.selectedLanguage

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("language_settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                AutoSizeText(
                    text = DhikrTranslations.ui("lang_section_title", lang, "Language & Translations"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text(
                text = DhikrTranslations.uiFormat(
                    "lang_section_sub",
                    lang,
                    "Choose your translation language ({0} · {1}).",
                    lang.displayName,
                    lang.nativeName,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
            )
        }

        if (lang.hidesTranslationAndTransliteration) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = DhikrTranslations.ui(
                            "arabic_pure_notice",
                            lang,
                            "Arabic mode displays pure Arabic text without translation or transliteration.",
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.primaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }

        items(AppLanguage.entries, key = { it.code }) { language ->
            val selected = settings.selectedLanguage == language
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lang_option_${language.code}"),
                shape = RoundedCornerShape(16.dp),
                containerColor = if (selected) palette.accent.copy(alpha = 0.18f) else palette.cardBg,
                borderColor = if (selected) palette.accent else palette.cardBorder,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                onClick = {
                    onUpdateSettings { it.copy(selectedLanguage = language) }
                    onShowMessage(
                        if (language.hidesTranslationAndTransliteration) {
                            DhikrTranslations.ui(
                                "lang_set_arabic_msg",
                                language,
                                "Language set to Arabic (pure Arabic)",
                            )
                        } else {
                            DhikrTranslations.uiFormat(
                                "lang_set_fmt",
                                language,
                                "Language set to {0}",
                                language.nativeName,
                            )
                        },
                    )
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = {
                            onUpdateSettings { it.copy(selectedLanguage = language) }
                            onShowMessage(
                                if (language.hidesTranslationAndTransliteration) {
                                    DhikrTranslations.ui(
                                        "lang_set_arabic_msg",
                                        language,
                                        "Language set to Arabic (pure Arabic)",
                                    )
                                } else {
                                    DhikrTranslations.uiFormat(
                                        "lang_set_fmt",
                                        language,
                                        "Language set to {0}",
                                        language.nativeName,
                                    )
                                },
                            )
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = palette.accent,
                            unselectedColor = palette.secondaryText,
                        ),
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AutoSizeText(
                            text = language.nativeName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 11.sp,
                        )
                        if (language.nativeName != language.displayName) {
                            AutoSizeText(
                                text = language.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                maxLines = 1,
                                minFontSize = 9.sp,
                            )
                        }
                    }
                    if (language.isRtl) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.cardBgElevated,
                            border = BorderStroke(0.75.dp, palette.cardBorder),
                        ) {
                            Text(
                                text = "RTL",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
