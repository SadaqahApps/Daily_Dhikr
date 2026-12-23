/*
 * SPDX-License-Identifier: LicenseRef-ISL-C-1.2
 *
 * Copyright (c) 2026 SadaqahApps
 *
 * Licensed under the Islamic Software License - Copyleft (ISL-C), Version 1.2
 * (the "License"). You may use, copy, modify, merge, publish, distribute,
 * sublicense, and sell copies of this Software, for commercial or
 * non-commercial purposes, subject to the Ethical Use Restrictions in
 * Sections 4 and 5 of the License and the copyleft obligations in Section
 * 3.5, which require any derivative work you distribute to be licensed
 * under ISL-C 1.2 (or a later version) with Corresponding Source made
 * available.
 *
 * You may obtain a copy of the License at:
 *
 *   https://islamiclicense.org/licenses
 *
 * This Software is provided "AS IS", without warranty of any kind.
 */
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

private const val APP_LICENSE_ASSET = "LICENSE_ISL_C_1_2.txt"
private const val APP_LICENSE_URL = "https://islamiclicense.org/licenses"

@Composable
fun AppLicenseScreen(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    language: AppLanguage = AppLanguage.ENGLISH,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    val paragraphs = remember {
        val raw = runCatching {
            context.assets.open(APP_LICENSE_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrElse {
            "Islamic Software License - Copyleft (ISL-C), Version 1.2\n\nCopyright (c) 2026 SadaqahApps. All rights reserved.\n\n$APP_LICENSE_URL"
        }
        raw.split(Regex("\\r?\\n\\s*\\r?\\n"))
            .map { it.trimEnd() }
            .filter { it.isNotBlank() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_license_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            .testTag("app_license_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("legal_app_license_header", language, "App License"),
                        style = MaterialTheme.typography.headlineMedium,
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
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                AutoSizeText(
                                    text = "ISL-C 1.2 · LicenseRef-ISL-C-1.2",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 9.sp,
                                )
                            }
                        }

                        Text(
                            text = "Islamic Software License - Copyleft (ISL-C), Version 1.2",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                        )
                        Text(
                            text = "Copyright (c) 2026 SadaqahApps. All rights reserved.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.secondaryText,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    openExternalLinkSafely(context, APP_LICENSE_URL, language, onShowMessage)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            AutoSizeText(
                                text = APP_LICENSE_URL,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.accent,
                                maxLines = 1,
                                minFontSize = 8.5.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open link",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            itemsIndexed(paragraphs) { index, block ->
                val isDivider = block.trim() == "---"
                val isCodeFence = block.trim().startsWith("```")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDivider) palette.cardBg.copy(alpha = 0f) else palette.cardBg,
                    border = if (isDivider) null else BorderStroke(0.6.dp, palette.cardBorder.copy(alpha = 0.65f)),
                ) {
                    if (isDivider) {
                        HorizontalDivider(
                            color = palette.divider,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        val trimmed = block.trim()
                        val isHeading = index > 0 &&
                            !trimmed.contains('\n') &&
                            trimmed.length <= 72 &&
                            (
                                trimmed.matches(Regex("^\\d+\\.\\s+.*")) ||
                                    trimmed == "Preamble" ||
                                    trimmed == "Notice on Reproducing This License" ||
                                    trimmed == "How to Apply This License"
                            )
                        Text(
                            text = block.replace("```", "").trim(),
                            style = when {
                                isHeading -> MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryText,
                                )
                                isCodeFence -> MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 18.sp,
                                    color = palette.secondaryText,
                                )
                                else -> MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 19.sp,
                                    color = palette.secondaryText,
                                )
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
