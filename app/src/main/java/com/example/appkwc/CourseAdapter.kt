package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.appkwc.databinding.CourseListItemBinding

class CourseAdapter(
    private var courses: List<Course>,
    private val userRole: String,
    private val onItemClick: (Course) -> Unit,
    private val onEditClick: (Course) -> Unit,
    private val onDeleteClick: (Course) -> Unit
) : RecyclerView.Adapter<CourseAdapter.CourseViewHolder>() {

    private val colors = listOf(
        R.color.course_blue,
        R.color.course_red,
        R.color.course_green,
        R.color.course_purple,
        R.color.course_orange
    )

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CourseViewHolder {
        val binding = CourseListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CourseViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CourseViewHolder, position: Int) {
        val course = courses[position]
        val colorRes = colors[position % colors.size]
        // Pasamos toda la información necesaria al ViewHolder para que la "pinte"
        holder.bind(course, colorRes, userRole, onItemClick, onEditClick, onDeleteClick)
    }

    override fun getItemCount(): Int = courses.size

    fun updateCourses(newCourses: List<Course>) {
        this.courses = newCourses
        notifyDataSetChanged()
    }

    // El ViewHolder ahora es más "tonto" y seguro. Solo pinta lo que le dicen.
    class CourseViewHolder(private val binding: CourseListItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(
            course: Course,
            colorResId: Int,
            userRole: String,
            onItemClick: (Course) -> Unit,
            onEditClick: (Course) -> Unit,
            onDeleteClick: (Course) -> Unit
        ) {
            // 1. Pintar los datos del curso
            binding.courseNameTextView.text = course.name
            binding.teacherNameTextView.text = "Profesor: ${course.teacher}"

            val color = ContextCompat.getColor(itemView.context, colorResId)
            binding.courseNameTextView.setBackgroundColor(color)

            // 2. Configurar el clic principal de la tarjeta. Se hace CADA VEZ, asegurando que es correcto.
            itemView.setOnClickListener { onItemClick(course) }

            // 3. Configurar la visibilidad y clics de los botones de admin
            if (userRole == "Área Administrativa") {
                binding.adminActionsLayout.visibility = View.VISIBLE
                binding.editCourseButton.setOnClickListener { onEditClick(course) }
                binding.deleteCourseButton.setOnClickListener { onDeleteClick(course) }
            } else {
                binding.adminActionsLayout.visibility = View.GONE
            }
        }
    }
}
