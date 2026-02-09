package com.example.appkwc

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityCalendarBinding
import com.example.appkwc.databinding.CalendarDayLayoutBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.kizitonwose.calendar.core.CalendarDay
import com.kizitonwose.calendar.core.DayPosition
import com.kizitonwose.calendar.core.daysOfWeek
import com.kizitonwose.calendar.view.MonthDayBinder
import com.kizitonwose.calendar.view.ViewContainer
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// 1. La clase ahora implementa la interfaz del adaptador.
class CalendarActivity : AppCompatActivity(), EventAdapter.OnEventInteractionListener {

    private lateinit var binding: ActivityCalendarBinding
    private lateinit var db: FirebaseFirestore
    private var selectedDate: LocalDate? = null
    private var allEvents = mapOf<LocalDate, List<Event>>()
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private var userRole: String? = null // Variable para guardar el rol

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCalendarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbar: Toolbar = binding.toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Calendario"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = FirebaseFirestore.getInstance()
        userRole = intent.getStringExtra("USER_ROLE") // Se obtiene el rol

        binding.eventsRecyclerView.layoutManager = LinearLayoutManager(this)

        if (userRole == "Director" || userRole == "Área Administrativa") {
            binding.addEventButton.visibility = View.VISIBLE
            binding.addEventButton.setOnClickListener { showAddEventDialog(null) }
        } else {
            binding.addEventButton.visibility = View.GONE
        }

        listenForEventChanges()

        val daysOfWeek = daysOfWeek()
        val currentMonth = YearMonth.now()
        val startMonth = currentMonth.minusMonths(100)
        val endMonth = currentMonth.plusMonths(100)

        binding.calendarView.setup(startMonth, endMonth, daysOfWeek.first())
        binding.calendarView.scrollToMonth(currentMonth)

        class DayViewContainer(view: View) : ViewContainer(view) {
            lateinit var day: CalendarDay
            val binding = CalendarDayLayoutBinding.bind(view)
            init {
                view.setOnClickListener {
                    if (day.position == DayPosition.MonthDate) {
                        dateClicked(day.date)
                    }
                }
            }
        }

        binding.calendarView.dayBinder = object : MonthDayBinder<DayViewContainer> {
            override fun create(view: View) = DayViewContainer(view)
            override fun bind(container: DayViewContainer, day: CalendarDay) {
                container.day = day
                val textView = container.binding.calendarDayText
                val dotView = container.binding.eventDotView
                textView.text = day.date.dayOfMonth.toString()
                textView.background = null
                dotView.visibility = View.INVISIBLE

                if (day.position == DayPosition.MonthDate) {
                    textView.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.kwc_text_dark))
                    val dayEvents = allEvents[day.date]
                    if (!dayEvents.isNullOrEmpty()) {
                        dotView.visibility = View.VISIBLE
                        val colorRes = when (dayEvents.first().color) {
                            "green" -> R.color.course_green
                            "red" -> R.color.course_red
                            "yellow" -> R.color.course_yellow
                            else -> R.color.course_blue
                        }
                        (dotView.background as GradientDrawable).setColor(ContextCompat.getColor(this@CalendarActivity, colorRes))
                    }
                    if (day.date == selectedDate) {
                        textView.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.kwc_white))
                        textView.setBackgroundResource(R.drawable.calendar_day_selected_bg)
                    }
                } else {
                    textView.setTextColor(ContextCompat.getColor(this@CalendarActivity, R.color.kwc_calendar_gray))
                }
            }
        }

        binding.calendarView.monthScrollListener = { month ->
            val title = "${month.yearMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() }} de ${month.yearMonth.year}"
            binding.monthYearTextView.text = title
            updateEventsTitle(month.yearMonth)
        }

        binding.nextMonthButton.setOnClickListener { binding.calendarView.findFirstVisibleMonth()?.let { binding.calendarView.smoothScrollToMonth(it.yearMonth.plusMonths(1)) } }
        binding.previousMonthButton.setOnClickListener { binding.calendarView.findFirstVisibleMonth()?.let { binding.calendarView.smoothScrollToMonth(it.yearMonth.minusMonths(1)) } }

        dateClicked(LocalDate.now())
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    private fun listenForEventChanges() {
        db.collection("events").addSnapshotListener { snapshot, e ->
            if (e != null) {
                Toast.makeText(this, "Error al cargar eventos: ${e.message}", Toast.LENGTH_SHORT).show()
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val eventsList = snapshot.toObjects(Event::class.java)
                allEvents = eventsList.groupBy { LocalDate.parse(it.date, dateFormatter) }
                binding.calendarView.notifyCalendarChanged()
                updateEventsForDate(selectedDate)
            }
        }
    }

    // 2. Se reutiliza el diálogo para crear o editar un evento.
    private fun showAddEventDialog(eventToEdit: Event?) {
        val date = selectedDate ?: run {
            Toast.makeText(this, "Por favor, seleccione un día.", Toast.LENGTH_SHORT).show()
            return
        }
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_event, null)
        val eventTitleEditText = dialogView.findViewById<EditText>(R.id.eventTitleEditText)
        val eventTimeEditText = dialogView.findViewById<EditText>(R.id.eventTimeEditText)

        // Si es una edición, se rellenan los campos.
        eventToEdit?.let {
            eventTitleEditText.setText(it.name)
            eventTimeEditText.setText(it.time)
        }

        AlertDialog.Builder(this)
            .setTitle(if (eventToEdit == null) "Añadir Nuevo Evento" else "Editar Evento")
            .setView(dialogView)
            .setPositiveButton("Guardar") { _, _ ->
                val title = eventTitleEditText.text.toString()
                if (title.isBlank()) {
                    Toast.makeText(this, "El título no puede estar vacío", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val time = eventTimeEditText.text.toString().takeIf { it.isNotBlank() }

                if (eventToEdit == null) {
                    // Lógica para crear un nuevo evento
                    val newEventId = db.collection("events").document().id
                    val newEvent = Event(id = newEventId, name = title, date = date.format(dateFormatter), color = "blue", time = time)
                    db.collection("events").document(newEventId).set(newEvent)
                        .addOnSuccessListener { Toast.makeText(this, "Evento guardado", Toast.LENGTH_SHORT).show() }
                        .addOnFailureListener { e -> Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show() }
                } else {
                    // Lógica para actualizar un evento existente
                    val updatedData = mapOf("name" to title, "time" to time)
                    db.collection("events").document(eventToEdit.id).update(updatedData)
                        .addOnSuccessListener { Toast.makeText(this, "Evento actualizado", Toast.LENGTH_SHORT).show() }
                        .addOnFailureListener { e -> Toast.makeText(this, "Error al actualizar: ${e.message}", Toast.LENGTH_SHORT).show() }
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()
            .show()
    }

    // 3. Implementación de los métodos de la interfaz.
    override fun onEditEvent(event: Event) {
        showAddEventDialog(event)
    }

    override fun onDeleteEvent(event: Event) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar Eliminación")
            .setMessage("¿Estás seguro de que deseas eliminar el evento '${event.name}'?")
            .setPositiveButton("Eliminar") { _, _ ->
                db.collection("events").document(event.id).delete()
                    .addOnSuccessListener { Toast.makeText(this, "Evento eliminado", Toast.LENGTH_SHORT).show() }
                    .addOnFailureListener { e -> Toast.makeText(this, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun dateClicked(date: LocalDate) {
        val oldDate = selectedDate
        selectedDate = date
        oldDate?.let { binding.calendarView.notifyDateChanged(it) }
        binding.calendarView.notifyDateChanged(date)
        updateEventsForDate(date)
    }

    private fun updateEventsForDate(date: LocalDate?) {
        val dayEvents = if (date == null) emptyList() else allEvents[date] ?: emptyList()
        // 4. Se pasa el rol y el listener al adaptador.
        binding.eventsRecyclerView.adapter = EventAdapter(dayEvents, userRole, this)
        date?.let { updateEventsTitle(YearMonth.from(it)) }
    }

    private fun updateEventsTitle(month: YearMonth) {
        val monthName = month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        binding.eventsTitleTextView.text = "Eventos de $monthName"
    }
}
