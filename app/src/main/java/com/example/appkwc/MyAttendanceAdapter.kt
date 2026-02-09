package com.example.appkwc

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.appkwc.databinding.MyAttendanceItemBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// CORREGIDO: Ahora usa la estructura de datos REAL (AttendanceRecord)
class MyAttendanceAdapter(private val records: List<AttendanceRecord>) : 
    RecyclerView.Adapter<MyAttendanceAdapter.RecordViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val binding = MyAttendanceItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecordViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        holder.bind(records[position])
    }

    override fun getItemCount(): Int = records.size

    class RecordViewHolder(private val binding: MyAttendanceItemBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: AttendanceRecord) {
            // Formateador para la fecha que viene de Firebase (yyyy-MM-dd)
            val dbFormatter = DateTimeFormatter.ISO_LOCAL_DATE
            // Formateador para mostrar la fecha bonita en español
            val displayFormatter = DateTimeFormatter.ofPattern("EEEE, dd 'de' MMMM 'de' yyyy", Locale("es", "ES"))
            
            try {
                val date = LocalDate.parse(record.date, dbFormatter)
                binding.dateTextView.text = date.format(displayFormatter).replaceFirstChar { it.uppercase() }
            } catch (e: Exception) {
                binding.dateTextView.text = record.date // Si falla el parseo, muestra la fecha tal cual
            }
            
            binding.statusTextView.text = record.status

            // Asigna el color de fondo según el estado
            val colorRes = when (record.status.lowercase(Locale.ROOT)) {
                "presente" -> R.color.course_green
                "ausente" -> R.color.course_red
                "tardanza" -> R.color.course_yellow
                else -> android.R.color.darker_gray
            }
            binding.statusTextView.setBackgroundColor(ContextCompat.getColor(itemView.context, colorRes))
        }
    }
}
