package com.nhom14.moneymate.ui.settings

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentSettingsBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    private val currencies = listOf("VND — Việt Nam Đồng", "USD — Đô la Mỹ", "EUR — Euro")
    private val currencyCodes = listOf("VND", "USD", "EUR")

    private var selectedDarkMode = false
    private var reminderHour = 20
    private var reminderMinute = 0
    private var syncedInitial = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.spinnerSettingsCurrency.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            currencies
        )

        binding.cardUserProfile.setOnClickListener { showEditNameDialog() }
        binding.boxReminderTime.setOnClickListener { showTimePicker() }
        binding.tabThemeLight.setOnClickListener { setThemeUI(false) }
        binding.tabThemeDark.setOnClickListener { setThemeUI(true) }

        binding.rowManageCategories.setOnClickListener { findNavController().navigate(R.id.categoryListFragment) }
        binding.rowAdjustBudget.setOnClickListener { findNavController().navigate(R.id.budgetFragment) }
        binding.rowPetStatus.setOnClickListener { findNavController().navigate(R.id.petStatusFragment) }
        binding.rowBackupRestore.setOnClickListener { findNavController().navigate(R.id.backupRestoreFragment) }

        binding.btnSaveSettings.setOnClickListener {
            val current = viewModel.settings.value
            val chosenCurrency = currencyCodes.getOrElse(binding.spinnerSettingsCurrency.selectedItemPosition) { "VND" }
            val updated = current.copy(
                userId = viewModel.userId.value,
                currencyCode = chosenCurrency,
                reminderEnabled = binding.switchReminder.isChecked,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                darkMode = selectedDarkMode
            )
            lifecycleScope.launch {
                viewModel.saveSettings(updated)
                Toast.makeText(requireContext(), "Đã lưu cài đặt thành công!", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Đăng xuất?")
                .setMessage("Bạn có chắc muốn đăng xuất khỏi tài khoản hiện tại không? Dữ liệu vẫn được lưu trong thiết bị.")
                .setPositiveButton("Đăng xuất") { _, _ ->
                    viewModel.logout()
                    findNavController().navigate(
                        R.id.loginFragment,
                        null,
                        NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build()
                    )
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.currentUser.collect { user ->
                        if (user != null) {
                            binding.tvProfileName.text = user.fullName
                            binding.tvProfileEmail.text = "${user.email} • Nhấn để sửa tên"
                            binding.tvAvatarLetter.text = user.fullName.trim().firstOrNull()?.uppercase() ?: "M"
                        }
                    }
                }
                launch {
                    viewModel.settings.collect { s ->
                        if (!syncedInitial && s.userId > 0L) {
                            syncedInitial = true
                            val idx = currencyCodes.indexOf(s.currencyCode).coerceAtLeast(0)
                            binding.spinnerSettingsCurrency.setSelection(idx)
                            binding.switchReminder.isChecked = s.reminderEnabled
                            reminderHour = s.reminderHour
                            reminderMinute = s.reminderMinute
                            updateReminderLabel()
                            setThemeUI(s.darkMode)
                        }
                    }
                }
            }
        }
    }

    private fun setThemeUI(dark: Boolean) {
        selectedDarkMode = dark
        binding.tabThemeLight.setBackgroundResource(if (!dark) R.drawable.bg_pill_white else 0)
        binding.tabThemeDark.setBackgroundResource(if (dark) R.drawable.bg_pill_white else 0)
        binding.tabThemeLight.setTextColor(ContextCompat.getColor(requireContext(), if (!dark) R.color.mm_teal_dark else R.color.mm_text_secondary))
        binding.tabThemeDark.setTextColor(ContextCompat.getColor(requireContext(), if (dark) R.color.mm_teal_dark else R.color.mm_text_secondary))
    }

    private fun updateReminderLabel() {
        val hh = "%02d".format(reminderHour)
        val mm = "%02d".format(reminderMinute)
        binding.tvReminderTime.text = "Mỗi ngày lúc $hh:$mm (Nhấn để đổi giờ)"
    }

    private fun showTimePicker() {
        TimePickerDialog(
            requireContext(),
            { _, h, m ->
                reminderHour = h
                reminderMinute = m
                updateReminderLabel()
            },
            reminderHour,
            reminderMinute,
            true
        ).show()
    }

    private fun showEditNameDialog() {
        val currentName = viewModel.currentUser.value?.fullName ?: ""
        val input = EditText(requireContext()).apply {
            setText(currentName)
            hint = "Nhập họ tên mới"
            setPadding(48, 32, 48, 32)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Chỉnh sửa thông tin cá nhân")
            .setView(input)
            .setPositiveButton("Lưu") { _, _ ->
                lifecycleScope.launch {
                    viewModel.updateUserFullName(input.text.toString()).onSuccess {
                        Toast.makeText(requireContext(), "Đã cập nhật họ tên!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(requireContext(), err.message ?: "Lỗi cập nhật", Toast.LENGTH_SHORT).show()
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
