package com.attendease.ui.semesters

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.data.models.SemesterDto
import com.attendease.data.repository.Resource
import com.attendease.databinding.DialogSemesterFormBinding
import com.attendease.databinding.FragmentSemestersBinding
import com.attendease.viewmodel.SemestersViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class SemestersFragment : Fragment() {

    private var _binding: FragmentSemestersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SemestersViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private lateinit var adapter: SemesterAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSemestersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbarSemesters.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        adapter = SemesterAdapter(
            onActivateClick = { semester -> viewModel.activateSemester(semester._id) },
            onEditClick = { semester -> showSemesterDialog(semester) },
            onDeleteClick = { semester -> confirmDeleteSemester(semester) }
        )

        binding.rvSemesters.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSemesters.adapter = adapter

        binding.fabAddSemester.setOnClickListener {
            showSemesterDialog(null)
        }

        observeViewModel()
        viewModel.loadSemesters()
    }

    private fun observeViewModel() {
        viewModel.semestersState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSemesters.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSemesters.visibility = View.GONE
                    adapter.submitList(state.data)
                    binding.tvEmptySemesters.visibility =
                        if (state.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is Resource.Error -> {
                    binding.progressSemesters.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.mutationState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSemesters.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSemesters.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.data, Snackbar.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressSemesters.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }
    }

    private fun showSemesterDialog(existing: SemesterDto?) {
        val dialogBinding = DialogSemesterFormBinding.inflate(layoutInflater)
        if (existing != null) {
            dialogBinding.etSemesterNumber.setText(existing.semesterNumber.toString())
            dialogBinding.etAcademicYear.setText(existing.academicYear)
            dialogBinding.switchMakeActive.visibility = View.GONE
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add Semester" else "Edit Semester")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (existing == null) "Create" else "Save") { _, _ ->
                val num = dialogBinding.etSemesterNumber.text?.toString()?.trim()?.toIntOrNull()
                val year = dialogBinding.etAcademicYear.text?.toString()?.trim().orEmpty()
                val activate = dialogBinding.switchMakeActive.isChecked

                if (num == null || num !in 1..20 || year.length < 4) {
                    Snackbar.make(
                        binding.root,
                        "Enter a valid semester number (1-20) and academic year.",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (existing == null) {
                    viewModel.createSemester(num, year, activate)
                } else {
                    viewModel.updateSemester(existing._id, num, year)
                }
            }
            .show()
    }

    private fun confirmDeleteSemester(semester: SemesterDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Semester ${semester.semesterNumber}")
            .setMessage(
                "Deleting Semester ${semester.semesterNumber} (${semester.academicYear}) will permanently delete all subjects and attendance records inside it."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteSemester(semester._id)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
