package com.attendease.ui.history

import android.content.res.ColorStateList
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
            val countTag = if (item.classCount > 1) " (${item.classCount} classes)" else ""
            binding.tvHistoryMeta.text =
                "${DateUtils.formatDisplayDate(item.date)}  •  Class ${item.classNumber}$countTag"

            val (colorRes, bgRes) = when (item.status) {
                "Present" -> R.color.status_present to R.color.status_present_bg
                "Absent" -> R.color.status_absent to R.color.status_absent_bg
                else -> R.color.status_warning to R.color.status_warning_bg
            }
            val statusColor = ContextCompat.getColor(ctx, colorRes)
            val statusBg = ContextCompat.getColor(ctx, bgRes)

            binding.viewStatusIndicator.backgroundTintList = ColorStateList.valueOf(statusColor)
            binding.tvHistoryStatusBadge.text = item.status
            binding.tvHistoryStatusBadge.setTextColor(statusColor)
            binding.tvHistoryStatusBadge.backgroundTintList = ColorStateList.valueOf(statusBg)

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
