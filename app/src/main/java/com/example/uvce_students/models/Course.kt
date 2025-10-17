package com.example.uvce_students.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Course(
    val id: String = "",
    val name: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    val userId: String = ""
)
