package com.nhom14.moneymate.ui.budget

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.databinding.FragmentBudgetNotificationBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class BudgetNotificationFragment : Fragment() {
    private var _binding: FragmentBudgetNotificationBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBudgetNotificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnGotIt.setOnClickListener { findNavController().popBackStack() }
        binding.btnGoBudget.setOnClickListener { findNavController().navigate(R.id.budgetFragment) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.budgetStatuses.collect { statuses ->
                    renderAlerts(statuses)
                }
            }
        }
    }

    private fun renderAlerts(statuses: List<CategoryBudgetStatus>) {
        val cur = viewModel.currencyCode
        val (m, y) = viewModel.selectedMonthYear.value
        val active = statuses.filter { it.limitAmount > 0.0 }
        val alerts = active.filter { it.usagePercent >= 80.0 }.sortedByDescending { it.usagePercent }

        binding.tvNotifIntro.text = "Tháng $m/$y • ${alerts.size} cảnh báo ngân sách cần chú ý."
        binding.containerAlerts.removeAllViews()

        val density = resources.displayMetrics.density
        if (alerts.isEmpty()) {
            val okCard = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding((16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt(), (16 * density).toInt())
                background = GradientDrawable().apply {
                    cornerRadius = 16 * density
                    setColor(Color.parseColor("#DCFCE7"))
                }
                addView(TextView(requireContext()).apply {
                    text = "Tuyệt vời! Chưa có danh mục nào chạm ngưỡng cảnh báo 80%."
                    setTextColor(Color.parseColor("#166534"))
                    textSize = 14f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                })
                addView(TextView(requireContext()).apply {
                    text = if (active.isEmpty()) "Bạn chưa thiết lập hạn mức ngân sách cho tháng này."
                    else "Tất cả các danh mục đang nằm trong vùng an toàn. Miu rất vui!"
                    setTextColor(Color.parseColor("#15803D"))
                    textSize = 12f
                    setPadding(0, (6 * density).toInt(), 0, 0)
                })
            }
            binding.containerAlerts.addView(okCard)
        } else {
            alerts.forEach { st ->
                val isOver = st.usagePercent >= 100.0
                val bgHex = if (isOver) "#FFE4E6" else "#FEF3C7"
                val accentHex = if (isOver) "#DC2626" else "#D97706"
                val title = if (isOver) "${st.displayName} vượt ngân sách" else "${st.displayName} sắp chạm hạn mức"
                val sub = "Đã sử dụng ${FormatUtils.formatPercent(st.usagePercent)} ngân sách"
                val footer = if (isOver) {
                    "Vượt ${FormatUtils.formatMoney(-st.remainingAmount, cur)} so với hạn mức ${FormatUtils.formatMoney(st.limitAmount, cur)}"
                } else {
                    "Còn lại ${FormatUtils.formatMoney(st.remainingAmount, cur)} trên tổng ${FormatUtils.formatMoney(st.limitAmount, cur)}"
                }

                val card = LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.VERTICAL
                    val lp = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = (12 * density).toInt() }
                    layoutParams = lp
                    setPadding((16 * density).toInt(), (14 * density).toInt(), (16 * density).toInt(), (14 * density).toInt())
                    background = GradientDrawable().apply {
                        cornerRadius = 16 * density
                        setColor(Color.parseColor(bgHex))
                    }

                    addView(TextView(requireContext()).apply {
                        text = title
                        setTextColor(Color.parseColor("#0F172A"))
                        textSize = 15f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                    addView(TextView(requireContext()).apply {
                        text = sub
                        setTextColor(Color.parseColor(accentHex))
                        textSize = 12f
                        setPadding(0, (2 * density).toInt(), 0, (8 * density).toInt())
                    })
                    addView(ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
                        max = 100
                        progress = st.usagePercent.toInt().coerceIn(0, 100)
                        progressTintList = ColorStateList.valueOf(Color.parseColor(accentHex))
                    })
                    addView(TextView(requireContext()).apply {
                        text = "Đã chi: ${FormatUtils.formatMoney(st.spentAmount, cur)}  |  Hạn mức: ${FormatUtils.formatMoney(st.limitAmount, cur)}"
                        setTextColor(Color.parseColor("#334155"))
                        textSize = 12f
                        setPadding(0, (8 * density).toInt(), 0, (4 * density).toInt())
                    })
                    addView(TextView(requireContext()).apply {
                        text = footer
                        setTextColor(Color.parseColor(accentHex))
                        textSize = 12f
                        setTypeface(typeface, android.graphics.Typeface.BOLD)
                    })
                }
                binding.containerAlerts.addView(card)
            }
        }

        val totalStatus = statuses.firstOrNull { it.category == null }
        binding.tvSummaryFooter.text = if (totalStatus != null && totalStatus.limitAmount > 0.0) {
            "Tổng ngân sách tháng: ${FormatUtils.formatPercent(totalStatus.usagePercent)} " +
                "(${FormatUtils.formatMoney(totalStatus.spentAmount, cur)} / ${FormatUtils.formatMoney(totalStatus.limitAmount, cur)})."
        } else {
            "Hãy thiết lập ngân sách tổng và danh mục để theo dõi sát hơn."
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
