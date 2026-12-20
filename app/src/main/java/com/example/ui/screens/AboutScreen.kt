package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.translations.DhikrTranslations
import com.example.ui.components.AutoSizeText
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalDhikrPalette

private const val CONTACT_EMAIL = "oursadaqah.app@gmail.com"
private const val GITHUB_URL = "https://github.com/SadaqahApps/Daily_Dhikr"

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLegal: () -> Unit,
    onShowMessage: (String) -> Unit,
    language: AppLanguage = AppLanguage.ENGLISH,
) {
    BackHandler(onBack = onBack)

    val palette = LocalDhikrPalette.current
    val context = LocalContext.current

    fun sendEmail() {
        val label = DhikrTranslations.ui("copy_label_email", language, "Contact Email")
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$CONTACT_EMAIL")
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    DhikrTranslations.ui("email_subject", language, "Daily Dhikr App Feedback"),
                )
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            onShowMessage(
                DhikrTranslations.ui(
                    "email_no_app",
                    language,
                    "No email app found. Email copied to clipboard.",
                ),
            )
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(label, CONTACT_EMAIL))
        }
    }

    fun copyEmail() {
        val label = DhikrTranslations.ui("copy_label_email", language, "Contact Email")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, CONTACT_EMAIL))
        onShowMessage(
            DhikrTranslations.uiFormat("copied_email_fmt", language, "Copied {0}", CONTACT_EMAIL),
        )
    }

    fun openGitHub() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))
            context.startActivity(intent)
        } catch (_: Exception) {
            onShowMessage(
                DhikrTranslations.uiFormat(
                    "link_open_error_fmt",
                    language,
                    "Could not open link: {0}",
                    GITHUB_URL,
                ),
            )
        }
    }

    fun copyGitHub() {
        val label = DhikrTranslations.ui("copy_label_github", language, "GitHub Repository")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, GITHUB_URL))
        onShowMessage(
            DhikrTranslations.ui("copied_github_msg", language, "Copied GitHub link"),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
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
                            .testTag("about_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.primaryText,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    AutoSizeText(
                        text = DhikrTranslations.ui("about", language, "About"),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryText,
                        maxLines = 1,
                        minFontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Hero Card — 100% Free
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_hero_card"),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(24.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.22f))
                                .border(1.5.dp, palette.accent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolunteerActivism,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(34.dp),
                            )
                        }

                        AutoSizeText(
                            text = DhikrTranslations.ui("app_name", language, "Daily Dhikr"),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            maxLines = 1,
                            minFontSize = 15.sp,
                        )

                        AutoSizeText(
                            text = DhikrTranslations.uiFormat("version_fmt", language, "Version {0}", BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.mutedText,
                            maxLines = 1,
                            minFontSize = 9.sp,
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                AutoSizeText(
                                    text = DhikrTranslations.ui("free_badge", language, "Completely Free — 100%"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    minFontSize = 9.sp,
                                )
                            }
                        }

                        Text(
                            text = DhikrTranslations.ui(
                                "free_body",
                                language,
                                "This app is completely 100% free. There are no ads, no subscriptions, no in-app purchases, no paywalls, and no tracking—just a peaceful companion for your daily remembrance of Allah.",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Contact Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_contact_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            AutoSizeText(
                                text = DhikrTranslations.ui("contact_title", language, "Questions, Mistakes or Suggestions"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 2,
                                minFontSize = 11.sp,
                            )
                        }

                        Text(
                            text = DhikrTranslations.ui(
                                "contact_body",
                                language,
                                "If you have any questions, find any mistakes, or have suggestions to improve the app, please reach out to us at:",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AutoSizeText(
                                text = CONTACT_EMAIL,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                minFontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { sendEmail() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_email_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("email_us", language, "Email Us"),
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }

                            OutlinedButton(
                                onClick = { copyEmail() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_copy_email_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("copy_btn", language, "Copy"),
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }
            }

            // GitHub Contact & Source Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_github_card"),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                            AutoSizeText(
                                text = DhikrTranslations.ui("github_title", language, "GitHub & Source Code"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primaryText,
                                maxLines = 2,
                                minFontSize = 11.sp,
                            )
                        }

                        Text(
                            text = DhikrTranslations.ui(
                                "github_body",
                                language,
                                "Report issues, suggest improvements, or follow updates on GitHub:",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AutoSizeText(
                                text = GITHUB_URL,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accent,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minFontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { openGitHub() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_github_open_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("github_open_btn", language, "Open GitHub"),
                                    color = palette.onAccent,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }

                            OutlinedButton(
                                onClick = { copyGitHub() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("about_github_copy_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.cardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                AutoSizeText(
                                    text = DhikrTranslations.ui("copy_btn", language, "Copy"),
                                    color = palette.primaryText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }
            }

            // Link to Legal / Sources / Privacy
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_legal_link_card"),
                    shape = RoundedCornerShape(22.dp),
                    onClick = onOpenLegal,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Gavel,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AutoSizeText(
                                text = DhikrTranslations.ui("legal_row_title", language, "Legal, Sources & Privacy"),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.primaryText,
                                maxLines = 1,
                                minFontSize = 11.sp,
                            )
                            AutoSizeText(
                                text = DhikrTranslations.ui(
                                    "legal_row_sub",
                                    language,
                                    "Zero data collection, open-source licences & audio credits",
                                ),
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
                }
            }
        }
    }
}
