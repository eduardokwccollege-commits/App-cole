package com.example.appkwc

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class AssignGradesActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var gradesRecyclerView: RecyclerView
    private lateinit var saveButton: Button
    private lateinit var gradeAdapter: AssignGradesAdapter
    private lateinit var db: FirebaseFirestore

    private var teacherId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assign_grades)

        teacherId = intent.getStringExtra("TEACHER_ID")
        val teacherName = intent.getStringExtra("TEACHER_NAME")

        if (teacherId == null) {
            Toast.makeText(this, "Error: ID de profesor no encontrado", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Asignar a: $teacherName"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        db = FirebaseFirestore.getInstance()
        gradesRecyclerView = findViewById(R.id.rv_assign_grades)
        saveButton = findViewById(R.id.btn_save_grades)
        gradesRecyclerView.layoutManager = LinearLayoutManager(this)

        loadData()

        saveButton.setOnClickListener { saveAssignedGrades() }
    }

    private fun loadData() {
        // 1. Obtener la lista de todos los grados únicos de la colección "courses"
        db.collection("courses").get().addOnSuccessListener { coursesSnapshot ->
            val allGrades = coursesSnapshot.documents
                .mapNotNull { it.getString("grade") } 
                .filter { it.isNotBlank() } // ¡CORRECCIÓN! Ignorar grados que estén vacíos.
                .distinct()
                .sorted()

            if (allGrades.isEmpty()) {
                Toast.makeText(this, "No hay grados para asignar. Añada cursos con grados primero.", Toast.LENGTH_LONG).show()
                return@addOnSuccessListener
            }

            // 2. Obtener la lista de los grados ya asignados al profesor
            db.collection("users").document(teacherId!!).get().addOnSuccessListener { userSnapshot ->
                val user = userSnapshot.toObject(User::class.java)
                val assignedGrades = user?.assignedGrades ?: emptyList()

                // 3. Configurar el adaptador con ambas listas
                gradeAdapter = AssignGradesAdapter(allGrades, assignedGrades)
                gradesRecyclerView.adapter = gradeAdapter

            }.addOnFailureListener {
                Toast.makeText(this, "Error al cargar el perfil del profesor.", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Error al cargar la lista de grados.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveAssignedGrades() {
        if (!::gradeAdapter.isInitialized) {
            Toast.makeText(this, "Error: No se han podido cargar los datos", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedGrades = gradeAdapter.selectedGrades.toList()
        db.collection("users").document(teacherId!!)
            .update("assignedGrades", selectedGrades)
            .addOnSuccessListener {
                Toast.makeText(this, "Grados actualizados con éxito", Toast.LENGTH_SHORT).show()
                finish() // Volver a la pantalla anterior
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
