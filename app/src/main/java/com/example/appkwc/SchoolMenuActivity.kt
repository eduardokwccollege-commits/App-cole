package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.appcheck.ktx.appCheck
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.ktx.Firebase
import java.util.Calendar

class SchoolMenuActivity : AppCompatActivity() {

    private lateinit var menuRecyclerView: RecyclerView
    private lateinit var adapter: SchoolMenuAdapter
    private val db = FirebaseFirestore.getInstance()
    private var userRole: String? = null

    // CORREGIDO: Al volver de la pantalla de edición, se recargan los datos.
    private val editMenuLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Cuando volvemos de la pantalla de edición, recargamos los datos para ver los cambios.
        fetchMenuFromFirestore()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_school_menu)

        // --- Toolbar Setup ---
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Menú Semanal"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        menuRecyclerView = findViewById(R.id.menuRecyclerView)
        menuRecyclerView.layoutManager = LinearLayoutManager(this)

        userRole = intent.getStringExtra("USER_ROLE")

        // Esperar a App Check antes de cargar datos
        Firebase.appCheck.getAppCheckToken(true)
            .addOnSuccessListener { 
                // App Check está listo, ahora podemos cargar los datos
                fetchMenuFromFirestore()
            }
            .addOnFailureListener { 
                // Error en App Check, notificar al usuario
                Toast.makeText(this, "Error de seguridad de App Check. No se pueden cargar datos.", Toast.LENGTH_LONG).show()
            }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (userRole == "Área Administrativa") {
            menuInflater.inflate(R.menu.edit_menu, menu)
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            R.id.action_edit_menu -> {
                val intent = Intent(this, EditMenuActivity::class.java)
                editMenuLauncher.launch(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }


    private fun fetchMenuFromFirestore() {
        // Apuntar a la colección "menus" que es la que existe en Firebase
        db.collection("menus").get().addOnSuccessListener { snapshot ->
            if (snapshot.isEmpty) {
                Toast.makeText(this, "El menú aún no ha sido cargado.", Toast.LENGTH_SHORT).show()
                // Limpiar la lista si no hay datos
                if (::adapter.isInitialized) {
                    adapter = SchoolMenuAdapter(emptyList())
                    menuRecyclerView.adapter = adapter
                }
            } else {
                // La conversión ahora usará la clase DayMenu actualizada para leer la estructura de datos correcta
                val menuList = snapshot.documents.mapNotNull { it.toObject<DayMenu>() }
                
                if (menuList.isEmpty()) {
                    Toast.makeText(this, "Se encontraron datos, pero no se pudieron interpretar. Revisa los tipos de datos en Firebase.", Toast.LENGTH_LONG).show()
                } else {
                    val reorderedList = getOrderedMenu(menuList)
                    adapter = SchoolMenuAdapter(reorderedList)
                    menuRecyclerView.adapter = adapter
                }
            }
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Error al cargar el menú: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun getOrderedMenu(originalList: List<DayMenu>): List<DayMenu> {
        val dayOrder = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")
        val sortedList = originalList.sortedBy { dayOrder.indexOf(it.dayName) }

        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        val todayName = when (dayOfWeek) {
            Calendar.MONDAY -> "Lunes"
            Calendar.TUESDAY -> "Martes"
            Calendar.WEDNESDAY -> "Miércoles"
            Calendar.THURSDAY -> "Jueves"
            Calendar.FRIDAY -> "Viernes"
            else -> null
        }

        if (todayName == null) {
            return sortedList
        }

        val todayIndex = sortedList.indexOfFirst { it.dayName.equals(todayName, ignoreCase = true) }

        return if (todayIndex != -1) {
            val rotatedList = mutableListOf<DayMenu>()
            rotatedList.addAll(sortedList.subList(todayIndex, sortedList.size))
            rotatedList.addAll(sortedList.subList(0, todayIndex))
            rotatedList
        } else {
            sortedList
        }
    }
}
