package com.nhom14.moneymate

import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.GrowthStage
import com.nhom14.moneymate.data.entity.PetMood
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.utils.PetEvaluator
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyMateLogicTest {

    private fun cat(id: Long, name: String) = CategoryEntity(
        id = id, userId = 1L, name = name, type = TransactionType.EXPENSE, iconKey = "ic_cat_food", colorHex = "#009B95"
    )

    @Test
    fun petMood_whenNoBudgets_returnsNormal() {
        val state = PetEvaluator.evaluate(emptyList())
        assertEquals(PetMood.NORMAL, state.mood)
    }

    @Test
    fun petMood_under80Percent_returnsHappy() {
        val statuses = listOf(
            CategoryBudgetStatus(cat(1, "Ăn uống"), 1L, limitAmount = 1_000_000.0, spentAmount = 790_000.0)
        )
        val state = PetEvaluator.evaluate(statuses)
        assertEquals(PetMood.HAPPY, state.mood)
    }

    @Test
    fun petMood_between80And99Percent_returnsWorried() {
        val statuses = listOf(
            CategoryBudgetStatus(cat(1, "Ăn uống"), 1L, limitAmount = 1_000_000.0, spentAmount = 800_000.0)
        )
        val state = PetEvaluator.evaluate(statuses)
        assertEquals(PetMood.WORRIED, state.mood)
    }

    @Test
    fun petMood_atOrOver100Percent_returnsAngry_andPrioritizesMostSevere() {
        val statuses = listOf(
            CategoryBudgetStatus(cat(1, "Ăn uống"), 1L, limitAmount = 1_000_000.0, spentAmount = 500_000.0), // 50% Happy
            CategoryBudgetStatus(cat(2, "Di chuyển"), 2L, limitAmount = 500_000.0, spentAmount = 425_000.0), // 85% Worried
            CategoryBudgetStatus(cat(3, "Mua sắm"), 3L, limitAmount = 400_000.0, spentAmount = 500_000.0)    // 125% Angry
        )
        val state = PetEvaluator.evaluate(statuses)
        assertEquals(PetMood.ANGRY, state.mood)
        assertEquals("Mua sắm", state.focusedCategoryName)

        // Focusing on a specific category should show that category's mood
        val focusedState = PetEvaluator.evaluate(statuses, focusedCategoryId = 1L)
        assertEquals(PetMood.HAPPY, focusedState.mood)
        assertEquals("Ăn uống", focusedState.focusedCategoryName)
    }

    @Test
    fun treeSaves_growthStages_matchExactBoundaries() {
        assertEquals(GrowthStage.SEED, GrowthStage.fromProgress(0.0))
        assertEquals(GrowthStage.SEED, GrowthStage.fromProgress(19.9))
        assertEquals(GrowthStage.SPROUT, GrowthStage.fromProgress(20.0))
        assertEquals(GrowthStage.SPROUT, GrowthStage.fromProgress(39.9))
        assertEquals(GrowthStage.YOUNG_PLANT, GrowthStage.fromProgress(40.0))
        assertEquals(GrowthStage.YOUNG_PLANT, GrowthStage.fromProgress(59.9))
        assertEquals(GrowthStage.BUDDING, GrowthStage.fromProgress(60.0))
        assertEquals(GrowthStage.BUDDING, GrowthStage.fromProgress(79.9))
        assertEquals(GrowthStage.ALMOST_BLOOM, GrowthStage.fromProgress(80.0))
        assertEquals(GrowthStage.ALMOST_BLOOM, GrowthStage.fromProgress(99.9))
        assertEquals(GrowthStage.FULL_BLOOM, GrowthStage.fromProgress(100.0))
        assertEquals(GrowthStage.FULL_BLOOM, GrowthStage.fromProgress(120.0))
    }

    @Test
    fun parseAmount_handlesFormattedStrings() {
        assertEquals(5650000.0, FormatUtils.parseAmount("5.650.000 đ"), 0.001)
        assertEquals(500000.0, FormatUtils.parseAmount("500000"), 0.001)
    }
}
