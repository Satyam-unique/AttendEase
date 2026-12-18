package com.attendease.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.R
import com.attendease.data.models.AttendanceRecordDto
import com.attendease.databinding.ItemAttendanceHistoryBinding
import com.attendease.utils.DateUtils

class AttendanceHistoryAdapter(
    private val onEditClick: (AttendanceRecordDto) -> Unit,
    private val onDeleteClick: (AttendanceRecordDto) -> Unit
) : ListAdapter<AttendanceRecordDto, AttendanceHistoryAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceHistoryBinding.inflate(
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
        private val binding: ItemAttendanceHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AttendanceRecordDto) {
            val ctx = binding.root.context
            val subjectName = item.subject?.subjectName ?: "Subject"
            val subjectCode = item.subject?.subjectCode ?: ""
            binding.tvHistorySubject.text = if (subjectCode.isNotEmpty()) {
                "$subjectName ($subjectCode)"
            } else {
                subjectName
            }
            binding.tvHistoryMeta.text =
                "${DateUtils.formatDisplayDate(item.date)}  •  Class ${item.classNumber}"

            val isPresent = item.status == "Present"
            val statusColor = ContextCompat.getColor(
                ctx,
                if (isPresent) R.color.status_present else R.color.status_absent
            )
            val statusBg = ContextCompat.getColor(
                ctx,
                if (isPresent) R.color.status_present_bg else R.color.status_absent_bg
            )

            binding.viewStatusIndicator.setBackgroundColor(statusColor)
            binding.tvHistoryStatusBadge.text = item.status
            binding.tvHistoryStatusBadge.setTextColor(statusColor)
            binding.tvHistoryStatusBadge.setBackgroundColor(statusBg)

            binding.btnEditHistory.setOnClickListener { onEditClick(item) }
            binding.btnDeleteHistory.setOnClickListener { onDeleteClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<AttendanceRecordDto>() {
        override fun areItemsTheSame(
            oldItem: AttendanceRecordDto,
            newItem: AttendanceRecordDto
        ) = oldItem._id == newItem._id

        override fun areContentsTheSame(
            oldItem: AttendanceRecordDto,
            newItem: AttendanceRecordDto
        ) = oldItem == newItem
    }
}
