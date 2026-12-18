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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.FolderPaletteColors

data class FolderIconChoice(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

object FolderIconHelper {
    val choices: List<FolderIconChoice> = listOf(
        FolderIconChoice("star", "Star", Icons.Rounded.Star),
        FolderIconChoice("favorite", "Heart", Icons.Rounded.Favorite),
        FolderIconChoice("mosque", "Masjid", Icons.Rounded.Mosque),
        FolderIconChoice("book", "Book", Icons.Rounded.MenuBook),
        FolderIconChoice("dua", "Hands", Icons.Rounded.VolunteerActivism),
        FolderIconChoice("sun", "Sun", Icons.Rounded.WbSunny),
        FolderIconChoice("moon", "Moon", Icons.Rounded.Bedtime),
        FolderIconChoice("shield", "Shield", Icons.Rounded.Shield),
        FolderIconChoice("sparkles", "Light", Icons.Rounded.AutoAwesome),
        FolderIconChoice("spa", "Peace", Icons.Rounded.Spa),
        FolderIconChoice("flower", "Bloom", Icons.Rounded.LocalFlorist),
        FolderIconChoice("healing", "Relief", Icons.Rounded.Healing),
        FolderIconChoice("home", "Home", Icons.Rounded.Home),
        FolderIconChoice("explore", "Travel", Icons.Rounded.Explore),
        FolderIconChoice("bookmark", "Saved", Icons.Rounded.Bookmark),
        FolderIconChoice("folder", "Folder", Icons.Rounded.Folder),
    )

    fun iconFor(key: String): ImageVector =
        choices.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Folder

    fun colorFor(index: Int): Color =
        FolderPaletteColors[index.coerceIn(0, FolderPaletteColors.lastIndex)]
}
