package com.example.appkwc

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        // --- PRUEBA DEFINITIVA ---
        Log.d("PRUEBA_DE_VIDA", "!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!")
        Log.d("PRUEBA_DE_VIDA", "!!! SI VES ESTO, MYAPPLICATION ESTÁ VIVO !!!")
        Log.d("PRUEBA_DE_VIDA", "!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!")

        // Inicializa Firebase
        FirebaseApp.initializeApp(this)

        // Obtiene la instancia de FirebaseAppCheck
        val firebaseAppCheck = FirebaseAppCheck.getInstance()

        // Instala el proveedor de depuración
        firebaseAppCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )
    }
}
