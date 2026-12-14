package com.nhom14.moneymate.ui.statistics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.StatCategoryAdapter
import com.nhom14.moneymate.adapter.StatTableAdapter
import com.nhom14.moneymate.data.entity.CategoryStatItem
import com.nhom14.moneymate.data.entity.PeriodStatRow
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentStatisticsBinding
import com.nhom14.moneymate.ui.custom.DonutChartView
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class StatisticsFragment : Fragment() {
    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var catAdapter: StatCategoryAdapter
    private lateinit var tableAdapter: StatTableAdapter

    private var periodMode = "MONTH" // DAY, WEEK, MONTH, YEAR
    private var showLineMode = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        catAdapter = StatCategoryAdapter()
        binding.rvStatCategories.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStatCategories.adapter = catAdapter

        tableAdapter = StatTableAdapter()
        binding.rvStatTable.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStatTable.adapter = tableAdapter

        binding.tabStatDay.setOnClickListener { setPeriodMode("DAY") }
        binding.tabStatWeek.setOnClickListener { setPeriodMode("WEEK") }
        binding.tabStatMonth.setOnClickListener { setPeriodMode("MONTH") }
        binding.tabStatYear.setOnClickListener { setPeriodMode("YEAR") }

        binding.btnStatPrev.setOnClickListener { viewModel.shiftMonth(-1) }
        binding.btnStatNext.setOnClickListener { viewModel.shiftMonth(1) }

        val toggleChart = View.OnClickListener {
            showLineMode = !showLineMode
            updateChartModeUI()
        }
        binding.btnToggleChartMode.setOnClickListener(toggleChart)
        binding.tvSwitchPieLine.setOnClickListener(toggleChart)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.transactions.collect { renderStats() } }
                launch { viewModel.selectedMonthYear.collect { renderStats() } }
                launch { viewModel.settings.collect { renderStats() } }
            }
        }
    }

    private fun setPeriodMode(mode: String) {
        periodMode = mode
        val tabs = listOf(
            Pair(binding.tabStatDay, "DAY"),
            Pair(binding.tabStatWeek, "WEEK"),
            Pair(binding.tabStatMonth, "MONTH"),
            Pair(binding.tabStatYear, "YEAR")
        )
        tabs.forEach { (tv, key) ->
            val active = key == periodMode
            tv.setBackgroundResource(if (active) R.drawable.bg_pill_white else 0)
            tv.setTextColor(ContextCompat.getColor(requireContext(), if (active) R.color.mm_teal_dark else R.color.mm_text_secondary))
        }
        renderStats()
    }

    private fun updateChartModeUI() {
        binding.sectionDonut.visibility = if (showLineMode) View.GONE else View.VISIBLE
        binding.sectionLineTable.visibility = if (showLineMode) View.VISIBLE else View.GONE
        binding.btnToggleChartMode.text = if (showLineMode) "Đường ▾" else "Tròn ▾"
        binding.tvSwitchPieLine.text = if (showLineMode) "← Xem biểu đồ tròn" else "Xem biểu đồ đường →"
    }

    private fun renderStats() {
        val cur = viewModel.currencyCode
        val (month, year) = viewModel.selectedMonthYear.value
        val (rangeStart, rangeEnd) = when (periodMode) {
            "DAY" -> FormatUtils.dayRangeMillis()
            "WEEK" -> FormatUtils.weekRangeMillis()
            "YEAR" -> FormatUtils.yearRangeMillis(year)
            else -> FormatUtils.monthRangeMillis(month, year)
        }

        binding.tvStatPeriod.text = when (periodMode) {
            "DAY" -> "Hôm nay (${FormatUtils.formatDate(System.currentTimeMillis())})"
            "WEEK" -> "Tuần này"
            "YEAR" -> "Năm $year"
            else -> FormatUtils.formatMonthYear(month, year)
        }

        val periodTxs = viewModel.transactions.value.filter { it.transaction.dateMillis in rangeStart..rangeEnd }
        val totalIncome = periodTxs.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount }
        val totalExpense = periodTxs.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount }

        binding.tvStatIncome.text = FormatUtils.formatMoney(totalIncome, cur)
        binding.tvStatExpense.text = FormatUtils.formatMoney(totalExpense, cur)

        // Category breakdown (Expenses)
        val expenseTxs = periodTxs.filter { it.transaction.type == TransactionType.EXPENSE }
        val byCat = expenseTxs.groupBy { it.category }.map { (cat, list) ->
            val sum = list.sumOf { it.transaction.amount }
            val pct = if (totalExpense > 0.0) (sum / totalExpense) * 100.0 else 0.0
            CategoryStatItem(cat, sum, pct, list.size)
        }.sortedByDescending { it.totalAmount }

        catAdapter.submit(byCat, cur)
        val slices = byCat.map { item ->
            DonutChartView.Slice(
                label = item.category.name,
                value = item.totalAmount,
                colorInt = runCatching { Color.parseColor(item.category.colorHex) }.getOrDefault(Color.parseColor("#009B95"))
            )
        }
        binding.donutChart.setData(slices, "TỔNG CHI TIÊU", FormatUtils.formatMoney(totalExpense, cur))

        val top = byCat.firstOrNull()
        if (top != null) {
            binding.cardTopSpending.visibility = View.VISIBLE
            binding.tvTopSpendingTitle.text = "Chi nhiều nhất: ${top.category.name} — ${FormatUtils.formatMoney(top.totalAmount, cur)}"
            binding.tvTopSpendingSub.text = "Chiếm ${FormatUtils.formatPercent(top.percent)} tổng chi tiêu (${top.transactionCount} giao dịch)."
        } else {
            binding.cardTopSpending.visibility = View.GONE
        }

        // Line chart & detailed table rows
        val rows: List<PeriodStatRow> = if (periodMode == "YEAR") {
            (1..12).map { m ->
                val (s, e) = FormatUtils.monthRangeMillis(m, year)
                val mTxs = periodTxs.filter { it.transaction.dateMillis in s..e }
                PeriodStatRow(
                    label = "Thg $m",
                    income = mTxs.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount },
                    expense = mTxs.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount }
                )
            }.filter { it.income > 0.0 || it.expense > 0.0 }
        } else {
            periodTxs.sortedBy { it.transaction.dateMillis }
                .groupBy {
                    val c = Calendar.getInstance().apply { timeInMillis = it.transaction.dateMillis }
                    "${c.get(Calendar.DAY_OF_MONTH)}/${c.get(Calendar.MONTH) + 1}"
                }
                .map { (dayLabel, list) ->
                    PeriodStatRow(
                        label = dayLabel,
                        income = list.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount },
                        expense = list.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount }
                    )
                }
        }

        binding.lineChart.setRows(rows)
        tableAdapter.submit(rows.reversed(), cur)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
