package com.nhom14.moneymate.ui.treesaves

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
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTxType
import com.nhom14.moneymate.databinding.FragmentSavingTransactionBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class SavingTransactionFragment : Fragment() {
    private var _binding: FragmentSavingTransactionBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var goalId: Long = -1L
    private var txType: String = SavingTxType.DEPOSIT
    private var dateMillis: Long = System.currentTimeMillis()
    private var currentGoal: SavingGoalEntity? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSavingTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        goalId = arguments?.getLong("goalId", -1L) ?: -1L
        txType = arguments?.getString("txType") ?: SavingTxType.DEPOSIT

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.tvSavingDate.text = FormatUtils.formatDate(dateMillis)
        binding.tvSavingDate.setOnClickListener { showDatePicker() }

        binding.tabDeposit.setOnClickListener { switchType(SavingTxType.DEPOSIT) }
        binding.tabWithdraw.setOnClickListener { switchType(SavingTxType.WITHDRAW) }

        binding.chip100k.setOnClickListener { binding.etSavingAmount.setText("100000") }
        binding.chip200k.setOnClickListener { binding.etSavingAmount.setText("200000") }
        binding.chip500k.setOnClickListener { binding.etSavingAmount.setText("500000") }
        binding.chip1m.setOnClickListener { binding.etSavingAmount.setText("1000000") }

        binding.btnSubmitSavingTx.setOnClickListener { validateAndConfirm() }
        switchType(txType)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.observeSavingGoal(goalId).collect { goal ->
                        currentGoal = goal
                        renderHeader()
                    }
                }
                launch {
                    viewModel.financialSummary.collect { renderHeader() }
                }
            }
        }
    }

    private fun switchType(type: String) {
        txType = type
        val isDep = type == SavingTxType.DEPOSIT
        binding.tabDeposit.setBackgroundResource(if (isDep) R.drawable.bg_pill_white else 0)
        binding.tabWithdraw.setBackgroundResource(if (!isDep) R.drawable.bg_pill_white else 0)
        binding.tabDeposit.setTextColor(ContextCompat.getColor(requireContext(), if (isDep) R.color.mm_teal_dark else R.color.mm_text_secondary))
        binding.tabWithdraw.setTextColor(ContextCompat.getColor(requireContext(), if (!isDep) R.color.mm_warning else R.color.mm_text_secondary))
        binding.tvSavingAmountLabel.text = if (isDep) "Số tiền gửi vào mục tiêu" else "Số tiền rút về ví khả dụng"
        binding.tvFinancialRuleBanner.text = if (isDep) {
            "Chuyển khoản nội bộ: Tiền gửi tiết kiệm được trừ từ số dư khả dụng và cộng vào mục tiêu, KHÔNG tính vào chi tiêu."
        } else {
            "Chuyển khoản nội bộ: Tiền rút tiết kiệm được hoàn về số dư khả dụng, KHÔNG tính vào thu nhập. Tiến độ cây/hoa sẽ tự động tính lại."
        }
        binding.btnSubmitSavingTx.text = if (isDep) "Xác nhận gửi tiết kiệm" else "Xác nhận rút tiền"
    }

    private fun renderHeader() {
        val goal = currentGoal ?: return
        val cur = viewModel.currencyCode
        val avail = viewModel.financialSummary.value.availableBalance
        binding.tvSavingTxGoalName.text = goal.name
        binding.tvSavingTxCurrentSaved.text =
            "Đã tiết kiệm: ${FormatUtils.formatMoney(goal.currentSavedAmount, cur)} / ${FormatUtils.formatMoney(goal.targetAmount, cur)}"
        binding.tvSavingTxAvailBalance.text = "Số dư khả dụng: ${FormatUtils.formatMoney(avail, cur)}"
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                dateMillis = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }.timeInMillis
                binding.tvSavingDate.text = FormatUtils.formatDate(dateMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun validateAndConfirm() {
        val goal = currentGoal ?: return
        val cur = viewModel.currencyCode
        val amount = FormatUtils.parseAmount(binding.etSavingAmount.text.toString())
        val note = binding.etSavingNote.text.toString().trim()

        if (amount <= 0.0) {
            binding.etSavingAmount.error = "Vui lòng nhập số tiền lớn hơn 0"
            return
        }
        val avail = viewModel.financialSummary.value.availableBalance
        if (txType == SavingTxType.DEPOSIT && amount > avail) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Thông báo từ Money Mate")
                .setMessage("Không đủ số dư khả dụng (${FormatUtils.formatMoney(avail, cur)}) để gửi ${FormatUtils.formatMoney(amount, cur)}.")
                .setPositiveButton("Tôi đã hiểu", null)
                .show()
            return
        }
        if (txType == SavingTxType.WITHDRAW && amount > goal.currentSavedAmount) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Thông báo từ Money Mate")
                .setMessage("Số tiền rút (${FormatUtils.formatMoney(amount, cur)}) vượt quá số tiền đã tiết kiệm (${FormatUtils.formatMoney(goal.currentSavedAmount, cur)}).")
                .setPositiveButton("Tôi đã hiểu", null)
                .show()
            return
        }

        val confirmTitle = if (txType == SavingTxType.DEPOSIT) "Xác nhận chuyển tiền" else "Xác nhận rút tiền"
        val confirmMsg = if (txType == SavingTxType.DEPOSIT) {
            "Chuyển ${FormatUtils.formatMoney(amount, cur)} từ số dư khả dụng vào mục tiêu \"${goal.name}\"?"
        } else {
            "Rút ${FormatUtils.formatMoney(amount, cur)} từ mục tiêu \"${goal.name}\" về số dư khả dụng?"
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(confirmTitle)
            .setMessage(confirmMsg)
            .setPositiveButton("Xác nhận") { _, _ -> executeTransfer(amount, note) }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun executeTransfer(amount: Double, note: String) {
        lifecycleScope.launch {
            if (txType == SavingTxType.DEPOSIT) {
                viewModel.depositToGoal(goalId, amount, dateMillis, note).onSuccess { justCompleted ->
                    if (justCompleted) {
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Chúc mừng! Hoa đã nở rộ 100%!")
                            .setMessage("Bạn vừa hoàn thành 100% mục tiêu tiết kiệm \"${currentGoal?.name}\"! Hãy ghé xem Thành tựu của bạn nhé.")
                            .setPositiveButton("Xem thành tựu") { _, _ ->
                                findNavController().popBackStack()
                                findNavController().navigate(R.id.achievementsFragment)
                            }
                            .setNegativeButton("Quay lại vườn") { _, _ ->
                                findNavController().popBackStack()
                            }
                            .setCancelable(false)
                            .show()
                    } else {
                        Toast.makeText(requireContext(), "Đã gửi tiền tiết kiệm thành công!", Toast.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Giao dịch thất bại", Toast.LENGTH_LONG).show()
                }
            } else {
                viewModel.withdrawFromGoal(goalId, amount, dateMillis, note).onSuccess {
                    Toast.makeText(requireContext(), "Đã rút tiền về số dư khả dụng!", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Giao dịch thất bại", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
