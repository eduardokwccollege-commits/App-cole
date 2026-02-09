package com.example.appkwc

import android.os.Bundle
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.FirebaseFirestore

class EditMenuActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var menuEditorContainer: LinearLayout
    // Guardará una referencia a cada EditText para poder leerlo después
    private val editTextMap = mutableMapOf<String, Map<String, EditText>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_menu)

        // --- Toolbar Setup ---
        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Editar Menú Semanal"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        menuEditorContainer = findViewById(R.id.menu_editor_container)
        findViewById<Button>(R.id.saveMenuButton).setOnClickListener { saveAllMenus() }

        loadAndDisplayMenuEditors()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun loadAndDisplayMenuEditors() {
        val daysOrder = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes")

        db.collection("menus").get().addOnSuccessListener { snapshot ->
            if (snapshot.isEmpty) {
                Toast.makeText(this, "No hay menús para editar.", Toast.LENGTH_SHORT).show()
                return@addOnSuccessListener
            }

            val dayMenus = snapshot.toObjects(DayMenu::class.java).sortedBy { daysOrder.indexOf(it.dayName) }

            for (dayMenu in dayMenus) {
                val cardView = layoutInflater.inflate(R.layout.menu_editor_item, menuEditorContainer, false) as MaterialCardView

                val dayTitle = cardView.findViewById<TextView>(R.id.dayTitleTextView)
                val dateEditText = cardView.findViewById<EditText>(R.id.dateEditText)
                val breakfastEditText = cardView.findViewById<EditText>(R.id.breakfastEditText)
                val lunchEditText = cardView.findViewById<EditText>(R.id.lunchEditText)

                dayTitle.text = dayMenu.dayName
                dateEditText.setText(dayMenu.date)
                breakfastEditText.setText(dayMenu.breakfast)
                lunchEditText.setText(dayMenu.mainCourse)

                editTextMap[dayMenu.dayName] = mapOf(
                    "date" to dateEditText,
                    "breakfast" to breakfastEditText,
                    "lunch" to lunchEditText
                )

                menuEditorContainer.addView(cardView)
            }
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Error al cargar menús: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveAllMenus() {
        val batch = db.batch()

        for ((dayName, fields) in editTextMap) {
            // CORREGIDO: Al guardar, se actualiza el plato principal y se borran los otros campos del almuerzo.
            val menuUpdate = mapOf(
                "date" to fields["date"]?.text.toString(),
                "breakfast" to fields["breakfast"]?.text.toString(),
                "mainCourse" to fields["lunch"]?.text.toString(),
                // Borrar los otros campos para asegurar que solo quede el plato principal
                "starter" to "",
                "dessert" to "",
                "drink" to ""
            )
            val docRef = db.collection("menus").document(dayName)
            batch.update(docRef, menuUpdate)
        }

        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(this, "Menú actualizado con éxito", Toast.LENGTH_SHORT).show()
                finish() // Cerramos la pantalla de edición
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al guardar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
