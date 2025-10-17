package com.example.uvce_students

data class Attendance(
    val subjectName: String = "",
    val attendedClasses: Int = 0,
    val totalClasses: Int = 0,
    val percentage: Double = 0.0
)