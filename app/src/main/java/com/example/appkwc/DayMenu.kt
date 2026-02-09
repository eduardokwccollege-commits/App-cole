package com.example.appkwc

import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Representa el menú de un día. Los nombres de los campos coinciden
 * con la estructura de datos en Firebase (colección 'menus').
 */
@IgnoreExtraProperties
data class DayMenu(
    val dayName: String = "",
    val date: String = "", // <-- NUEVO CAMPO PARA LA FECHA
    val breakfast: String = "",
    // Campos que componen el almuerzo
    val starter: String = "",
    val mainCourse: String = "",
    val dessert: String = "",
    val drink: String = ""
)
