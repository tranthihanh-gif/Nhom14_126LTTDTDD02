package com.nhom14.moneymate.ui.budget

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.BudgetCategoryAdapter
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.databinding.FragmentBudgetBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class BudgetFragment : Fragment() {
    private var _binding: FragmentBudgetBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var adapter: BudgetCategoryAdapter

    private var draftTotalLimit: Double = 0.0
    private val draftCategoryLimits = mutableMapOf<Long, Double>()
    private var currentStatuses: List<CategoryBudgetStatus> = emptyList()
    private var hasLocalEdits = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBudgetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnOpenBudgetAlerts.setOnClickListener {
            findNavController().navigate(R.id.budgetNotificationFragment)
        }
        binding.btnPrevMonth.setOnClickListener {
            hasLocalEdits = false
            viewModel.shiftMonth(-1)
        }
        binding.btnNextMonth.setOnClickListener {
            hasLocalEdits = false
            viewModel.shiftMonth(1)
        }

        binding.cardTotalBudget.setOnClickListener {
            showAmountEditDialog("Ngân sách tổng tháng", draftTotalLimit) { newVal ->
                draftTotalLimit = newVal
                hasLocalEdits = true
                renderUI()
            }
        }

        adapter = BudgetCategoryAdapter { st ->
            val cat = st.category ?: return@BudgetCategoryAdapter
            val currentVal = draftCategoryLimits[cat.id] ?: st.limitAmount
            showAmountEditDialog("Ngân sách • ${cat.name}", currentVal) { newVal ->
                draftCategoryLimits[cat.id] = newVal
                hasLocalEdits = true
                renderUI()
            }
        }
        binding.rvBudgetCategories.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBudgetCategories.adapter = adapter

        binding.btnSaveBudgets.setOnClickListener {
            lifecycleScope.launch {
                viewModel.saveBudgetsForCurrentMonth(draftTotalLimit, draftCategoryLimits).onSuccess {
                    hasLocalEdits = false
                    Toast.makeText(requireContext(), "Đã lưu ngân sách tháng thành công!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Lỗi lưu ngân sách", Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.selectedMonthYear.collect { (m, y) ->
                        binding.tvBudgetMonth.text = FormatUtils.formatMonthYear(m, y)
                    }
                }
                launch {
                    viewModel.budgetStatuses.collect { statuses ->
                        currentStatuses = statuses
                        if (!hasLocalEdits) {
                            draftTotalLimit = statuses.firstOrNull { it.category == null }?.limitAmount ?: 0.0
                            draftCategoryLimits.clear()
                            statuses.filter { it.category != null }.forEach { st ->
                                draftCategoryLimits[st.category!!.id] = st.limitAmount
                            }
                        }
                        renderUI()
                    }
                }
            }
        }
    }

    private fun renderUI() {
        val cur = viewModel.currencyCode
        val totalSpent = currentStatuses.firstOrNull { it.category == null }?.spentAmount ?: 0.0
        val pct = if (draftTotalLimit > 0.0) (totalSpent / draftTotalLimit) * 100.0 else 0.0
        val remaining = draftTotalLimit - totalSpent

        binding.tvTotalBudgetAmount.text = if (draftTotalLimit > 0.0) FormatUtils.formatMoney(draftTotalLimit, cur) else "Chưa đặt hạn mức"
        binding.pbTotalBudget.progress = pct.toInt().coerceIn(0, 100)
        binding.tvTotalBudgetPercent.text = FormatUtils.formatPercent(pct)
        binding.tvTotalSpentRemaining.text =
            "Đã chi: ${FormatUtils.formatMoney(totalSpent, cur)} • Còn: ${FormatUtils.formatMoney(remaining, cur)}"

        val displayList = currentStatuses.filter { it.category != null }.map { st ->
            val catId = st.category!!.id
            st.copy(limitAmount = draftCategoryLimits[catId] ?: st.limitAmount)
        }
        val allocatedSum = displayList.sumOf { it.limitAmount }
        binding.tvAllocatedSum.text = "Tổng phân bổ: ${FormatUtils.formatMoney(allocatedSum, cur)}"
        adapter.submit(displayList, cur)
    }

    private fun showAmountEditDialog(title: String, currentAmount: Double, onConfirm: (Double) -> Unit) {
        val input = EditText(requireContext()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Nhập số tiền (0 để tắt hạn mức)"
            if (currentAmount > 0.0) setText(currentAmount.toLong().toString())
            setPadding(48, 32, 48, 32)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Áp dụng") { _, _ ->
                val value = FormatUtils.parseAmount(input.text.toString())
                onConfirm(value.coerceAtLeast(0.0))
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
