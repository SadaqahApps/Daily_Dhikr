package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.ui.layout.ContentScale
import com.example.R
import com.example.ui.theme.FolderPaletteColors

data class FolderIconChoice(val key: String, val label: String, val icon: ImageVector)

object FolderIconHelper {
    // Keep the historic keys resolvable for saved folders. New selections use stable art_* keys.
    val choices: List<FolderIconChoice> = listOf(
        FolderIconChoice("art_01", "Folder", Icons.Rounded.Folder),
        FolderIconChoice("art_02", "Notebook", Icons.Rounded.MenuBook),
        FolderIconChoice("art_03", "Book", Icons.Rounded.MenuBook),
        FolderIconChoice("art_04", "Home", Icons.Rounded.Home),
        FolderIconChoice("art_05", "Sun", Icons.Rounded.WbSunny),
        FolderIconChoice("art_06", "Moon", Icons.Rounded.Bedtime),
        FolderIconChoice("art_07", "Heart", Icons.Rounded.Favorite),
        FolderIconChoice("art_08", "Compass", Icons.Rounded.Explore),
        FolderIconChoice("art_09", "Sparkle", Icons.Rounded.AutoAwesome),
        FolderIconChoice("art_10", "Bookmark", Icons.Rounded.Bookmark),
        FolderIconChoice("art_11", "Star", Icons.Rounded.Star),
        FolderIconChoice("art_12", "Dua", Icons.Rounded.VolunteerActivism),
    )


    /** Maps legacy saved identifiers to a matching new artwork choice when one exists. */
    fun pickerChoiceKey(key: String): String? {
        if (choices.any { it.key == key }) return key
        return when (key) {
            "star" -> "art_11"
            "favorite" -> "art_07"
            "book" -> "art_03"
            "dua" -> "art_12"
            "sun" -> "art_05"
            "moon" -> "art_06"
            "sparkles" -> "art_09"
            "home" -> "art_04"
            "explore" -> "art_08"
            "bookmark" -> "art_10"
            "folder" -> "art_01"
            else -> null
        }
    }

    /** Supplies a temporary picker entry for legacy icons with no matching new artwork. */
    fun legacyPickerChoice(key: String): FolderIconChoice? {
        if (pickerChoiceKey(key) != null) return null
        val label = when (key) {
            "mosque" -> "Masjid"
            "shield" -> "Shield"
            "spa" -> "Peace"
            "flower" -> "Bloom"
            "healing" -> "Relief"
            else -> return null
        }
        return FolderIconChoice(key, label, iconFor(key))
    }
    fun imageResFor(key: String): Int = when (key) {
        "art_01" -> R.drawable.folder_art_01
        "art_02" -> R.drawable.folder_art_02
        "art_03" -> R.drawable.folder_art_03
        "art_04" -> R.drawable.folder_art_04
        "art_05" -> R.drawable.folder_art_05
        "art_06" -> R.drawable.folder_art_06
        "art_07" -> R.drawable.folder_art_07
        "art_08" -> R.drawable.folder_art_08
        "art_09" -> R.drawable.folder_art_09
        "art_10" -> R.drawable.folder_art_10
        "art_11" -> R.drawable.folder_art_11
        "art_12" -> R.drawable.folder_art_12
        else -> 0
    }

    fun iconFor(key: String): ImageVector = choices.firstOrNull { it.key == key }?.icon ?: when (key) {
        "star" -> Icons.Rounded.Star
        "favorite" -> Icons.Rounded.Favorite
        "mosque" -> Icons.Rounded.Mosque
        "book" -> Icons.Rounded.MenuBook
        "dua" -> Icons.Rounded.VolunteerActivism
        "sun" -> Icons.Rounded.WbSunny
        "moon" -> Icons.Rounded.Bedtime
        "shield" -> Icons.Rounded.Shield
        "sparkles" -> Icons.Rounded.AutoAwesome
        "spa" -> Icons.Rounded.Spa
        "flower" -> Icons.Rounded.LocalFlorist
        "healing" -> Icons.Rounded.Healing
        "home" -> Icons.Rounded.Home
        "explore" -> Icons.Rounded.Explore
        "bookmark" -> Icons.Rounded.Bookmark
        else -> Icons.Rounded.Folder
    }

    fun colorFor(index: Int): Color = FolderPaletteColors[index.coerceIn(0, FolderPaletteColors.lastIndex)]
}

@Composable
fun FolderArtworkIcon(key: String, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = Color.Unspecified) {
    val imageRes = FolderIconHelper.imageResFor(key)
    if (imageRes != 0) {
        Image(painter = painterResource(imageRes), contentDescription = contentDescription, modifier = modifier, contentScale = ContentScale.Fit)
    } else {
        Icon(imageVector = FolderIconHelper.iconFor(key), contentDescription = contentDescription, modifier = modifier, tint = tint)
    }
}
