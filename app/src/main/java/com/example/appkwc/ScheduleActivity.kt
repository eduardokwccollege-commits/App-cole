package com.example.appkwc

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.appkwc.databinding.ActivityScheduleBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject

class ScheduleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScheduleBinding
    private val db = FirebaseFirestore.getInstance()
    private val userId = FirebaseAuth.getInstance().currentUser?.uid

    private val timeSlots = listOf("08:00 - 09:30", "09:45 - 11:15", "11:30 - 13:00")
    private val daysOfWeek = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScheduleBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbarSchedule)
        supportActionBar?.title = "Mi Horario Semanal"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupScheduleGrid()
        if (userId != null) {
            loadUserSchedule(userId)
        }
    }

    private fun setupScheduleGrid() {
        binding.scheduleGrid.columnCount = daysOfWeek.size + 1
        binding.scheduleGrid.rowCount = timeSlots.size + 1

        // Cabeceras de días
        binding.scheduleGrid.addView(createHeaderCell("")) // Esquina vacía
        daysOfWeek.forEach { day -> binding.scheduleGrid.addView(createHeaderCell(day)) }

        // Cabeceras de horas y celdas vacías
        timeSlots.forEach { time ->
            binding.scheduleGrid.addView(createHeaderCell(time))
            daysOfWeek.forEach { _ ->
                binding.scheduleGrid.addView(createEmptyCell())
            }
        }
    }

    private fun loadUserSchedule(uid: String) {
        // Asumimos que la colección 'courses' tiene un array 'studentIds' para vincular a los alumnos
        db.collection("courses").whereArrayContains("studentIds", uid).get()
            .addOnSuccessListener { snapshot ->
                val courses = snapshot.map { it.toObject<Course>().apply { id = it.id } }
                courses.forEach { addCourseToGrid(it) }
            }
    }

    private fun addCourseToGrid(course: Course) {
        // --- LÓGICA CORREGIDA ---
        // 1. Usamos los campos correctos 'dayOfWeek' y 'timeSlot' de la clase Course
        val rowIndex = timeSlots.indexOf(course.timeSlot) + 1
        val colIndex = daysOfWeek.indexOf(course.dayOfWeek) + 1

        if (rowIndex > 0 && colIndex > 0) {
            val courseCard = LayoutInflater.from(this).inflate(R.layout.schedule_course_item, binding.scheduleGrid, false) as? TextView
                ?: return // Comprobación de seguridad

            courseCard.text = "${course.name}\n${course.teacher}"

            // Asignamos colores como en la imagen de ejemplo
            val colorRes = when (course.name) {
                "Matemáticas V" -> R.color.course_blue
                "Ciencias V" -> R.color.course_green
                "Lenguaje V" -> R.color.course_red
                "Historia V" -> R.color.course_orange
                else -> R.color.course_purple
            }
            courseCard.background = ContextCompat.getDrawable(this, colorRes)

            val params = courseCard.layoutParams as android.widget.GridLayout.LayoutParams
            params.rowSpec = android.widget.GridLayout.spec(rowIndex, 1, 1f)
            params.columnSpec = android.widget.GridLayout.spec(colIndex, 1, 1f)
            params.width = 0
            params.height = 0
            params.setMargins(8, 8, 8, 8)

            // 2. NO es necesario reasignar `courseCard.layoutParams`

            // 3. Reemplazamos la celda vacía de forma segura
            val indexToReplace = rowIndex * binding.scheduleGrid.columnCount + colIndex
            if (indexToReplace < binding.scheduleGrid.childCount) {
                binding.scheduleGrid.removeViewAt(indexToReplace)
                binding.scheduleGrid.addView(courseCard, indexToReplace)
            }
        }
    }

    private fun createHeaderCell(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            gravity = Gravity.CENTER
            setPadding(16, 16, 16, 16)
        }
    }

    private fun createEmptyCell(): View {
        val view = View(this)
        view.layoutParams = android.widget.GridLayout.LayoutParams(
            android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1, 1f),
            android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1, 1f)
        ).apply {
            width = 0
            height = resources.getDimensionPixelSize(R.dimen.schedule_cell_height)
        }
        return view
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
