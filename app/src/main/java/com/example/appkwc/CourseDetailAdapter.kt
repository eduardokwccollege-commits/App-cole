package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView

class CourseDetailAdapter(
    private val items: MutableList<CourseDetailItem>,
    private val userRole: String?,
    private val onWeekClicked: (WeekItem, Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_BIMESTER = 0
        private const val TYPE_WEEK = 1
        private const val TYPE_MATERIAL = 2
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is BimesterItem -> TYPE_BIMESTER
            is WeekItem -> TYPE_WEEK
            is MaterialItem -> TYPE_MATERIAL
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_BIMESTER -> BimesterViewHolder(inflater.inflate(R.layout.bimester_item, parent, false))
            TYPE_WEEK -> WeekViewHolder(inflater.inflate(R.layout.week_item, parent, false))
            TYPE_MATERIAL -> MaterialViewHolder(inflater.inflate(R.layout.course_material_item, parent, false))
            else -> throw IllegalArgumentException("Invalid view type")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is BimesterItem -> (holder as BimesterViewHolder).bind(item)
            is WeekItem -> (holder as WeekViewHolder).bind(item, position)
            is MaterialItem -> (holder as MaterialViewHolder).bind(item)
        }
    }

    override fun getItemCount(): Int = items.size

    inner class BimesterViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.bimesterTitleTextView)
        fun bind(item: BimesterItem) {
            title.text = item.title
        }
    }

    inner class WeekViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.weekTitleTextView)
        private val expandIcon: ImageView = itemView.findViewById(R.id.expandIcon)
        private val uploadButton: ImageView = itemView.findViewById(R.id.uploadButton)

        fun bind(item: WeekItem, position: Int) {
            title.text = item.title
            expandIcon.rotation = if (item.isExpanded) 180f else 0f

            // Show upload button only for specific roles
            if (userRole == "Área Administrativa" || userRole == "Director" || userRole == "Profesor") {
                uploadButton.visibility = View.VISIBLE
                uploadButton.setOnClickListener {
                    Toast.makeText(itemView.context, "Subir archivo para ${item.title}", Toast.LENGTH_SHORT).show()
                }
            } else {
                uploadButton.visibility = View.GONE
            }

            itemView.setOnClickListener {
                onWeekClicked(item, position)
            }
        }
    }

    inner class MaterialViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.materialTitleTextView)
        private val icon: ImageView = itemView.findViewById(R.id.materialIcon)
        private val dueDate: TextView = itemView.findViewById(R.id.dueDateTextView)

        fun bind(item: MaterialItem) {
            title.text = item.title
            icon.setImageResource(item.icon)
            if (item.dueDate != null) {
                dueDate.visibility = View.VISIBLE
                dueDate.text = item.dueDate
            } else {
                dueDate.visibility = View.GONE
            }
        }
    }
}
