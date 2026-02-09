package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class TeacherSelectionActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var teachersRecyclerView: RecyclerView
    private lateinit var teacherAdapter: TeacherSelectionAdapter
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_selection)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        db = FirebaseFirestore.getInstance()
        teachersRecyclerView = findViewById(R.id.rv_teachers)
        teachersRecyclerView.layoutManager = LinearLayoutManager(this)

        fetchTeachers()
    }

    private fun fetchTeachers() {
        db.collection("users").whereEqualTo("role", "Profesor").get()
            .addOnSuccessListener { result ->
                // ¡AQUÍ ESTÁ LA CORRECCIÓN DEFINITIVA!
                // El método .toObjects() de Firebase NO captura el ID del documento.
                // Este código manual recorre cada documento y se asegura de que el ID se copie.
                val teachers = result.documents.mapNotNull { doc ->
                    val user = doc.toObject(User::class.java)
                    // Forzamos la copia del ID del documento al campo 'id' de nuestro objeto User
                    user?.copy(id = doc.id)
                }

                teacherAdapter = TeacherSelectionAdapter(teachers) { teacher ->
                    // Ahora, teacher.id SÍ tiene el ID correcto y único.
                    val intent = Intent(this, AssignGradesActivity::class.java)
                    intent.putExtra("TEACHER_ID", teacher.id)
                    intent.putExtra("TEACHER_NAME", teacher.username)
                    startActivity(intent)
                }
                teachersRecyclerView.adapter = teacherAdapter
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error al cargar profesores: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
