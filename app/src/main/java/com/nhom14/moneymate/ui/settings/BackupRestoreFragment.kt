package com.nhom14.moneymate.ui.settings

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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentBackupRestoreBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class BackupRestoreFragment : Fragment() {
    private var _binding: FragmentBackupRestoreBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBackupRestoreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }

        binding.btnBackupNow.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Sao lưu dữ liệu?")
                .setMessage("Tạo bản sao lưu cục bộ toàn bộ giao dịch, danh mục, ngân sách và mục tiêu TREE SAVES của bạn?")
                .setPositiveButton("Xác nhận sao lưu") { _, _ ->
                    lifecycleScope.launch {
                        viewModel.exportBackup()
                        findNavController().navigate(R.id.backupResultFragment)
                    }
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        binding.btnRestoreNow.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Khôi phục bản sao?")
                .setMessage("Cảnh báo: Thao tác này sẽ GHI ĐÈ toàn bộ dữ liệu hiện tại bằng dữ liệu từ bản sao lưu cục bộ gần nhất. Bạn có chắc chắn tiếp tục?")
                .setPositiveButton("Xác nhận khôi phục") { _, _ ->
                    lifecycleScope.launch {
                        viewModel.restoreBackup()
                        findNavController().navigate(R.id.backupResultFragment)
                    }
                }
                .setNegativeButton("Hủy", null)
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { s ->
                    val ts = s.lastBackupAtMillis
                    if (ts != null) {
                        binding.tvLastBackupTime.text = FormatUtils.formatDateTime(ts)
                        binding.tvLastBackupSummary.text = s.lastBackupSummary ?: "Đã lưu cục bộ trên thiết bị"
                    } else {
                        binding.tvLastBackupTime.text = "Chưa có bản sao lưu nào"
                        binding.tvLastBackupSummary.text = "Nhấn Sao lưu dữ liệu để tạo bản sao cục bộ đầu tiên."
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
