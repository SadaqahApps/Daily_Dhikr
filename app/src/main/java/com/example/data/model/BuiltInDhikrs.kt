package com.example.data.model

object BuiltInDhikrs {
    val all: List<DhikrItem> =
        BuiltInMorning.items +
            BuiltInEvening.items +
            BuiltInBedtime.items +
            BuiltInAfterSalah.items

    fun byCategory(category: DhikrCategory): List<DhikrItem> = when (category) {
        DhikrCategory.MORNING -> BuiltInMorning.items
        DhikrCategory.EVENING -> BuiltInEvening.items
        DhikrCategory.BEDTIME -> BuiltInBedtime.items
        DhikrCategory.AFTER_SALAH -> BuiltInAfterSalah.items
        DhikrCategory.CUSTOM -> emptyList()
    }

    fun byId(id: String): DhikrItem? = all.firstOrNull { it.id == id }
}
