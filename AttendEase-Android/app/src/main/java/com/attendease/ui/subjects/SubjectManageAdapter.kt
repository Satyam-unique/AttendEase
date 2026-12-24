package com.attendease.ui.subjects

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.attendease.R
import com.attendease.data.models.SubjectDto
import com.attendease.databinding.ItemSubjectManageBinding
import java.util.Locale

class SubjectManageAdapter(
    private val onCalculatorClick: (SubjectDto) -> Unit,
    private val onEditClick: (SubjectDto) -> Unit,
    private val onDeleteClick: (SubjectDto) -> Unit
) : ListAdapter<SubjectDto, SubjectManageAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSubjectManageBinding.inflate(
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
        private val binding: ItemSubjectManageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SubjectDto) {
            val ctx = binding.root.context
            binding.tvManageSubjectName.text = item.subjectName
            binding.tvManageSubjectCode.text = item.subjectCode
            binding.tvManageSubjectType.text = item.subjectType.uppercase(Locale.US)

            val isPractical = item.subjectType == "Practical"
            val accentColor = ContextCompat.getColor(
                ctx,
                if (isPractical) R.color.md_secondary else R.color.md_primary
            )
            val pillBg = ContextCompat.getColor(
                ctx,
                if (isPractical) R.color.md_secondary_container else R.color.md_primary_container
            )
            val pillFg = ContextCompat.getColor(
                ctx,
                if (isPractical) R.color.md_on_secondary_container else R.color.md_on_primary_container
            )
            binding.viewSubjectTypeBar.backgroundTintList = ColorStateList.valueOf(accentColor)
            binding.tvManageSubjectType.backgroundTintList = ColorStateList.valueOf(pillBg)
            binding.tvManageSubjectType.setTextColor(pillFg)

            val pct = item.attendancePercentage
            binding.tvManageSubjectStats.text = if (pct == null || item.totalClasses == 0) {
                ctx.getString(R.string.no_classes_yet)
            } else {
                String.format(
                    Locale.US,
                    "%.1f%%  •  Present: %d  •  Absent: %d  •  Total: %d",
                    pct,
                    item.presentClasses,
                    item.absentClasses,
                    item.totalClasses
                )
            }

            binding.btnSubjectCalc.setOnClickListener { onCalculatorClick(item) }
            binding.btnEditSubject.setOnClickListener { onEditClick(item) }
            binding.btnDeleteSubject.setOnClickListener { onDeleteClick(item) }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<SubjectDto>() {
        override fun areItemsTheSame(oldItem: SubjectDto, newItem: SubjectDto) =
            oldItem._id == newItem._id

        override fun areContentsTheSame(oldItem: SubjectDto, newItem: SubjectDto) =
            oldItem == newItem
    }
}
