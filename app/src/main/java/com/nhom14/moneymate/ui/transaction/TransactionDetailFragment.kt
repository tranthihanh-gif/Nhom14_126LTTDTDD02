package com.nhom14.moneymate.ui.transaction

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentTransactionDetailBinding
import com.nhom14.moneymate.utils.CategoryIconHelper
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class TransactionDetailFragment : Fragment() {
    private var _binding: FragmentTransactionDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private var txId: Long = -1L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTransactionDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        txId = arguments?.getLong("transactionId", -1L) ?: -1L
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        binding.btnEditTx.setOnClickListener {
            findNavController().navigate(R.id.editTransactionFragment, bundleOf("transactionId" to txId))
        }

        binding.btnDeleteTx.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Xóa giao dịch này?")
                .setMessage("Thao tác xóa sẽ hoàn lại số tiền giao dịch vào số dư hiện tại và cập nhật lại ngân sách tháng.")
                .setPositiveButton("Xác nhận xóa") { _, _ ->
                    lifecycleScope.launch {
                        viewModel.deleteTransaction(txId)
                        Toast.makeText(requireContext(), "Đã xóa giao dịch!", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        if (txId > 0L) {
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    viewModel.observeTransaction(txId).collect { item ->
                        if (item == null) return@collect
                        val cur = viewModel.currencyCode
                        val isIncome = item.transaction.type == TransactionType.INCOME
                        val color = runCatching { Color.parseColor(item.category.colorHex) }.getOrDefault(Color.parseColor("#009B95"))

                        binding.detailIconBg.backgroundTintList = ColorStateList.valueOf(color)
                        binding.ivDetailCatIcon.setImageResource(CategoryIconHelper.resolveDrawable(item.category.iconKey))
                        binding.tvDetailCategory.text = item.category.name
                        binding.tvDetailCategoryRow.text = item.category.name

                        val signed = if (isIncome) item.transaction.amount else -item.transaction.amount
                        binding.tvDetailAmount.text = FormatUtils.formatMoney(signed, cur, showPlusSign = isIncome)
                        binding.tvDetailAmount.setTextColor(
                            ContextCompat.getColor(requireContext(), if (isIncome) R.color.mm_income else R.color.mm_expense)
                        )
                        val dateStr = FormatUtils.formatDate(item.transaction.dateMillis)
                        binding.tvDetailDateTop.text = "Ngày giao dịch: $dateStr"
                        binding.tvDetailDateRow.text = dateStr
                        binding.tvDetailType.text = if (isIncome) "Khoản thu" else "Khoản chi"
                        binding.tvDetailNote.text = item.transaction.note.ifBlank { "Không có ghi chú" }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
