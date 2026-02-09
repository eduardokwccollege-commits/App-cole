package com.example.appkwc

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox

class AssignGradesAdapter(
    private val allGrades: List<String>,
    private val currentlyAssignedGrades: List<String>
) : RecyclerView.Adapter<AssignGradesAdapter.GradeAssignViewHolder>() {

    // Este set contendrá los grados que el admin ha seleccionado en la UI
    val selectedGrades = currentlyAssignedGrades.toMutableSet()

    class GradeAssignViewHolder(val checkbox: MaterialCheckBox) : RecyclerView.ViewHolder(checkbox)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GradeAssignViewHolder {
        val checkbox = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_grade_assign, parent, false) as MaterialCheckBox
        return GradeAssignViewHolder(checkbox)
    }

    override fun onBindViewHolder(holder: GradeAssignViewHolder, position: Int) {
        val grade = allGrades[position]
        holder.checkbox.text = grade
        holder.checkbox.isChecked = selectedGrades.contains(grade)

        holder.checkbox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedGrades.add(grade)
            } else {
                selectedGrades.remove(grade)
            }
        }
    }

    override fun getItemCount() = allGrades.size
}
