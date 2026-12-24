package com.attendease.ui.dashboard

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
            binding.tvTodayTime.text = "${item.startTime} - ${item.endTime}"
            binding.tvTodaySessionType.text = item.sessionType

            val subjectName = item.subject?.subjectName ?: "Subject"
            val subjectCode = item.subject?.subjectCode ?: ""
            binding.tvTodaySubject.text = if (subjectCode.isNotEmpty()) {
                "$subjectCode • $subjectName"
            } else {
                subjectName
            }

            val metaParts = listOfNotNull(
                item.room.takeIf { it.isNotBlank() }?.let { "Room: $it" },
                item.faculty.takeIf { it.isNotBlank() }
            )
            binding.tvTodayMeta.text = metaParts.joinToString("  •  ")
            binding.tvTodayMeta.visibility = if (metaParts.isEmpty()) View.GONE else View.VISIBLE

            if (item.isMarked) {
                // Strictly lock editing from Home page once attendance has been marked
                binding.layoutMarkActions.visibility = View.GONE
                binding.layoutLockedStatus.visibility = View.VISIBLE

                val status = item.markedStatus ?: "Present"
                binding.tvLockedBadge.text = "Marked: $status"
                val (textColor, bgColor) = when (status) {
                    "Present" -> R.color.status_present to R.color.status_present_bg
                    "Absent" -> R.color.status_absent to R.color.status_absent_bg
                    else -> R.color.status_warning to R.color.status_warning_bg
                }
                binding.tvLockedBadge.setTextColor(ContextCompat.getColor(ctx, textColor))
                binding.tvLockedBadge.setBackgroundColor(ContextCompat.getColor(ctx, bgColor))
            } else {
                binding.layoutMarkActions.visibility = View.VISIBLE
                binding.layoutLockedStatus.visibility = View.GONE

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
