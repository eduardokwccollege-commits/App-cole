package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TeacherSelectionAdapter(
    private val teachers: List<User>,
    private val onItemClicked: (User) -> Unit
) : RecyclerView.Adapter<TeacherSelectionAdapter.TeacherViewHolder>() {

    class TeacherViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val teacherNameTextView: TextView = view.findViewById(R.id.tv_teacher_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeacherViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_teacher_selection, parent, false)
        return TeacherViewHolder(view)
    }

    override fun onBindViewHolder(holder: TeacherViewHolder, position: Int) {
        val teacher = teachers[position]
        holder.teacherNameTextView.text = teacher.username
        holder.itemView.setOnClickListener { onItemClicked(teacher) }
    }

    override fun getItemCount() = teachers.size
}
