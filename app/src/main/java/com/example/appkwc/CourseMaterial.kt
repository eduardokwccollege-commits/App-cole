package com.example.appkwc

import com.google.firebase.firestore.DocumentId

data class CourseMaterial(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val bimestre: Int = 0,
    val semana: Int = 0,
    val title: String = "",
    val type: String = "" // por ejemplo: "lectura", "video", "tarea", "sesion"
)
