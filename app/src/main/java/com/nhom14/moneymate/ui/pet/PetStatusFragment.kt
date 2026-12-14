package com.nhom14.moneymate.ui.pet

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.BudgetCategoryAdapter
import com.nhom14.moneymate.data.entity.PetMood
import com.nhom14.moneymate.databinding.FragmentPetStatusBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class PetStatusFragment : Fragment() {
    private var _binding: FragmentPetStatusBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var catAdapter: BudgetCategoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPetStatusBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener {
            viewModel.setFocusedPetCategory(null)
            findNavController().popBackStack()
        }
        binding.btnResetPetFocus.setOnClickListener {
            viewModel.setFocusedPetCategory(null)
        }
        binding.btnPetToBudget.setOnClickListener {
            findNavController().navigate(R.id.budgetFragment)
        }
        binding.btnPetToAlerts.setOnClickListener {
            findNavController().navigate(R.id.budgetNotificationFragment)
        }

        catAdapter = BudgetCategoryAdapter { st ->
            val catId = st.category?.id
            if (catId != null && st.limitAmount > 0.0) {
                viewModel.setFocusedPetCategory(catId)
            } else {
                findNavController().navigate(R.id.budgetFragment)
            }
        }
        binding.rvPetCategories.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPetCategories.adapter = catAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.petState.collect { state ->
                    binding.petHeroView.mood = state.mood
                    binding.tvPetNameLevel.text = "Miu • Cấp độ ${state.level}"
                    binding.tvPetHeadline.text = state.headline
                    binding.tvPetHeadline.setTextColor(Color.parseColor(state.mood.colorHex))
                    binding.tvPetMessage.text = state.message

                    val focused = viewModel.focusedPetCategoryId.value != null
                    binding.btnResetPetFocus.visibility = if (focused) View.VISIBLE else View.GONE
                    binding.tvPetFocusTitle.text = if (focused && state.focusedCategoryName != null) {
                        "Đang xem danh mục: ${state.focusedCategoryName}"
                    } else if (state.focusedCategoryName != null) {
                        "Danh mục cần chú ý nhất: ${state.focusedCategoryName}"
                    } else {
                        "Mức sử dụng ngân sách"
                    }

                    binding.tvPetMaxPct.text = FormatUtils.formatPercent(state.maxUsagePercent)
                    binding.tvPetMaxPct.setTextColor(Color.parseColor(state.mood.colorHex))
                    binding.pbPetBudgetUsage.progress = state.maxUsagePercent.toInt().coerceIn(0, 100)
                    binding.pbPetBudgetUsage.progressTintList = ColorStateList.valueOf(Color.parseColor(state.mood.colorHex))

                    highlightMoodCard(state.mood)
                    catAdapter.submit(state.categoryStatuses, viewModel.currencyCode)
                }
            }
        }
    }

    private fun highlightMoodCard(activeMood: PetMood) {
        val density = resources.displayMetrics.density
        fun styleCard(view: View, isSelected: Boolean, bgHex: String, strokeHex: String) {
            view.background = GradientDrawable().apply {
                cornerRadius = 14 * density
                setColor(Color.parseColor(bgHex))
                setStroke((if (isSelected) 2.5f else 1f).times(density).toInt(), Color.parseColor(if (isSelected) strokeHex else "#DCEEEF"))
            }
        }
        styleCard(binding.cardMoodHappy, activeMood == PetMood.HAPPY, "#DCFCE7", "#16A34A")
        styleCard(binding.cardMoodWorried, activeMood == PetMood.WORRIED, "#FEF3C7", "#D97706")
        styleCard(binding.cardMoodAngry, activeMood == PetMood.ANGRY, "#FFE4E6", "#DC2626")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
