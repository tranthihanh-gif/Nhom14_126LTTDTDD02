package com.nhom14.moneymate.ui.transaction

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentAddTransactionBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class AddTransactionFragment : Fragment() {
    private var _binding: FragmentAddTransactionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var selectedType = TransactionType.EXPENSE
    private var selectedCategory: CategoryEntity? = null
    private var selectedDateMillis = System.currentTimeMillis()
    private var currentCategories: List<CategoryEntity> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnCancelTransaction.setOnClickListener { findNavController().popBackStack() }
        binding.tvManageCategories.setOnClickListener {
            findNavController().navigate(R.id.categoryListFragment)
        }

        binding.tvSelectedDate.text = FormatUtils.formatDate(selectedDateMillis)
        binding.tabIncome.setOnClickListener { switchType(TransactionType.INCOME) }
        binding.tabExpense.setOnClickListener { switchType(TransactionType.EXPENSE) }
        binding.boxSelectCategory.setOnClickListener { showCategoryPicker() }
        binding.boxSelectDate.setOnClickListener { showDatePicker() }
        binding.btnSaveTransaction.setOnClickListener { saveTransaction() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.categories.collect { cats ->
                    currentCategories = cats
                    syncDefaultCategory()
                }
            }
        }
        switchType(TransactionType.EXPENSE)
    }

    private fun switchType(type: String) {
        selectedType = type
        val isIncome = type == TransactionType.INCOME
        binding.tabIncome.setBackgroundResource(if (isIncome) R.drawable.bg_pill_white else 0)
        binding.tabExpense.setBackgroundResource(if (!isIncome) R.drawable.bg_pill_white else 0)
        binding.tabIncome.setTextColor(ContextCompat.getColor(requireContext(), if (isIncome) R.color.mm_income else R.color.mm_text_secondary))
        binding.tabExpense.setTextColor(ContextCompat.getColor(requireContext(), if (!isIncome) R.color.mm_expense else R.color.mm_text_secondary))
        binding.tvAmountHeader.text = if (isIncome) "SỐ TIỀN THU" else "SỐ TIỀN CHI"
        binding.etAmount.setTextColor(ContextCompat.getColor(requireContext(), if (isIncome) R.color.mm_income else R.color.mm_expense))
        syncDefaultCategory()
    }

    private fun syncDefaultCategory() {
        val filtered = currentCategories.filter { it.type == selectedType }
        if (selectedCategory == null || selectedCategory?.type != selectedType) {
            selectedCategory = filtered.firstOrNull()
        }
        binding.tvSelectedCategory.text = selectedCategory?.name ?: "Chưa có danh mục"
    }

    private fun showCategoryPicker() {
        val filtered = currentCategories.filter { it.type == selectedType }
        if (filtered.isEmpty()) {
            Toast.makeText(requireContext(), "Chưa có danh mục phù hợp. Vui lòng thêm danh mục trước.", Toast.LENGTH_SHORT).show()
            return
        }
        val names = filtered.map { it.name }.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Chọn danh mục")
            .setItems(names) { _, which ->
                selectedCategory = filtered[which]
                binding.tvSelectedCategory.text = selectedCategory?.name
            }
            .show()
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 12, 0, 0)
                }
                selectedDateMillis = picked.timeInMillis
                binding.tvSelectedDate.text = FormatUtils.formatDate(selectedDateMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveTransaction() {
        val amount = FormatUtils.parseAmount(binding.etAmount.text.toString())
        val cat = selectedCategory
        val note = binding.etNote.text.toString().trim()

        if (amount <= 0.0) {
            binding.etAmount.error = "Vui lòng nhập số tiền lớn hơn 0"
            return
        }
        if (cat == null) {
            Toast.makeText(requireContext(), "Vui lòng chọn danh mục.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val res = viewModel.addTransaction(cat.id, selectedType, amount, selectedDateMillis, note)
            res.onSuccess { (_, budgetWarning) ->
                if (budgetWarning != null) {
                    showPetBudgetAlert(budgetWarning)
                } else {
                    Toast.makeText(requireContext(), "Đã lưu giao dịch thành công!", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Không thể lưu giao dịch", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showPetBudgetAlert(warning: CategoryBudgetStatus) {
        val pctStr = FormatUtils.formatPercent(warning.usagePercent)
        val cur = viewModel.currencyCode
        val title = if (warning.usagePercent >= 100.0) "Miu nhắc bạn • Vượt ngân sách!" else "Miu nhắc bạn • Sắp chạm hạn mức!"
        val msg = "Danh mục ${warning.displayName} đã sử dụng $pctStr ngân sách tháng.\n" +
            "Đã chi: ${FormatUtils.formatMoney(warning.spentAmount, cur)} / ${FormatUtils.formatMoney(warning.limitAmount, cur)}"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton("Xem bạn đồng hành PET") { _, _ ->
                viewModel.setFocusedPetCategory(warning.category?.id)
                findNavController().popBackStack()
                findNavController().navigate(R.id.petStatusFragment)
            }
            .setNegativeButton("Đã hiểu") { _, _ ->
                findNavController().popBackStack()
            }
            .setCancelable(false)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
