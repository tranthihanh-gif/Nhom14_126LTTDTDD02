package com.nhom14.moneymate.ui.home

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.TransactionAdapter
import com.nhom14.moneymate.data.entity.PeriodStatRow
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentHomeBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var recentAdapter: TransactionAdapter
    private var hideBalance = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvTodayDate.text = FormatUtils.formatTodayHeader()
        binding.homeSparkline.compactMode = true

        recentAdapter = TransactionAdapter { tx ->
            findNavController().navigate(
                R.id.transactionDetailFragment,
                bundleOf("transactionId" to tx.transaction.id)
            )
        }
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentTransactions.adapter = recentAdapter

        binding.btnToggleBalance.setOnClickListener {
            hideBalance = !hideBalance
            renderFinancialSummary()
        }
        binding.btnBudgetNotifications.setOnClickListener {
            findNavController().navigate(R.id.budgetNotificationFragment)
        }
        binding.btnSettings.setOnClickListener {
            findNavController().navigate(R.id.settingsFragment)
        }
        binding.tvQuickCategories.setOnClickListener {
            findNavController().navigate(R.id.categoryListFragment)
        }
        binding.cardBudgetSummary.setOnClickListener {
            findNavController().navigate(R.id.budgetFragment)
        }
        binding.cardHomeSparkline.setOnClickListener {
            findNavController().navigate(R.id.statisticsFragment)
        }
        binding.tvSeeAllTransactions.setOnClickListener {
            findNavController().navigate(R.id.transactionListFragment)
        }
        binding.btnHomeAddTransaction.setOnClickListener {
            findNavController().navigate(R.id.addTransactionFragment)
        }

        observeData()
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUser.collect { user ->
                        val shortName = user?.fullName?.trim()?.substringAfterLast(" ")?.ifEmpty { user.fullName } ?: "bạn"
                        binding.tvGreeting.text = "Xin chào, $shortName"
                    }
                }
                launch {
                    viewModel.financialSummary.collect { renderFinancialSummary() }
                }
                launch {
                    viewModel.settings.collect { renderFinancialSummary() }
                }
                launch {
                    viewModel.budgetStatuses.collect { statuses ->
                        val currency = viewModel.currencyCode
                        val (month, year) = viewModel.selectedMonthYear.value
                        binding.tvBudgetCardTitle.text = "Ngân sách Tháng $month/$year"
                        val totalStatus = statuses.firstOrNull { it.category == null }
                        if (totalStatus != null && totalStatus.limitAmount > 0.0) {
                            val pct = totalStatus.usagePercent
                            binding.tvBudgetSpentOfTotal.text =
                                "${FormatUtils.formatMoney(totalStatus.spentAmount, currency)} / ${FormatUtils.formatMoney(totalStatus.limitAmount, currency)}"
                            binding.tvBudgetPercent.text = FormatUtils.formatPercent(pct)
                            binding.pbHomeBudget.progress = pct.toInt().coerceIn(0, 100)
                            val (colorHex, hint) = when {
                                pct >= 100.0 -> Pair("#EF4444", "Cảnh báo: Đã vượt ngân sách tổng tháng!")
                                pct >= 80.0 -> Pair("#F59E0B", "Sắp chạm hạn mức ngân sách tháng.")
                                else -> Pair("#009B95", "Còn lại ${FormatUtils.formatMoney(totalStatus.remainingAmount, currency)} trong ngân sách.")
                            }
                            binding.pbHomeBudget.progressTintList = ColorStateList.valueOf(Color.parseColor(colorHex))
                            binding.tvBudgetPercent.setTextColor(Color.parseColor(colorHex))
                            binding.tvBudgetStatusHint.text = hint
                        } else {
                            binding.tvBudgetSpentOfTotal.text = "Chưa thiết lập ngân sách tổng"
                            binding.tvBudgetPercent.text = "0%"
                            binding.pbHomeBudget.progress = 0
                            binding.tvBudgetStatusHint.text = "Nhấn vào đây để đặt ngân sách tháng & theo danh mục."
                        }
                    }
                }
                launch {
                    viewModel.transactions.collect { allTxs ->
                        val currency = viewModel.currencyCode
                        val recent = allTxs.take(4)
                        recentAdapter.submit(recent, currency)
                        binding.tvEmptyRecent.visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE

                        // Build mini sparkline for current month cumulative spending
                        val (month, year) = viewModel.selectedMonthYear.value
                        val (start, end) = FormatUtils.monthRangeMillis(month, year)
                        val monthExp = allTxs.filter {
                            it.transaction.type == TransactionType.EXPENSE && it.transaction.dateMillis in start..end
                        }.sortedBy { it.transaction.dateMillis }

                        var running = 0.0
                        val rows = monthExp.groupBy { FormatUtils.formatDayMonth(it.transaction.dateMillis) }
                            .map { (day, list) ->
                                running += list.sumOf { it.transaction.amount }
                                PeriodStatRow(day, 0.0, running)
                            }
                        binding.homeSparkline.setRows(rows)
                        binding.tvSparklineTitle.text = "Nhịp chi tiêu Tháng $month"
                        binding.tvSparklineSubtitle.text = "${monthExp.size} khoản chi • Nhấn xem thống kê"
                    }
                }
            }
        }
    }

    private fun renderFinancialSummary() {
        val summary = viewModel.financialSummary.value
        val cur = viewModel.currencyCode
        if (hideBalance) {
            binding.tvAvailableBalance.text = "••••••••"
            binding.tvTotalAssetsSub.text = "Tổng tài sản: ••••••••  •  Tiết kiệm: ••••••••"
        } else {
            binding.tvAvailableBalance.text = FormatUtils.formatMoney(summary.availableBalance, cur)
            binding.tvTotalAssetsSub.text =
                "Tổng tài sản: ${FormatUtils.formatMoney(summary.totalAssets, cur)}  •  Tiết kiệm: ${FormatUtils.formatMoney(summary.totalSaved, cur)}"
        }
        binding.tvMonthIncome.text = FormatUtils.formatMoney(summary.monthIncome, cur)
        binding.tvMonthExpense.text = FormatUtils.formatMoney(summary.monthExpense, cur)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
