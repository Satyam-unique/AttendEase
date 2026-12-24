package com.attendease.ui.schedule

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.CreateScheduleSlotRequest
import com.attendease.data.models.ImportScheduleSlotRequest
import com.attendease.data.models.ScheduleSlotDto
import com.attendease.data.models.SubjectDto
import com.attendease.data.models.UpdateScheduleSlotRequest
import com.attendease.data.repository.Resource
import com.attendease.databinding.DialogPasteScheduleBinding
import com.attendease.databinding.DialogScheduleSlotFormBinding
import com.attendease.databinding.FragmentScheduleBinding
import com.attendease.utils.ScheduleCsvParser
import com.attendease.viewmodel.ScheduleViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.time.LocalDate
import java.util.Locale

class ScheduleFragment : Fragment() {

    private var _binding: FragmentScheduleBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScheduleViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private lateinit var adapter: ScheduleSlotAdapter
    private var allSlots: List<ScheduleSlotDto> = emptyList()
    private var subjects: List<SubjectDto> = emptyList()
    private var selectedDayOfWeek: Int = LocalDate.now().dayOfWeek.value

    private val dayNames = listOf(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
    )

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            handlePickedScheduleFile(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScheduleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.toolbarSchedule.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        adapter = ScheduleSlotAdapter(
            onEditClick = { slot -> showSlotDialog(slot) },
            onDeleteClick = { slot -> confirmDeleteSlot(slot) }
        )

        binding.rvScheduleSlots.layoutManager = LinearLayoutManager(requireContext())
        binding.rvScheduleSlots.adapter = adapter

        selectDayChip(selectedDayOfWeek)
        binding.chipGroupDays.setOnCheckedStateChangeListener { _, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            selectedDayOfWeek = when (id) {
                R.id.chip_mon -> 1
                R.id.chip_tue -> 2
                R.id.chip_wed -> 3
                R.id.chip_thu -> 4
                R.id.chip_fri -> 5
                R.id.chip_sat -> 6
                R.id.chip_sun -> 7
                else -> 1
            }
            renderDaySlots()
        }

        binding.btnUploadScheduleFile.setOnClickListener {
            filePickerLauncher.launch(arrayOf("text/*", "application/json", "*/*"))
        }

        binding.btnPasteSchedule.setOnClickListener {
            showPasteScheduleDialog()
        }

        binding.fabAddScheduleSlot.setOnClickListener {
            if (subjects.isEmpty()) {
                Snackbar.make(
                    binding.root,
                    "Add subjects first or upload a CSV/JSON schedule (auto-creates subjects).",
                    Snackbar.LENGTH_LONG
                ).show()
            } else {
                showSlotDialog(null)
            }
        }

        observeViewModel()
        viewModel.loadScheduleAndSubjects()
    }

    private fun observeViewModel() {
        viewModel.subjectsState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                subjects = state.data
            }
        }

        viewModel.slotsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSchedule.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSchedule.visibility = View.GONE
                    allSlots = state.data
                    renderDaySlots()
                }
                is Resource.Error -> {
                    binding.progressSchedule.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.mutationState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressSchedule.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressSchedule.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.data, Snackbar.LENGTH_LONG).show()
                }
                is Resource.Error -> {
                    binding.progressSchedule.visibility = View.GONE
                    viewModel.clearMutationState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                null -> Unit
            }
        }
    }

    private fun selectDayChip(dayOfWeek: Int) {
        val chipId = when (dayOfWeek) {
            1 -> R.id.chip_mon
            2 -> R.id.chip_tue
            3 -> R.id.chip_wed
            4 -> R.id.chip_thu
            5 -> R.id.chip_fri
            6 -> R.id.chip_sat
            else -> R.id.chip_sun
        }
        binding.chipGroupDays.check(chipId)
    }

    private fun renderDaySlots() {
        val daySlots = allSlots
            .filter { it.dayOfWeek == selectedDayOfWeek }
            .sortedBy { it.startTime }

        adapter.submitList(daySlots)
        binding.tvEmptyScheduleDay.visibility = if (daySlots.isEmpty()) View.VISIBLE else View.GONE
        binding.tvEmptyScheduleDay.text =
            "No classes scheduled on ${dayNames[selectedDayOfWeek - 1]}."
    }

    private fun handlePickedScheduleFile(uri: Uri) {
        try {
            val content = requireContext().contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readText()
            } ?: throw IllegalStateException("Could not read selected file.")

            val parsedSlots = ScheduleCsvParser.parse(content)
            confirmImport(parsedSlots, replaceExisting = true)
        } catch (e: Exception) {
            Snackbar.make(
                binding.root,
                e.message ?: "Failed to parse schedule file.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    private fun showPasteScheduleDialog() {
        val dialogBinding = DialogPasteScheduleBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Paste Schedule (CSV / JSON)")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Import") { _, _ ->
                val raw = dialogBinding.etPasteScheduleContent.text?.toString().orEmpty()
                val replace = dialogBinding.switchReplaceExisting.isChecked
                try {
                    val parsed = ScheduleCsvParser.parse(raw)
                    confirmImport(parsed, replace)
                } catch (e: Exception) {
                    Snackbar.make(
                        binding.root,
                        e.message ?: "Invalid schedule format.",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    private fun confirmImport(slots: List<ImportScheduleSlotRequest>, replaceExisting: Boolean) {
        val actionWord = if (replaceExisting) "Replace existing timetable and import" else "Add"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Import Schedule")
            .setMessage(
                "$actionWord ${slots.size} class slot${if (slots.size == 1) "" else "s"}? Any missing subjects will be created automatically in your active semester."
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Import") { _, _ ->
                viewModel.importSchedule(slots, replaceExisting)
            }
            .show()
    }

    private fun showSlotDialog(existing: ScheduleSlotDto?) {
        val dialogBinding = DialogScheduleSlotFormBinding.inflate(layoutInflater)

        val subjectLabels = subjects.map { "${it.subjectCode} • ${it.subjectName} (${it.subjectType})" }
        val subjectAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, subjectLabels)
        dialogBinding.dropdownSlotSubject.setAdapter(subjectAdapter)

        var chosenSubjectIdx = if (existing != null) {
            subjects.indexOfFirst { it._id == existing.subjectId }.coerceAtLeast(0)
        } else {
            0
        }
        dialogBinding.dropdownSlotSubject.setText(subjectLabels[chosenSubjectIdx], false)
        dialogBinding.dropdownSlotSubject.setOnItemClickListener { _, _, pos, _ ->
            chosenSubjectIdx = pos
        }

        val dayAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dayNames)
        dialogBinding.dropdownSlotDay.setAdapter(dayAdapter)
        var chosenDay = existing?.dayOfWeek ?: selectedDayOfWeek
        dialogBinding.dropdownSlotDay.setText(dayNames[chosenDay - 1], false)
        dialogBinding.dropdownSlotDay.setOnItemClickListener { _, _, pos, _ ->
            chosenDay = pos + 1
        }

        var startTime = existing?.startTime ?: "09:30"
        var endTime = existing?.endTime ?: "10:20"
        dialogBinding.etStartTime.setText(startTime)
        dialogBinding.etEndTime.setText(endTime)

        dialogBinding.etStartTime.setOnClickListener {
            pickTime(startTime, "Start Time") { picked ->
                startTime = picked
                dialogBinding.etStartTime.setText(picked)
            }
        }
        dialogBinding.etEndTime.setOnClickListener {
            pickTime(endTime, "End Time") { picked ->
                endTime = picked
                dialogBinding.etEndTime.setText(picked)
            }
        }

        val initialToggle = when (existing?.sessionType) {
            "Practical" -> R.id.btn_session_practical
            "Tutorial" -> R.id.btn_session_tutorial
            else -> R.id.btn_session_lecture
        }
        dialogBinding.toggleSessionType.check(initialToggle)
        dialogBinding.etSlotRoom.setText(existing?.room.orEmpty())
        dialogBinding.etSlotFaculty.setText(existing?.faculty.orEmpty())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (existing == null) "Add Class to Schedule" else "Edit Schedule Slot")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (existing == null) "Add" else "Save") { _, _ ->
                val selectedSub = subjects.getOrNull(chosenSubjectIdx) ?: return@setPositiveButton
                val sessionType = when (dialogBinding.toggleSessionType.checkedButtonId) {
                    R.id.btn_session_practical -> "Practical"
                    R.id.btn_session_tutorial -> "Tutorial"
                    else -> "Lecture"
                }
                val room = dialogBinding.etSlotRoom.text?.toString()?.trim().orEmpty()
                val faculty = dialogBinding.etSlotFaculty.text?.toString()?.trim().orEmpty()

                if (existing == null) {
                    viewModel.addSlot(
                        CreateScheduleSlotRequest(
                            subjectId = selectedSub._id,
                            dayOfWeek = chosenDay,
                            startTime = startTime,
                            endTime = endTime,
                            sessionType = sessionType,
                            room = room,
                            faculty = faculty
                        )
                    )
                } else {
                    viewModel.updateSlot(
                        existing._id,
                        UpdateScheduleSlotRequest(
                            subjectId = selectedSub._id,
                            dayOfWeek = chosenDay,
                            startTime = startTime,
                            endTime = endTime,
                            sessionType = sessionType,
                            room = room,
                            faculty = faculty
                        )
                    )
                }
            }
            .show()
    }

    private fun pickTime(initial: String, title: String, onPicked: (String) -> Unit) {
        val parts = initial.split(":")
        val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val initMin = parts.getOrNull(1)?.toIntOrNull() ?: 30

        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(initHour)
            .setMinute(initMin)
            .setTitleText(title)
            .build()

        picker.addOnPositiveButtonClickListener {
            onPicked(String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute))
        }
        picker.show(parentFragmentManager, "schedule_time_picker")
    }

    private fun confirmDeleteSlot(slot: ScheduleSlotDto) {
        val subName = slot.subject?.subjectName ?: "class"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Remove Scheduled Class")
            .setMessage("Remove $subName (${slot.dayName} ${slot.startTime}-${slot.endTime}) from schedule?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->
                viewModel.deleteSlot(slot._id)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
