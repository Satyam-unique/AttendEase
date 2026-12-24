package com.attendease.ui.dashboard

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.R
import com.attendease.data.models.SubjectDashboardCardDto
import com.attendease.databinding.ItemSubjectCardBinding
import java.util.Locale
import kotlin.math.roundToInt

class SubjectCardAdapter(
    private val onSubjectClick: (SubjectDashboardCardDto) -> Unit
) : ListAdapter<SubjectDashboardCardDto, SubjectCardAdapter.SubjectViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val binding = ItemSubjectCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SubjectViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SubjectViewHolder(
        private val binding: ItemSubjectCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SubjectDashboardCardDto) {
            val ctx = binding.root.context
            binding.tvSubjectName.text = item.subjectName
            binding.tvSubjectCodeType.text = "${item.subjectCode} • ${item.subjectType}"

            val pct = item.attendancePercentage
            if (pct == null || item.totalClasses == 0) {
                binding.tvSubjectPercentage.text = ctx.getString(R.string.no_classes_yet)
                binding.tvSubjectPercentage.setTextColor(
                    ContextCompat.getColor(ctx, R.color.md_on_surface_variant)
                )
                binding.tvSubjectPercentage.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.md_surface_variant))
                binding.progressSubject.progress = 0
                binding.progressSubject.setIndicatorColor(
                    ContextCompat.getColor(ctx, R.color.md_outline)
                )
                binding.tvSubjectCounts.text = "Present: 0  •  Absent: 0  •  Total: 0"
                binding.tvSubjectAdvice.text = "Tap for calculator"
                binding.tvSubjectAdvice.setTextColor(
                    ContextCompat.getColor(ctx, R.color.md_on_surface_variant)
                )
            } else {
                binding.tvSubjectPercentage.text = String.format(Locale.US, "%.1f%%", pct)
                binding.progressSubject.progress = pct.roundToInt().coerceIn(0, 100)

                val (fgRes, bgRes) = when (item.status) {
                    "SATISFACTORY" -> R.color.status_present to R.color.status_present_bg
                    "WARNING" -> R.color.status_warning to R.color.status_warning_bg
                    else -> R.color.status_absent to R.color.status_absent_bg
                }

                val indicatorColor = ContextCompat.getColor(ctx, fgRes)
                val pillBgColor = ContextCompat.getColor(ctx, bgRes)

                binding.tvSubjectPercentage.setTextColor(indicatorColor)
                binding.tvSubjectPercentage.backgroundTintList = ColorStateList.valueOf(pillBgColor)
                binding.progressSubject.setIndicatorColor(indicatorColor)

                binding.tvSubjectCounts.text =
                    "P: ${item.presentClasses}  •  A: ${item.absentClasses}  •  Total: ${item.totalClasses}"

                val calc = item.calculator
                binding.tvSubjectAdvice.setTextColor(indicatorColor)
                binding.tvSubjectAdvice.text = when {
                    calc.isTargetAchieved && calc.canMiss > 0 ->
                        "Can miss ${calc.canMiss}"
                    calc.isTargetAchieved ->
                        "On track"
                    !calc.isTargetReachable ->
                        "100% unreachable"
                    else ->
                        "Need ${calc.classesNeeded} more"
                }
            }

            binding.root.setOnClickListener { onSubjectClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<SubjectDashboardCardDto>() {
        override fun areItemsTheSame(
            oldItem: SubjectDashboardCardDto,
            newItem: SubjectDashboardCardDto
        ) = oldItem._id == newItem._id

        override fun areContentsTheSame(
            oldItem: SubjectDashboardCardDto,
            newItem: SubjectDashboardCardDto
        ) = oldItem == newItem
    }
}
