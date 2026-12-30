package com.attendease.ui.attendance

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.attendease.R
import com.attendease.databinding.ItemClassAttendanceToggleBinding

data class ClassToggleItem(
    val recordId: String? = null,
    val classNumber: Int,
    val classCount: Int = 1,
    var status: String = "Present"
)

class ClassToggleAdapter(
    private val onStatusChanged: (ClassToggleItem, String) -> Unit
) : RecyclerView.Adapter<ClassToggleAdapter.ToggleViewHolder>() {

    private val items = mutableListOf<ClassToggleItem>()

    fun submitItems(newItems: List<ClassToggleItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun currentItems(): List<ClassToggleItem> = items.toList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ToggleViewHolder {
        val binding = ItemClassAttendanceToggleBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ToggleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ToggleViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ToggleViewHolder(
        private val binding: ItemClassAttendanceToggleBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ClassToggleItem) {
            val countTag = if (item.classCount > 1) " (${item.classCount} classes)" else ""
            binding.tvClassLabel.text = "Class ${item.classNumber}$countTag"

            binding.toggleStatus.clearOnButtonCheckedListeners()
            val checkedId = when (item.status) {
                "Absent" -> R.id.btn_absent
                "Cancelled" -> R.id.btn_cancel
                else -> R.id.btn_present
            }
            binding.toggleStatus.check(checkedId)
            applyButtonColors(item.status)

            binding.toggleStatus.addOnButtonCheckedListener { _, id, isChecked ->
                if (isChecked) {
                    val newStatus = when (id) {
                        R.id.btn_absent -> "Absent"
                        R.id.btn_cancel -> "Cancelled"
                        else -> "Present"
                    }
                    if (item.status != newStatus) {
                        item.status = newStatus
                        applyButtonColors(newStatus)
                        onStatusChanged(item, newStatus)
                    }
                }
            }
        }

        private fun applyButtonColors(status: String) {
            val ctx = binding.root.context
            val surfaceColor = ContextCompat.getColor(ctx, R.color.md_surface)
            val defaultText = ContextCompat.getColor(ctx, R.color.md_on_surface_variant)

            binding.btnPresent.backgroundTintList = ColorStateList.valueOf(surfaceColor)
            binding.btnPresent.setTextColor(defaultText)
            binding.btnAbsent.backgroundTintList = ColorStateList.valueOf(surfaceColor)
            binding.btnAbsent.setTextColor(defaultText)
            binding.btnCancel.backgroundTintList = ColorStateList.valueOf(surfaceColor)
            binding.btnCancel.setTextColor(defaultText)

            when (status) {
                "Present" -> {
                    binding.btnPresent.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_present_bg))
                    binding.btnPresent.setTextColor(ContextCompat.getColor(ctx, R.color.status_present))
                }
                "Absent" -> {
                    binding.btnAbsent.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_absent_bg))
                    binding.btnAbsent.setTextColor(ContextCompat.getColor(ctx, R.color.status_absent))
                }
                "Cancelled" -> {
                    binding.btnCancel.backgroundTintList =
                        ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_warning_bg))
                    binding.btnCancel.setTextColor(ContextCompat.getColor(ctx, R.color.status_warning))
                }
            }
        }
    }
}
