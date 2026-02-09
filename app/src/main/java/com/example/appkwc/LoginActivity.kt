package com.example.appkwc

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.SignInButton
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var googleSignInClient: GoogleSignInClient

    private lateinit var usernameEditText: EditText
    private lateinit var rememberMeCheckbox: CheckBox

    private val signInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)!!
            firebaseAuthWithGoogle(account.idToken!!)
        } catch (e: ApiException) {
            Log.w("LoginActivity", "Google sign in failed", e)
            Toast.makeText(this, "Inicio de sesión con Google fallido", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("20563655991-4np6iooj2fcgdhardiq9kvq3eohrkbqc.apps.googleusercontent.com")
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        val loginButton = findViewById<Button>(R.id.buttonLogin)
        usernameEditText = findViewById(R.id.editTextUsername)
        val passwordEditText = findViewById<EditText>(R.id.editTextPassword)
        val forgotPasswordText = findViewById<TextView>(R.id.forgotPasswordText)
        val googleSignInButton = findViewById<SignInButton>(R.id.googleSignInButton)
        rememberMeCheckbox = findViewById(R.id.rememberMeCheckbox)

        loadRememberedUser()

        loginButton.setOnClickListener {
            val usernameInput = usernameEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()

            if (usernameInput.isBlank() || password.isBlank()) {
                Toast.makeText(this, "Email/Usuario y contraseña no pueden estar vacíos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val email = if (usernameInput.contains("@")) usernameInput else "${usernameInput.replace(" ", "")}@kwc.com"
            
            handleRememberMe(email)

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        checkUserProfileAndNavigate(task.result.user!!)
                    } else {
                        Toast.makeText(baseContext, "Autenticación fallida: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
        }

        forgotPasswordText.setOnClickListener { showForgotPasswordDialog() }

        googleSignInButton.setOnClickListener { 
            val signInIntent = googleSignInClient.signInIntent
            signInLauncher.launch(signInIntent)
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    checkUserProfileAndNavigate(task.result.user!!)
                } else {
                    Toast.makeText(baseContext, "Autenticación con Google fallida", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun showForgotPasswordDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Restablecer Contraseña")
        val view = layoutInflater.inflate(R.layout.dialog_forgot_password, null)
        val emailEditText = view.findViewById<EditText>(R.id.et_email_forgot_password)
        builder.setView(view)
        builder.setPositiveButton("Enviar") { _, _ ->
            val email = emailEditText.text.toString().trim()
            if (email.isNotEmpty()) {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener { Toast.makeText(this, "Correo de restablecimiento enviado a $email", Toast.LENGTH_LONG).show() }
                    .addOnFailureListener { e -> Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show() }
            } else {
                Toast.makeText(this, "Por favor, ingrese su correo electrónico", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
        builder.create().show()
    }

    private fun checkUserProfileAndNavigate(user: FirebaseUser) {
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val userRole = document.getString("role")
                    val userName = document.getString("username")
                    val userGrade = document.getString("grade")

                    val intent = Intent(this, MainActivity::class.java).apply {
                        putExtra("USER_ID", user.uid) // ¡CAMBIO AÑADIDO!
                        putExtra("USER_ROLE", userRole)
                        putExtra("USER_NAME", userName)
                        if (userGrade != null) {
                            putExtra("USER_GRADE", userGrade)
                        }
                    }
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Acceso denegado. Su cuenta no ha sido registrada por un administrador.", Toast.LENGTH_LONG).show()
                    auth.signOut()
                    googleSignInClient.signOut()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error al verificar perfil: ${e.message}", Toast.LENGTH_LONG).show()
                auth.signOut()
                googleSignInClient.signOut()
            }
    }

    private fun handleRememberMe(email: String) {
        val prefs = getSharedPreferences("login_prefs", Context.MODE_PRIVATE)
        if (rememberMeCheckbox.isChecked) {
            prefs.edit().putString("remembered_email", email).apply()
        } else {
            prefs.edit().remove("remembered_email").apply()
        }
    }

    private fun loadRememberedUser() {
        val prefs = getSharedPreferences("login_prefs", Context.MODE_PRIVATE)
        val rememberedEmail = prefs.getString("remembered_email", null)
        if (rememberedEmail != null) {
            usernameEditText.setText(rememberedEmail)
            rememberMeCheckbox.isChecked = true
        }
    }
}
