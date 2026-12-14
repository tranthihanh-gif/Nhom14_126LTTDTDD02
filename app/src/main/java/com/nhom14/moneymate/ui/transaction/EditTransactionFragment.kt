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
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentAddTransactionBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class EditTransactionFragment : Fragment() {
    private var _binding: FragmentAddTransactionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var existingTx: TransactionEntity? = null
    private var selectedType = TransactionType.EXPENSE
    private var selectedCategory: CategoryEntity? = null
    private var selectedDateMillis = System.currentTimeMillis()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val txId = arguments?.getLong("transactionId", -1L) ?: -1L
        binding.tvScreenTitle.text = "Sửa giao dịch"
        binding.btnSaveTransaction.text = "✓  Lưu thay đổi"
        binding.btnCancelTransaction.visibility = View.GONE
        binding.btnDeleteTransaction.visibility = View.VISIBLE

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.tvManageCategories.setOnClickListener { findNavController().navigate(R.id.categoryListFragment) }
        binding.tabIncome.setOnClickListener { switchType(TransactionType.INCOME) }
        binding.tabExpense.setOnClickListener { switchType(TransactionType.EXPENSE) }
        binding.boxSelectCategory.setOnClickListener { showCategoryPicker() }
        binding.boxSelectDate.setOnClickListener { showDatePicker() }
        binding.btnSaveTransaction.setOnClickListener { saveChanges() }
        binding.btnDeleteTransaction.setOnClickListener { confirmDelete(txId) }

        lifecycleScope.launch {
            val loaded = viewModel.repository.getTransactionById(txId)
            if (loaded != null) {
                existingTx = loaded.transaction
                selectedType = loaded.transaction.type
                selectedCategory = loaded.category
                selectedDateMillis = loaded.transaction.dateMillis
                binding.etAmount.setText(loaded.transaction.amount.toLong().toString())
                binding.etNote.setText(loaded.transaction.note)
                binding.tvSelectedDate.text = FormatUtils.formatDate(selectedDateMillis)
                switchType(selectedType)
                binding.tvSelectedCategory.text = loaded.category.name
            }
        }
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
        if (selectedCategory?.type != type) {
            selectedCategory = viewModel.categories.value.firstOrNull { it.type == type }
            binding.tvSelectedCategory.text = selectedCategory?.name ?: "Chọn danh mục"
        }
    }

    private fun showCategoryPicker() {
        val filtered = viewModel.categories.value.filter { it.type == selectedType }
        if (filtered.isEmpty()) return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Chọn danh mục")
            .setItems(filtered.map { it.name }.toTypedArray()) { _, which ->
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
                selectedDateMillis = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }.timeInMillis
                binding.tvSelectedDate.text = FormatUtils.formatDate(selectedDateMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveChanges() {
        val tx = existingTx ?: return
        val amount = FormatUtils.parseAmount(binding.etAmount.text.toString())
        val cat = selectedCategory
        if (amount <= 0.0) {
            binding.etAmount.error = "Số tiền phải lớn hơn 0"
            return
        }
        if (cat == null) {
            Toast.makeText(requireContext(), "Vui lòng chọn danh mục.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val updated = tx.copy(
                categoryId = cat.id,
                type = selectedType,
                amount = amount,
                dateMillis = selectedDateMillis,
                note = binding.etNote.text.toString().trim()
            )
            viewModel.updateTransaction(updated).onSuccess {
                Toast.makeText(requireContext(), "Đã cập nhật giao dịch!", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Cập nhật thất bại", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(txId: Long) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Xóa giao dịch này?")
            .setMessage("Giao dịch sẽ bị xóa vĩnh viễn và số dư sẽ được tính lại tự động.")
            .setPositiveButton("Xác nhận xóa") { _, _ ->
                lifecycleScope.launch {
                    viewModel.deleteTransaction(txId)
                    Toast.makeText(requireContext(), "Đã xóa giao dịch!", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack(R.id.transactionListFragment, false)
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
