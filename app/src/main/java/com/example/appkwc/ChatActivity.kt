package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ChatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var contactsRecyclerView: RecyclerView
    private lateinit var chatRoomAdapter: ChatRoomAdapter
    private lateinit var toolbar: Toolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        contactsRecyclerView = findViewById(R.id.rv_chat_rooms)
        contactsRecyclerView.layoutManager = LinearLayoutManager(this)

        fetchClassmates()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    private fun fetchClassmates() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        db.collection("users").document(currentUser.uid).get()
            .addOnSuccessListener { userDocument ->
                if (userDocument == null || !userDocument.exists()) {
                    handleError("No se encontró tu perfil de usuario.")
                    return@addOnSuccessListener
                }

                val userGrade = userDocument.getString("grade")
                if (userGrade.isNullOrEmpty()) {
                    handleError("No estás asignado a ningún grado.")
                    return@addOnSuccessListener
                }

                db.collection("users")
                    .whereEqualTo("grade", userGrade)
                    .whereEqualTo("role", "Alumno")
                    .get()
                    .addOnSuccessListener { classmatesDocuments ->
                        // ¡AQUÍ ESTÁ LA CORRECCIÓN!
                        // Mapeamos manualmente los documentos para asegurarnos de que el ID se captura correctamente.
                        val classmates = classmatesDocuments.documents.mapNotNull { doc ->
                            val user = doc.toObject(User::class.java)
                            // El ID de nuestro modelo se rellena con el ID del documento, que es único.
                            user?.copy(id = doc.id)
                        }
                        
                        val otherClassmates = classmates.filter { it.id != currentUser.uid }

                        if (otherClassmates.isEmpty()) {
                            handleError("No hay otros compañeros en tu grado.")
                            return@addOnSuccessListener
                        }

                        setupRecyclerView(otherClassmates)
                    }
                    .addOnFailureListener { e -> handleError("Error al buscar compañeros: ${e.message}") }
            }
            .addOnFailureListener { e -> handleError("Error al cargar tu perfil: ${e.message}") }
    }

    private fun setupRecyclerView(contacts: List<User>) {
        chatRoomAdapter = ChatRoomAdapter(contacts) { contact ->
            val intent = Intent(this, PrivateChatActivity::class.java)
            intent.putExtra(PrivateChatActivity.EXTRA_CONTACT_ID, contact.id)
            intent.putExtra(PrivateChatActivity.EXTRA_CONTACT_NAME, contact.username)
            startActivity(intent)
        }
        contactsRecyclerView.adapter = chatRoomAdapter
    }

    private fun handleError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
