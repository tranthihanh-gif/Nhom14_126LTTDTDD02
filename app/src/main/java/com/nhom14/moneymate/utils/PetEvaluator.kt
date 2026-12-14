package com.nhom14.moneymate.utils

import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.PetMood
import com.nhom14.moneymate.data.entity.PetState

object PetEvaluator {

    /**
     * Tính trạng thái PET hoàn toàn tự động từ ngân sách & giao dịch hiện có.
     * - Không có ngân sách nào: NORMAL (Bình thường)
     * - Nếu có nhiều danh mục: ưu tiên trạng thái nghiêm trọng nhất (usagePercent cao nhất)
     *   - >= 100%: ANGRY (Tức giận / Buồn)
     *   - 80% .. < 100%: WORRIED (Lo lắng)
     *   - < 80%: HAPPY (Vui vẻ)
     */
    fun evaluate(
        statuses: List<CategoryBudgetStatus>,
        completedGoalsCount: Int = 0,
        totalTransactionsCount: Int = 0,
        focusedCategoryId: Long? = null
    ): PetState {
        val activeBudgets = statuses.filter { it.limitAmount > 0.0 }
        val level = (1 + (completedGoalsCount * 2) + (totalTransactionsCount / 5)).coerceAtLeast(1)

        if (activeBudgets.isEmpty()) {
            return PetState(
                mood = PetMood.NORMAL,
                level = level,
                headline = "Miu đang sẵn sàng đồng hành!",
                message = "Bạn chưa thiết lập ngân sách tháng này. Hãy đặt hạn mức để Miu giúp bạn theo dõi chi tiêu nhé.",
                maxUsagePercent = 0.0,
                focusedCategoryName = null,
                categoryStatuses = statuses
            )
        }

        // Nếu đang xem một danh mục cụ thể
        if (focusedCategoryId != null) {
            val target = activeBudgets.firstOrNull { it.category?.id == focusedCategoryId }
            if (target != null) {
                return buildStateForTarget(target, level, statuses)
            }
        }

        // Ưu tiên trạng thái nghiêm trọng nhất (tỷ lệ sử dụng ngân sách cao nhất)
        val worst = activeBudgets.maxByOrNull { it.usagePercent } ?: activeBudgets.first()
        return buildStateForTarget(worst, level, statuses)
    }

    private fun buildStateForTarget(
        target: CategoryBudgetStatus,
        level: Int,
        allStatuses: List<CategoryBudgetStatus>
    ): PetState {
        val pctStr = FormatUtils.formatPercent(target.usagePercent)
        val name = target.displayName
        val (mood, headline, message) = when {
            target.usagePercent >= 100.0 -> Triple(
                PetMood.ANGRY,
                "Miu đang buồn & lo quá!",
                "$name đã vượt ngân sách ($pctStr). Hãy cân đối lại chi tiêu hoặc điều chỉnh ngân sách nhé!"
            )
            target.usagePercent >= 80.0 -> Triple(
                PetMood.WORRIED,
                "Miu hơi lo lắng rồi...",
                "$name đã sử dụng $pctStr hạn mức. Bạn hãy chi tiêu cẩn thận để không vượt ngân sách nhé!"
            )
            else -> Triple(
                PetMood.HAPPY,
                "Miu đang rất vui vẻ!",
                "Chi tiêu cho $name mới ở mức $pctStr. Bạn đang kiểm soát tài chính rất tốt, tiếp tục phát huy nhé!"
            )
        }

        return PetState(
            mood = mood,
            level = level,
            headline = headline,
            message = message,
            maxUsagePercent = target.usagePercent,
            focusedCategoryName = name,
            categoryStatuses = allStatuses
        )
    }
}
