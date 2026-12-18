package com.attendease.ui.subjects

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.attendease.AttendEaseApp
import com.attendease.R
import com.attendease.data.models.DashboardData
import com.attendease.data.repository.Resource
import com.attendease.databinding.FragmentCalculatorBinding
import com.attendease.utils.AttendanceCalculatorHelper
import com.attendease.viewmodel.CalculatorViewModel
import com.attendease.viewmodel.ViewModelFactory
import com.google.android.material.snackbar.Snackbar
import java.util.Locale

class CalculatorFragment : Fragment() {

    private var _binding: FragmentCalculatorBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CalculatorViewModel by viewModels {
        ViewModelFactory(requireActivity().application as AttendEaseApp)
    }

    private var dashboardData: DashboardData? = null
    private var selectedSubjectId: String = ""
    private var currentTargetPercent: Int = 75

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCalculatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        selectedSubjectId = arguments?.getString("subjectId").orEmpty()
        currentTargetPercent = viewModel.getDefaultTarget().coerceIn(50, 100)
        binding.sliderCalcTarget.value = currentTargetPercent.toFloat()
        binding.tvCalcTarget.text = "Minimum Target: $currentTargetPercent%"

        binding.toolbarCalculator.setNavigationOnClickListener {
            findNavController().popBackStack()
        }

        binding.sliderCalcTarget.addOnChangeListener { _, value, _ ->
            currentTargetPercent = value.toInt()
            binding.tvCalcTarget.text = "Minimum Target: $currentTargetPercent%"
            recalculateDisplay()
        }

        viewModel.dashboardState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> binding.progressCalc.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressCalc.visibility = View.GONE
                    dashboardData = state.data
                    currentTargetPercent = state.data.user.attendanceTarget.coerceIn(50, 100)
                    binding.sliderCalcTarget.value = currentTargetPercent.toFloat()
                    binding.tvCalcTarget.text = "Minimum Target: $currentTargetPercent%"
                    bindScopeDropdown(state.data)
                    recalculateDisplay()
                }
                is Resource.Error -> {
                    binding.progressCalc.visibility = View.GONE
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        viewModel.loadDashboard()
    }

    private fun bindScopeDropdown(data: DashboardData) {
        val labels = mutableListOf("Overall Attendance")
        labels.addAll(data.subjects.map { "${it.subjectName} (${it.subjectCode})" })

        val dropdownAdapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, labels)
        binding.dropdownCalcScope.setAdapter(dropdownAdapter)

        val initialIdx = if (selectedSubjectId.isBlank()) {
            0
        } else {
            val found = data.subjects.indexOfFirst { it._id == selectedSubjectId }
            if (found >= 0) found + 1 else 0
        }
        binding.dropdownCalcScope.setText(labels[initialIdx], false)

        binding.dropdownCalcScope.setOnItemClickListener { _, _, position, _ ->
            selectedSubjectId = if (position == 0) "" else data.subjects[position - 1]._id
            recalculateDisplay()
        }
    }

    private fun recalculateDisplay() {
        val data = dashboardData ?: return
        val ctx = requireContext()

        val (present, total) = if (selectedSubjectId.isBlank()) {
            data.overall.presentClasses to data.overall.totalClasses
        } else {
            val sub = data.subjects.find { it._id == selectedSubjectId }
            (sub?.presentClasses ?: 0) to (sub?.totalClasses ?: 0)
        }

        val calc = AttendanceCalculatorHelper.calculate(present, total, currentTargetPercent)

        binding.tvCalcCounts.text = "Present: $present  •  Total Conducted: $total"

        if (calc.currentPercentage == null || total == 0) {
            binding.tvCalcCurrentPct.text = getString(R.string.no_classes_yet)
            binding.tvCalcCurrentPct.setTextColor(
                ContextCompat.getColor(ctx, R.color.md_on_surface_variant)
            )
            binding.tvCalcHeadline.text = "No Classes Recorded Yet"
            binding.tvCalcExplanation.text =
                "Attend your next class to establish a 100% baseline above your $currentTargetPercent% target."
            binding.tvCalcNeededValue.text = "1"
            binding.tvCalcMissableValue.text = "0"
            return
        }

        binding.tvCalcCurrentPct.text = String.format(Locale.US, "%.2f%%", calc.currentPercentage)

        when {
            calc.isTargetAchieved -> {
                val green = ContextCompat.getColor(ctx, R.color.status_present)
                binding.tvCalcCurrentPct.setTextColor(green)
                binding.tvCalcHeadline.text = "Target Achieved!"
                binding.tvCalcExplanation.text = if (calc.canMiss > 0) {
                    "You are safely above $currentTargetPercent%. You can miss up to ${calc.canMiss} additional class${if (calc.canMiss == 1) "" else "es"} and still stay at or above $currentTargetPercent%."
                } else {
                    "You meet your $currentTargetPercent% target, with zero buffer classes to miss right now."
                }
                binding.tvCalcNeededValue.text = "0"
                binding.tvCalcMissableValue.text = calc.canMiss.toString()
            }
            !calc.isTargetReachable -> {
                val red = ContextCompat.getColor(ctx, R.color.status_absent)
                binding.tvCalcCurrentPct.setTextColor(red)
                binding.tvCalcHeadline.text = "100% Target Unreachable"
                binding.tvCalcExplanation.text =
                    "Because at least one class was missed ($present/$total), mathematically reaching 100% is no longer possible. Lower the target slider to see recovery steps."
                binding.tvCalcNeededValue.text = "∞"
                binding.tvCalcMissableValue.text = "0"
            }
            else -> {
                val warnColor = ContextCompat.getColor(ctx, R.color.status_warning)
                binding.tvCalcCurrentPct.setTextColor(warnColor)
                binding.tvCalcHeadline.text = "Below Target ($currentTargetPercent%)"
                val needed = calc.classesNeeded ?: 0
                binding.tvCalcExplanation.text =
                    "You need to attend $needed consecutive class${if (needed == 1) "" else "es"} without any absence to bring your attendance to ${String.format(Locale.US, "%.2f%%", ((present + needed).toDouble() / (total + needed)) * 100.0)}."
                binding.tvCalcNeededValue.text = needed.toString()
                binding.tvCalcMissableValue.text = "0"
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
