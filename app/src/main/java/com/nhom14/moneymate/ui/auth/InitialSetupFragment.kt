package com.nhom14.moneymate.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentInitialSetupBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class InitialSetupFragment : Fragment() {
    private var _binding: FragmentInitialSetupBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private val currencies = listOf(
        "VND — Việt Nam Đồng",
        "USD — Đô la Mỹ",
        "EUR — Euro"
    )
    private val currencyCodes = listOf("VND", "USD", "EUR")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentInitialSetupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.spinnerCurrency.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            currencies
        )

        binding.btnFinishSetup.setOnClickListener { submitSetup(skip = false) }
        binding.tvSkipSetup.setOnClickListener { submitSetup(skip = true) }
    }

    private fun submitSetup(skip: Boolean) {
        val selectedCode = currencyCodes.getOrElse(binding.spinnerCurrency.selectedItemPosition) { "VND" }
        val balance = if (skip) 0.0 else FormatUtils.parseAmount(binding.etInitialBalance.text.toString())

        val chosen = mutableSetOf<String>()
        if (binding.cbCatFood.isChecked) chosen.add("Ăn uống")
        if (binding.cbCatTransport.isChecked) chosen.add("Di chuyển")
        if (binding.cbCatStudy.isChecked) chosen.add("Học tập")
        if (binding.cbCatShopping.isChecked) chosen.add("Mua sắm")
        if (binding.cbCatFun.isChecked) chosen.add("Giải trí")
        if (binding.cbCatBill.isChecked) chosen.add("Hóa đơn")
        if (binding.cbCatHealth.isChecked) chosen.add("Sức khỏe")
        if (binding.cbCatOther.isChecked) chosen.add("Khác")

        lifecycleScope.launch {
            val res = viewModel.completeInitialSetup(selectedCode, balance, chosen)
            res.onSuccess {
                findNavController().navigate(
                    R.id.homeFragment,
                    null,
                    NavOptions.Builder().setPopUpTo(R.id.initialSetupFragment, true).build()
                )
            }.onFailure { err ->
                Toast.makeText(requireContext(), err.message ?: "Lỗi thiết lập", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
