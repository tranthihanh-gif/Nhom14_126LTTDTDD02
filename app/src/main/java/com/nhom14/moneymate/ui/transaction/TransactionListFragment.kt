package com.nhom14.moneymate.ui.transaction

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.adapter.TransactionAdapter
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.databinding.FragmentTransactionListBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class TransactionListFragment : Fragment() {
    private var _binding: FragmentTransactionListBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var adapter: TransactionAdapter

    private var searchQuery = ""
    private var typeFilter: String? = null // null = all, INCOME, EXPENSE
    private var timeFilter: String = "MONTH" // DAY, WEEK, MONTH
    private var selectedCategoryId: Long? = null
    private var selectedCategoryLabel: String = "Danh mục ▾"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTransactionListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        adapter = TransactionAdapter { tx ->
            findNavController().navigate(
                R.id.transactionDetailFragment,
                bundleOf("transactionId" to tx.transaction.id)
            )
        }
        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransactions.adapter = adapter

        binding.btnAddFromList.setOnClickListener {
            findNavController().navigate(R.id.addTransactionFragment)
        }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString().orEmpty().trim()
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.tabTypeAll.setOnClickListener { setTypeFilter(null) }
        binding.tabTypeIncome.setOnClickListener { setTypeFilter(TransactionType.INCOME) }
        binding.tabTypeExpense.setOnClickListener { setTypeFilter(TransactionType.EXPENSE) }

        binding.chipTimeDay.setOnClickListener { setTimeFilter("DAY") }
        binding.chipTimeWeek.setOnClickListener { setTimeFilter("WEEK") }
        binding.chipTimeMonth.setOnClickListener { setTimeFilter("MONTH") }

        binding.chipFilterCategory.setOnClickListener { showCategoryPickerDialog() }
        binding.btnPrevMonth.setOnClickListener { viewModel.shiftMonth(-1) }
        binding.btnNextMonth.setOnClickListener { viewModel.shiftMonth(1) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.transactions.collect { applyFilter() } }
                launch {
                    viewModel.selectedMonthYear.collect { (m, y) ->
                        binding.tvPeriodLabel.text = FormatUtils.formatMonthYear(m, y)
                        applyFilter()
                    }
                }
                launch { viewModel.settings.collect { applyFilter() } }
            }
        }
    }

    private fun setTypeFilter(type: String?) {
        typeFilter = type
        val tabs = listOf(
            Triple(binding.tabTypeAll, null, "Tất cả"),
            Triple(binding.tabTypeIncome, TransactionType.INCOME, "Thu nhập"),
            Triple(binding.tabTypeExpense, TransactionType.EXPENSE, "Chi tiêu")
        )
        tabs.forEach { (tv, t, _) ->
            val active = t == typeFilter
            tv.setBackgroundResource(if (active) R.drawable.bg_pill_white else 0)
            tv.setTextColor(ContextCompat.getColor(requireContext(), if (active) R.color.mm_teal_dark else R.color.mm_text_secondary))
        }
        applyFilter()
    }

    private fun setTimeFilter(tf: String) {
        timeFilter = tf
        val chips = listOf(
            Pair(binding.chipTimeDay, "DAY"),
            Pair(binding.chipTimeWeek, "WEEK"),
            Pair(binding.chipTimeMonth, "MONTH")
        )
        chips.forEach { (tv, key) ->
            val active = key == timeFilter
            tv.setBackgroundResource(if (active) R.drawable.bg_pill_teal else R.drawable.bg_card_rounded)
            tv.setTextColor(ContextCompat.getColor(requireContext(), if (active) R.color.mm_text_on_teal else R.color.mm_text_secondary))
        }
        applyFilter()
    }

    private fun showCategoryPickerDialog() {
        val cats = viewModel.categories.value
        val names = mutableListOf("Tất cả danh mục")
        names.addAll(cats.map { it.name })
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Lọc theo danh mục")
            .setItems(names.toTypedArray()) { _, which ->
                if (which == 0) {
                    selectedCategoryId = null
                    selectedCategoryLabel = "Danh mục ▾"
                } else {
                    val chosen = cats[which - 1]
                    selectedCategoryId = chosen.id
                    selectedCategoryLabel = chosen.name
                }
                binding.chipFilterCategory.text = selectedCategoryLabel
                applyFilter()
            }
            .show()
    }

    private fun applyFilter() {
        val all = viewModel.transactions.value
        val (m, y) = viewModel.selectedMonthYear.value
        val (rangeStart, rangeEnd) = when (timeFilter) {
            "DAY" -> FormatUtils.dayRangeMillis()
            "WEEK" -> FormatUtils.weekRangeMillis()
            else -> FormatUtils.monthRangeMillis(m, y)
        }

        val filtered = all.filter { item ->
            val matchType = typeFilter == null || item.transaction.type == typeFilter
            val matchCat = selectedCategoryId == null || item.transaction.categoryId == selectedCategoryId
            val matchTime = item.transaction.dateMillis in rangeStart..rangeEnd
            val matchQuery = searchQuery.isEmpty() ||
                item.category.name.contains(searchQuery, ignoreCase = true) ||
                item.transaction.note.contains(searchQuery, ignoreCase = true)
            matchType && matchCat && matchTime && matchQuery
        }

        adapter.submit(filtered, viewModel.currencyCode)
        binding.tvTxCount.text = "${filtered.size} giao dịch"
        binding.tvEmptyTransactions.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
