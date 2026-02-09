package com.example.appkwc

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appkwc.databinding.AttendanceStudentItemBinding

class StudentAttendanceAdapter(
    private val students: List<User>,
    private val onStatusSelected: (User, String) -> Unit
) : RecyclerView.Adapter<StudentAttendanceAdapter.StudentViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
        val binding = AttendanceStudentItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StudentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
        val student = students[position]
        holder.bind(student)
    }

    override fun getItemCount(): Int = students.size

    inner class StudentViewHolder(private val binding: AttendanceStudentItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(student: User) {
            binding.studentNameTextView.text = student.username
            binding.studentGradeTextView.text = student.grade ?: "Sin grado"

            // Botones de asistencia
            binding.presentButton.setOnClickListener { onStatusSelected(student, "Presente") }
            binding.absentButton.setOnClickListener { onStatusSelected(student, "Ausente") }
            binding.lateButton.setOnClickListener { onStatusSelected(student, "Tardanza") }

            // Clic en toda la tarjeta del alumno para ver su historial
            itemView.setOnClickListener {
                val context = itemView.context
                val intent = Intent(context, StudentAttendanceHistoryActivity::class.java).apply {
                    putExtra("STUDENT_ID", student.id)
                    putExtra("STUDENT_NAME", student.username)
                }
                context.startActivity(intent)
            }
        }
    }
}
