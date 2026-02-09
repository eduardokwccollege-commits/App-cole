package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SchoolMenuAdapter(private val dailyMenus: List<DayMenu>) : RecyclerView.Adapter<SchoolMenuAdapter.DayMenuViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayMenuViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.menu_day_item, parent, false)
        return DayMenuViewHolder(view)
    }

    override fun onBindViewHolder(holder: DayMenuViewHolder, position: Int) {
        holder.bind(dailyMenus[position])
    }

    override fun getItemCount(): Int = dailyMenus.size

    class DayMenuViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dayNameTextView: TextView = itemView.findViewById(R.id.dayNameTextView)
        private val breakfastTextView: TextView = itemView.findViewById(R.id.breakfastTextView)
        private val lunchTextView: TextView = itemView.findViewById(R.id.lunchTextView)

        fun bind(dayMenu: DayMenu) {
            // Mostrar la fecha junto al día si existe
            val dayTitle = if (dayMenu.date.isNotBlank()) {
                "${dayMenu.dayName} (${dayMenu.date})"
            } else {
                dayMenu.dayName
            }
            dayNameTextView.text = dayTitle
            
            breakfastTextView.text = dayMenu.breakfast

            // CORREGIDO: Lógica para mostrar el almuerzo
            val lunchItems = listOf(
                dayMenu.starter,
                dayMenu.mainCourse,
                dayMenu.dessert,
                dayMenu.drink
            ).filter { it.isNotBlank() }

            val lunchDescription = if (lunchItems.size == 1 && dayMenu.mainCourse.isNotBlank()) {
                // Si solo hay un plato principal, mostrarlo sin prefijo
                dayMenu.mainCourse
            } else {
                // Si hay varios componentes, mostrar con prefijos
                buildString {
                    if (dayMenu.starter.isNotBlank()) append("Entrada: ${dayMenu.starter}\n")
                    if (dayMenu.mainCourse.isNotBlank()) append("Plato Principal: ${dayMenu.mainCourse}\n")
                    if (dayMenu.dessert.isNotBlank()) append("Postre: ${dayMenu.dessert}\n")
                    if (dayMenu.drink.isNotBlank()) append("Bebida: ${dayMenu.drink}")
                }.trim()
            }

            lunchTextView.text = lunchDescription.ifEmpty { "No especificado" }
        }
    }
}
