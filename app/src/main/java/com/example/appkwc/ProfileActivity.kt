package com.example.appkwc

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.imageview.ShapeableImageView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private var userId: String? = null

    private lateinit var profileImageView: ShapeableImageView
    private lateinit var profileNameTextView: TextView
    private lateinit var profileRoleTextView: TextView
    private lateinit var profileEmailTextView: TextView
    private lateinit var profilePhoneTextView: TextView

    private val editProfileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) {
            loadUserProfile()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        userId = auth.currentUser?.uid

        profileImageView = findViewById(R.id.profileImageView)
        profileNameTextView = findViewById(R.id.profileNameTextView)
        profileRoleTextView = findViewById(R.id.profileRoleTextView)
        profileEmailTextView = findViewById(R.id.profileEmailTextView)
        profilePhoneTextView = findViewById(R.id.profilePhoneTextView)

        findViewById<TextView>(R.id.backButton).setOnClickListener { finish() }
        findViewById<Button>(R.id.editProfileButton).setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            editProfileLauncher.launch(intent)
        }

        loadUserProfile()
    }

    private fun loadUserProfile() {
        if (userId == null) {
            Toast.makeText(this, "Error: Usuario no autenticado.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        db.collection("users").document(userId!!).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val user = document.toObject(User::class.java)

                    profileNameTextView.text = user?.username
                    profileRoleTextView.text = user?.role
                    profileEmailTextView.text = user?.email
                    profilePhoneTextView.text = user?.phone ?: "No especificado"

                    // Usamos Glide para cargar la foto de perfil
                    Glide.with(this)
                        .load(user?.photoUrl)
                        .placeholder(R.drawable.ic_launcher_background) // Imagen por defecto
                        .error(R.drawable.ic_launcher_background) // Imagen en caso de error
                        .circleCrop()
                        .into(profileImageView)
                } else {
                    Toast.makeText(this, "No se encontraron datos del perfil.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al cargar el perfil: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
