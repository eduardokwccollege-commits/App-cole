package com.example.appkwc

import java.time.LocalDate

data class MyAttendanceRecord(
    val date: LocalDate,
    val status: String // "Presente", "Ausente", "Tardanza"
)
