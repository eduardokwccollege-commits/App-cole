package com.example.appkwc

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView

// 1. El adaptador ahora requiere el rol del usuario y un "listener" para las acciones.
class EventAdapter(
    private val events: List<Event>,
    private val userRole: String?,
    private val listener: OnEventInteractionListener
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    // 2. Interfaz que la Activity implementará para manejar las acciones de la base de datos.
    interface OnEventInteractionListener {
        fun onEditEvent(event: Event)
        fun onDeleteEvent(event: Event)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.event_list_item, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]
        holder.bind(event)

        // 3. Solo se activa la pulsación larga si el usuario es un administrador.
        if (userRole == "Área Administrativa" || userRole == "Director") {
            holder.itemView.setOnLongClickListener {
                showAdminOptions(holder.itemView.context, event)
                true // Indica que el evento ha sido consumido.
            }
        } else {
            // Desactivar la pulsación larga para otros usuarios.
            holder.itemView.isLongClickable = false
        }
    }

    // 4. Muestra un diálogo con las opciones "Editar" y "Eliminar".
    private fun showAdminOptions(context: Context, event: Event) {
        val options = arrayOf("Editar", "Eliminar")
        AlertDialog.Builder(context)
            .setTitle("Opciones de Administrador")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> listener.onEditEvent(event) // Llama a la función de editar.
                    1 -> listener.onDeleteEvent(event) // Llama a la función de eliminar.
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    override fun getItemCount(): Int = events.size

    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val eventNameTextView: TextView = itemView.findViewById(R.id.eventNameTextView)
        private val eventTimeTextView: TextView = itemView.findViewById(R.id.eventTimeTextView)
        private val colorBar: View = itemView.findViewById(R.id.eventColorBar)

        fun bind(event: Event) {
            eventNameTextView.text = event.name

            val colorRes = when (event.color) {
                "green" -> R.color.course_green
                "red" -> R.color.course_red
                "yellow" -> R.color.course_yellow
                else -> R.color.course_blue
            }
            colorBar.setBackgroundResource(colorRes)

            if (event.time != null) {
                eventTimeTextView.visibility = View.VISIBLE
                eventTimeTextView.text = event.time
            } else {
                eventTimeTextView.visibility = View.GONE
            }
        }
    }
}
