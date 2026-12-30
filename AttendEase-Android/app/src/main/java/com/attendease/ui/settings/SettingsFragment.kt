package com.attendease.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.UserDto
import com.attendease.data.repository.Resource
import com.attendease.databinding.DialogEditProfileBinding
import com.attendease.databinding.FragmentSettingsBinding
import com.attendease.utils.ExportUiHelper
import com.attendease.utils.ThemeManager
import com.attendease.viewmodel.ExportViewModel
import com.attendease.viewmodel.SettingsViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }
    private val exportViewModel: ExportViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }
    private val exportHelper = ExportUiHelper(this)

    private var currentUser: UserDto? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupThemeToggle()

        binding.sliderTarget.addOnChangeListener { _, value, _ ->
            binding.tvTargetValue.text = "${value.toInt()}%"
        }

        binding.btnSaveTarget.setOnClickListener {
            val target = binding.sliderTarget.value.toInt()
            viewModel.updateProfile(null, null, null, target)
        }

        binding.btnEditProfile.setOnClickListener {
            currentUser?.let { showEditProfileDialog(it) }
        }

        binding.btnSettingsSchedule.setOnClickListener {
            findNavController().navigate(R.id.action_settings_to_schedule)
        }

        binding.btnSettingsSemesters.setOnClickListener {
            findNavController().navigate(R.id.action_settings_to_semesters)
        }

        binding.btnSettingsCalculator.setOnClickListener {
            findNavController().navigate(R.id.action_settings_to_calculator)
        }

        exportHelper.bind(
            lifecycleOwner = viewLifecycleOwner,
            exportViewModel = exportViewModel,
            anchorView = { binding.root },
            onLoadingChanged = { loading ->
                _binding?.let {
                    it.progressSettings.visibility = if (loading) View.VISIBLE else View.GONE
                    it.btnSettingsExport.isEnabled = !loading
                }
            }
        )
        binding.btnSettingsExport.setOnClickListener {
            exportHelper.showFormatPicker(exportViewModel)
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out of AttendEase?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log Out") { _, _ ->
                    viewModel.logout()
                    findNavController().navigate(R.id.action_settings_to_login)
                }
                .show()
        }

        observeViewModel()
        viewModel.loadProfile()
    }

    private fun setupThemeToggle() {
        val checkedId = when (ThemeManager.getSavedThemeMode(requireContext())) {
            ThemeManager.MODE_LIGHT -> R.id.btn_theme_light
            ThemeManager.MODE_DARK -> R.id.btn_theme_dark
            else -> R.id.btn_theme_system
        }
        binding.toggleTheme.check(checkedId)

        binding.toggleTheme.addOnButtonCheckedListener { _, id, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val mode = when (id) {
                R.id.btn_theme_light -> ThemeManager.MODE_LIGHT
                R.id.btn_theme_dark -> ThemeManager.MODE_DARK
                else -> ThemeManager.MODE_SYSTEM
            }
            if (mode != ThemeManager.getSavedThemeMode(requireContext())) {
                ThemeManager.saveAndApplyTheme(requireContext(), mode)
            }
        }
    }

    private fun observeViewModel() {
        viewModel.profileState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSettings.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSettings.visibility = View.GONE
                    currentUser = state.data
                    renderProfile(state.data)
                }
                is Resource.Error -> {
                    binding.progressSettings.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.updateState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSettings.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSettings.visibility = View.GONE
                    viewModel.clearUpdateState()
                    Snackbar.make(binding.root, "Profile settings updated", Snackbar.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressSettings.visibility = View.GONE
                    viewModel.clearUpdateState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }
    }

    private fun renderProfile(user: UserDto) {
        val initials = user.name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "ST" }
        binding.tvProfileInitials.text = initials
        binding.tvProfileName.text = user.name
        binding.tvProfileIdEmail.text = "${user.studentId}  •  ${user.email}"
        binding.tvProfileCollegeCourse.text = "${user.course}  •  ${user.college}"
        val target = user.attendanceTarget.coerceIn(50, 100)
        binding.sliderTarget.value = target.toFloat()
        binding.tvTargetValue.text = "$target%"
    }

    private fun showEditProfileDialog(user: UserDto) {
        val dialogBinding = DialogEditProfileBinding.inflate(layoutInflater)
        dialogBinding.etEditName.setText(user.name)
        dialogBinding.etEditCollege.setText(user.college)
        dialogBinding.etEditCourse.setText(user.course)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Profile")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = dialogBinding.etEditName.text?.toString()?.trim().orEmpty()
                val college = dialogBinding.etEditCollege.text?.toString()?.trim().orEmpty()
                val course = dialogBinding.etEditCourse.text?.toString()?.trim().orEmpty()

                if (name.length < 2 || college.length < 2 || course.length < 2) {
                    Snackbar.make(
                        binding.root,
                        "Name, college, and course must be at least 2 characters.",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                viewModel.updateProfile(name, college, course, null)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
