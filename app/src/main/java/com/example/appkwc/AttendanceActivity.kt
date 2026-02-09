package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityAttendanceBinding
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var studentAdapter: StudentAttendanceAdapter
    private var fullStudentList = mutableListOf<User>()
    private var filteredStudentList = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- Toolbar Setup ---
        val toolbar: Toolbar = binding.toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Tomar Asistencia"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = FirebaseFirestore.getInstance()

        setupUI()
        fetchStudents()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.attendance_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_view_history -> {
                val intent = Intent(this, StudentAttendanceHistoryActivity::class.java)
                // No pasamos ID de estudiante para que muestre el historial completo
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupUI() {
        // RecyclerView
        binding.attendanceRecyclerView.layoutManager = LinearLayoutManager(this)
        studentAdapter = StudentAttendanceAdapter(filteredStudentList) { student, status ->
            saveAttendance(student, status)
        }
        binding.attendanceRecyclerView.adapter = studentAdapter

        // SearchView
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                applyFilters()
                return true
            }
        })

        // Grade Filter Spinner
        val gradeFilters = resources.getStringArray(R.array.student_grades).toMutableList()
        gradeFilters.add(0, "Todos los Grados")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, gradeFilters)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.gradeFilterSpinner.adapter = spinnerAdapter

        binding.gradeFilterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) { /* No-op */ }
        }
    }

    private fun applyFilters() {
        val selectedGrade = binding.gradeFilterSpinner.selectedItem.toString()
        val searchQuery = binding.searchView.query.toString().lowercase().trim()

        var tempList = if (selectedGrade == "Todos los Grados") {
            fullStudentList
        } else {
            fullStudentList.filter { it.grade == selectedGrade }
        }

        if (searchQuery.isNotEmpty()) {
            tempList = tempList.filter {
                it.username?.lowercase()?.contains(searchQuery) == true
            }
        }

        filteredStudentList.clear()
        filteredStudentList.addAll(tempList)
        studentAdapter.notifyDataSetChanged()
    }

    private fun fetchStudents() {
        db.collection("users").whereEqualTo("role", "Alumno").get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    fullStudentList.clear()
                    for (document in documents) {
                        val student = document.toObject(User::class.java).copy(id = document.id)
                        fullStudentList.add(student)
                    }
                    applyFilters() // Apply initial filters
                } else {
                    Toast.makeText(this, "No se encontraron alumnos", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error al cargar alumnos: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveAttendance(student: User, status: String) {
        val date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val attendanceRecord = hashMapOf(
            "userId" to student.id,
            "username" to student.username,
            "date" to date,
            "status" to status,
            "grade" to student.grade
        )

        val docId = "${student.id}_$date"

        db.collection("attendance").document(docId).set(attendanceRecord)
            .addOnSuccessListener {
                Toast.makeText(this, "Asistencia de ${student.username} guardada como $status", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar asistencia: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
