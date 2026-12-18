package com.attendease.ui.semesters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.data.models.SemesterDto
import com.attendease.databinding.ItemSemesterBinding

class SemesterAdapter(
    private val onActivateClick: (SemesterDto) -> Unit,
    private val onEditClick: (SemesterDto) -> Unit,
    private val onDeleteClick: (SemesterDto) -> Unit
) : ListAdapter<SemesterDto, SemesterAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSemesterBinding.inflate(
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
        private val binding: ItemSemesterBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SemesterDto) {
            binding.tvSemesterTitle.text = "Semester ${item.semesterNumber}"
            binding.tvSemesterSubtitle.text =
                "${item.academicYear}  •  ${item.subjectCount} subject${if (item.subjectCount == 1) "" else "s"}"

            binding.tvActiveBadge.visibility = if (item.isActive) View.VISIBLE else View.GONE
            binding.btnActivateSemester.visibility = if (item.isActive) View.GONE else View.VISIBLE

            binding.btnActivateSemester.setOnClickListener { onActivateClick(item) }
            binding.btnEditSemester.setOnClickListener { onEditClick(item) }
            binding.btnDeleteSemester.setOnClickListener { onDeleteClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<SemesterDto>() {
        override fun areItemsTheSame(oldItem: SemesterDto, newItem: SemesterDto) =
            oldItem._id == newItem._id

        override fun areContentsTheSame(oldItem: SemesterDto, newItem: SemesterDto) =
            oldItem == newItem
    }
}
