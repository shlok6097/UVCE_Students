package com.example.uvce_students

import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Patterns
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.uvce_students.databinding.FragmentSignUpBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignUp : Fragment() {
    private var _binding: FragmentSignUpBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var progressIndicator: CircularProgressIndicator

    private var accountType: String = "Student"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSignUpBinding.inflate(inflater, container, false)

        progressIndicator = binding.progressBar

        setupDropdowns()

        binding.signup.setOnClickListener {
            registerUser()
        }
        val white = ContextCompat.getColor(requireContext(), R.color.text_primary)

        binding.name.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.fathername.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.mobile.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.usn.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.email.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.startYearLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.endyearLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.degreeLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.semisterLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.startYearLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.BranchL.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.password.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.confirmPassword.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }




        return binding.root
    }

    private fun setupDropdowns() {
        val years = (2022..2050).map { it.toString() }
        val degrees = listOf("B.Tech", "M.Tech")
        val semesters = (1..8).map { it.toString() }
        val branches = listOf("CSE", "ECE", "ME", "Civil", "AIML/AIDS", "ISE", "EEE")

        fun setAdapter(target: android.widget.AutoCompleteTextView, items: List<String>) {
            target.setAdapter(
                ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, items)
            )
        }

        setAdapter(binding.startYear, years)
        setAdapter(binding.endYear, years)
        setAdapter(binding.Degree, degrees)
        setAdapter(binding.semister, semesters)
        setAdapter(binding.Branch, branches)
    }

    private fun registerUser() {
        val fullName = binding.name.editText?.text.toString().trim()
        val fatherName = binding.fathername.editText?.text.toString().trim()
        val mobile = binding.mobile.editText?.text.toString().trim()
        val usn = binding.usn.editText?.text.toString().trim()
        val email = binding.email.editText?.text.toString().trim()
        val startYear = binding.startYear.text.toString().trim()
        val endYear = binding.endYear.text.toString().trim()
        val degree = binding.Degree.text.toString().trim()
        val semester = binding.semister.text.toString().trim()
        val branch = binding.Branch.text.toString().trim()
        val password = binding.password.editText?.text.toString()
        val confirmPassword = binding.confirmPassword.editText?.text.toString()

        if (!validateInputs(fullName, fatherName, mobile, usn, email, password, confirmPassword)) return
        if (password != confirmPassword) {
            binding.confirmPassword.error = "Passwords do not match"
            showError("Passwords do not match")
            return
        }

        showLoading(true)

        // Check if USN already exists
        firestore.collection("students")
            .whereEqualTo("usn", usn)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    showLoading(false)
                    binding.usn.error = "USN already registered"
                    return@addOnSuccessListener
                }

                // Register with Firebase Auth
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener { result ->
                        val uid = result.user?.uid ?: return@addOnSuccessListener
                        val userMap = hashMapOf(
                            "uid" to uid,
                            "fullName" to fullName,
                            "fatherName" to fatherName,
                            "mobile" to mobile,
                            "usn" to usn,
                            "email" to email,
                            "accountType" to accountType,
                            "startYear" to startYear,
                            "endYear" to endYear,
                            "degree" to degree,
                            "semester" to semester,
                            "branch" to branch,
                            "role" to "Student",
                            "createdAt" to System.currentTimeMillis()
                        )

                        firestore.collection("students")
                            .document(uid)
                            .set(userMap)
                            .addOnSuccessListener {
                                auth.currentUser?.sendEmailVerification()
                                showLoading(false)
                                MaterialAlertDialogBuilder(requireContext())
                                    .setTitle("Account Created")
                                    .setMessage("Please verify your email before login.")
                                    .setPositiveButton("OK") { d, _ -> d.dismiss() }
                                    .show()
                                clearFields()
                            }
                            .addOnFailureListener { e ->
                                showLoading(false)
                                showError("Firestore Error: ${e.message}")
                            }
                    }
                    .addOnFailureListener { e ->
                        showLoading(false)
                        showError("Auth Error: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                showLoading(false)
                showError("Firestore Error: ${e.message}")
            }
    }

    private fun validateInputs(
        fullName: String, fatherName: String, mobile: String, usn: String,
        email: String, password: String, confirmPassword: String
    ): Boolean {
        var valid = true
        if (fullName.isEmpty()) { binding.name.error = "Required"; valid = false }
        if (fatherName.isEmpty()) { binding.fathername.error = "Required"; valid = false }
        if (mobile.isEmpty() || mobile.length < 10) { binding.mobile.error = "Invalid Mobile"; valid = false }
        if (usn.isEmpty()) { binding.usn.error = "Required"; valid = false }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) { binding.email.error = "Invalid Email"; valid = false }
        if (password.length < 6) { binding.password.error = "Password >=6 chars"; valid = false }
        if (password != confirmPassword) { binding.confirmPassword.error = "Password mismatch"; valid = false }
        return valid
    }

    private fun showLoading(show: Boolean) {
        progressIndicator.visibility = if (show) View.VISIBLE else View.GONE
        binding.signup.isEnabled = !show
    }

    private fun clearFields() {
        binding.apply {
            name.editText?.setText("")
            fathername.editText?.setText("")
            mobile.editText?.setText("")
            usn.editText?.setText("")
            email.editText?.setText("")
            startYear.setText("")
            endYear.setText("")
            Degree.setText("")
            semister.setText("")
            Branch.setText("")
            password.editText?.setText("")
            confirmPassword.editText?.setText("")
        }
    }

    private fun showError(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
