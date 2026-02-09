package com.example.appkwc

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

class AttendanceAdapter(private var studentList: List<StudentAttendance>) : 
    RecyclerView.Adapter<AttendanceAdapter.AttendanceViewHolder>(), Filterable {

    var studentListFiltered: List<StudentAttendance> = studentList

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AttendanceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.attendance_student_item, parent, false)
        return AttendanceViewHolder(view)
    }

    override fun onBindViewHolder(holder: AttendanceViewHolder, position: Int) {
        holder.bind(studentListFiltered[position])
    }

    override fun getItemCount(): Int = studentListFiltered.size

    class AttendanceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val studentNameTextView: TextView = itemView.findViewById(R.id.studentNameTextView)
        private val studentGradeTextView: TextView = itemView.findViewById(R.id.studentGradeTextView)
        private val statusTextView: TextView = itemView.findViewById(R.id.statusTextView)

        fun bind(student: StudentAttendance) {
            studentNameTextView.text = student.name
            studentGradeTextView.text = student.grade
            statusTextView.text = student.status

            // Set status color
            val color = when (student.status.lowercase(Locale.ROOT)) {
                "presente" -> Color.parseColor("#2ECC71") // Green
                "ausente" -> Color.parseColor("#E74C3C") // Red
                "tardanza" -> Color.parseColor("#F1C40F") // Yellow
                else -> Color.LTGRAY
            }
            val background = statusTextView.background
            DrawableCompat.setTint(background, color)
        }
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val charString = constraint?.toString()?.lowercase(Locale.ROOT) ?: ""
                studentListFiltered = if (charString.isEmpty()) {
                    studentList
                } else {
                    studentList.filter { 
                        it.name.lowercase(Locale.ROOT).contains(charString)
                    }
                }
                return FilterResults().apply { values = studentListFiltered }
            }

            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                studentListFiltered = if (results?.values == null) {
                    ArrayList()
                } else {
                    results.values as List<StudentAttendance>
                }
                notifyDataSetChanged()
            }
        }
    }
}
