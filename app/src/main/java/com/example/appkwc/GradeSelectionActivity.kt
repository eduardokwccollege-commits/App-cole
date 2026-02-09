package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class GradeSelectionActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var gradesRecyclerView: RecyclerView
    private lateinit var gradeAdapter: GradeAdapter
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_grade_selection)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        db = FirebaseFirestore.getInstance()
        gradesRecyclerView = findViewById(R.id.rv_grades)
        gradesRecyclerView.layoutManager = LinearLayoutManager(this)

        fetchGrades()
    }

    private fun fetchGrades() {
        // Asumimos que los grados están en la misma colección "courses"
        // y que podemos obtener una lista de grados únicos.
        db.collection("courses").get().addOnSuccessListener { result ->
            val grades = result.documents.mapNotNull { it.getString("grade") }.distinct().sorted()
            gradeAdapter = GradeAdapter(grades) { grade ->
                val intent = Intent(this, CoursesActivity::class.java)
                intent.putExtra("SELECTED_GRADE", grade)
                startActivity(intent)
            }
            gradesRecyclerView.adapter = gradeAdapter
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
