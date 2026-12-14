package com.nhom14.moneymate.ui.category

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.nhom14.moneymate.R
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentAddEditCategoryBinding
import com.nhom14.moneymate.utils.CategoryIconHelper
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class AddEditCategoryFragment : Fragment() {
    private var _binding: FragmentAddEditCategoryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private var editingCategory: CategoryEntity? = null
    private var selectedType = TransactionType.EXPENSE
    private var selectedIconKey = "ic_cat_food"
    private var selectedColorHex = "#009B95"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddEditCategoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val catId = arguments?.getLong("categoryId", -1L) ?: -1L
        selectedType = arguments?.getString("defaultType") ?: TransactionType.EXPENSE

        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnCancelCategory.setOnClickListener { findNavController().popBackStack() }
        binding.tabTypeIncome.setOnClickListener { switchType(TransactionType.INCOME) }
        binding.tabTypeExpense.setOnClickListener { switchType(TransactionType.EXPENSE) }
        binding.btnSaveCategory.setOnClickListener { saveCategory() }

        if (catId > 0L) {
            binding.tvHeaderTitle.text = "Chỉnh sửa danh mục"
            lifecycleScope.launch {
                val cat = viewModel.repository.getCategoryById(catId)
                if (cat != null) {
                    editingCategory = cat
                    selectedType = cat.type
                    selectedIconKey = cat.iconKey
                    selectedColorHex = cat.colorHex
                    binding.etCategoryName.setText(cat.name)
                    switchType(selectedType)
                    buildPickers()
                    updatePreview()
                }
            }
        } else {
            binding.tvHeaderTitle.text = "Thêm danh mục mới"
            switchType(selectedType)
            buildPickers()
            updatePreview()
        }
    }

    private fun switchType(type: String) {
        selectedType = type
        val isIncome = type == TransactionType.INCOME
        binding.tabTypeIncome.setBackgroundResource(if (isIncome) R.drawable.bg_pill_white else 0)
        binding.tabTypeExpense.setBackgroundResource(if (!isIncome) R.drawable.bg_pill_white else 0)
        binding.tabTypeIncome.setTextColor(ContextCompat.getColor(requireContext(), if (isIncome) R.color.mm_teal_dark else R.color.mm_text_secondary))
        binding.tabTypeExpense.setTextColor(ContextCompat.getColor(requireContext(), if (!isIncome) R.color.mm_teal_dark else R.color.mm_text_secondary))
    }

    private fun buildPickers() {
        val density = resources.displayMetrics.density
        binding.gridIcons.removeAllViews()
        CategoryIconHelper.allIcons.forEach { option ->
            val container = FrameLayout(requireContext()).apply {
                val lp = GridLayout.LayoutParams().apply {
                    width = (54 * density).toInt()
                    height = (54 * density).toInt()
                    setMargins((5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt(), (5 * density).toInt())
                }
                layoutParams = lp
                val isSelected = option.key == selectedIconKey
                background = GradientDrawable().apply {
                    cornerRadius = 14 * density
                    setColor(if (isSelected) Color.parseColor(selectedColorHex) else ContextCompat.getColor(requireContext(), R.color.mm_surface))
                    setStroke((if (isSelected) 2 else 1) * density.toInt(), if (isSelected) Color.parseColor("#007974") else ContextCompat.getColor(requireContext(), R.color.mm_border))
                }
                val iv = ImageView(requireContext()).apply {
                    layoutParams = FrameLayout.LayoutParams((24 * density).toInt(), (24 * density).toInt(), Gravity.CENTER)
                    setImageResource(option.drawableRes)
                    imageTintList = ColorStateList.valueOf(if (isSelected) Color.WHITE else Color.parseColor("#334155"))
                }
                addView(iv)
                setOnClickListener {
                    selectedIconKey = option.key
                    buildPickers()
                    updatePreview()
                }
            }
            binding.gridIcons.addView(container)
        }

        binding.rowColors.removeAllViews()
        CategoryIconHelper.colorSwatches.forEach { hex ->
            val isSelected = hex.equals(selectedColorHex, ignoreCase = true)
            val swatch = View(requireContext()).apply {
                val size = (34 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins((4 * density).toInt(), 0, (4 * density).toInt(), 0)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    if (isSelected) setStroke((3 * density).toInt(), Color.parseColor("#083344"))
                }
                setOnClickListener {
                    selectedColorHex = hex
                    buildPickers()
                    updatePreview()
                }
            }
            binding.rowColors.addView(swatch)
        }
    }

    private fun updatePreview() {
        binding.previewIconBg.backgroundTintList = ColorStateList.valueOf(Color.parseColor(selectedColorHex))
        binding.ivPreviewIcon.setImageResource(CategoryIconHelper.resolveDrawable(selectedIconKey))
    }

    private fun saveCategory() {
        val name = binding.etCategoryName.text.toString().trim()
        if (name.isEmpty()) {
            binding.etCategoryName.error = "Vui lòng nhập tên danh mục"
            return
        }
        val uid = viewModel.userId.value
        val entity = (editingCategory ?: CategoryEntity(
            userId = uid,
            name = name,
            type = selectedType,
            iconKey = selectedIconKey,
            colorHex = selectedColorHex
        )).copy(
            name = name,
            type = selectedType,
            iconKey = selectedIconKey,
            colorHex = selectedColorHex
        )

        lifecycleScope.launch {
            viewModel.saveCategory(entity).onSuccess {
                Toast.makeText(requireContext(), "Đã lưu danh mục \"$name\"!", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Không thể lưu danh mục", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
