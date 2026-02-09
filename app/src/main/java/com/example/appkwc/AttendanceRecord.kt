package com.example.appkwc

// Esta es la estructura de datos REAL para un registro de asistencia en Firebase
data class AttendanceRecord(
    val userId: String = "",
    val username: String = "",
    val date: String = "", // La fecha se guarda como texto en formato "yyyy-MM-dd"
    val status: String = "",
    val grade: String? = null, // El grado puede no estar presente para otros roles
    val recordedBy: String? = null // Añadido para saber quién registró
)
