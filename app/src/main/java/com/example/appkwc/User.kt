package com.example.appkwc

data class User(
    val id: String = "",
    val username: String = "",
    val email: String? = null,
    val role: String = "",
    // Se usa para el grado único de un alumno
    val grade: String? = null, 
    // Se usa para la lista de grados asignados a un profesor
    val assignedGrades: List<String> = emptyList(),
    val password: String? = null,
    val phone: String? = null,
    val photoUrl: String? = null
)
