package com.nhom14.moneymate.ui.treesaves

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.SavingTransactionAdapter
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTxType
import com.nhom14.moneymate.data.entity.growthStage
import com.nhom14.moneymate.data.entity.progressPercent
import com.nhom14.moneymate.data.entity.remainingAmount
import com.nhom14.moneymate.databinding.FragmentSavingGoalDetailBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class SavingGoalDetailFragment : Fragment() {
    private var _binding: FragmentSavingGoalDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var historyAdapter: SavingTransactionAdapter

    private var goalId: Long = -1L
    private var currentGoal: SavingGoalEntity? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSavingGoalDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        goalId = arguments?.getLong("goalId", -1L) ?: -1L
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        historyAdapter = SavingTransactionAdapter()
        binding.rvSavingHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSavingHistory.adapter = historyAdapter

        binding.btnDepositSaving.setOnClickListener {
            findNavController().navigate(
                R.id.savingTransactionFragment,
                bundleOf("goalId" to goalId, "txType" to SavingTxType.DEPOSIT)
            )
        }
        binding.btnWithdrawSaving.setOnClickListener {
            findNavController().navigate(
                R.id.savingTransactionFragment,
                bundleOf("goalId" to goalId, "txType" to SavingTxType.WITHDRAW)
            )
        }
        binding.btnEditGoal.setOnClickListener { showEditGoalDialog() }
        binding.btnDeleteGoal.setOnClickListener { confirmDeleteGoal() }

        if (goalId > 0L) {
            viewLifecycleOwner.lifecycleScope.launch {
                viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    launch {
                        viewModel.observeSavingGoal(goalId).collect { goal ->
                            if (goal == null) return@collect
                            currentGoal = goal
                            val cur = viewModel.currencyCode
                            val pct = goal.progressPercent()
                            val stage = goal.growthStage()
                            val flower = FlowerType.fromKey(goal.flowerType)

                            binding.detailFlowerPot.setGoalProgress(goal.flowerType, pct)
                            binding.tvStageBadge.text = "${flower.displayName} • ${stage.title} (${FormatUtils.formatPercent(pct.coerceAtMost(100.0))})"
                            binding.tvDetailGoalName.text = goal.name
                            binding.tvGoalSaved.text = FormatUtils.formatMoney(goal.currentSavedAmount, cur)
                            binding.tvGoalTarget.text = FormatUtils.formatMoney(goal.targetAmount, cur)
                            binding.pbDetailGoal.progress = pct.toInt().coerceIn(0, 100)
                            binding.tvGoalRemaining.text = FormatUtils.formatMoney(goal.remainingAmount(), cur)
                            binding.tvGoalDeadline.text = FormatUtils.formatDate(goal.targetDateMillis)
                        }
                    }
                    launch {
                        viewModel.observeSavingTransactions(goalId).collect { list ->
                            historyAdapter.submit(list, viewModel.currencyCode)
                            binding.tvEmptySavingHistory.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                        }
                    }
                }
            }
        }
    }

    private fun showEditGoalDialog() {
        val goal = currentGoal ?: return
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val etName = EditText(requireContext()).apply {
            hint = "Tên mục tiêu"
            setText(goal.name)
        }
        val etTarget = EditText(requireContext()).apply {
            hint = "Số tiền mục tiêu"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(goal.targetAmount.toLong().toString())
        }
        container.addView(etName)
        container.addView(etTarget)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Chỉnh sửa mục tiêu")
            .setView(container)
            .setPositiveButton("Lưu thay đổi") { _, _ ->
                val newName = etName.text.toString().trim()
                val newTarget = FormatUtils.parseAmount(etTarget.text.toString())
                lifecycleScope.launch {
                    viewModel.updateSavingGoal(goal.id, newName, newTarget, goal.targetDateMillis).onSuccess {
                        Toast.makeText(requireContext(), "Đã cập nhật mục tiêu!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(requireContext(), err.message ?: "Cập nhật thất bại", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun confirmDeleteGoal() {
        val goal = currentGoal ?: return
        val cur = viewModel.currencyCode
        val msg = if (goal.currentSavedAmount > 0.0) {
            "Xóa mục tiêu \"${goal.name}\"? Số tiền ${FormatUtils.formatMoney(goal.currentSavedAmount, cur)} đang tiết kiệm sẽ được hoàn trả về số dư khả dụng của bạn."
        } else {
            "Bạn có chắc chắn muốn xóa mục tiêu \"${goal.name}\" không?"
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Xóa mục tiêu tiết kiệm?")
            .setMessage(msg)
            .setPositiveButton("Xác nhận xóa") { _, _ ->
                lifecycleScope.launch {
                    viewModel.deleteSavingGoal(goal.id)
                    Toast.makeText(requireContext(), "Đã xóa mục tiêu tiết kiệm", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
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
