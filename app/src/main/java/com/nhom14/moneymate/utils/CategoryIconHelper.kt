package com.nhom14.moneymate.utils

import com.nhom14.moneymate.R

object CategoryIconHelper {

    data class IconOption(val key: String, val label: String, val drawableRes: Int)

    val allIcons: List<IconOption> = listOf(
        IconOption("ic_cat_food", "Ăn uống", R.drawable.ic_cat_food),
        IconOption("ic_cat_transport", "Di chuyển", R.drawable.ic_cat_transport),
        IconOption("ic_cat_study", "Học tập", R.drawable.ic_cat_study),
        IconOption("ic_cat_shopping", "Mua sắm", R.drawable.ic_cat_shopping),
        IconOption("ic_cat_entertainment", "Giải trí", R.drawable.ic_cat_entertainment),
        IconOption("ic_cat_bill", "Hóa đơn", R.drawable.ic_cat_bill),
        IconOption("ic_cat_health", "Sức khỏe", R.drawable.ic_cat_health),
        IconOption("ic_cat_salary", "Lương / Thu", R.drawable.ic_cat_salary),
        IconOption("ic_cat_gift", "Quà / Thưởng", R.drawable.ic_cat_gift),
        IconOption("ic_cat_other", "Khác", R.drawable.ic_cat_other)
    )

    val colorSwatches: List<String> = listOf(
        "#FF6B81", // Coral Red
        "#FFA502", // Amber Orange
        "#2ED573", // Fresh Green
        "#009B95", // Money Mate Teal
        "#4DA6FF", // Sky Blue
        "#8B5CF6", // Soft Purple
        "#EC4899", // Pink
        "#64748B"  // Slate
    )

    fun resolveDrawable(iconKey: String): Int {
        return allIcons.firstOrNull { it.key == iconKey }?.drawableRes ?: R.drawable.ic_cat_other
    }
}
