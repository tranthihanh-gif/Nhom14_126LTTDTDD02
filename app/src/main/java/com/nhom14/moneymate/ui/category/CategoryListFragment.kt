package com.nhom14.moneymate.ui.category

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
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.CategoryAdapter
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentCategoryListBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class CategoryListFragment : Fragment() {
    private var _binding: FragmentCategoryListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var adapter: CategoryAdapter
    private var selectedType = TransactionType.EXPENSE

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCategoryListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        val openAdd = View.OnClickListener {
            findNavController().navigate(R.id.addEditCategoryFragment, bundleOf("defaultType" to selectedType))
        }
        binding.btnAddCatHeader.setOnClickListener(openAdd)
        binding.btnAddCategoryBottom.setOnClickListener(openAdd)

        adapter = CategoryAdapter(
            onEdit = { cat ->
                findNavController().navigate(R.id.addEditCategoryFragment, bundleOf("categoryId" to cat.id))
            },
            onDelete = { cat -> confirmDeleteCategory(cat) }
        )
        binding.rvCategories.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvCategories.adapter = adapter

        binding.tabCatExpense.setOnClickListener { switchTab(TransactionType.EXPENSE) }
        binding.tabCatIncome.setOnClickListener { switchTab(TransactionType.INCOME) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.categories.collect { renderList() }
            }
        }
    }

    private fun switchTab(type: String) {
        selectedType = type
        val isExp = type == TransactionType.EXPENSE
        binding.tabCatExpense.setBackgroundResource(if (isExp) R.drawable.bg_pill_white else 0)
        binding.tabCatIncome.setBackgroundResource(if (!isExp) R.drawable.bg_pill_white else 0)
        binding.tabCatExpense.setTextColor(ContextCompat.getColor(requireContext(), if (isExp) R.color.mm_teal_dark else R.color.mm_text_secondary))
        binding.tabCatIncome.setTextColor(ContextCompat.getColor(requireContext(), if (!isExp) R.color.mm_teal_dark else R.color.mm_text_secondary))
        renderList()
    }

    private fun renderList() {
        val list = viewModel.categories.value.filter { it.type == selectedType }
        adapter.submit(list)
    }

    private fun confirmDeleteCategory(category: CategoryEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Xóa danh mục ${category.name}?")
            .setMessage("Bạn có chắc chắn muốn xóa danh mục này không? Các danh mục đang có giao dịch sẽ được bảo vệ không thể xóa.")
            .setPositiveButton("Xác nhận xóa") { _, _ ->
                lifecycleScope.launch {
                    viewModel.deleteCategory(category).onSuccess {
                        Toast.makeText(requireContext(), "Đã xóa danh mục ${category.name}", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Không thể xóa danh mục")
                            .setMessage(err.message ?: "Danh mục đang được sử dụng.")
                            .setPositiveButton("Đã hiểu", null)
                            .show()
                    }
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
