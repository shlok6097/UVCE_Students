package com.example.uvce_students

import android.app.ProgressDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class LogIn : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var emailLayout: TextInputLayout
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var loginButton: MaterialButton
    private lateinit var progressDialog: ProgressDialog

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_log_in, container, false)
        auth = FirebaseAuth.getInstance()

        val white = ContextCompat.getColor(requireContext(), R.color.text_primary)

        // ✅ Bind TextInputLayouts and EditTexts separately
        emailLayout = view.findViewById(R.id.email_layout)
        passwordLayout = view.findViewById(R.id.password_layout)
        emailInput = view.findViewById(R.id.email_input)
        passwordInput = view.findViewById(R.id.password_input)
        loginButton = view.findViewById(R.id.login_button)

        // ✅ Apply white color style to the layouts
        listOf(emailLayout, passwordLayout).forEach {
            it.boxStrokeColor = white
            it.setBoxStrokeColor(white)
            it.defaultHintTextColor = ColorStateList.valueOf(white)
        }

        // ✅ Setup progress dialog
        progressDialog = ProgressDialog(requireContext()).apply {
            setMessage("Logging in...")
            setCancelable(false)
        }

        // ✅ Handle login button click
        loginButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()
            if (validateInput(email, password)) {
                loginWithEmail(email, password)
            }
        }

        return view
    }

    // ✅ Input validation
    private fun validateInput(email: String, password: String): Boolean {
        return when {
            email.isEmpty() -> {
                emailLayout.error = "Email is required"
                false
            }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                emailLayout.error = "Invalid email format"
                false
            }
            password.isEmpty() -> {
                passwordLayout.error = "Password is required"
                false
            }
            password.length < 6 -> {
                passwordLayout.error = "Password must be at least 6 characters"
                false
            }
            else -> {
                emailLayout.error = null
                passwordLayout.error = null
                true
            }
        }
    }

    // ✅ Firebase login logic
    private fun loginWithEmail(email: String, password: String) {
        progressDialog.show()

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                val uid = auth.currentUser?.uid
                if (uid != null) {
                    fetchStudentData(uid)
                } else {
                    progressDialog.dismiss()
                    Toast.makeText(requireContext(), "Unexpected error. Try again.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                val message = when {
                    e.message?.contains("password", ignoreCase = true) == true -> "Incorrect password."
                    e.message?.contains("no user", ignoreCase = true) == true -> "Account not found."
                    else -> e.localizedMessage ?: "Login failed."
                }
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            }
    }

    // ✅ Fetch student details from Firestore
    private fun fetchStudentData(uid: String) {
        FirebaseFirestore.getInstance().collection("students")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                progressDialog.dismiss()
                if (doc.exists()) {
                    val name = doc.getString("fullName") ?: "Student"
                    val rollNumber = doc.getString("usn") ?: "N/A"

                    Toast.makeText(requireContext(), "Welcome $name", Toast.LENGTH_SHORT).show()

                    val intent = Intent(requireActivity(), MainActivity::class.java).apply {
                        putExtra("studentName", name)
                        putExtra("rollNumber", rollNumber)
                    }
                    startActivity(intent)
                    requireActivity().finish()
                } else {
                    Toast.makeText(requireContext(), "No student record found. Contact admin.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                progressDialog.dismiss()
                Toast.makeText(requireContext(), "Firestore error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
