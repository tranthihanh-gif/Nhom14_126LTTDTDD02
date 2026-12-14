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
import com.nhom14.moneymate.R
import com.nhom14.moneymate.databinding.FragmentRegisterBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.tvBackLogin.setOnClickListener { findNavController().navigate(R.id.loginFragment) }

        binding.btnRegister.setOnClickListener {
            val fullName = binding.etFullName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()
            val confirm = binding.etConfirmPassword.text.toString()

            if (password != confirm) {
                Toast.makeText(requireContext(), "Mật khẩu xác nhận không khớp.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val res = viewModel.register(fullName, email, username, password)
                res.onSuccess {
                    Toast.makeText(requireContext(), "Tạo tài khoản thành công!", Toast.LENGTH_SHORT).show()
                    findNavController().navigate(
                        R.id.initialSetupFragment,
                        null,
                        NavOptions.Builder().setPopUpTo(R.id.welcomeFragment, true).build()
                    )
                }.onFailure { err ->
                    Toast.makeText(requireContext(), err.message ?: "Đăng ký thất bại", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
