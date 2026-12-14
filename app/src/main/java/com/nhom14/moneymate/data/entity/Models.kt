package com.nhom14.moneymate.data.entity

import androidx.room.Embedded
import androidx.room.Relation

data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: CategoryEntity
)

object TransactionType {
    const val EXPENSE = "EXPENSE"
    const val INCOME = "INCOME"
}

object SavingTxType {
    const val DEPOSIT = "DEPOSIT"
    const val WITHDRAW = "WITHDRAW"
}

enum class PetMood(
    val title: String,
    val shortBadge: String,
    val colorHex: String,
    val bgColorHex: String
) {
    NORMAL("Bình thường", "Sẵn sàng", "#009B95", "#E0F7FA"),
    HAPPY("Vui vẻ", "Vui vẻ", "#16A34A", "#DCFCE7"),
    WORRIED("Lo lắng", "Lo lắng", "#D97706", "#FEF3C7"),
    ANGRY("Tức giận", "Cảnh báo", "#DC2626", "#FEE2E2")
}

data class CategoryBudgetStatus(
    val category: CategoryEntity?, // null means Total Monthly Budget
    val budgetId: Long?,
    val limitAmount: Double,
    val spentAmount: Double
) {
    val remainingAmount: Double
        get() = limitAmount - spentAmount

    val usagePercent: Double
        get() = if (limitAmount <= 0.0) 0.0 else (spentAmount / limitAmount) * 100.0

    val mood: PetMood
        get() = when {
            limitAmount <= 0.0 -> PetMood.NORMAL
            usagePercent >= 100.0 -> PetMood.ANGRY
            usagePercent >= 80.0 -> PetMood.WORRIED
            else -> PetMood.HAPPY
        }

    val displayName: String
        get() = category?.name ?: "Ngân sách tổng tháng"
}

data class PetState(
    val mood: PetMood,
    val level: Int,
    val headline: String,
    val message: String,
    val maxUsagePercent: Double,
    val focusedCategoryName: String?,
    val categoryStatuses: List<CategoryBudgetStatus>
)

enum class FlowerType(
    val key: String,
    val displayName: String,
    val shortName: String,
    val description: String,
    val primaryColorHex: String
) {
    TULIP("TULIP", "Hoa tulip", "Tulip", "Biểu tượng của sự bền bỉ và niềm vui mỗi ngày.", "#FF6B9D"),
    SUNFLOWER("SUNFLOWER", "Hoa hướng dương", "Hướng dương", "Luôn hướng về ánh mặt trời và mục tiêu lớn.", "#F59E0B"),
    ROSE("ROSE", "Hoa hồng", "Hoa hồng", "Rực rỡ và xứng đáng cho những nỗ lực kiên trì.", "#EF4444"),
    DAISY("DAISY", "Hoa cúc", "Hoa cúc", "Nhẹ nhàng, trong sáng và vững vàng từng bước nhỏ.", "#38BDF8"),
    LAVENDER("LAVENDER", "Hoa oải hương", "Oải hương", "Thư thái, an tâm tài chính cho tương lai.", "#8B5CF6");

    companion object {
        fun fromKey(key: String): FlowerType = entries.firstOrNull { it.key == key } ?: TULIP
    }
}

enum class GrowthStage(
    val stageIndex: Int,
    val title: String,
    val rangeLabel: String
) {
    SEED(0, "Hạt giống", "0–19%"),
    SPROUT(1, "Mầm cây", "20–39%"),
    YOUNG_PLANT(2, "Cây non", "40–59%"),
    BUDDING(3, "Cây bắt đầu ra nụ", "60–79%"),
    ALMOST_BLOOM(4, "Sắp nở hoa", "80–99%"),
    FULL_BLOOM(5, "Hoa nở hoàn toàn", "100%");

    companion object {
        fun fromProgress(percent: Double): GrowthStage = when {
            percent >= 100.0 -> FULL_BLOOM
            percent >= 80.0 -> ALMOST_BLOOM
            percent >= 60.0 -> BUDDING
            percent >= 40.0 -> YOUNG_PLANT
            percent >= 20.0 -> SPROUT
            else -> SEED
        }
    }
}

fun SavingGoalEntity.progressPercent(): Double {
    if (targetAmount <= 0.0) return 0.0
    return ((currentSavedAmount / targetAmount) * 100.0).coerceAtLeast(0.0)
}

fun SavingGoalEntity.growthStage(): GrowthStage = GrowthStage.fromProgress(progressPercent())

fun SavingGoalEntity.remainingAmount(): Double = (targetAmount - currentSavedAmount).coerceAtLeast(0.0)

data class FinancialSummary(
    val initialBalance: Double,
    val totalIncome: Double,
    val totalExpense: Double,
    val totalSaved: Double,
    val availableBalance: Double,
    val totalAssets: Double,
    val monthIncome: Double,
    val monthExpense: Double
)

data class CategoryStatItem(
    val category: CategoryEntity,
    val totalAmount: Double,
    val percent: Double,
    val transactionCount: Int
)

data class PeriodStatRow(
    val label: String,
    val income: Double,
    val expense: Double
)
