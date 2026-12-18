package com.attendease.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.RegisterRequest
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentRegisterBinding
import com.attendease.viewmodel.AuthViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.snackbar.Snackbar

class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnRegister.setOnClickListener {
            submitRegistration()
        }

        binding.btnGoLogin.setOnClickListener {
            findNavController().popBackStack()
        }

        viewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> setLoading(true)
                is Resource.Success -> {
                    setLoading(false)
                    viewModel.clearAuthState()
                    findNavController().navigate(R.id.action_register_to_dashboard)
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

    private fun submitRegistration() {
        val tilList = listOf(
            binding.tilName,
            binding.tilEmail,
            binding.tilStudentId,
            binding.tilCollege,
            binding.tilCourse,
            binding.tilPassword,
            binding.tilConfirmPassword
        )
        tilList.forEach { it.error = null }

        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val studentId = binding.etStudentId.text?.toString()?.trim().orEmpty()
        val college = binding.etCollege.text?.toString()?.trim().orEmpty()
        val course = binding.etCourse.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        var valid = true
        if (name.length < 2) {
            binding.tilName.error = "Enter your full name"
            valid = false
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Enter a valid email address"
            valid = false
        }
        if (studentId.length < 2) {
            binding.tilStudentId.error = "Enter your student ID / roll number"
            valid = false
        }
        if (college.length < 2) {
            binding.tilCollege.error = "Enter your college name"
            valid = false
        }
        if (course.length < 2) {
            binding.tilCourse.error = "Enter your course / branch"
            valid = false
        }
        if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            valid = false
        }
        if (confirmPassword != password) {
            binding.tilConfirmPassword.error = "Passwords do not match"
            valid = false
        }

        if (!valid) return

        viewModel.register(
            RegisterRequest(
                name = name,
                email = email,
                studentId = studentId,
                password = password,
                confirmPassword = confirmPassword,
                college = college,
                course = course
            )
        )
    }

    private fun setLoading(loading: Boolean) {
        binding.btnRegister.isEnabled = !loading
        binding.btnGoLogin.isEnabled = !loading
        binding.progressRegister.visibility = if (loading) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
