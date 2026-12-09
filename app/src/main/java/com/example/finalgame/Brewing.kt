package com.example.finalgame

import androidx.annotation.StringRes

internal enum class Ingredient(@get:StringRes val nameRes: Int) {
    RED_HERB(R.string.ingredient_red_herb),
    PURIFIED_WATER(R.string.ingredient_purified_water),
    BLUE_MUSHROOM(R.string.ingredient_blue_mushroom),
    MANA_CRYSTAL(R.string.ingredient_mana_crystal),
    IRON_ORE(R.string.ingredient_iron_ore),
}

internal enum class PotionRecipe(
    val potion: PotionType,
    val durationMs: Long,
    private val ingredients: Set<Ingredient>,
) {
    HEALING(PotionType.HEALING, 4_000L, setOf(Ingredient.RED_HERB, Ingredient.PURIFIED_WATER)),
    MANA(PotionType.MANA, 5_000L, setOf(Ingredient.BLUE_MUSHROOM, Ingredient.MANA_CRYSTAL)),
    DEFENSE(PotionType.DEFENSE, 6_000L, setOf(Ingredient.IRON_ORE, Ingredient.PURIFIED_WATER)),
    ;

    companion object {
        const val INGREDIENT_LIMIT = 2

        fun find(ingredients: List<Ingredient>): PotionRecipe? {
            if (ingredients.size != INGREDIENT_LIMIT) return null
            val combination = ingredients.toSet()
            return entries.firstOrNull { it.ingredients == combination }
        }
    }
}

internal enum class CauldronId(val number: Int) {
    ONE(1), TWO(2),
}

internal sealed interface CauldronContents {
    data object Idle : CauldronContents
    data class Preparing(val ingredients: List<Ingredient>) : CauldronContents {
        val recipe = PotionRecipe.find(ingredients)
    }

    data class Brewing(
        val batchId: Long,
        val preparation: Preparing,
        val recipe: PotionRecipe,
        val startedAtMs: Long,
        val durationMs: Long = recipe.durationMs,
        val remainingMs: Long = durationMs,
    ) : CauldronContents

    data class Finished(
        val potion: PotionType,
        val batchId: Long,
        val freshness: PotionFreshness = PotionFreshness(finishedAtMs = 0L),
        val quality: Int = PotionFreshness.FULL_QUALITY,
    ) : CauldronContents
}

internal sealed interface BrewingAction {
    data class Select(val cauldron: CauldronId) : BrewingAction
    data class Add(val ingredient: Ingredient) : BrewingAction
    data class Reset(val cauldron: CauldronId) : BrewingAction
    data class Start(val cauldron: CauldronId) : BrewingAction
    data class Cancel(val cauldron: CauldronId) : BrewingAction
    data class Discard(val cauldron: CauldronId) : BrewingAction
}
