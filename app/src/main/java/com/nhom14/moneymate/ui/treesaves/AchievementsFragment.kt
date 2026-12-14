package com.nhom14.moneymate.ui.treesaves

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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.AchievementAdapter
import com.nhom14.moneymate.adapter.SavingGoalAdapter
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.GrowthStage
import com.nhom14.moneymate.data.entity.progressPercent
import com.nhom14.moneymate.databinding.FragmentAchievementsBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class AchievementsFragment : Fragment() {
    private var _binding: FragmentAchievementsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private lateinit var achAdapter: AchievementAdapter
    private lateinit var doneGoalsAdapter: SavingGoalAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAchievementsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnContinueSaving.setOnClickListener { findNavController().popBackStack() }

        binding.achHeroFlower.flowerType = FlowerType.ROSE
        binding.achHeroFlower.growthStage = GrowthStage.FULL_BLOOM

        achAdapter = AchievementAdapter()
        binding.rvAchievements.layoutManager = GridLayoutManager(requireContext(), 3)
        binding.rvAchievements.adapter = achAdapter

        doneGoalsAdapter = SavingGoalAdapter { goal ->
            findNavController().navigate(R.id.savingGoalDetailFragment, bundleOf("goalId" to goal.id))
        }
        binding.rvCompletedGoals.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCompletedGoals.adapter = doneGoalsAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.achievements.collect { list ->
                        achAdapter.submit(list)
                        val unlocked = list.count { it.isUnlocked }
                        binding.tvAchHeroSub.text = "Đã mở khóa $unlocked / ${list.size} huy hiệu cột mốc tiết kiệm!"
                    }
                }
                launch {
                    viewModel.savingGoals.collect { goals ->
                        val completed = goals.filter { it.isCompleted || it.progressPercent() >= 100.0 }
                        doneGoalsAdapter.submit(completed, viewModel.currencyCode)
                        binding.tvEmptyCompleted.visibility = if (completed.isEmpty()) View.VISIBLE else View.GONE
                        binding.tvAchHeroTitle.text = if (completed.isNotEmpty()) {
                            "${completed.size} mục tiêu đã nở hoa!"
                        } else {
                            "Cùng trồng bông hoa đầu tiên!"
                        }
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
