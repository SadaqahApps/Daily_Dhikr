package com.example.data.model

object BuiltInHisnul {

    val itemsByHisnulCategory: Map<HisnulCategory, List<DhikrItem>> = mapOf(
        HisnulCategory.TRAVEL to (BuiltInHisnulPart1.travel + BuiltInHisnulPart9.travelExtras),
        HisnulCategory.HAJJ_UMRAH to (BuiltInHisnulPart1.hajjUmrah + BuiltInHisnulPart9.hajjUmrahExtras),
        HisnulCategory.WELLNESS to (BuiltInHisnulPart1.wellness + BuiltInHisnulPart10.wellnessExtras),
        HisnulCategory.RUQYAH to BuiltInHisnulPart2.ruqyah,
        HisnulCategory.SEEKING_REFUGE to (BuiltInHisnulPart2.seekingRefuge + BuiltInHisnulPart9.seekingRefugeExtras + BuiltInHisnulPart10.seekingRefugeExtras2),
        HisnulCategory.QURANIC_DUAS to BuiltInHisnulPart2.quranicDuas,
        HisnulCategory.SALAH_DUAS to BuiltInAfterSalah.items,
        HisnulCategory.RAMADAN to BuiltInHisnulPart3.ramadan,
        HisnulCategory.FASTING to BuiltInHisnulPart3.fasting,
        HisnulCategory.FOOD_DRINK to BuiltInHisnulPart3.foodDrink,
        HisnulCategory.FAMILY_HOME to (BuiltInHisnulPart3.familyHome + BuiltInHisnulPart9.familyHomeExtras),
        HisnulCategory.RIZQ to BuiltInHisnulPart4.rizq,
        HisnulCategory.GRATITUDE to (BuiltInHisnulPart4.gratitude + BuiltInHisnulPart10.gratitudeExtras),
        HisnulCategory.PURIFICATION to BuiltInHisnulPart4.purification,
        HisnulCategory.CLOTHES to BuiltInHisnulPart4.clothes,
        HisnulCategory.SOCIAL_MANNERS to (BuiltInHisnulPart5.socialManners + BuiltInHisnulPart10.socialMannersExtras),
        HisnulCategory.NATURE to (BuiltInHisnulPart5.nature + BuiltInHisnulPart9.natureExtras),
        HisnulCategory.JOY_DISTRESS to (BuiltInHisnulPart5.joyDistress + BuiltInHisnulPart10.joyDistressExtras),
        HisnulCategory.PRAISING_ALLAH to (BuiltInHisnulPart6.praisingAllah + BuiltInHisnulPart10.praisingAllahExtras),
        HisnulCategory.DEATH_FUNERAL to (BuiltInHisnulPart6.deathFuneral + BuiltInHisnulPart10.deathFuneralExtras),
        HisnulCategory.MOSQUE_ADHAN to BuiltInHisnulPart7.mosqueAdhan,
        HisnulCategory.INSIDE_SALAH to (BuiltInHisnulPart7.insideSalahPart1 + BuiltInHisnulPart8.insideSalahPart2),
    )

    val allItems: List<DhikrItem> =
        HisnulCategory.entries
            .filter { it != HisnulCategory.SALAH_DUAS }
            .flatMap { itemsByHisnulCategory[it].orEmpty() }

    private val categoryByDhikrId: Map<String, HisnulCategory> = buildMap {
        itemsByHisnulCategory.forEach { (cat, list) ->
            if (cat != HisnulCategory.SALAH_DUAS) {
                list.forEach { put(it.id, cat) }
            }
        }
    }

    fun byCategory(category: HisnulCategory): List<DhikrItem> =
        itemsByHisnulCategory[category].orEmpty()

    fun byHisnulId(id: String?): List<DhikrItem> {
        val cat = HisnulCategory.byId(id) ?: return emptyList()
        return byCategory(cat)
    }

    fun hisnulCategoryForDhikrId(dhikrId: String): HisnulCategory? =
        categoryByDhikrId[dhikrId]
}
