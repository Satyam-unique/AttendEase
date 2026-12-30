package com.attendease.ui.dashboard

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.R
import com.attendease.data.models.ScheduleSlotDto
import com.attendease.databinding.ItemTodayClassBinding

class TodayScheduleAdapter(
    private val onMarkSlot: (ScheduleSlotDto, String) -> Unit
) : ListAdapter<ScheduleSlotDto, TodayScheduleAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTodayClassBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(
        private val binding: ItemTodayClassBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ScheduleSlotDto) {
            val ctx = binding.root.context
            val countLabel = if (item.classCount > 1) "  •  ${item.classCount} Classes" else ""
            binding.tvTodayTime.text = "${item.startTime} - ${item.endTime}$countLabel"
            binding.tvTodaySessionType.text = item.sessionType

            val accentColorRes = when (item.sessionType) {
                "Practical" -> R.color.md_secondary
                "Tutorial" -> R.color.status_warning
                else -> R.color.md_primary
            }
            binding.viewSessionAccent.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, accentColorRes))

            val (pillTextRes, pillBgRes) = when (item.sessionType) {
                "Practical" -> R.color.md_on_secondary_container to R.color.md_secondary_container
                "Tutorial" -> R.color.status_warning to R.color.status_warning_bg
                else -> R.color.md_on_primary_container to R.color.md_primary_container
            }
            binding.tvTodaySessionType.setTextColor(ContextCompat.getColor(ctx, pillTextRes))
            binding.tvTodaySessionType.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(ctx, pillBgRes))

            val subjectName = item.subject?.subjectName ?: "Subject"
            val subjectCode = item.subject?.subjectCode ?: ""
            binding.tvTodaySubject.text = if (subjectCode.isNotEmpty()) {
                "$subjectCode • $subjectName"
            } else {
                subjectName
            }

            val metaParts = listOfNotNull(
                item.room.takeIf { it.isNotBlank() }?.let { "Room $it" },
                item.faculty.takeIf { it.isNotBlank() }
            )
            binding.tvTodayMeta.text = metaParts.joinToString("  •  ")
            binding.tvTodayMeta.visibility = if (metaParts.isEmpty()) View.GONE else View.VISIBLE

            if (item.isMarked) {
                binding.layoutMarkActions.visibility = View.GONE
                binding.layoutLockedStatus.visibility = View.VISIBLE

                val status = item.markedStatus ?: "Present"
                val countSuffix = if (item.classCount > 1) " (${item.classCount} classes)" else ""
                binding.tvLockedBadge.text = "Marked: $status$countSuffix"
                val (textColor, bgColor) = when (status) {
                    "Present" -> R.color.status_present to R.color.status_present_bg
                    "Absent" -> R.color.status_absent to R.color.status_absent_bg
                    else -> R.color.status_warning to R.color.status_warning_bg
                }
                binding.tvLockedBadge.setTextColor(ContextCompat.getColor(ctx, textColor))
                binding.tvLockedBadge.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, bgColor))
            } else {
                binding.layoutMarkActions.visibility = View.VISIBLE
                binding.layoutLockedStatus.visibility = View.GONE
                binding.btnMarkPresent.isEnabled = true
                binding.btnMarkAbsent.isEnabled = true
                binding.btnMarkCancel.isEnabled = true

                binding.btnMarkPresent.setOnClickListener {
                    disableButtonsTemporarily()
                    onMarkSlot(item, "Present")
                }
                binding.btnMarkAbsent.setOnClickListener {
                    disableButtonsTemporarily()
                    onMarkSlot(item, "Absent")
                }
                binding.btnMarkCancel.setOnClickListener {
                    disableButtonsTemporarily()
                    onMarkSlot(item, "Cancelled")
                }
            }
        }

        private fun disableButtonsTemporarily() {
            binding.btnMarkPresent.isEnabled = false
            binding.btnMarkAbsent.isEnabled = false
            binding.btnMarkCancel.isEnabled = false
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<ScheduleSlotDto>() {
        override fun areItemsTheSame(oldItem: ScheduleSlotDto, newItem: ScheduleSlotDto) =
            oldItem._id == newItem._id

        override fun areContentsTheSame(oldItem: ScheduleSlotDto, newItem: ScheduleSlotDto) =
            oldItem == newItem
    }
}
