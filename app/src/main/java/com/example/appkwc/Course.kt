package com.example.appkwc

import com.google.firebase.firestore.DocumentId

data class Course(
    @DocumentId var id: String = "",
    val name: String = "",
    val teacher: String = "",
    val teacherId: String = "", // CAMPO AÑADIDO: ID único del profesor
    val dayOfWeek: String = "",
    val timeSlot: String = "", 
    val grade: String = "",
    val studentName: String = ""
)
