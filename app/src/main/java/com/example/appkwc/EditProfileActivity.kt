package com.example.appkwc

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.imageview.ShapeableImageView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.auth.EmailAuthProvider

class EditProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private var userIdToEdit: String? = null

    private lateinit var nameEditText: EditText
    private lateinit var emailEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var phoneEditText: EditText
    private lateinit var profileImageView: ShapeableImageView

    private var selectedImageUri: Uri? = null

    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                selectedImageUri = it
                Glide.with(this).load(it).circleCrop().into(profileImageView)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        userIdToEdit = intent.getStringExtra("USER_ID") ?: auth.currentUser?.uid

        nameEditText = findViewById(R.id.editProfileNameEditText)
        emailEditText = findViewById(R.id.editProfileEmailEditText)
        passwordEditText = findViewById(R.id.editProfilePasswordEditText)
        phoneEditText = findViewById(R.id.editProfilePhoneEditText)
        profileImageView = findViewById(R.id.editProfileImageView)

        findViewById<TextView>(R.id.backButton).setOnClickListener { finish() }
        findViewById<Button>(R.id.saveProfileButton).setOnClickListener { saveProfileChangesDirectly() }

        profileImageView.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        loadUserData()
    }

    private fun loadUserData() {
        val currentUser = auth.currentUser
        if (userIdToEdit == null || currentUser == null) {
            Toast.makeText(this, "Error: No se pudo identificar al usuario.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        db.collection("users").document(userIdToEdit!!).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    nameEditText.setText(document.getString("username"))
                    phoneEditText.setText(document.getString("phone"))
                    emailEditText.setText(document.getString("email"))
                    Glide.with(this)
                        .load(document.getString("photoUrl"))
                        .placeholder(R.drawable.alumnos)
                        .circleCrop()
                        .into(profileImageView)
                }
            }
            .addOnFailureListener { e ->
                Log.e("LoadUserData", "Error al cargar datos de Firestore", e)
            }
    }

    private fun saveProfileChangesDirectly() {
        val uid = userIdToEdit
        if (uid == null) {
            Toast.makeText(this, "Error: ID de usuario no encontrado.", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedImageUri != null) {
            uploadImageAndUpdate(uid, selectedImageUri!!)
        } else {
            updateProfileData(uid, null)
        }
    }

    private fun uploadImageAndUpdate(uid: String, imageUri: Uri) {
        val storageRef = storage.reference.child("profile_images/$uid.jpg")
        Toast.makeText(this, "Subiendo imagen...", Toast.LENGTH_SHORT).show()
        storageRef.putFile(imageUri)
            .addOnSuccessListener { 
                storageRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                    updateProfileData(uid, downloadUrl.toString())
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al subir la imagen: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateProfileData(uid: String, newPhotoUrl: String?) {
        val newName = nameEditText.text.toString().trim()
        val newEmail = emailEditText.text.toString().trim()
        val newPassword = passwordEditText.text.toString()
        val newPhone = phoneEditText.text.toString().trim()

        if (newName.isEmpty() || newEmail.isEmpty()) {
            Toast.makeText(this, "El nombre y el correo no pueden estar vacíos.", Toast.LENGTH_SHORT).show()
            return
        }

        // --- ACTUALIZACIÓN DIRECTA EN FIRESTORE ---
        val firestoreUpdates = hashMapOf<String, Any>(
            "username" to newName,
            "email" to newEmail,
            "phone" to newPhone
        ).apply {
            newPhotoUrl?.let { put("photoUrl", it) }
        }

        db.collection("users").document(uid).update(firestoreUpdates)
            .addOnSuccessListener { 
                Log.d("UpdateProfile", "Datos de Firestore actualizados.")
                 // Si no hay cambios de contraseña/email, terminamos aquí.
                if (newPassword.isEmpty() && newEmail == auth.currentUser?.email) {
                    Toast.makeText(this, "Perfil actualizado.", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al actualizar perfil en BD: ${e.message}", Toast.LENGTH_LONG).show()
            }

        // --- ACTUALIZACIÓN DIRECTA EN AUTH ---
        val user = auth.currentUser ?: return

        if (newEmail.isNotEmpty() && newEmail != user.email) {
            user.updateEmail(newEmail).addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Toast.makeText(this, "Error al actualizar email: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }

        if (newPassword.isNotEmpty()) {
            user.updatePassword(newPassword).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Contraseña actualizada.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Error al actualizar contraseña: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        
        // Si hemos llegado hasta aquí y había cambios, mostramos un mensaje final y cerramos
        if (newPassword.isNotEmpty() || newEmail != user.email) {
             Toast.makeText(this, "Perfil actualizado con éxito", Toast.LENGTH_SHORT).show()
             finish()
        }
    }
}
