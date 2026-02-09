package com.example.appkwc

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityMyAttendanceBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class MyAttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyAttendanceBinding
    private lateinit var db: FirebaseFirestore
    private var attendanceList = mutableListOf<AttendanceRecord>()
    private lateinit var attendanceAdapter: MyAttendanceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        val userName = intent.getStringExtra("USER_NAME") ?: "Alumno Desconocido"

        setupUI(userName)
        fetchAttendance(userName)
    }

    private fun setupUI(userName: String) {
        binding.backButton.setOnClickListener { finish() }
        binding.titleTextView.text = "Mis Asistencias - $userName"
        
        attendanceAdapter = MyAttendanceAdapter(attendanceList)
        binding.myAttendanceRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.myAttendanceRecyclerView.adapter = attendanceAdapter
    }

    private fun fetchAttendance(userName: String) {
        db.collection("attendance")
            .whereEqualTo("username", userName)
            .orderBy("date", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    attendanceList.clear()
                    for (document in documents) {
                        val record = document.toObject(AttendanceRecord::class.java)
                        attendanceList.add(record)
                    }
                    attendanceAdapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this, "No se encontraron registros de asistencia", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Error al cargar asistencia: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
