package com.nhom14.moneymate.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.CategoryStatItem
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.PeriodStatRow
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.SavingTxType
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.data.entity.TransactionWithCategory
import com.nhom14.moneymate.data.entity.growthStage
import com.nhom14.moneymate.data.entity.progressPercent
import com.nhom14.moneymate.databinding.ItemAchievementBinding
import com.nhom14.moneymate.databinding.ItemBudgetCategoryBinding
import com.nhom14.moneymate.databinding.ItemCategoryBinding
import com.nhom14.moneymate.databinding.ItemSavingGoalBinding
import com.nhom14.moneymate.databinding.ItemSavingTransactionBinding
import com.nhom14.moneymate.databinding.ItemStatCategoryBinding
import com.nhom14.moneymate.databinding.ItemStatTableRowBinding
import com.nhom14.moneymate.databinding.ItemTransactionBinding
import com.nhom14.moneymate.utils.CategoryIconHelper
import com.nhom14.moneymate.utils.FormatUtils

class TransactionAdapter(
    private val onClick: (TransactionWithCategory) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.VH>() {

    private var items: List<TransactionWithCategory> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<TransactionWithCategory>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val ctx = holder.itemView.context
        val color = runCatching { Color.parseColor(item.category.colorHex) }.getOrDefault(Color.parseColor("#009B95"))

        holder.b.iconContainer.backgroundTintList = ColorStateList.valueOf(color)
        holder.b.ivCategoryIcon.setImageResource(CategoryIconHelper.resolveDrawable(item.category.iconKey))
        holder.b.tvCategoryName.text = item.category.name

        val dateStr = FormatUtils.formatDate(item.transaction.dateMillis)
        holder.b.tvDateNote.text = if (item.transaction.note.isNotBlank()) {
            "$dateStr • ${item.transaction.note}"
        } else {
            dateStr
        }

        val isIncome = item.transaction.type == TransactionType.INCOME
        val signedAmount = if (isIncome) item.transaction.amount else -item.transaction.amount
        holder.b.tvAmount.text = FormatUtils.formatMoney(signedAmount, currency, showPlusSign = isIncome)
        holder.b.tvAmount.setTextColor(
            ContextCompat.getColor(ctx, if (isIncome) R.color.mm_income else R.color.mm_expense)
        )
        holder.b.root.setOnClickListener { onClick(item) }
    }
}

class CategoryAdapter(
    private val onEdit: (CategoryEntity) -> Unit,
    private val onDelete: (CategoryEntity) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.VH>() {

    private var items: List<CategoryEntity> = emptyList()

    fun submit(list: List<CategoryEntity>) {
        items = list
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val cat = items[position]
        val color = runCatching { Color.parseColor(cat.colorHex) }.getOrDefault(Color.parseColor("#009B95"))
        holder.b.iconBg.backgroundTintList = ColorStateList.valueOf(color)
        holder.b.ivCatIcon.setImageResource(CategoryIconHelper.resolveDrawable(cat.iconKey))
        holder.b.tvCatName.text = cat.name
        holder.b.btnEditCat.setOnClickListener { onEdit(cat) }
        holder.b.btnDeleteCat.setOnClickListener { onDelete(cat) }
    }
}

class BudgetCategoryAdapter(
    private val onClickItem: (CategoryBudgetStatus) -> Unit
) : RecyclerView.Adapter<BudgetCategoryAdapter.VH>() {

    private var items: List<CategoryBudgetStatus> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<CategoryBudgetStatus>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemBudgetCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemBudgetCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val st = items[position]
        val cat = st.category ?: return
        val color = runCatching { Color.parseColor(cat.colorHex) }.getOrDefault(Color.parseColor("#009B95"))
        holder.b.iconBg.backgroundTintList = ColorStateList.valueOf(color)
        holder.b.ivCatIcon.setImageResource(CategoryIconHelper.resolveDrawable(cat.iconKey))
        holder.b.tvBudgetCatName.text = cat.name

        if (st.limitAmount > 0.0) {
            holder.b.tvBudgetLimit.text = FormatUtils.formatMoney(st.limitAmount, currency)
            holder.b.tvBudgetSpentInfo.text =
                "Đã chi ${FormatUtils.formatMoney(st.spentAmount, currency)} (${FormatUtils.formatPercent(st.usagePercent)})"
            holder.b.pbBudgetCat.progress = st.usagePercent.toInt().coerceIn(0, 100)
            val tint = when {
                st.usagePercent >= 100.0 -> Color.parseColor("#EF4444")
                st.usagePercent >= 80.0 -> Color.parseColor("#F59E0B")
                else -> Color.parseColor("#009B95")
            }
            holder.b.pbBudgetCat.progressTintList = ColorStateList.valueOf(tint)
        } else {
            holder.b.tvBudgetLimit.text = "Đặt hạn mức"
            holder.b.tvBudgetSpentInfo.text = "Đã chi ${FormatUtils.formatMoney(st.spentAmount, currency)} • Chưa đặt"
            holder.b.pbBudgetCat.progress = 0
            holder.b.pbBudgetCat.progressTintList = ColorStateList.valueOf(Color.parseColor("#94A3B8"))
        }

        holder.b.root.setOnClickListener { onClickItem(st) }
    }
}

class SavingGoalAdapter(
    private val onClick: (SavingGoalEntity) -> Unit
) : RecyclerView.Adapter<SavingGoalAdapter.VH>() {

    private var items: List<SavingGoalEntity> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<SavingGoalEntity>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemSavingGoalBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSavingGoalBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val goal = items[position]
        val pct = goal.progressPercent()
        val stage = goal.growthStage()
        val flower = FlowerType.fromKey(goal.flowerType)

        holder.b.flowerPot.setGoalProgress(goal.flowerType, pct)
        holder.b.tvGoalName.text = goal.name
        holder.b.tvGoalPercent.text = FormatUtils.formatPercent(pct.coerceAtMost(100.0))
        holder.b.tvGoalStage.text = "${flower.displayName} • ${stage.title}"
        holder.b.tvGoalAmounts.text =
            "${FormatUtils.formatMoney(goal.currentSavedAmount, currency)} / ${FormatUtils.formatMoney(goal.targetAmount, currency)}"
        holder.b.pbGoal.progress = pct.toInt().coerceIn(0, 100)
        holder.b.root.setOnClickListener { onClick(goal) }
    }
}

class SavingTransactionAdapter : RecyclerView.Adapter<SavingTransactionAdapter.VH>() {

    private var items: List<SavingTransactionEntity> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<SavingTransactionEntity>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemSavingTransactionBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSavingTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val tx = items[position]
        val ctx = holder.itemView.context
        val isDeposit = tx.type == SavingTxType.DEPOSIT
        holder.b.tvSavingTxNote.text = tx.note.ifBlank { if (isDeposit) "Gửi tiền tiết kiệm" else "Rút tiền tiết kiệm" }
        holder.b.tvSavingTxDate.text = FormatUtils.formatDate(tx.dateMillis)
        val signed = if (isDeposit) tx.amount else -tx.amount
        holder.b.tvSavingTxAmount.text = FormatUtils.formatMoney(signed, currency, showPlusSign = isDeposit)
        holder.b.tvSavingTxAmount.setTextColor(
            ContextCompat.getColor(ctx, if (isDeposit) R.color.mm_income else R.color.mm_warning)
        )
    }
}

class AchievementAdapter : RecyclerView.Adapter<AchievementAdapter.VH>() {

    private var items: List<AchievementEntity> = emptyList()

    fun submit(list: List<AchievementEntity>) {
        items = list
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemAchievementBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemAchievementBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ach = items[position]
        holder.b.tvAchTitle.text = ach.title
        holder.b.tvAchDesc.text = ach.description
        if (ach.isUnlocked) {
            holder.b.root.alpha = 1.0f
            holder.b.badgeCircle.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#DCFCE7"))
            holder.b.ivBadge.setImageResource(R.drawable.ic_check_circle)
        } else {
            holder.b.root.alpha = 0.45f
            holder.b.badgeCircle.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
            holder.b.ivBadge.setImageResource(R.drawable.ic_trophy)
        }
    }
}

class StatCategoryAdapter : RecyclerView.Adapter<StatCategoryAdapter.VH>() {

    private var items: List<CategoryStatItem> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<CategoryStatItem>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemStatCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemStatCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val color = runCatching { Color.parseColor(item.category.colorHex) }.getOrDefault(Color.parseColor("#009B95"))
        holder.b.viewColorDot.backgroundTintList = ColorStateList.valueOf(color)
        holder.b.tvStatCatName.text = item.category.name
        holder.b.tvStatPercent.text = FormatUtils.formatPercent(item.percent)
        holder.b.tvStatAmount.text = FormatUtils.formatMoney(item.totalAmount, currency)
    }
}

class StatTableAdapter : RecyclerView.Adapter<StatTableAdapter.VH>() {

    private var items: List<PeriodStatRow> = emptyList()
    private var currency: String = "VND"

    fun submit(list: List<PeriodStatRow>, currencyCode: String) {
        items = list
        currency = currencyCode
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemStatTableRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemStatTableRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = items[position]
        holder.b.tvRowPeriod.text = row.label
        holder.b.tvRowIncome.text = FormatUtils.formatMoney(row.income, currency)
        holder.b.tvRowExpense.text = FormatUtils.formatMoney(row.expense, currency)
    }
}
