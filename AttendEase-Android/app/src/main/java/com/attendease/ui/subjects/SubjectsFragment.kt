package com.attendease.ui.subjects

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.SemesterDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.Resource
import com.attendease.databinding.DialogSubjectFormBinding
import com.attendease.databinding.FragmentSubjectsBinding
import com.attendease.viewmodel.SubjectsViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class SubjectsFragment : Fragment() {

    private var _binding: FragmentSubjectsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SubjectsViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private lateinit var adapter: SubjectManageAdapter
    private var semesters: List<SemesterDto> = emptyList()
    private var selectedSemesterId: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSubjectsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = SubjectManageAdapter(
            onCalculatorClick = { subject ->
                findNavController().navigate(
                    R.id.action_subjects_to_calculator,
                    bundleOf("subjectId" to subject._id)
                )
            },
            onEditClick = { subject -> showSubjectDialog(subject) },
            onDeleteClick = { subject -> confirmDeleteSubject(subject) }
        )

        binding.rvSubjects.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSubjects.adapter = adapter

        binding.btnManageSemesters.setOnClickListener {
            findNavController().navigate(R.id.action_subjects_to_semesters)
        }

        binding.fabAddSubject.setOnClickListener {
            if (semesters.isEmpty()) {
                Snackbar.make(
                    binding.root,
                    "Please create a semester first before adding subjects.",
                    Snackbar.LENGTH_LONG
                ).show()
                findNavController().navigate(R.id.action_subjects_to_semesters)
            } else {
                showSubjectDialog(null)
            }
        }

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadData(null)
    }

    private fun observeViewModel() {
        viewModel.semestersState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                semesters = state.data
                bindSemesterDropdown()
            }
        }

        viewModel.subjectsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSubjects.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSubjects.visibility = View.GONE
                    val list = state.data
                    adapter.submitList(list)
                    binding.tvEmptySubjects.visibility =
                        if (list.isEmpty()) View.VISIBLE else View.GONE
                }
                is Resource.Error -> {
                    binding.progressSubjects.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.mutationState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSubjects.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSubjects.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.data, Snackbar.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressSubjects.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }
    }

    private fun bindSemesterDropdown() {
        if (semesters.isEmpty()) {
            binding.dropdownSemesterFilter.setText("No semesters yet", false)
            binding.tvSubjectsSemesterSubtitle.text = "Create a semester to organize subjects"
            selectedSemesterId = null
            return
        }

        val labels = semesters.map {
            val activeTag = if (it.isActive) " (Active)" else ""
            "Semester ${it.semesterNumber} • ${it.academicYear}$activeTag"
        }
        val dropdownAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, labels)
        binding.dropdownSemesterFilter.setAdapter(dropdownAdapter)

        val currentIdx = semesters.indexOfFirst { it._id == selectedSemesterId }.let { idx ->
            if (idx >= 0) idx else semesters.indexOfFirst { it.isActive }.coerceAtLeast(0)
        }
        selectedSemesterId = semesters[currentIdx]._id
        binding.dropdownSemesterFilter.setText(labels[currentIdx], false)
        binding.tvSubjectsSemesterSubtitle.text = labels[currentIdx]

        binding.dropdownSemesterFilter.setOnItemClickListener { _, _, position, _ ->
            val picked = semesters[position]
            if (picked._id != selectedSemesterId) {
                selectedSemesterId = picked._id
                binding.tvSubjectsSemesterSubtitle.text = labels[position]
                viewModel.loadData(selectedSemesterId)
            }
        }
    }

    private fun showSubjectDialog(existing: SubjectDto?) {
        val dialogBinding = DialogSubjectFormBinding.inflate(layoutInflater)
        if (existing != null) {
            dialogBinding.etSubjectName.setText(existing.subjectName)
            dialogBinding.etSubjectCode.setText(existing.subjectCode)
            if (existing.subjectType == "Practical") {
                dialogBinding.toggleSubjectType.check(R.id.btn_type_practical)
            } else {
                dialogBinding.toggleSubjectType.check(R.id.btn_type_theory)
            }
        } else {
            dialogBinding.toggleSubjectType.check(R.id.btn_type_theory)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add Subject" else "Edit Subject")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (existing == null) "Add" else "Save") { _, _ ->
                val name = dialogBinding.etSubjectName.text?.toString()?.trim().orEmpty()
                val code = dialogBinding.etSubjectCode.text?.toString()?.trim().orEmpty()
                val type = if (
                    dialogBinding.toggleSubjectType.checkedButtonId == R.id.btn_type_practical
                ) {
                    "Practical"
                } else {
                    "Theory"
                }

                if (name.isEmpty() || code.isEmpty()) {
                    Snackbar.make(
                        binding.root,
                        "Subject name and code are required.",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                if (existing == null) {
                    viewModel.createSubject(selectedSemesterId, name, code, type)
                } else {
                    viewModel.updateSubject(existing._id, name, code, type, selectedSemesterId)
                }
            }
            .show()
    }

    private fun confirmDeleteSubject(subject: SubjectDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Subject")
            .setMessage(
                "Are you sure you want to delete \"${subject.subjectName}\"? All attendance records for this subject will also be permanently deleted."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteSubject(subject._id, selectedSemesterId)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
