package com.nhom14.moneymate.ui.treesaves

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.SavingGoalAdapter
import com.nhom14.moneymate.data.entity.progressPercent
import com.nhom14.moneymate.databinding.FragmentTreeSavesBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class TreeSavesFragment : Fragment() {
    private var _binding: FragmentTreeSavesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var adapter: SavingGoalAdapter
    private var filterMode = "ACTIVE" // ACTIVE, DONE, ALL

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTreeSavesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = SavingGoalAdapter { goal ->
            findNavController().navigate(R.id.savingGoalDetailFragment, bundleOf("goalId" to goal.id))
        }
        binding.rvSavingGoals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSavingGoals.adapter = adapter

        binding.btnAchievements.setOnClickListener {
            findNavController().navigate(R.id.achievementsFragment)
        }
        binding.btnCreateSavingGoal.setOnClickListener {
            findNavController().navigate(R.id.createSavingGoalFragment)
        }

        binding.tabGoalsActive.setOnClickListener { setFilter("ACTIVE") }
        binding.tabGoalsDone.setOnClickListener { setFilter("DONE") }
        binding.tabGoalsAll.setOnClickListener { setFilter("ALL") }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.financialSummary.collect { summary ->
                        val cur = viewModel.currencyCode
                        binding.tvTotalSavedAmount.text = FormatUtils.formatMoney(summary.totalSaved, cur)
                        binding.tvTreeSavesSubtitle.text =
                            "Khả dụng: ${FormatUtils.formatMoney(summary.availableBalance, cur)}  •  Tổng tài sản: ${FormatUtils.formatMoney(summary.totalAssets, cur)}"
                    }
                }
                launch { viewModel.savingGoals.collect { renderGoals() } }
                launch { viewModel.settings.collect { renderGoals() } }
            }
        }
    }

    private fun setFilter(mode: String) {
        filterMode = mode
        val tabs = listOf(
            Pair(binding.tabGoalsActive, "ACTIVE"),
            Pair(binding.tabGoalsDone, "DONE"),
            Pair(binding.tabGoalsAll, "ALL")
        )
        tabs.forEach { (tv, key) ->
            val active = key == filterMode
            tv.setBackgroundResource(if (active) R.drawable.bg_pill_white else 0)
            tv.setTextColor(ContextCompat.getColor(requireContext(), if (active) R.color.mm_teal_dark else R.color.mm_text_secondary))
        }
        renderGoals()
    }

    private fun renderGoals() {
        val all = viewModel.savingGoals.value
        val filtered = when (filterMode) {
            "ACTIVE" -> all.filter { !it.isCompleted && it.progressPercent() < 100.0 }
            "DONE" -> all.filter { it.isCompleted || it.progressPercent() >= 100.0 }
            else -> all
        }
        adapter.submit(filtered, viewModel.currencyCode)
        binding.tvEmptyGoals.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
