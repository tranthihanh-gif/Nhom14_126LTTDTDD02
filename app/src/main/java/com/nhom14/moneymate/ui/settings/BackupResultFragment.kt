package com.nhom14.moneymate.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentBackupResultBinding
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.viewmodel.MainViewModel

class BackupResultFragment : Fragment() {
    private var _binding: FragmentBackupResultBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBackupResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.btnResultDone.setOnClickListener { findNavController().popBackStack() }

        val res = viewModel.lastBackupResult.value
        if (res != null) {
            binding.tvResultHeader.text = if (res.isRestore) "Kết quả khôi phục" else "Kết quả sao lưu"
            binding.ivResultIcon.setImageResource(if (res.success) R.drawable.ic_check_circle else R.drawable.ic_warning)
            binding.tvResultTitle.text = res.title
            binding.tvResultMessage.text = "${res.message}\nThời gian: ${FormatUtils.formatDateTime(res.timestampMillis)}"
            if (res.summary.isNotBlank()) {
                binding.cardResultSummary.visibility = View.VISIBLE
                binding.tvResultSummary.text = res.summary
            } else {
                binding.cardResultSummary.visibility = View.GONE
            }
            binding.btnResultDone.text = if (res.success) "Đã hiểu" else "Quay lại thử lại"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
