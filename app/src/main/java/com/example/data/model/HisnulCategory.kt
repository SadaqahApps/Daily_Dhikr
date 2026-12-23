package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

/**
 * Full Hisnul Muslim (Greentech Apps Dua & Zikr structure) category catalogue
 * shown under More Adhkar. Each category opens a dedicated reader page styled
 * identically to Morning & Evening adhkar, ready for supplications to be added.
 */
enum class HisnulCategory(
    val id: String,
    val titleKey: String,
    val defaultTitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    @DrawableRes val dayIconRes: Int,
    @DrawableRes val nightIconRes: Int,
    val usesCustomKaabaIcon: Boolean = false,
) {
    TRAVEL(
        id = "travel",
        titleKey = "hisnul_travel",
        defaultTitle = "Travel",
        icon = Icons.Rounded.FlightTakeoff,
        accentColor = Color(0xFF38BDF8),
        dayIconRes = R.drawable.ic_hisnul_travel_day,
        nightIconRes = R.drawable.ic_hisnul_travel_night,
    ),
    HAJJ_UMRAH(
        id = "hajj_umrah",
        titleKey = "hisnul_hajj_umrah",
        defaultTitle = "Hajj & Umrah",
        icon = Icons.Rounded.Mosque,
        accentColor = Color(0xFFEAB308),
        dayIconRes = R.drawable.ic_hisnul_hajj_umrah_day,
        nightIconRes = R.drawable.ic_hisnul_hajj_umrah_night,
        usesCustomKaabaIcon = true,
    ),
    WELLNESS(
        id = "wellness",
        titleKey = "hisnul_wellness",
        defaultTitle = "Wellness & Healing",
        icon = Icons.Rounded.Healing,
        accentColor = Color(0xFF34D399),
        dayIconRes = R.drawable.ic_hisnul_wellness_day,
        nightIconRes = R.drawable.ic_hisnul_wellness_night,
    ),
    RUQYAH(
        id = "ruqyah",
        titleKey = "hisnul_ruqyah",
        defaultTitle = "Ruqyah",
        icon = Icons.Rounded.Shield,
        accentColor = Color(0xFF2DD4BF),
        dayIconRes = R.drawable.ic_hisnul_ruqyah_day,
        nightIconRes = R.drawable.ic_hisnul_ruqyah_night,
    ),
    SEEKING_REFUGE(
        id = "seeking_refuge",
        titleKey = "hisnul_seeking_refuge",
        defaultTitle = "Seeking Refuge",
        icon = Icons.Rounded.VerifiedUser,
        accentColor = Color(0xFF818CF8),
        dayIconRes = R.drawable.ic_hisnul_seeking_refuge_day,
        nightIconRes = R.drawable.ic_hisnul_seeking_refuge_night,
    ),
    QURANIC_DUAS(
        id = "quranic_duas",
        titleKey = "hisnul_quranic_duas",
        defaultTitle = "Quranic Duas",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accentColor = Color(0xFFF59E0B),
        dayIconRes = R.drawable.ic_hisnul_quranic_duas_day,
        nightIconRes = R.drawable.ic_hisnul_quranic_duas_night,
    ),
    SALAH_DUAS(
        id = "salah_duas",
        titleKey = "hisnul_salah_duas",
        defaultTitle = "Salah",
        icon = Icons.Rounded.Mosque,
        accentColor = Color(0xFF60A5FA),
        dayIconRes = R.drawable.ic_hisnul_salah_duas_day,
        nightIconRes = R.drawable.ic_hisnul_salah_duas_night,
    ),
    RAMADAN(
        id = "ramadan",
        titleKey = "hisnul_ramadan",
        defaultTitle = "Ramadan",
        icon = Icons.Rounded.NightsStay,
        accentColor = Color(0xFFFBBF24),
        dayIconRes = R.drawable.ic_hisnul_ramadan_day,
        nightIconRes = R.drawable.ic_hisnul_ramadan_night,
    ),
    FASTING(
        id = "fasting",
        titleKey = "hisnul_fasting",
        defaultTitle = "Fasting",
        icon = Icons.Rounded.DarkMode,
        accentColor = Color(0xFFA78BFA),
        dayIconRes = R.drawable.ic_hisnul_fasting_day,
        nightIconRes = R.drawable.ic_hisnul_fasting_night,
    ),
    FOOD_DRINK(
        id = "food_drink",
        titleKey = "hisnul_food_drink",
        defaultTitle = "Food & Drink",
        icon = Icons.Rounded.Restaurant,
        accentColor = Color(0xFFFB923C),
        dayIconRes = R.drawable.ic_hisnul_food_drink_day,
        nightIconRes = R.drawable.ic_hisnul_food_drink_night,
    ),
    FAMILY_HOME(
        id = "family_home",
        titleKey = "hisnul_family_home",
        defaultTitle = "Family & Home",
        icon = Icons.Rounded.Home,
        accentColor = Color(0xFFF472B6),
        dayIconRes = R.drawable.ic_hisnul_family_home_day,
        nightIconRes = R.drawable.ic_hisnul_family_home_night,
    ),
    RIZQ(
        id = "rizq",
        titleKey = "hisnul_rizq",
        defaultTitle = "Rizq",
        icon = Icons.Rounded.VolunteerActivism,
        accentColor = Color(0xFF4ADE80),
        dayIconRes = R.drawable.ic_hisnul_rizq_day,
        nightIconRes = R.drawable.ic_hisnul_rizq_night,
    ),
    GRATITUDE(
        id = "gratitude",
        titleKey = "hisnul_gratitude",
        defaultTitle = "Gratitude & Repentance",
        icon = Icons.Rounded.Favorite,
        accentColor = Color(0xFFFB7185),
        dayIconRes = R.drawable.ic_hisnul_gratitude_day,
        nightIconRes = R.drawable.ic_hisnul_gratitude_night,
    ),
    PURIFICATION(
        id = "purification",
        titleKey = "hisnul_purification",
        defaultTitle = "Purification",
        icon = Icons.Rounded.WaterDrop,
        accentColor = Color(0xFF22D3EE),
        dayIconRes = R.drawable.ic_hisnul_purification_day,
        nightIconRes = R.drawable.ic_hisnul_purification_night,
    ),
    CLOTHES(
        id = "clothes",
        titleKey = "hisnul_clothes",
        defaultTitle = "Clothes",
        icon = Icons.Rounded.Checkroom,
        accentColor = Color(0xFF93C5FD),
        dayIconRes = R.drawable.ic_hisnul_clothes_day,
        nightIconRes = R.drawable.ic_hisnul_clothes_night,
    ),
    SOCIAL_MANNERS(
        id = "social_manners",
        titleKey = "hisnul_social_manners",
        defaultTitle = "Social Manners",
        icon = Icons.Rounded.Groups,
        accentColor = Color(0xFFFDBA74),
        dayIconRes = R.drawable.ic_hisnul_social_manners_day,
        nightIconRes = R.drawable.ic_hisnul_social_manners_night,
    ),
    NATURE(
        id = "nature",
        titleKey = "hisnul_nature",
        defaultTitle = "Nature",
        icon = Icons.Rounded.Cloud,
        accentColor = Color(0xFF7DD3FC),
        dayIconRes = R.drawable.ic_hisnul_nature_day,
        nightIconRes = R.drawable.ic_hisnul_nature_night,
    ),
    JOY_DISTRESS(
        id = "joy_distress",
        titleKey = "hisnul_joy_distress",
        defaultTitle = "Joy & Distress",
        icon = Icons.Rounded.WbSunny,
        accentColor = Color(0xFFFACC15),
        dayIconRes = R.drawable.ic_hisnul_joy_distress_day,
        nightIconRes = R.drawable.ic_hisnul_joy_distress_night,
    ),
    PRAISING_ALLAH(
        id = "praising_allah",
        titleKey = "hisnul_praising_allah",
        defaultTitle = "Praising Allah",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = Color(0xFFE879F9),
        dayIconRes = R.drawable.ic_hisnul_praising_allah_day,
        nightIconRes = R.drawable.ic_hisnul_praising_allah_night,
    ),
    DEATH_FUNERAL(
        id = "death_funeral",
        titleKey = "hisnul_death_funeral",
        defaultTitle = "Death & Funeral",
        icon = Icons.Rounded.LocalFlorist,
        accentColor = Color(0xFFC084FC),
        dayIconRes = R.drawable.ic_hisnul_death_funeral_day,
        nightIconRes = R.drawable.ic_hisnul_death_funeral_night,
    ),
    MOSQUE_ADHAN(
        id = "mosque_adhan",
        titleKey = "hisnul_mosque_adhan",
        defaultTitle = "Mosque & Adhan",
        icon = Icons.Rounded.Mosque,
        accentColor = Color(0xFF14B8A6),
        dayIconRes = R.drawable.ic_hisnul_mosque_adhan_day,
        nightIconRes = R.drawable.ic_hisnul_mosque_adhan_night,
    ),
    INSIDE_SALAH(
        id = "inside_salah",
        titleKey = "hisnul_inside_salah",
        defaultTitle = "During Salah",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = Color(0xFF6366F1),
        dayIconRes = R.drawable.ic_hisnul_inside_salah_day,
        nightIconRes = R.drawable.ic_hisnul_inside_salah_night,
    );

    @DrawableRes
    fun iconResFor(isDay: Boolean): Int = if (isDay) dayIconRes else nightIconRes

    companion object {
        fun byId(id: String?): HisnulCategory? =
            if (id == null) null else entries.firstOrNull { it.id == id }
    }
}
