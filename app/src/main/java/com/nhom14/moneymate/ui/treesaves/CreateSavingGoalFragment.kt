package com.nhom14.moneymate.ui.treesaves

import android.app.DatePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.GrowthStage
import com.nhom14.moneymate.databinding.FragmentCreateSavingGoalBinding
import com.nhom14.moneymate.ui.custom.FlowerPotView
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class CreateSavingGoalFragment : Fragment() {
    private var _binding: FragmentCreateSavingGoalBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var selectedFlower = FlowerType.TULIP
    private var startDateMillis = System.currentTimeMillis()
    private var targetDateMillis = Calendar.getInstance().apply { add(Calendar.MONTH, 3) }.timeInMillis

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCreateSavingGoalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.tvStartDate.text = FormatUtils.formatDate(startDateMillis)
        binding.tvTargetDate.text = FormatUtils.formatDate(targetDateMillis)

        val avail = viewModel.financialSummary.value.availableBalance
        binding.tvAvailableHint.text = "Số dư khả dụng hiện tại: ${FormatUtils.formatMoney(avail, viewModel.currencyCode)}"

        binding.tvStartDate.setOnClickListener {
            pickDate(startDateMillis) { picked ->
                startDateMillis = picked
                binding.tvStartDate.text = FormatUtils.formatDate(startDateMillis)
            }
        }
        binding.tvTargetDate.setOnClickListener {
            pickDate(targetDateMillis) { picked ->
                targetDateMillis = picked
                binding.tvTargetDate.text = FormatUtils.formatDate(targetDateMillis)
            }
        }

        buildFlowerSelector()
        updateFlowerDescription()

        binding.btnCreateAndPlant.setOnClickListener {
            val name = binding.etGoalName.text.toString().trim()
            val target = FormatUtils.parseAmount(binding.etTargetAmount.text.toString())
            val initial = FormatUtils.parseAmount(binding.etInitialDeposit.text.toString())

            if (name.isEmpty()) {
                binding.etGoalName.error = "Vui lòng nhập tên mục tiêu"
                return@setOnClickListener
            }
            if (target <= 0.0) {
                binding.etTargetAmount.error = "Số tiền cần đạt phải lớn hơn 0"
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val res = viewModel.createSavingGoal(
                    name = name,
                    targetAmount = target,
                    initialDeposit = initial,
                    flowerType = selectedFlower.key,
                    startDateMillis = startDateMillis,
                    targetDateMillis = targetDateMillis
                )
                res.onSuccess {
                    Toast.makeText(requireContext(), "Đã trồng ${selectedFlower.displayName} cho mục tiêu \"$name\"!", Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Không thể tạo mục tiêu", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun buildFlowerSelector() {
        val density = resources.displayMetrics.density
        binding.rowFlowerSelector.removeAllViews()
        FlowerType.entries.forEach { flower ->
            val isSelected = flower == selectedFlower
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins((3 * density).toInt(), 0, (3 * density).toInt(), 0)
                }
                layoutParams = lp
                setPadding((4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt())
                background = GradientDrawable().apply {
                    cornerRadius = 12 * density
                    setColor(if (isSelected) Color.parseColor("#E6FDFD") else Color.WHITE)
                    setStroke((if (isSelected) 2 else 1) * density.toInt(), Color.parseColor(if (isSelected) "#009B95" else "#DCEEEF"))
                }

                val pot = FlowerPotView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams((46 * density).toInt(), (46 * density).toInt())
                    flowerType = flower
                    growthStage = GrowthStage.FULL_BLOOM
                }
                val label = TextView(requireContext()).apply {
                    text = flower.shortName
                    textSize = 10f
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setTextColor(Color.parseColor(if (isSelected) "#007974" else "#64748B"))
                    if (isSelected) setTypeface(typeface, android.graphics.Typeface.BOLD)
                }
                addView(pot)
                addView(label)
                setOnClickListener {
                    selectedFlower = flower
                    buildFlowerSelector()
                    updateFlowerDescription()
                }
            }
            binding.rowFlowerSelector.addView(card)
        }
    }

    private fun updateFlowerDescription() {
        binding.tvSelectedFlowerName.text = selectedFlower.displayName
        binding.tvSelectedFlowerDesc.text = selectedFlower.description
    }

    private fun pickDate(currentMillis: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                val chosen = Calendar.getInstance().apply { set(year, month, day, 12, 0, 0) }.timeInMillis
                onPicked(chosen)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
