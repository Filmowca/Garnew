package com.garnew.app.data.source

import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags

/**
 * Built-in Journal habit & symptom tag definitions (catalog labels only — zero sample data).
 */
object DefaultTagsCatalog {
    val DEFAULT_TAGS: List<CustomTagEntity> = listOf(
        CustomTagEntity(CanonicalTags.HABIT_LATE_DINNER, CanonicalTags.HABIT_LATE_DINNER, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_COFFEE_15, CanonicalTags.HABIT_COFFEE_15, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_ALCOHOL, CanonicalTags.HABIT_ALCOHOL, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_WALK, CanonicalTags.HABIT_WALK, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_WORKOUT, CanonicalTags.HABIT_WORKOUT, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_MAGNESIUM, CanonicalTags.HABIT_MAGNESIUM, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_SCREEN_BED, CanonicalTags.HABIT_SCREEN_BED, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.HABIT_HIGH_STRESS, CanonicalTags.HABIT_HIGH_STRESS, TagCategory.HABIT.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_SORE_THROAT, CanonicalTags.SYM_SORE_THROAT, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_COLD, CanonicalTags.SYM_COLD, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_FEVER, CanonicalTags.SYM_FEVER, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_ALLERGY, CanonicalTags.SYM_ALLERGY, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_STRESS_FATIGUE, CanonicalTags.SYM_STRESS_FATIGUE, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_HANGOVER, CanonicalTags.SYM_HANGOVER, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_MUSCLE_ACHE, CanonicalTags.SYM_MUSCLE_ACHE, TagCategory.SYMPTOM.name, false, true),
        CustomTagEntity(CanonicalTags.SYM_HEADACHE, CanonicalTags.SYM_HEADACHE, TagCategory.SYMPTOM.name, false, true),
    )
}
