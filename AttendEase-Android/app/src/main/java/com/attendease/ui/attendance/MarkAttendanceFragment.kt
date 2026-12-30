package com.attendease.ui.attendance

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.data.models.ClassEntryRequest
import com.attendease.data.models.SubjectDto
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentMarkAttendanceBinding
import com.attendease.utils.DateUtils
import com.attendease.viewmodel.MarkAttendanceViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.snackbar.Snackbar
import java.time.Instant
import java.time.ZoneOffset

class MarkAttendanceFragment : Fragment() {

    private var _binding: FragmentMarkAttendanceBinding? = null
    private val binding get() = _binding!!

    private val viewModel: MarkAttendanceViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private var subjects: List<SubjectDto> = emptyList()
    private var selectedSubject: SubjectDto? = null
    private var selectedDateIso: String = DateUtils.todayIso()
    private var classCount: Int = 1
    private var nextAvailableClassNumber: Int = 1

    private lateinit var existingAdapter: ClassToggleAdapter
    private lateinit var newClassesAdapter: ClassToggleAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMarkAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        existingAdapter = ClassToggleAdapter { item, newStatus ->
            val recordId = item.recordId ?: return@ClassToggleAdapter
            viewModel.updateExistingRecord(recordId, newStatus)
        }

        newClassesAdapter = ClassToggleAdapter { _, _ -> }

        binding.rvExistingClasses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvExistingClasses.adapter = existingAdapter

        binding.rvNewClasses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNewClasses.adapter = newClassesAdapter

        binding.etDate.setText(DateUtils.formatDisplayDate(selectedDateIso))
        binding.etDate.setOnClickListener { showDatePicker() }
        binding.tilDateSelect.setEndIconOnClickListener { showDatePicker() }

        binding.btnDecreaseClasses.setOnClickListener {
            if (classCount > 1) {
                classCount--
                updateClassCountUi()
            }
        }
        binding.btnIncreaseClasses.setOnClickListener {
            if (classCount < 10) {
                classCount++
                updateClassCountUi()
            }
        }

        binding.btnSaveAttendance.setOnClickListener {
            val subject = selectedSubject
            if (subject == null) {
                Snackbar.make(binding.root, "Please select a subject first", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val entries = newClassesAdapter.currentItems().map {
                ClassEntryRequest(classNumber = it.classNumber, status = it.status)
            }
            viewModel.submitAttendance(subject._id, selectedDateIso, entries)
        }

        observeViewModel()
        updateClassCountUi()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadSubjects()
    }

    private fun observeViewModel() {
        viewModel.subjectsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressMark.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressMark.visibility = View.GONE
                    subjects = state.data
                    bindSubjectDropdown()
                }
                is Resource.Error -> {
                    binding.progressMark.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.existingForDateState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                val records = state.data.sortedBy { it.classNumber }
                if (records.isEmpty()) {
                    binding.layoutExistingClasses.visibility = View.GONE
                    nextAvailableClassNumber = 1
                } else {
                    binding.layoutExistingClasses.visibility = View.VISIBLE
                    existingAdapter.submitItems(
                        records.map {
                            ClassToggleItem(
                                recordId = it._id,
                                classNumber = it.classNumber,
                                classCount = it.classCount,
                                status = it.status
                            )
                        }
                    )
                    nextAvailableClassNumber = (records.maxOfOrNull { it.classNumber } ?: 0) + 1
                }
                rebuildNewClassList()
            }
        }

        viewModel.submitState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.btnSaveAttendance.isEnabled = false
                    binding.progressMark.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.btnSaveAttendance.isEnabled = true
                    binding.progressMark.visibility = View.GONE
                    viewModel.clearSubmitState()
                    Snackbar.make(
                        binding.root,
                        "Attendance saved (${state.data.size} class${if (state.data.size == 1) "" else "es"})",
                        Snackbar.LENGTH_LONG
                    ).show()
                    selectedSubject?.let { viewModel.loadExistingForDate(it._id, selectedDateIso) }
                }
                is Resource.Error -> {
                    binding.btnSaveAttendance.isEnabled = true
                    binding.progressMark.visibility = View.GONE
                    viewModel.clearSubmitState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }

        viewModel.editState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Success -> {
                    viewModel.clearEditState()
                    Snackbar.make(
                        binding.root,
                        "Updated Class ${state.data.classNumber} to ${state.data.status}",
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
                is Resource.Error -> {
                    viewModel.clearEditState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                    selectedSubject?.let { viewModel.loadExistingForDate(it._id, selectedDateIso) }
                }
                else -> Unit
            }
        }
    }

    private fun bindSubjectDropdown() {
        if (subjects.isEmpty()) {
            binding.tvNoSubjectsHint.visibility = View.VISIBLE
            binding.btnSaveAttendance.isEnabled = false
            selectedSubject = null
            binding.dropdownSubject.setText("", false)
            return
        }

        binding.tvNoSubjectsHint.visibility = View.GONE
        binding.btnSaveAttendance.isEnabled = true

        val labels = subjects.map { "${it.subjectName} (${it.subjectCode} • ${it.subjectType})" }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, labels)
        binding.dropdownSubject.setAdapter(adapter)

        val currentIdx = subjects.indexOfFirst { it._id == selectedSubject?._id }.let {
            if (it >= 0) it else 0
        }
        selectedSubject = subjects[currentIdx]
        binding.dropdownSubject.setText(labels[currentIdx], false)
        viewModel.loadExistingForDate(subjects[currentIdx]._id, selectedDateIso)

        binding.dropdownSubject.setOnItemClickListener { _, _, position, _ ->
            selectedSubject = subjects[position]
            viewModel.loadExistingForDate(subjects[position]._id, selectedDateIso)
        }
    }

    private fun showDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Class Date")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .build()

        picker.addOnPositiveButtonClickListener { millis ->
            val localDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
            selectedDateIso = localDate.toString()
            binding.etDate.setText(DateUtils.formatDisplayDate(selectedDateIso))
            selectedSubject?.let { viewModel.loadExistingForDate(it._id, selectedDateIso) }
        }
        picker.show(parentFragmentManager, "mark_date_picker")
    }

    private fun updateClassCountUi() {
        binding.tvClassCount.text = classCount.toString()
        rebuildNewClassList()
    }

    private fun rebuildNewClassList() {
        val existingMap = newClassesAdapter.currentItems().associateBy { it.classNumber }
        val newList = (0 until classCount).map { offset ->
            val num = nextAvailableClassNumber + offset
            ClassToggleItem(
                classNumber = num,
                status = existingMap[num]?.status ?: "Present"
            )
        }
        newClassesAdapter.submitItems(newList)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
