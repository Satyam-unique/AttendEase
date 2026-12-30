package com.attendease.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentHistoryBinding
import com.attendease.utils.DateUtils
import com.attendease.utils.ExportUiHelper
import com.attendease.viewmodel.ExportViewModel
import com.attendease.viewmodel.HistoryViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }
    private val exportViewModel: ExportViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }
    private val exportHelper = ExportUiHelper(this)

    private lateinit var adapter: AttendanceHistoryAdapter
    private var subjects: List<SubjectDto> = emptyList()
    private var selectedSubjectId: String? = null
    private var selectedDateIso: String = DateUtils.todayIso()
    private var selectedMonthIso: String = DateUtils.currentMonthIso()
    private var scopeByMonth: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = AttendanceHistoryAdapter(
            onEditClick = { record -> showEditAttendanceDialog(record) },
            onDeleteClick = { record -> confirmDeleteAttendance(record) }
        )

        binding.rvHistoryRecords.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHistoryRecords.adapter = adapter

        binding.calendarViewHistory.setOnDateChangeListener { _, year, monthZeroBased, dayOfMonth ->
            selectedDateIso = DateUtils.toIsoDate(year, monthZeroBased + 1, dayOfMonth)
            selectedMonthIso = selectedDateIso.substring(0, 7)
            reloadHistory()
        }

        binding.toggleHistoryScope.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                scopeByMonth = checkedId == R.id.btn_scope_month
                reloadHistory()
            }
        }

        exportHelper.bind(
            lifecycleOwner = viewLifecycleOwner,
            exportViewModel = exportViewModel,
            anchorView = { binding.root },
            onLoadingChanged = { loading ->
                _binding?.let {
                    it.progressHistory.visibility = if (loading) View.VISIBLE else View.GONE
                    it.btnExportHistory.isEnabled = !loading
                }
            }
        )
        binding.btnExportHistory.setOnClickListener {
            exportHelper.showFormatPicker(exportViewModel)
        }

        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadSubjects()
        reloadHistory()
    }

    private fun observeViewModel() {
        viewModel.subjectsState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                subjects = state.data
                bindSubjectFilter()
            }
        }

        viewModel.recordsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressHistory.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressHistory.visibility = View.GONE
                    adapter.submitList(state.data)
                    binding.tvEmptyHistory.visibility =
                        if (state.data.isEmpty()) View.VISIBLE else View.GONE
                }
                is Resource.Error -> {
                    binding.progressHistory.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.mutationState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressHistory.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressHistory.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.data, Snackbar.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressHistory.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }
    }

    private fun bindSubjectFilter() {
        val options = mutableListOf("All Subjects")
        options.addAll(subjects.map { "${it.subjectName} (${it.subjectCode})" })

        val dropdownAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, options)
        binding.dropdownHistorySubject.setAdapter(dropdownAdapter)

        val previousSelected = selectedSubjectId
        val selectedIdx = if (selectedSubjectId == null) {
            0
        } else {
            val found = subjects.indexOfFirst { it._id == selectedSubjectId }
            if (found >= 0) found + 1 else 0
        }
        if (selectedIdx == 0) selectedSubjectId = null
        binding.dropdownHistorySubject.setText(options[selectedIdx], false)
        if (previousSelected != null && selectedSubjectId == null) {
            reloadHistory()
        }

        binding.dropdownHistorySubject.setOnItemClickListener { _, _, position, _ ->
            selectedSubjectId = if (position == 0) null else subjects[position - 1]._id
            reloadHistory()
        }
    }

    private fun reloadHistory() {
        if (scopeByMonth) {
            binding.tvHistoryListHeader.text = "Records for $selectedMonthIso"
            viewModel.loadAttendance(subjectId = selectedSubjectId, month = selectedMonthIso)
        } else {
            binding.tvHistoryListHeader.text =
                "Records for ${DateUtils.formatDisplayDate(selectedDateIso)}"
            viewModel.loadAttendance(subjectId = selectedSubjectId, date = selectedDateIso)
        }
    }

    private fun showEditAttendanceDialog(record: AttendanceRecordDto) {
        val options = arrayOf("Present", "Absent", "Cancelled")
        var selectedIndex = when (record.status) {
            "Absent" -> 1
            "Cancelled" -> 2
            else -> 0
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Class ${record.classNumber} (${DateUtils.formatDisplayDate(record.date)})")
            .setSingleChoiceItems(options, selectedIndex) { _, which ->
                selectedIndex = which
            }
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newStatus = options[selectedIndex]
                if (newStatus != record.status) {
                    viewModel.updateAttendanceStatus(record._id, newStatus) {
                        reloadHistory()
                    }
                }
            }
            .show()
    }

    private fun confirmDeleteAttendance(record: AttendanceRecordDto) {
        val subjectLabel = record.subject?.subjectName ?: "this subject"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Attendance Record")
            .setMessage(
                "Delete $subjectLabel • Class ${record.classNumber} on ${DateUtils.formatDisplayDate(record.date)}?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteAttendance(record._id) {
                    reloadHistory()
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
