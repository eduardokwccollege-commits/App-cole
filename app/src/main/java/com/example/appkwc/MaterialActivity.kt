package com.example.appkwc

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.view.isVisible
import com.example.appkwc.databinding.ActivityMaterialBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObjects

class MaterialActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMaterialBinding
    private val db = FirebaseFirestore.getInstance()
    private var courseId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMaterialBinding.inflate(layoutInflater)
        setContentView(binding.root)

        courseId = intent.getStringExtra("COURSE_ID")
        val courseName = intent.getStringExtra("COURSE_NAME")
        val teacherName = intent.getStringExtra("TEACHER_NAME")

        if (courseId == null) {
            Toast.makeText(this, "Error: No se encontró el ID del curso", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar(courseName)
        setupHeader(courseName, teacherName)

        loadCourseMaterials()
    }

    private fun setupToolbar(courseName: String?) {
        setSupportActionBar(binding.toolbarMaterial)
        supportActionBar?.title = ""
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupHeader(courseName: String?, teacherName: String?) {
        binding.materialCourseTitle.text = courseName
        binding.materialCourseTeacher.text = "Profesor: $teacherName"
    }

    private fun loadCourseMaterials() {
        db.collection("course_materials")
            .whereEqualTo("courseId", courseId)
            .orderBy("bimestre").orderBy("semana").orderBy("title")
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Aún no hay material para este curso", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                val materials = snapshot.toObjects<CourseMaterial>()
                displayMaterials(materials)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al cargar el material: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayMaterials(materials: List<CourseMaterial>) {
        binding.bimestresContainer.removeAllViews()
        val materialsByBimestre = materials.groupBy { it.bimestre }

        for ((bimestreNum, bimestreMaterials) in materialsByBimestre) {
            val bimestreView = createBimestreView(bimestreNum, bimestreMaterials)
            binding.bimestresContainer.addView(bimestreView)
        }
    }

    private fun createBimestreView(bimestreNum: Int, materials: List<CourseMaterial>): View {
        val inflater = LayoutInflater.from(this)
        val bimestreBinding = com.example.appkwc.databinding.BimestreItemBinding.inflate(inflater, binding.bimestresContainer, false)
        bimestreBinding.bimestreTitle.text = "Bimestre $bimestreNum"

        val semanasContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        val materialsBySemana = materials.groupBy { it.semana }
        for ((semanaNum, semanaMaterials) in materialsBySemana) {
            val semanaView = createSemanaView(semanaNum, semanaMaterials)
            semanasContainer.addView(semanaView)
        }
        
        bimestreBinding.root.setOnClickListener {
            semanasContainer.isVisible = !semanasContainer.isVisible
            val arrow = if (semanasContainer.isVisible) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down
            bimestreBinding.bimestreArrow.setImageResource(arrow)
        }
        
        val mainContainer = LinearLayout(this).apply {
             orientation = LinearLayout.VERTICAL
             addView(bimestreBinding.root)
             addView(semanasContainer)
        }

        return mainContainer
    }

    private fun createSemanaView(semanaNum: Int, materials: List<CourseMaterial>): View {
        val inflater = LayoutInflater.from(this)
        val semanaBinding = com.example.appkwc.databinding.SemanaItemBinding.inflate(inflater, binding.bimestresContainer, false)
        semanaBinding.semanaTitle.text = "Semana $semanaNum"

        val materialsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }

        for (material in materials) {
            val materialView = createMaterialView(material)
            materialsContainer.addView(materialView)
        }

        semanaBinding.root.setOnClickListener { 
            materialsContainer.isVisible = !materialsContainer.isVisible
            val arrow = if (materialsContainer.isVisible) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down
             semanaBinding.semanaArrow.setImageResource(arrow)
        }

        val mainContainer = LinearLayout(this).apply {
             orientation = LinearLayout.VERTICAL
             addView(semanaBinding.root)
             addView(materialsContainer)
        }
        
        return mainContainer
    }

    private fun createMaterialView(material: CourseMaterial): View {
        val inflater = LayoutInflater.from(this)
        val materialBinding = com.example.appkwc.databinding.MaterialItemBinding.inflate(inflater, binding.bimestresContainer, false)
        materialBinding.materialTitle.text = material.title

        val iconRes = when (material.type) {
            "lectura" -> R.drawable.ic_document
            "video" -> R.drawable.ic_video
            "tarea" -> R.drawable.ic_task
            "sesion" -> R.drawable.ic_session
            else -> R.drawable.ic_document
        }
        materialBinding.materialIcon.setImageResource(iconRes)
        
        return materialBinding.root
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
