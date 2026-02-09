package com.example.appkwc

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.appkwc.databinding.AttendanceHistoryItemBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class AttendanceHistoryAdapter(private val records: List<AttendanceRecord>) : RecyclerView.Adapter<AttendanceHistoryAdapter.HistoryViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = AttendanceHistoryItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(records[position])
    }

    override fun getItemCount(): Int = records.size

    class HistoryViewHolder(private val binding: AttendanceHistoryItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: AttendanceRecord) {
            // --- Asignar datos a las vistas ---
            binding.studentNameTextView.text = record.username
            binding.studentGradeTextView.text = record.grade ?: "Sin grado"
            binding.statusTextView.text = record.status

            // --- Formatear la fecha ---
            val dbFormatter = DateTimeFormatter.ISO_LOCAL_DATE
            val displayFormatter = DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", Locale("es", "ES"))

            try {
                val date = LocalDate.parse(record.date, dbFormatter)
                binding.dateTextView.text = date.format(displayFormatter).replaceFirstChar { it.uppercase() }
            } catch (e: Exception) {
                binding.dateTextView.text = record.date // Fallback
            }

            // --- Asignar color al estado ---
            val colorRes = when (record.status.lowercase(Locale.ROOT)) {
                "presente" -> R.color.course_green
                "ausente" -> R.color.course_red
                "tardanza" -> R.color.course_yellow
                else -> android.R.color.darker_gray
            }
            // Es importante que el drawable original sea un shape para poder mutarlo
            val background = binding.statusTextView.background.mutate()
            if (background is android.graphics.drawable.GradientDrawable) {
                background.setColor(ContextCompat.getColor(itemView.context, colorRes))
            }
        }
    }
}
