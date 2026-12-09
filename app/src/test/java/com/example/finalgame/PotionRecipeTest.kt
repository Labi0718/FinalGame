package com.example.finalgame

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PotionRecipeTest {
    @Test
    fun recipesMatchInEitherOrder() {
        assertRecipe(PotionRecipe.HEALING, Ingredient.RED_HERB, Ingredient.PURIFIED_WATER)
        assertRecipe(PotionRecipe.MANA, Ingredient.BLUE_MUSHROOM, Ingredient.MANA_CRYSTAL)
        assertRecipe(PotionRecipe.DEFENSE, Ingredient.IRON_ORE, Ingredient.PURIFIED_WATER)
    }

    @Test
    fun incompleteDuplicateAndUnrelatedIngredientsHaveNoRecipe() {
        assertNull(PotionRecipe.find(listOf(Ingredient.PURIFIED_WATER)))
        assertNull(PotionRecipe.find(listOf(Ingredient.PURIFIED_WATER, Ingredient.PURIFIED_WATER)))
        assertNull(PotionRecipe.find(listOf(Ingredient.RED_HERB, Ingredient.IRON_ORE)))
        assertNull(PotionRecipe.find(listOf(Ingredient.RED_HERB, Ingredient.PURIFIED_WATER, Ingredient.RED_HERB)))
    }

    private fun assertRecipe(recipe: PotionRecipe, first: Ingredient, second: Ingredient) {
        assertEquals(recipe, PotionRecipe.find(listOf(first, second)))
        assertEquals(recipe, PotionRecipe.find(listOf(second, first)))
    }
}
