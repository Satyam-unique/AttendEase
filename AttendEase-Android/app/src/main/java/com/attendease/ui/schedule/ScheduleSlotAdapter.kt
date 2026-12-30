package com.attendease.ui.schedule

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.data.models.ScheduleSlotDto
import com.attendease.databinding.ItemScheduleSlotBinding

class ScheduleSlotAdapter(
    private val onEditClick: (ScheduleSlotDto) -> Unit,
    private val onDeleteClick: (ScheduleSlotDto) -> Unit
) : ListAdapter<ScheduleSlotDto, ScheduleSlotAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScheduleSlotBinding.inflate(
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
        private val binding: ItemScheduleSlotBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ScheduleSlotDto) {
            val countTag = if (item.classCount > 1) " (${item.classCount} Classes)" else ""
            binding.tvSlotTime.text = "${item.startTime} - ${item.endTime}  •  ${item.sessionType}$countTag"
            val subjectName = item.subject?.subjectName ?: "Subject"
            val subjectCode = item.subject?.subjectCode ?: ""
            binding.tvSlotSubject.text = if (subjectCode.isNotEmpty()) {
                "$subjectCode • $subjectName"
            } else {
                subjectName
            }

            val metaParts = listOfNotNull(
                item.room.takeIf { it.isNotBlank() }?.let { "Room: $it" },
                item.faculty.takeIf { it.isNotBlank() }
            )
            binding.tvSlotMeta.text = metaParts.joinToString("  •  ")
            binding.tvSlotMeta.visibility = if (metaParts.isEmpty()) View.GONE else View.VISIBLE

            binding.btnEditSlot.setOnClickListener { onEditClick(item) }
            binding.btnDeleteSlot.setOnClickListener { onDeleteClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<ScheduleSlotDto>() {
        override fun areItemsTheSame(oldItem: ScheduleSlotDto, newItem: ScheduleSlotDto) =
            oldItem._id == newItem._id

        override fun areContentsTheSame(oldItem: ScheduleSlotDto, newItem: ScheduleSlotDto) =
            oldItem == newItem
    }
}
