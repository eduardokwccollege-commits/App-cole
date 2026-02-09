package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityCoursesBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ktx.toObjects

class CoursesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCoursesBinding
    private lateinit var courseAdapter: CourseAdapter
    private var userId: String? = null
    private var userRole: String? = null
    private var selectedGrade: String? = null
    private val db = FirebaseFirestore.getInstance()

    private lateinit var gradeFilterSpinner: Spinner
    private lateinit var teacherFilterSpinner: Spinner
    private var isGradeSpinnerReady = false
    private var isTeacherSpinnerReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCoursesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        userId = intent.getStringExtra("USER_ID")
        userRole = intent.getStringExtra("USER_ROLE")
        selectedGrade = intent.getStringExtra("SELECTED_GRADE")

        setSupportActionBar(binding.toolbarCourses)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = selectedGrade ?: "Todos los Cursos"

        setupRecyclerView()

        if (userRole == "Área Administrativa") {
            setupAdminFeatures()
        } else {
            binding.filtersContainer.visibility = View.GONE
            binding.fabAddCourse.visibility = View.GONE
            fetchCourses()
        }
    }

    private fun setupRecyclerView() {
        courseAdapter = CourseAdapter(
            courses = emptyList(),
            userRole = userRole ?: "",
            onItemClick = { course ->
                // PASO DE DEPURACIÓN: Mostrar un Toast para ver si el clic se registra
                Toast.makeText(this, "Click detectado en: ${course.name}", Toast.LENGTH_LONG).show()

                val intent = Intent(this, MaterialActivity::class.java).apply {
                    putExtra("COURSE_ID", course.id)
                    putExtra("COURSE_NAME", course.name)
                    putExtra("TEACHER_NAME", course.teacher)
                }
                startActivity(intent)
            },
            onEditClick = { course ->
                val intent = Intent(this, EditCourseActivity::class.java).apply { putExtra("COURSE_ID", course.id) }
                startActivity(intent)
            },
            onDeleteClick = { course -> showDeleteConfirmationDialog(course) }
        )
        binding.coursesRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.coursesRecyclerView.adapter = courseAdapter
    }

    private fun setupAdminFeatures() {
        binding.filtersContainer.visibility = View.VISIBLE
        gradeFilterSpinner = binding.gradeFilterSpinner
        teacherFilterSpinner = binding.teacherFilterSpinner
        binding.fabAddCourse.visibility = View.VISIBLE
        binding.fabAddCourse.setOnClickListener { startActivity(Intent(this, EditCourseActivity::class.java)) }

        setupGradeFilterSpinner()
        setupTeacherFilterSpinner()
    }

    private fun onFilterSpinnerReady() {
        if (!isGradeSpinnerReady || !isTeacherSpinnerReady) return

        val listener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) { fetchCourses() }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        gradeFilterSpinner.onItemSelectedListener = listener
        teacherFilterSpinner.onItemSelectedListener = listener

        fetchCourses()
    }

    private fun setupGradeFilterSpinner() {
        db.collection("courses").get().addOnSuccessListener {
            val grades = it.documents.mapNotNull { doc -> doc.getString("grade") }.distinct().sorted()
            val gradeOptions = listOf("Todos los Grados") + grades
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, gradeOptions)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            gradeFilterSpinner.adapter = adapter
            isGradeSpinnerReady = true
            onFilterSpinnerReady()
        }
    }

    private fun setupTeacherFilterSpinner() {
        db.collection("users").whereEqualTo("role", "Profesor").get().addOnSuccessListener {
            val teachers = it.toObjects<User>()
            val teacherNames = listOf("Todos los Profesores") + teachers.map { it.username }
            val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, teacherNames)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            teacherFilterSpinner.adapter = adapter
            isTeacherSpinnerReady = true
            onFilterSpinnerReady()
        }
    }

    private fun fetchCourses() {
        var query: Query = db.collection("courses")

        when (userRole) {
            "Área Administrativa" -> {
                if (!isGradeSpinnerReady || !isTeacherSpinnerReady) return

                val grade = gradeFilterSpinner.selectedItem.toString()
                if (grade != "Todos los Grados") {
                    query = query.whereEqualTo("grade", grade)
                }
                val teacherName = teacherFilterSpinner.selectedItem.toString()
                if (teacherName != "Todos los Profesores") {
                    query = query.whereEqualTo("teacher", teacherName)
                }
            }
            "Profesor" -> {
                query = query.whereEqualTo("grade", selectedGrade).whereEqualTo("teacherId", userId)
            }
            "Alumno" -> {
                query = query.whereEqualTo("grade", selectedGrade)
            }
        }

        query.get().addOnSuccessListener { result ->
            val courseList = result.toObjects<Course>()
            courseAdapter.updateCourses(courseList)
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Error al cargar cursos: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDeleteConfirmationDialog(course: Course) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Clase")
            .setMessage("¿Seguro que quieres eliminar '${course.name}' de '${course.grade}'?")
            .setPositiveButton("Eliminar") { _, _ -> deleteCourseFromFirestore(course) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteCourseFromFirestore(course: Course) {
        db.collection("courses").document(course.id).delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Clase eliminada", Toast.LENGTH_SHORT).show()
                fetchCourses()
            }.addOnFailureListener { e ->
                Toast.makeText(this, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
