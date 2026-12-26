package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

private data class OpenSourceEntry(
    val name: String,
    val author: String,
    val licence: String,
    val licenceUrl: String,
    val url: String,
)

private const val ISL_C_1_2_URL = "https://islamiclicense.org/licenses"
private const val APACHE_2_URL = "https://www.apache.org/licenses/LICENSE-2.0"
private const val SIL_OFL_URL = "https://scripts.sil.org/OFL"
private const val CC_BY_4_URL = "https://creativecommons.org/licenses/by/4.0/"

fun openExternalLinkSafely(
    context: Context,
    url: String,
    language: AppLanguage,
    onShowMessage: (String) -> Unit,
) {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val isOnline = cm?.activeNetwork?.let { network ->
        val caps = cm.getNetworkCapabilities(network)
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    } ?: false

    fun copyToClipboard(message: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(url, url))
        onShowMessage(message)
    }

    if (!isOnline) {
        copyToClipboard(
            DhikrTranslations.uiFormat(
                "link_offline_copied_fmt",
                language,
                "Offline — link copied: {0}",
                url,
            ),
        )
        return
    }

    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
        copyToClipboard(
            DhikrTranslations.uiFormat(
                "link_copied_fallback_fmt",
                language,
                "Link copied: {0}",
                url,
            ),
        )
    }
}

private data class PermissionEntry(
    val name: String,
    val purpose: String,
)

private data class TranslationSourceEntry(
    val languageLabel: String,
    val tradition: String,
)

@Composable
fun LegalScreen(
    onBack: () -> Unit,
    onOpenAppLicense: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    language: AppLanguage = AppLanguage.ENGLISH,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    fun openUrl(url: String) {
        openExternalLinkSafely(context, url, language, onShowMessage)
    }

    val permissions = listOf(
        PermissionEntry(
            name = "INTERNET & ACCESS_NETWORK_STATE",
            purpose = DhikrTranslations.ui(
                "legal_perm_internet",
                language,
                "Used solely when you choose to stream or download OpenDua audio recitations and check connectivity.",
            ),
        ),
        PermissionEntry(
            name = "POST_NOTIFICATIONS",
            purpose = DhikrTranslations.ui(
                "legal_perm_notif",
                language,
                "Optional. Used only to deliver local daily Morning, Evening, and Bedtime dhikr reminders if you turn them on.",
            ),
        ),
        PermissionEntry(
            name = "RECEIVE_BOOT_COMPLETED",
            purpose = DhikrTranslations.ui(
                "legal_perm_boot",
                language,
                "Reschedules your optional local reminder alarms automatically after restarting your device.",
            ),
        ),
        PermissionEntry(
            name = "ACCESS_COARSE_LOCATION",
            purpose = DhikrTranslations.ui(
                "legal_perm_coarse_location",
                language,
                "Optional. Used strictly in the background to align the active After-Salah tab with your approximate local area. Never stored externally or shared.",
            ),
        ),
        PermissionEntry(
            name = "VIBRATE",
            purpose = DhikrTranslations.ui(
                "legal_perm_vibrate",
                language,
                "Optional. Provides subtle haptic feedback when tapping the dhikr counter (can be disabled in Settings).",
            ),
        ),
    )

    val openSourceLibraries = listOf(
        OpenSourceEntry(
            name = "AndroidX Core KTX, Activity & Lifecycle",
            author = "The Android Open Source Project",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://source.android.com",
        ),
        OpenSourceEntry(
            name = "Jetpack Compose UI, Material 3 & Material Icons",
            author = "The Android Open Source Project",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://developer.android.com/jetpack/compose",
        ),
        OpenSourceEntry(
            name = "AndroidX Room Persistence Library",
            author = "The Android Open Source Project",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://developer.android.com/training/data-storage/room",
        ),
        OpenSourceEntry(
            name = "Kotlin Coroutines",
            author = "JetBrains s.r.o.",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://github.com/Kotlin/kotlinx.coroutines",
        ),
        OpenSourceEntry(
            name = "OkHttp & Logging Interceptor",
            author = "Square, Inc.",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://square.github.io/okhttp/",
        ),
        OpenSourceEntry(
            name = "Retrofit & Moshi",
            author = "Square, Inc.",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://square.github.io/retrofit/",
        ),
        OpenSourceEntry(
            name = "Kotlin Standard Library",
            author = "JetBrains s.r.o.",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://kotlinlang.org",
        ),
        OpenSourceEntry(
            name = "Kotlin Symbol Processing (KSP)",
            author = "Google LLC",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://github.com/google/ksp",
        ),
        OpenSourceEntry(
            name = "Firebase Android SDK",
            author = "Google LLC",
            licence = "Apache License 2.0",
            licenceUrl = APACHE_2_URL,
            url = "https://github.com/firebase/firebase-android-sdk",
        ),
        OpenSourceEntry(
            name = "Amiri Arabic Typeface",
            author = "Khaled Hosny & Contributors",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://github.com/aliftype/amiri",
        ),
        OpenSourceEntry(
            name = "Lora Typeface",
            author = "Cyreal",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://fonts.google.com/specimen/Lora",
        ),
        OpenSourceEntry(
            name = "Plus Jakarta Sans Typeface",
            author = "Tokotype",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://fonts.google.com/specimen/Plus+Jakarta+Sans",
        ),
        OpenSourceEntry(
            name = "Inter Typeface",
            author = "Rasmus Andersson",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://fonts.google.com/specimen/Inter",
        ),
        OpenSourceEntry(
            name = "Merriweather Typeface",
            author = "Sorkin Type",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://fonts.google.com/specimen/Merriweather",
        ),
        OpenSourceEntry(
            name = "Nunito Typeface",
            author = "Vernon Adams, Cyreal & Jacques Le Bailly",
            licence = "SIL Open Font License 1.1",
            licenceUrl = SIL_OFL_URL,
            url = "https://fonts.google.com/specimen/Nunito",
        ),
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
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
                            .testTag("legal_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("legal_row_title", language, "Legal, Sources & Privacy"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        maxLines = 2,
                        minFontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // ZERO DATA COLLECTION PRIVACY POLICY
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_privacy_header", language, "Privacy Policy"),
                    Icons.Rounded.PrivacyTip,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_privacy_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                AutoSizeText(
                                    text = DhikrTranslations.ui("legal_zero_data", language, "Zero Data Collection"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 9.sp,
                                )
                            }
                        }

                        Text(
                            text = DhikrTranslations.ui(
                                "legal_privacy_p1",
                                language,
                                "Daily Dhikr does not collect, sell, share, or track any personal information. There are no user accounts, no advertising SDKs, no analytics trackers, and no cloud telemetry.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_privacy_p2",
                                language,
                                "All of your data—including daily counts, streaks, achievements, bookmarks, custom folders, custom dhikrs, reminders, and appearance preferences—is stored exclusively on your device using Android's local database and preferences.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_privacy_p3",
                                language,
                                "Network requests only occur when you manually tap to stream or download OpenDua audio recitations. Downloaded MP3 files and API responses are cached locally in the app's private storage and can be cleared anytime from Settings.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_privacy_p4",
                                language,
                                "Note: If you enable Android Auto Backup in your device settings, Android itself may back up local app preferences to your private Google account under your OS controls. We never receive or access that backup.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            // APP LICENSE (ISL-C 1.2)
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_app_license_header", language, "App License"),
                    Icons.Rounded.Gavel,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_app_license_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                        )
                        Text(
                            text = "Copyright (c) 2026 SadaqahApps. All rights reserved.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.secondaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_app_license_summary",
                                language,
                                "This application is licensed under the Islamic Software License - Copyleft (ISL-C), Version 1.2 — a source-available, ethically restricted copyleft software license. It is not certified by the OSI or FSF as an open-source license.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_app_license_terms_note",
                                language,
                                "You may use, copy, modify, and distribute this software subject to the Ethical Use Restrictions in Sections 4 and 5 and the copyleft obligations in Section 3.5. This software is provided \"AS IS\", without warranty of any kind.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )

                        Button(
                            onClick = onOpenAppLicense,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("legal_view_app_license_button"),
                        ) {
                            Text(
                                text = DhikrTranslations.ui("legal_view_full_license", language, "View Full License"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        LegalLinkRow(
                            label = ISL_C_1_2_URL,
                            onClick = { openUrl(ISL_C_1_2_URL) },
                        )
                    }
                }
            }

            // PERMISSIONS USED
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_permissions_header", language, "What the App Uses (Permissions)"),
                    Icons.Rounded.Security,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        permissions.forEachIndexed { index, perm ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = perm.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accent,
                                )
                                Text(
                                    text = perm.purpose,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                )
                            }
                            if (index < permissions.lastIndex) {
                                HorizontalDivider(color = palette.divider)
                            }
                        }
                    }
                }
            }

            // OPENDUA AUDIO ATTRIBUTION & LICENCE
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_audio_header", language, "Audio Attribution & Licence"),
                    Icons.Rounded.GraphicEq,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_opendua_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_audio_attr",
                                language,
                                "Recitation by Muhammad Jumah for OpenDua.",
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_audio_licence",
                                language,
                                "Licence: Creative Commons Attribution 4.0 International (CC BY 4.0).",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_audio_desc",
                                language,
                                "Audio recordings and metadata are fetched directly from the official OpenDua v2 API (api.opendua.org/v2) only upon your request, without modifying or replacing the app's Arabic text, translations, or hadith references.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                        Spacer(Modifier.height(4.dp))
                        LegalLinkRow(
                            label = DhikrTranslations.ui("legal_cc_by_label", language, "Creative Commons Attribution 4.0 (CC BY 4.0)"),
                            onClick = { openUrl(CC_BY_4_URL) },
                        )
                        LegalLinkRow(
                            label = "https://opendua.org/licence/audio",
                            onClick = { openUrl("https://opendua.org/licence/audio") },
                        )
                        LegalLinkRow(
                            label = "https://opendua.org/developers",
                            onClick = { openUrl("https://opendua.org/developers") },
                        )
                    }
                }
            }

            // ISLAMIC TEXT & HADITH SOURCES
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_sources_header", language, "Islamic Text & Hadith Sources"),
                    Icons.AutoMirrored.Rounded.MenuBook,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_sources_intro",
                                language,
                                "Qur'an passages and authentic supplications compiled in this app draw from primary Islamic sources:",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )
                        val sources = listOf(
                            "The Noble Qur'an (including Ayat al-Kursi, Surah Al-Baqarah 2:285–286, Al-Ikhlas, Al-Falaq, and An-Nas)",
                            "Sahih al-Bukhari & Sahih Muslim",
                            "Sunan Abi Dawud, Jami' at-Tirmidhi, Sunan an-Nasa'i & Sunan Ibn Majah",
                            "Musnad Ahmad & Al-Adab al-Mufrad",
                            "Hisn al-Muslim (Fortress of the Muslim) by Sa'id bin Ali bin Wahf Al-Qahtani",
                        )
                        sources.forEach { src ->
                            Text(
                                text = "• $src",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText,
                            )
                        }
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_sources_note",
                                language,
                                "If you notice any typo or discrepancy in any Arabic text, diacritic, transliteration, translation, or reference, please email oursadaqah.app@gmail.com.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            // QUR'AN & TRANSLATION SOURCES
            item {
                val translationSources = listOf(
                    TranslationSourceEntry("English", "Sahih International (Qur'an); Hisn al-Muslim (adhkar meanings)"),
                    TranslationSourceEntry("Français (French)", "Muhammad Hamidullah scholarly translation tradition"),
                    TranslationSourceEntry("Español (Spanish)", "Julio Cortés / Raúl González Bórnez tradition"),
                    TranslationSourceEntry("Polski (Polish)", "Józef Bielawski translation tradition"),
                    TranslationSourceEntry("Deutsch (German)", "Abu Rida Muhammad ibn Ahmad ibn Rassoul / Frank Bubenheim & Nadeem Elyas tradition"),
                    TranslationSourceEntry("Русский (Russian)", "Elmir Kuliev translation tradition"),
                    TranslationSourceEntry("Hausa", "Abubakar Mahmud Gumi translation tradition"),
                    TranslationSourceEntry("Bosanski (Bosnian)", "Besim Korkut translation tradition"),
                    TranslationSourceEntry("Soomaali (Somali)", "Mahmud Muhammad Abduh translation tradition"),
                    TranslationSourceEntry("বাংলা (Bengali)", "Muhiuddin Khan / Taisirul Quran tradition"),
                    TranslationSourceEntry("فارسی (Farsi)", "Husayn Ansariyan / Mahdi Elahi Qomshei tradition"),
                    TranslationSourceEntry("اردو (Urdu)", "Fateh Muhammad Jalandhri / Maulana Muhammad Junagarhi tradition"),
                    TranslationSourceEntry("پښتو (Pashto / Afghani)", "Abdul Wali / Qiyamuddin Kashaf tradition"),
                    TranslationSourceEntry("Türkçe (Turkish)", "Diyanet İşleri Başkanlığı translation tradition"),
                    TranslationSourceEntry("العربية (Arabic)", "Original Uthmani/Madani-style Qur'anic & Hadith text (no translation or transliteration shown)"),
                )
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_quran_trans_header", language, "Qur'an & Translation Sources"),
                    Icons.Rounded.Translate,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_translations_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_trans_intro",
                                language,
                                "The bundled UI, dhikr translations, and concise word-by-word glosses are adapted offline from widely respected scholarly translations and classical Arabic meanings for each language. No copyrighted third-party translation API is fetched at runtime.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                        )
                        translationSources.forEachIndexed { index, entry ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = entry.languageLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.accent,
                                )
                                Text(
                                    text = entry.tradition,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText,
                                )
                            }
                            if (index < translationSources.lastIndex) {
                                HorizontalDivider(color = palette.divider)
                            }
                        }
                        HorizontalDivider(color = palette.divider)
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_trans_footer",
                                language,
                                "Word-by-word glosses are brief offline lexical renderings aligned to each Arabic word or phrase. If you spot any inaccuracy or better phrasing in any language, please write to oursadaqah.app@gmail.com.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            // OPEN SOURCE LICENCES
            item {
                LegalSectionHeader(
                    DhikrTranslations.ui("legal_opensource_header", language, "Open Source Licences"),
                    Icons.Rounded.Code,
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("legal_opensource_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = DhikrTranslations.ui(
                                "legal_licences_offline_note",
                                language,
                                "Licences link to their official pages. When offline, tapping copies the link for later.",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedText,
                        )
                        HorizontalDivider(color = palette.divider)
                        openSourceLibraries.forEachIndexed { index, lib ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { openUrl(lib.url) }
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = lib.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primaryText,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open source link",
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = lib.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedText,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        onClick = { openUrl(lib.licenceUrl) },
                                        shape = RoundedCornerShape(50),
                                        color = palette.accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                text = lib.licence,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = palette.accent,
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(11.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (index < openSourceLibraries.lastIndex) {
                                HorizontalDivider(color = palette.divider)
                            }
                        }

                        HorizontalDivider(color = palette.divider)
                        LegalLinkRow(
                            label = DhikrTranslations.ui("legal_apache_label", language, "Apache License 2.0"),
                            onClick = { openUrl(APACHE_2_URL) },
                        )
                        LegalLinkRow(
                            label = DhikrTranslations.ui("legal_ofl_label", language, "SIL Open Font License 1.1"),
                            onClick = { openUrl(SIL_OFL_URL) },
                        )
                        LegalLinkRow(
                            label = DhikrTranslations.ui("legal_cc_by_label", language, "Creative Commons Attribution 4.0 (CC BY 4.0)"),
                            onClick = { openUrl(CC_BY_4_URL) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalSectionHeader(title: String, icon: ImageVector) {
    val palette = LocalDhikrPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        AutoSizeText(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.primaryText,
            maxLines = 2,
            minFontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LegalLinkRow(
    label: String,
    onClick: () -> Unit,
) {
    val palette = LocalDhikrPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        AutoSizeText(
            text = label,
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
