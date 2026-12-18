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
import com.attendease.databinding.FragmentSplashBinding
import com.attendease.viewmodel.AuthViewModel
import com.attendease.viewmodel.ViewModelFactory

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.sessionState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Success -> {
                    if (state.data) {
                        findNavController().navigate(R.id.action_splash_to_dashboard)
                    } else {
                        findNavController().navigate(R.id.action_splash_to_login)
                    }
                }
                is Resource.Error -> {
                    findNavController().navigate(R.id.action_splash_to_login)
                }
                is Resource.Loading -> Unit
            }
        }

        view.postDelayed({
            if (isAdded) {
                viewModel.checkAuthStatus()
            }
        }, 650L)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
