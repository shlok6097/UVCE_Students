package com.example.uvce_students

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.tasks.Tasks
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class home : Fragment() {

    private lateinit var etDigit1: EditText
    private lateinit var etDigit2: EditText
    private lateinit var etDigit3: EditText
    private lateinit var etDigit4: EditText
    private lateinit var btnSubmit: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AttendanceAdapter
    private val attendanceList = mutableListOf<Attendance>()

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var tvWarning: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_home, container, false)

        etDigit1 = view.findViewById(R.id.etDigit1)
        etDigit2 = view.findViewById(R.id.etDigit2)
        etDigit3 = view.findViewById(R.id.etDigit3)
        etDigit4 = view.findViewById(R.id.etDigit4)
        btnSubmit = view.findViewById(R.id.btnSubmitAttendance)
        recyclerView = view.findViewById(R.id.rvAttendance)
        tvWarning = view.findViewById(R.id.tvWarning)

        // Show warning only when code input is focused
        val codeBoxes = listOf(etDigit1, etDigit2, etDigit3, etDigit4)
        for (box in codeBoxes) {
            box.setOnFocusChangeListener { _, hasFocus ->
                tvWarning.visibility = if (hasFocus) View.VISIBLE else View.GONE
            }
        }

        setupCodeInputs()

        btnSubmit.setOnClickListener {
            val enteredCode = getEnteredCode()
            if (enteredCode.length == 4) {
                submitAttendance(enteredCode)
            } else {
                Toast.makeText(requireContext(), "Enter 4-digit code", Toast.LENGTH_SHORT).show()
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = AttendanceAdapter(attendanceList)
        recyclerView.adapter = adapter

        fetchStudentAttendance()
        return view
    }


    /** ✅ Auto move and backspace handling between boxes */
    private fun setupCodeInputs() {
        val boxes = listOf(etDigit1, etDigit2, etDigit3, etDigit4)

        for (i in boxes.indices) {
            boxes[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    // Move to next box automatically
                    if (s?.length == 1 && i < boxes.lastIndex) {
                        boxes[i + 1].requestFocus()
                    }
                }
            })

            boxes[i].setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL &&
                    event.action == KeyEvent.ACTION_DOWN &&
                    boxes[i].text.isEmpty() &&
                    i > 0
                ) {
                    boxes[i - 1].requestFocus()
                }
                false
            }
        }
    }

    /** ✅ Combine 4 inputs into one code */
    private fun getEnteredCode(): String {
        return "${etDigit1.text}${etDigit2.text}${etDigit3.text}${etDigit4.text}".trim()
    }

    /** ✅ Submit attendance code to Firestore */
    private fun submitAttendance(code: String) {
        val studentId = auth.currentUser?.uid ?: return

        db.collection("students").document(studentId).get()
            .addOnSuccessListener { studentDoc ->
                val books = studentDoc.get("attendanceBooks") as? List<String> ?: emptyList()
                if (books.isEmpty()) {
                    Toast.makeText(requireContext(), "No attendance books assigned ❌", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val tasks = books.map { bookId ->
                    db.collection("attendanceBooks")
                        .document(bookId)
                        .collection("sessions")
                        .whereEqualTo("active", true)
                        .get()
                }

                Tasks.whenAllSuccess<com.google.firebase.firestore.QuerySnapshot>(tasks)
                    .addOnSuccessListener { results ->
                        var found = false

                        outer@ for (snap in results) {
                            for (doc in snap.documents) {
                                val bookId = doc.getString("bookId") ?: continue
                                val correctCode = doc.getString("code") ?: ""
                                val expiresAt = doc.getTimestamp("expiresAt")
                                val studentsMap = doc.get("students") as? Map<String, String> ?: emptyMap()

                                if (!studentsMap.containsKey(studentId)) continue
                                if (expiresAt != null && Timestamp.now().seconds > expiresAt.seconds) continue
                                if (!code.equals(correctCode, ignoreCase = true)) continue

                                val sessionId = doc.id
                                val sessionRef = db.collection("attendanceBooks")
                                    .document(bookId)
                                    .collection("sessions")
                                    .document(sessionId)

                                if (studentsMap[studentId] == "P") {
                                    Toast.makeText(requireContext(), "Already marked ✅", Toast.LENGTH_SHORT).show()
                                } else {
                                    sessionRef.update("students.$studentId", "P")
                                        .addOnSuccessListener {
                                            Toast.makeText(requireContext(), "Attendance marked ✅", Toast.LENGTH_SHORT).show()
                                        }
                                        .addOnFailureListener {
                                            Toast.makeText(requireContext(), "Failed to mark attendance ❌", Toast.LENGTH_SHORT).show()
                                        }
                                }

                                found = true
                                break@outer
                            }
                        }

                        if (!found) {
                            Toast.makeText(requireContext(), "No active session found for this code ❌", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Error fetching sessions ❌", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error fetching student data ❌", Toast.LENGTH_SHORT).show()
            }
    }

    /** ✅ Fetch and display student attendance summary */
    private fun fetchStudentAttendance() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("students").document(uid).get()
            .addOnSuccessListener { studentDoc ->
                val bookIds = studentDoc.get("attendanceBooks") as? List<String> ?: emptyList()
                if (bookIds.isEmpty()) {
                    Log.d("StudentAttendance", "No attendance books found")
                    return@addOnSuccessListener
                }

                attendanceList.clear()

                for (bookId in bookIds) {
                    val bookRef = db.collection("attendanceBooks").document(bookId)

                    bookRef.get().addOnSuccessListener { book ->
                        val subjectName = book.getString("subject") ?: "Unknown Subject"

                        bookRef.collection("sessions").get()
                            .addOnSuccessListener { sessionDocs ->
                                val total = sessionDocs.size()
                                var attended = 0

                                if (total == 0) {
                                    addAttendance(subjectName, 0, 0)
                                    return@addOnSuccessListener
                                }

                                var processed = 0
                                for (session in sessionDocs) {
                                    val studentsMap = session.get("students") as? Map<String, String> ?: emptyMap()
                                    if (studentsMap[uid] == "P") attended++
                                    processed++

                                    if (processed == total) {
                                        addAttendance(subjectName, attended, total)
                                    }
                                }
                            }
                    }
                }
            }
            .addOnFailureListener {
                Log.e("StudentAttendance", "❌ Failed to fetch student data", it)
            }
    }

    private fun addAttendance(subjectName: String, attended: Int, total: Int) {
        val percentage = if (total > 0) (attended * 100.0 / total) else 0.0
        val formattedPercentage = String.format("%.2f", percentage).toDouble()

        val attendance = Attendance(
            subjectName = subjectName,
            attendedClasses = attended,
            totalClasses = total,
            percentage = formattedPercentage
        )

        attendanceList.add(attendance)
        adapter.notifyDataSetChanged()
    }
}
