package com.example.appkwc

import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase

class CreateUserActivity : AppCompatActivity() {

    private lateinit var mainAuth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_user)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Crear Nuevo Usuario"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        mainAuth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupSpinners()

        findViewById<Button>(R.id.createUserButton).setOnClickListener {
            createUserDirectly()
        }
    }

    private fun setupSpinners() {
        val roleSpinner = findViewById<Spinner>(R.id.roleSpinner)
        val gradeSpinner = findViewById<Spinner>(R.id.gradeSpinner)

        ArrayAdapter.createFromResource(this, R.array.user_roles, android.R.layout.simple_spinner_item)
            .also { adapter ->
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                roleSpinner.adapter = adapter
            }
        ArrayAdapter.createFromResource(this, R.array.student_grades, android.R.layout.simple_spinner_item)
            .also { adapter ->
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                gradeSpinner.adapter = adapter
            }

        roleSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                gradeSpinner.visibility = if (parent.getItemAtPosition(position).toString() == "Alumno") View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>) {
                gradeSpinner.visibility = View.GONE
            }
        }
    }

    private fun createUserDirectly() {
        val username = findViewById<EditText>(R.id.usernameEditText).text.toString().trim()
        val email = findViewById<EditText>(R.id.emailEditText).text.toString().trim()
        val phone = findViewById<EditText>(R.id.phoneEditText).text.toString().trim()
        val password = findViewById<EditText>(R.id.passwordEditText).text.toString()
        val role = findViewById<Spinner>(R.id.roleSpinner).selectedItem.toString()
        val grade = if (role == "Alumno") findViewById<Spinner>(R.id.gradeSpinner).selectedItem.toString() else null

        if (username.isBlank() || email.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Nombre, correo y contraseña no pueden estar vacíos", Toast.LENGTH_SHORT).show()
            return
        }

        // 1. Crear una instancia de Auth secundaria para no interferir con la sesión del admin
        val secondaryApp = FirebaseApp.initializeApp(this, FirebaseApp.getInstance().options, "SecondaryApp")
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        // 2. Crear el usuario en Firebase Authentication
        secondaryAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val newUser = task.result?.user
                    if (newUser != null) {
                        // 3. Crear el documento del usuario en Firestore
                        val userProfile = hashMapOf(
                            "username" to username,
                            "email" to email,
                            "phone" to phone,
                            "role" to role
                        ).apply {
                            grade?.let { put("grade", it) }
                        }

                        db.collection("users").document(newUser.uid).set(userProfile)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Usuario creado con éxito", Toast.LENGTH_SHORT).show()
                                secondaryApp.delete() // Limpiar la app secundaria
                                finish()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Error al guardar en BD: ${e.message}", Toast.LENGTH_LONG).show()
                                secondaryApp.delete()
                            }
                    } else {
                        Toast.makeText(this, "Error: No se pudo obtener el nuevo usuario.", Toast.LENGTH_LONG).show()
                        secondaryApp.delete()
                    }
                } else {
                    Toast.makeText(this, "Error al crear usuario en Auth: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    secondaryApp.delete()
                }
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
