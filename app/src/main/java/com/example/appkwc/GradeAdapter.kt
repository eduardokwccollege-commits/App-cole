package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GradeAdapter(
    private val grades: List<String>,
    private val onItemClicked: (String) -> Unit
) : RecyclerView.Adapter<GradeAdapter.GradeViewHolder>() {

    class GradeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val gradeNameTextView: TextView = view.findViewById(R.id.tv_grade_name)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GradeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grade, parent, false)
        return GradeViewHolder(view)
    }

    override fun onBindViewHolder(holder: GradeViewHolder, position: Int) {
        val grade = grades[position]
        holder.gradeNameTextView.text = grade
        holder.itemView.setOnClickListener { onItemClicked(grade) }
    }

    override fun getItemCount() = grades.size
}
