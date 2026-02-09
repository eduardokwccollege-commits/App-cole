package com.example.appkwc

import android.os.Bundle
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appkwc.databinding.ActivityEditCourseBinding
import com.google.firebase.firestore.FirebaseFirestore

class EditCourseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditCourseBinding
    private val db = FirebaseFirestore.getInstance()
    private var courseId: String? = null

    private lateinit var gradeSpinner: Spinner
    private lateinit var teacherSpinner: Spinner
    private lateinit var gradeSpinnerAdapter: ArrayAdapter<String>
    private lateinit var teacherSpinnerAdapter: ArrayAdapter<String>
    // La lista de User objects, que es la fuente de verdad
    private var teachersList = listOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditCourseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        courseId = intent.getStringExtra("COURSE_ID")
        gradeSpinner = binding.gradeSpinner
        teacherSpinner = binding.teacherSpinner

        setupSpinners()

        supportActionBar?.title = if (courseId != null) "Editar Clase" else "Crear Nueva Clase"

        binding.saveCourseButton.setOnClickListener { saveCourse() }
    }
    
    private fun setupSpinners() {
        // Configurar Spinner de Grados
        val grades = listOf("1ro de Primaria", "2do de Primaria", "3ro de Primaria", "4to de Primaria", "5to de Primaria", "6to de Primaria",
                             "1ro de Secundaria", "2do de Secundaria", "3ro de Secundaria", "4to de Secundaria", "5to de Secundaria")
        gradeSpinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, grades)
        gradeSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        gradeSpinner.adapter = gradeSpinnerAdapter

        // Configurar Spinner de Profesores
        db.collection("users").whereEqualTo("role", "Profesor").get()
            .addOnSuccessListener { result ->
                teachersList = result.documents.mapNotNull { doc ->
                    doc.toObject(User::class.java)?.copy(id = doc.id)
                }
                // ¡AQUÍ ESTÁ EL CAMBIO!
                // Creamos una lista para mostrar con "Nombre (correo)"
                val teacherDisplayList = teachersList.map { "${it.username} (${it.email})" }

                teacherSpinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, teacherDisplayList)
                teacherSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                teacherSpinner.adapter = teacherSpinnerAdapter
                
                // Si estamos editando, ahora podemos cargar los datos
                if (courseId != null) loadCourseData()
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadCourseData() {
        // No hacer nada si la lista de profesores aún no está lista
        if (teachersList.isEmpty()) return

        db.collection("courses").document(courseId!!).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    binding.courseNameEditText.setText(document.getString("name"))

                    val grade = document.getString("grade")
                    val gradePosition = gradeSpinnerAdapter.getPosition(grade)
                    if (gradePosition >= 0) gradeSpinner.setSelection(gradePosition)

                    // ¡LÓGICA DE CARGA MEJORADA!
                    // Buscamos al profesor por su ID, no por su nombre
                    val teacherId = document.getString("teacherId")
                    val teacherIndex = teachersList.indexOfFirst { it.id == teacherId }
                    if (teacherIndex >= 0) teacherSpinner.setSelection(teacherIndex)

                } else {
                    Toast.makeText(this, "No se encontró la clase", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al cargar la clase: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun saveCourse() {
        val courseName = binding.courseNameEditText.text.toString().trim()
        val selectedGrade = gradeSpinner.selectedItem.toString()
        val selectedTeacherPosition = teacherSpinner.selectedItemPosition

        if (courseName.isEmpty() || selectedGrade.isEmpty() || selectedTeacherPosition < 0) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        // Obtenemos el profesor correcto usando la posición del spinner
        val selectedTeacher = teachersList[selectedTeacherPosition]

        val courseData = hashMapOf(
            "name" to courseName,
            "grade" to selectedGrade,
            "teacher" to selectedTeacher.username, 
            "teacherId" to selectedTeacher.id      
        )

        val operation = if (courseId != null) {
            db.collection("courses").document(courseId!!).update(courseData as Map<String, Any>)
        } else {
            db.collection("courses").add(courseData)
        }

        operation.addOnSuccessListener {
            val message = if (courseId != null) "Clase actualizada con éxito" else "Clase creada con éxito"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            finish()
        }.addOnFailureListener { e ->
            val message = if (courseId != null) "Error al actualizar" else "Error al crear"
            Toast.makeText(this, "$message: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
