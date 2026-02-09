plugins {
    // ¡Esta es la línea clave! Identifica el módulo como una biblioteca de Android.
    id("com.android.library")
    // Habilita el soporte para Kotlin en Android
    id("org.jetbrains.kotlin.android")
}

android {
    // MUY IMPORTANTE: Define un "espacio de nombres" único para tu biblioteca.
    // Cámbialo por algo que tenga sentido para tu proyecto.
    namespace = "com.example.appkwc.lib"

    compileSdk = 34 // Asegúrate de que coincida con la versión de tu módulo :app

    defaultConfig {
        minSdk = 24 // Asegúrate de que coincida con la versión de tu módulo :app

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    // Aquí puedes añadir las dependencias que necesite específicamente el módulo :lib
    // Por ejemplo:
    // implementation("androidx.core:core-ktx:1.13.1")
}
