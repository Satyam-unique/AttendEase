package com.attendease.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentLoginBinding
import com.attendease.viewmodel.AuthViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.snackbar.Snackbar

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnLogin.setOnClickListener {
            submitLogin()
        }

        binding.btnGoRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }

        viewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> setLoading(true)
                is Resource.Success -> {
                    setLoading(false)
                    viewModel.clearAuthState()
                    findNavController().navigate(R.id.action_login_to_dashboard)
                }
                is Resource.Error -> {
                    setLoading(false)
                    viewModel.clearAuthState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> setLoading(false)
            }
        }
    }

    private fun submitLogin() {
        binding.tilIdentifier.error = null
        binding.tilPassword.error = null

        val identifier = binding.etIdentifier.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        var valid = true
        if (identifier.isEmpty()) {
            binding.tilIdentifier.error = "Enter your email or student ID"
            valid = false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Enter your password"
            valid = false
        }
        if (!valid) return

        viewModel.login(identifier, password)
    }

    private fun setLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.btnGoRegister.isEnabled = !loading
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
