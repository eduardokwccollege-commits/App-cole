package com.example.appkwc

// CORREGIDO: Se han eliminado las anotaciones de Room (@Entity, @PrimaryKey)
// Esta clase ahora es solo un objeto de datos para Firebase.
data class Event(
    val id: String = "",
    val name: String = "",
    val date: String = "",      // La fecha se guarda como String (ej: "2025-10-29")
    val color: String = "",     // El color se guarda como String (ej: "green")
    val time: String? = null
) {
    // Este constructor vacío es requerido por Firestore para poder crear objetos Event desde la base de datos.
    constructor() : this("", "", "", "", null)
}
