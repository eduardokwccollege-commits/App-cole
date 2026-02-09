package com.example.appkwc

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.appkwc.databinding.ActivityCourseDetailBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObjects

class CourseDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCourseDetailBinding
    private val db = FirebaseFirestore.getInstance()
    private var courseId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCourseDetailBinding.inflate(layoutInflater)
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
        setSupportActionBar(binding.toolbarCourseDetail)
        supportActionBar?.title = "Volver a Cursos" // CAMBIO: Título de la barra.
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupHeader(courseName: String?, teacherName: String?) {
        binding.courseDetailTitle.text = courseName
        binding.courseDetailTeacher.text = "Profesor: $teacherName"
    }

    private fun loadCourseMaterials() {
        db.collection("course_materials")
            .whereEqualTo("courseId", courseId)
            .orderBy("bimestre")
            .orderBy("semana")
            .orderBy("title")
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

    // LÓGICA REESTRUCTURADA PARA COINCIDIR CON EL DISEÑO
    private fun displayMaterials(materials: List<CourseMaterial>) {
        binding.bimestresContainer.removeAllViews() // Limpiar vistas anteriores
        val inflater = LayoutInflater.from(this)

        // 1. Crear el contenedor principal "KWC Learning Experience"
        val kwcExperienceBinding = com.example.appkwc.databinding.BimestreItemBinding.inflate(inflater, binding.bimestresContainer, false)
        kwcExperienceBinding.bimestreTitle.text = "KWC Learning Experience"
        // Podríamos añadir un subtítulo si el layout lo soporta

        // 2. Crear un layout que contendrá todos los bimestres y semanas
        val contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE // Oculto por defecto
        }

        // 3. Agrupar materiales y construir la jerarquía interna
        val materialsByBimestre = materials.groupBy { it.bimestre }
        for ((bimestreNum, bimestreMaterials) in materialsByBimestre) {
            // Vista para el título del bimestre (no es un desplegable)
            val bimestreHeaderView = createBimestreHeaderView(bimestreNum)
            contentContainer.addView(bimestreHeaderView)

            val materialsBySemana = bimestreMaterials.groupBy { it.semana }
            for ((semanaNum, semanaMaterials) in materialsBySemana) {
                val semanaView = createSemanaView(semanaNum, semanaMaterials) // El desplegable real
                contentContainer.addView(semanaView, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ))
            }
        }
        
        // 4. Lógica para mostrar/ocultar todo el contenido
        kwcExperienceBinding.root.setOnClickListener {
            contentContainer.isVisible = !contentContainer.isVisible
            val arrow = if (contentContainer.isVisible) R.drawable.ic_arrow_up else R.drawable.ic_arrow_down
            kwcExperienceBinding.bimestreArrow.setImageResource(arrow)
        }

        // 5. Añadir todo a la pantalla
        binding.bimestresContainer.addView(kwcExperienceBinding.root)
        binding.bimestresContainer.addView(contentContainer)
    }

    // NUEVA FUNCIÓN para crear solo el título del bimestre
    private fun createBimestreHeaderView(bimestreNum: Int): View {
        val inflater = LayoutInflater.from(this)
        // Reutilizamos el layout de semana, pero podrías crear uno específico
        val headerBinding = com.example.appkwc.databinding.SemanaItemBinding.inflate(inflater, null, false)
        headerBinding.semanaTitle.text = "Bimestre $bimestreNum"
        headerBinding.semanaArrow.visibility = View.INVISIBLE // Ocultamos la flecha
        headerBinding.root.isClickable = false // No es clickeable
        return headerBinding.root
    }

    private fun createSemanaView(semanaNum: Int, materials: List<CourseMaterial>): View {
        val inflater = LayoutInflater.from(this)
        val semanaBinding = com.example.appkwc.databinding.SemanaItemBinding.inflate(inflater, null, false)
        semanaBinding.semanaTitle.text = "Semana $semanaNum"

        val materialsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(32, 0, 0, 0) // Añadimos padding para la indentación
        }

        for (material in materials) {
            val materialView = createMaterialView(material)
            materialsContainer.addView(materialView, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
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
        val materialBinding = com.example.appkwc.databinding.MaterialItemBinding.inflate(inflater, null, false)
        materialBinding.materialTitle.text = material.title

        val iconRes = when (material.type) {
            "lectura" -> R.drawable.ic_document
            "video" -> R.drawable.ic_video
            "tarea" -> R.drawable.ic_task
            "sesion" -> R.drawable.ic_session
            else -> R.drawable.ic_document // Icono por defecto
        }
        materialBinding.materialIcon.setImageResource(iconRes)
        
        return materialBinding.root
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}