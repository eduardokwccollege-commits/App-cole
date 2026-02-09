package com.example.appkwc

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityStudentAttendanceHistoryBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class StudentAttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentAttendanceHistoryBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var historyAdapter: AttendanceHistoryAdapter
    private var historyList = mutableListOf<AttendanceRecord>()

    private var studentId: String? = null
    private var studentName: String? = null
    private var currentDateFilter: LocalDate? = null
    private var currentGradeFilter: String? = null

    // --- Permisos ---
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                createPdf()
            } else {
                Toast.makeText(this, "Permiso denegado. No se puede exportar el PDF.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        studentId = intent.getStringExtra("STUDENT_ID")
        studentName = intent.getStringExtra("STUDENT_NAME")

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = if (studentName != null) "Historial de $studentName" else "Historial de Asistencia General"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupDateFilterChips()
        setupGradeFilterSpinner()

        fetchAttendanceHistory() // La primera carga también está protegida por la comprobación interna
    }

    // --- PDF Generation (Método Moderno) ---

    private fun askForPermissionsAndCreatePdf() {
        // En Android 10 (API 29) y superior, no se necesita permiso para MediaStore
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            createPdf()
            return
        }

        // Para Android 9 (API 28) y inferior, sí se necesita el permiso clásico
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED -> {
                createPdf()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    private fun createPdf() {
        val studentTitle = studentName ?: "Todos"
        val fileName = "Asistencia_${studentTitle}_${LocalDate.now()}.pdf"

        try {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/KWC_Asistencias")
            }

            val resolver = contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    val writer = PdfWriter(outputStream)
                    val pdf = com.itextpdf.kernel.pdf.PdfDocument(writer)
                    val document = Document(pdf)

                    // --- Contenido del PDF ---
                    document.add(Paragraph("Reporte de Asistencia").setBold().setFontSize(18f).setTextAlignment(TextAlignment.CENTER))
                    document.add(Paragraph("Estudiante: $studentTitle").setTextAlignment(TextAlignment.CENTER))
                    document.add(Paragraph("Fecha: ${LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))}").setTextAlignment(TextAlignment.CENTER))
                    document.add(Paragraph(" ")) // Salto de línea

                    val table = Table(UnitValue.createPercentArray(floatArrayOf(3f, 2f, 2f, 3f))).useAllAvailableWidth()
                    table.addHeaderCell("Fecha")
                    table.addHeaderCell("Estado")
                    table.addHeaderCell("Grado")
                    table.addHeaderCell("Registrado por")

                    if (historyList.isEmpty()) {
                        document.add(Paragraph("No hay registros de asistencia para mostrar.").setTextAlignment(TextAlignment.CENTER))
                    } else {
                        for (record in historyList) {
                            table.addCell(record.date)
                            table.addCell(record.status)
                            table.addCell(record.grade ?: "-")
                            table.addCell(record.recordedBy ?: "-")
                        }
                        document.add(table)
                    }

                    document.close()
                    Toast.makeText(this, "PDF guardado en Descargas/KWC_Asistencias", Toast.LENGTH_LONG).show()
                }
            } else {
                throw IOException("Error al crear el archivo en MediaStore.")
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al crear PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }


    // --- Menú de la Toolbar ---

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.history_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_export_pdf -> {
                askForPermissionsAndCreatePdf()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    // --- Lógica de la UI (sin cambios) ---

    private fun setupRecyclerView() {
        binding.historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyAdapter = AttendanceHistoryAdapter(historyList)
        binding.historyRecyclerView.adapter = historyAdapter
    }

    private fun setupDateFilterChips() {
        binding.filterChipGroup.setOnCheckedChangeListener { _, checkedId ->
            currentDateFilter = when (checkedId) {
                R.id.chipToday -> LocalDate.now()
                R.id.chipYesterday -> LocalDate.now().minusDays(1)
                R.id.chipAll -> null
                else -> null
            }
            fetchAttendanceHistory()
        }
    }

    private fun setupGradeFilterSpinner() {
        if (studentId != null) {
            binding.gradeFilterSpinner.visibility = View.GONE
            binding.gradeFilterLabel.visibility = View.GONE
            return
        }

        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.grados_completos_filtro,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.gradeFilterSpinner.adapter = adapter

        binding.gradeFilterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = parent?.getItemAtPosition(position).toString()
                currentGradeFilter = if (selected == "Todos los grados") null else selected
                fetchAttendanceHistory()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) { /* No-op */ }
        }
    }

    private fun fetchAttendanceHistory() {
        // --- Verificación de Autenticación en cada petición ---
        if (auth.currentUser == null) {
            Toast.makeText(this, "Sesión expirada. Por favor, inicia sesión de nuevo.", Toast.LENGTH_LONG).show()
            finish() // Cierra la actividad para forzar un nuevo inicio de sesión
            return   // Detiene la carga de datos
        }
        
        var query: Query = db.collection("attendance")

        studentId?.let { query = query.whereEqualTo("userId", it) }
        currentGradeFilter?.let { query = query.whereEqualTo("grade", it) }
        currentDateFilter?.let {
            val dateString = it.format(DateTimeFormatter.ISO_LOCAL_DATE)
            query = query.whereEqualTo("date", dateString)
        }

        query = query.orderBy("date", Query.Direction.DESCENDING)

        query.get()
            .addOnSuccessListener { documents ->
                historyList.clear()
                if (documents.isEmpty) {
                    Toast.makeText(this, "No se encontraron registros con los filtros aplicados", Toast.LENGTH_SHORT).show()
                } else {
                    for (document in documents) {
                        val record = document.toObject(AttendanceRecord::class.java)
                        historyList.add(record)
                    }
                }
                historyAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { exception ->
                historyList.clear()
                historyAdapter.notifyDataSetChanged()
                Toast.makeText(this, "Error al cargar el historial: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
