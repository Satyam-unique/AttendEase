package com.attendease.ui.dashboard

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.DashboardData
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentDashboardBinding
import com.attendease.utils.DateUtils
import com.attendease.viewmodel.DashboardViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import java.util.Locale
import kotlin.math.roundToInt

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private lateinit var subjectAdapter: SubjectCardAdapter
    private lateinit var todayScheduleAdapter: TodayScheduleAdapter
    private var hasActiveSemester = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        todayScheduleAdapter = TodayScheduleAdapter { slot, status ->
            viewModel.markScheduledClass(slot._id, DateUtils.todayIso(), status)
        }
        binding.rvTodayClasses.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTodayClasses.adapter = todayScheduleAdapter

        subjectAdapter = SubjectCardAdapter { subjectCard ->
            findNavController().navigate(
                R.id.action_dashboard_to_calculator,
                bundleOf("subjectId" to subjectCard._id)
            )
        }
        binding.rvSubjectCards.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSubjectCards.adapter = subjectAdapter

        binding.swipeRefreshDashboard.setOnRefreshListener {
            viewModel.loadDashboard(date = DateUtils.todayIso(), force = true)
        }

        binding.chipActiveSemester.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_semesters)
        }

        binding.btnOpenSchedule.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_schedule)
        }

        binding.btnUploadScheduleCta.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_schedule)
        }

        binding.btnQuickMark.setOnClickListener {
            requireActivity()
                .findViewById<BottomNavigationView>(R.id.bottom_navigation)
                .selectedItemId = R.id.markAttendanceFragment
        }

        binding.btnOpenCalculator.setOnClickListener {
            findNavController().navigate(R.id.action_dashboard_to_calculator)
        }

        binding.btnEmptyAction.setOnClickListener {
            if (!hasActiveSemester) {
                findNavController().navigate(R.id.action_dashboard_to_semesters)
            } else {
                requireActivity()
                    .findViewById<BottomNavigationView>(R.id.bottom_navigation)
                    .selectedItemId = R.id.subjectsFragment
            }
        }

        viewModel.getCachedUser()?.let { user ->
            binding.tvGreeting.text = "Hello, ${user.name.substringBefore(" ")}"
            binding.tvStudentMeta.text = "${user.course} • ${user.studentId}"
        }

        viewModel.cachedDashboard.observe(viewLifecycleOwner) { cached ->
            if (cached != null && viewModel.dashboardState.value !is Resource.Success) {
                renderDashboard(cached)
            }
        }
        viewModel.loadCachedDashboard(DateUtils.todayIso())

        viewModel.dashboardState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.swipeRefreshDashboard.isRefreshing = true
                }
                is Resource.Success -> {
                    binding.swipeRefreshDashboard.isRefreshing = false
                    renderDashboard(state.data)
                }
                is Resource.Error -> {
                    binding.swipeRefreshDashboard.isRefreshing = false
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.markSlotState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Success -> {
                    viewModel.clearMarkSlotState()
                    Snackbar.make(binding.root, state.data, Snackbar.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    viewModel.clearMarkSlotState()
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
                else -> Unit
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadDashboard(date = DateUtils.todayIso())
    }

    private fun renderDashboard(data: DashboardData) {
        val ctx = requireContext()
        val firstName = data.user.name.trim().substringBefore(" ")
        binding.tvGreeting.text = "Hello, $firstName"
        binding.tvStudentMeta.text = "${data.user.course} • ${data.user.studentId}"
        binding.tvTargetBadge.text = "Target: ${data.user.attendanceTarget}%"

        val sem = data.activeSemester
        hasActiveSemester = sem != null
        binding.chipActiveSemester.text = if (sem != null) {
            "Sem ${sem.semesterNumber} • ${sem.academicYear}"
        } else {
            "No Active Sem"
        }

        // Render Today's Classes automatically matched by date & day of week
        val schedule = data.todaySchedule
        if (schedule != null) {
            binding.tvTodayDateLabel.text =
                "${schedule.dayName}, ${DateUtils.formatDisplayDate(schedule.date)}"
            if (schedule.slots.isEmpty()) {
                binding.tvTodayProgressBadge.visibility = View.GONE
                binding.cardEmptyTodaySchedule.visibility = View.VISIBLE
                binding.tvEmptyTodayMessage.text =
                    "No classes scheduled for ${schedule.dayName}. Upload or edit your timetable to see classes here."
                todayScheduleAdapter.submitList(emptyList())
            } else {
                val markedCount = schedule.slots.count { it.isMarked }
                binding.tvTodayProgressBadge.visibility = View.VISIBLE
                binding.tvTodayProgressBadge.text = "$markedCount / ${schedule.slots.size} marked"
                binding.cardEmptyTodaySchedule.visibility = View.GONE
                todayScheduleAdapter.submitList(schedule.slots)
            }
        } else {
            binding.tvTodayProgressBadge.visibility = View.GONE
            binding.tvTodayDateLabel.text = DateUtils.formatDisplayDate(DateUtils.todayIso())
            binding.cardEmptyTodaySchedule.visibility = View.VISIBLE
            todayScheduleAdapter.submitList(emptyList())
        }

        val overall = data.overall
        binding.tvTotalClasses.text = overall.totalClasses.toString()
        binding.tvPresentClasses.text = overall.presentClasses.toString()
        binding.tvAbsentClasses.text = overall.absentClasses.toString()

        val overallPct = overall.attendancePercentage
        if (overallPct == null || overall.totalClasses == 0) {
            binding.tvOverallPercentage.text = getString(R.string.no_classes_yet)
            binding.tvOverallPercentage.textSize = 24f
            binding.progressOverall.progress = 0
            binding.progressOverall.setIndicatorColor(Color.parseColor("#CBD5E1"))
        } else {
            binding.tvOverallPercentage.textSize = 36f
            binding.tvOverallPercentage.text = String.format(Locale.US, "%.1f%%", overallPct)
            binding.progressOverall.progress = overallPct.roundToInt().coerceIn(0, 100)
            val heroIndicatorColor = when (overall.status) {
                "SATISFACTORY" -> Color.parseColor("#86EFAC")
                "WARNING" -> Color.parseColor("#FDE68A")
                else -> Color.parseColor("#FCA5A5")
            }
            binding.progressOverall.setIndicatorColor(heroIndicatorColor)
        }

        if (data.warnings.isNotEmpty()) {
            binding.cardWarnings.visibility = View.VISIBLE
            binding.tvWarningsList.text = data.warnings.joinToString("\n") { w ->
                val needText = if (w.isTargetReachable && w.classesNeeded != null) {
                    "Attend ${w.classesNeeded} next classes"
                } else {
                    "Target 100% unreachable"
                }
                "• ${w.subjectName}: ${String.format(Locale.US, "%.1f%%", w.attendancePercentage)} ($needText)"
            }
        } else {
            binding.cardWarnings.visibility = View.GONE
        }

        if (data.subjects.isEmpty()) {
            binding.cardEmptyDashboard.visibility = View.VISIBLE
            if (!hasActiveSemester) {
                binding.tvEmptyDashboardMessage.text =
                    "No active semester yet. Create a semester first or upload your schedule."
                binding.btnEmptyAction.text = "Set Up Semester"
            } else {
                binding.tvEmptyDashboardMessage.text =
                    "No subjects added for Semester ${sem?.semesterNumber}. Add subjects or upload your schedule!"
                binding.btnEmptyAction.text = "Add Subjects"
            }
            subjectAdapter.submitList(emptyList())
        } else {
            binding.cardEmptyDashboard.visibility = View.GONE
            subjectAdapter.submitList(data.subjects)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
