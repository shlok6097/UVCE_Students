package com.example.uvce_students.models

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Todo(
    val id: String = "",
    val title: String = "",
    val isHabit: Boolean = false,
    var completed: Boolean = false,
    @ServerTimestamp
    val createdAt: Date? = null,
    val dueDate: Date? = null,
    val courseId: String? = null,
    val courseName: String? = null,
    val notes: String? = null,
    val userId: String = "",
    val recurring: String? = null,      // New field for recurrence
    val attachmentUri: String? = null
)
