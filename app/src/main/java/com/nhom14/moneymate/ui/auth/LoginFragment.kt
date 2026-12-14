package com.nhom14.moneymate.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentLoginBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.cardDemoAccount.setOnClickListener {
            binding.etIdentifier.setText("demo@gmail.com")
            binding.etPassword.setText("Money123@")
            Toast.makeText(requireContext(), "Đã điền thông tin tài khoản DEMO", Toast.LENGTH_SHORT).show()
        }

        binding.tvForgotPassword.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Hỗ trợ đăng nhập")
                .setMessage("Ứng dụng lưu dữ liệu cục bộ trên thiết bị. Bạn có thể dùng tài khoản DEMO (demo@gmail.com / Money123@) hoặc tạo tài khoản mới.")
                .setPositiveButton("Đã hiểu", null)
                .show()
        }

        binding.tvGoRegister.setOnClickListener {
            findNavController().navigate(R.id.registerFragment)
        }

        binding.btnLogin.setOnClickListener {
            val identifier = binding.etIdentifier.text.toString().trim()
            val password = binding.etPassword.text.toString()
            val remember = binding.cbRemember.isChecked

            lifecycleScope.launch {
                val res = viewModel.login(identifier, password, remember)
                res.onSuccess { user ->
                    val dest = if (user.isSetupCompleted) R.id.homeFragment else R.id.initialSetupFragment
                    findNavController().navigate(
                        dest,
                        null,
                        NavOptions.Builder().setPopUpTo(R.id.welcomeFragment, true).build()
                    )
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Đăng nhập thất bại", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
