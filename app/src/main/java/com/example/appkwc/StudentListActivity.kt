package com.example.appkwc

import android.content.ContentValues
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.appkwc.databinding.ActivityStudentListBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.UnitValue
import java.io.OutputStream

class StudentListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentListBinding
    private lateinit var studentListAdapter: StudentListAdapter
    private val db = FirebaseFirestore.getInstance()
    private var fullUserList = listOf<User>()
    private var userRole: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val toolbar: Toolbar = binding.toolbar
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Lista de Usuarios"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        userRole = intent.getStringExtra("USER_ROLE")

        setupRecyclerView()
        setupFilterListeners()
        fetchUsers()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (userRole == "Área Administrativa") {
            menuInflater.inflate(R.menu.download_menu, menu)
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_download_pdf -> {
                generatePdf()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupRecyclerView() {
        studentListAdapter = StudentListAdapter(emptyList(), userRole ?: "") { user ->
            showDeleteConfirmationDialog(user)
        }
        binding.studentsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@StudentListActivity)
            adapter = studentListAdapter
        }
    }

    private fun setupFilterListeners() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                applyFilters()
                return true
            }
        })

        ArrayAdapter.createFromResource(
            this,
            R.array.user_filters,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.filterSpinner.adapter = adapter
        }
        binding.filterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>) { /* No-op */ }
        }
    }

    // LÓGICA DE FILTRADO ABSOLUTAMENTE FINAL Y DEFINITIVA
    private fun applyFilters() {
        // Función para "normalizar" texto de forma robusta
        fun normalize(text: String?): String {
            if (text == null) return ""
            return text.trim().lowercase()
                .replace("1er", "1")
                .replace("2do", "2")
                .replace("3er", "3")
                .replace("4to", "4")
                .replace("5to", "5")
                .replace("6to", "6")
                .replace("º", "") // Quita el símbolo ordinal masculino
                .replace("°", "") // Quita el símbolo de grado (por si acaso)
                .replace(".", "") // Quita puntos
                .replace(" ", "") // Quita espacios intermedios
        }

        val selectedCategory = binding.filterSpinner.selectedItem.toString()
        val searchQuery = binding.searchView.query.toString()

        val categoryFilteredList = if (selectedCategory == "Todos") {
            fullUserList
        } else {
            val normalizedCategory = normalize(selectedCategory)
            
            if (normalizedCategory.contains("grado")) {
                 // --- FILTRO POR GRADO ---
                fullUserList.filter {
                    val normalizedGrade = normalize(it.grade)
                    normalizedGrade == normalizedCategory
                }
            } else {
                // --- FILTRO POR ROL ---
                 fullUserList.filter {
                    val normalizedRole = normalize(it.role)
                    normalizedRole == normalizedCategory
                }
            }
        }

        val finalList = if (searchQuery.isNotBlank()) {
            categoryFilteredList.filter {
                it.username?.contains(searchQuery, ignoreCase = true) == true
            }
        } else {
            categoryFilteredList
        }

        studentListAdapter.updateList(finalList)
    }

    private fun fetchUsers() {
        db.collection("users").get().addOnSuccessListener { snapshot ->
            fullUserList = snapshot.documents.mapNotNull { document ->
                document.toObject(User::class.java)?.copy(id = document.id)
            }
            applyFilters()
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Error al cargar usuarios: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDeleteConfirmationDialog(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Usuario")
            .setMessage("¿Estás seguro de que quieres eliminar a ${user.username}?")
            .setPositiveButton("Aceptar") { _, _ -> deleteUserFromFirestore(user) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun deleteUserFromFirestore(user: User) {
        db.collection("users").document(user.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Usuario ${user.username} eliminado", Toast.LENGTH_SHORT).show()
                fetchUsers()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al eliminar: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun generatePdf() {
        val currentList = studentListAdapter.getCurrentList()
        if (currentList.isEmpty()) {
            Toast.makeText(this, "No hay datos para generar el PDF", Toast.LENGTH_SHORT).show()
            return
        }

        val fileName = "Lista_Usuarios_KWC.pdf"
        try {
            val outputStream = getPdfOutputStream(fileName)
            if (outputStream == null) {
                Toast.makeText(this, "Error al crear el archivo PDF", Toast.LENGTH_LONG).show()
                return
            }

            val writer = PdfWriter(outputStream)
            val pdf = PdfDocument(writer)
            val document = Document(pdf)

            document.add(Paragraph("Lista de Usuarios Filtrada - KWC").setBold().setFontSize(18f))

            val table = Table(UnitValue.createPercentArray(floatArrayOf(3f, 2f, 4f))).useAllAvailableWidth()
            table.addHeaderCell("Usuario")
            table.addHeaderCell("Rol")
            table.addHeaderCell("Contraseña")

            for (user in currentList) {
                table.addCell(user.username ?: "N/A")
                table.addCell(user.role ?: "N/A")
                table.addCell(user.password ?: "N/A")
            }

            document.close()
            Toast.makeText(this, "PDF guardado en Descargas", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error al generar PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun getPdfOutputStream(fileName: String): OutputStream? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)?.let {
                resolver.openOutputStream(it)
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(downloadsDir, fileName)
            java.io.FileOutputStream(file)
        }
    }
}
