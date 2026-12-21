package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.AppearanceMode
import com.example.data.model.ColorTheme
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

@Composable
fun ThemeSettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenCustomTheme: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current
    val lang = settings.selectedLanguage

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.cardBg)
                        .testTag("theme_settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = palette.primaryText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                AutoSizeText(
                    text = DhikrTranslations.ui("theme_section_title", lang, "Theme & Colors"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primaryText,
                    maxLines = 2,
                    minFontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = DhikrTranslations.ui("bg_theme_title", lang, "Background theme"),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppearanceMode.entries.forEach { mode ->
                            val selected = settings.appearanceMode == mode
                            val modeLabel = DhikrTranslations.ui("mode_${mode.name.lowercase()}", lang, mode.label)
                            Button(
                                onClick = { onUpdateSettings { it.copy(appearanceMode = mode) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("appearance_mode_${mode.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) palette.accent else palette.subtleChipBg,
                                    contentColor = if (selected) palette.onAccent else palette.primaryText,
                                ),
                            ) {
                                AutoSizeText(
                                    text = modeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) palette.onAccent else palette.primaryText,
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    Text(
                        text = DhikrTranslations.ui("theme_heading", lang, "Theme"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent,
                    )
                    Text(
                        text = DhikrTranslations.ui("theme_sub", lang, "Choose a theme that matches your preference."),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                    )

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 360.dp) 4 else 3
                        val rows = ColorTheme.entries.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowThemes ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowThemes.forEach { theme ->
                                        ThemePreviewCard(
                                            theme = theme,
                                            label = DhikrTranslations.ui("theme_${theme.name.lowercase()}", lang, theme.label),
                                            selected = settings.colorTheme == theme,
                                            onClick = { onUpdateSettings { it.copy(colorTheme = theme) } },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(columns - rowThemes.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.divider)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenCustomTheme)
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("settings_custom_theme_row"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("custom_theme_row_title", lang, "Custom Colors & Backgrounds"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                maxLines = 2,
                                minFontSize = 11.sp,
                            )
                            AutoSizeText(
                                text = DhikrTranslations.ui("custom_theme_row_sub", lang, "Upload photos, container colors, opacity & fonts"),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedText,
                                maxLines = 2,
                                minFontSize = 9.sp,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.mutedText,
                        )
                    }

                    HorizontalDivider(color = palette.divider)

                    OutlinedButton(
                        onClick = {
                            val email = "oursadaqah.app@gmail.com"
                            val subject = DhikrTranslations.ui("suggest_theme_subject", lang, "Daily Dhikr — Background Theme Suggestion")
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$email")
                                putExtra(Intent.EXTRA_SUBJECT, subject)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(mailIntent, subject))
                            }.onFailure {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Daily Dhikr email", email))
                                onShowMessage(DhikrTranslations.ui("email_copied_msg", lang, "Email copied: oursadaqah.app@gmail.com"))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("suggest_theme_email_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.cardBorder),
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        AutoSizeText(
                            text = DhikrTranslations.ui("suggest_theme_btn", lang, "Suggest a background theme"),
                            color = palette.primaryText,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }
    }
}
