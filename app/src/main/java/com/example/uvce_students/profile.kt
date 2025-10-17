package com.example.uvce_students

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.uvce_students.databinding.FragmentProfileBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class profile : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private var isEditing = false
    private var imageUri: Uri? = null

    companion object {
        private const val PICK_IMAGE_REQUEST = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)

        setupDropdowns()
        loadProfileData()

        binding.editSaveButton.setOnClickListener {
            if (isEditing) saveProfileChanges() else enableEditing(true)
        }

        binding.editProfileImageButton.setOnClickListener {
            pickImageFromGallery()
        }

        binding.confirmLogoutButton.setOnClickListener {
            logoutUser()
        }

        binding.iconImage.setOnClickListener {
            val intent = Intent(requireContext(), MainActivity::class.java)
            startActivity(intent)
        }
        val white = ContextCompat.getColor(requireContext(), R.color.text_primary)

        binding.nameInputLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.FatherInputLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.usnIdInputLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.emailInputLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.contactNumberInputLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.hobbyLayout.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }
        binding.nicknameInputLayout.apply {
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

        binding.BranchL.apply {
            boxStrokeColor = white
            setBoxStrokeColor(white)
            defaultHintTextColor = ColorStateList.valueOf(white)
        }

        setupExpandableCards()
        setupFeedbackSubmission()

        return binding.root
    }

    // ------------------------------
    // 🔹 Load Data from Firestore
    // ------------------------------
    private fun loadProfileData() {
        val uid = auth.currentUser?.uid ?: return

        firestore.collection("students").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.apply {
                        nameEditText.setText(doc.getString("fullName"))
                        FatherEditText.setText(doc.getString("fatherName"))
                        userIdEditText.setText(doc.getString("usn"))
                        emailEditText.setText(doc.getString("email"))
                        contactNumberEditText.setText(doc.getString("mobile"))
                        hobbyEditText.setText(doc.getString("hobby") ?: "")
                        nicknameEditText.setText(doc.getString("nickname") ?: "")
                        Degree.setText(doc.getString("degree"), false)
                        semister.setText(doc.getString("semester"), false)
                        Branch.setText(doc.getString("branch"), false)

                        val photoUrl = doc.getString("photoUrl")
                        if (!photoUrl.isNullOrEmpty()) {
                            Glide.with(this@profile)
                                .load(photoUrl)
                                .placeholder(R.drawable.profile)
                                .into(profileImageView)
                        }
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Failed to load profile", Toast.LENGTH_SHORT).show()
            }
    }

    // ------------------------------
    // 🔹 Enable/Disable Editing
    // ------------------------------
    private fun enableEditing(enable: Boolean) {
        isEditing = enable
        binding.apply {
            nameEditText.isEnabled = enable
            FatherEditText.isEnabled = enable
            contactNumberEditText.isEnabled = enable
            hobbyEditText.isEnabled = enable
            nicknameEditText.isEnabled = enable
            Degree.isEnabled = enable
            semister.isEnabled = enable
            Branch.isEnabled = enable

            editSaveButton.text = if (enable) "Save" else "Edit Profile"
        }
    }

    // ------------------------------
    // 🔹 Save Profile Changes
    // ------------------------------
    private fun saveProfileChanges() {
        val uid = auth.currentUser?.uid ?: return
        val name = binding.nameEditText.text.toString().trim()
        val father = binding.FatherEditText.text.toString().trim()
        val mobile = binding.contactNumberEditText.text.toString().trim()
        val hobby = binding.hobbyEditText.text.toString().trim()
        val nickname = binding.nicknameEditText.text.toString().trim()
        val degree = binding.Degree.text.toString().trim()
        val semester = binding.semister.text.toString().trim()
        val branch = binding.Branch.text.toString().trim()

        if (name.isEmpty() || mobile.length < 10) {
            Toast.makeText(requireContext(), "Fill required fields properly", Toast.LENGTH_SHORT).show()
            return
        }

        val updates = mapOf(
            "fullName" to name,
            "fatherName" to father,
            "mobile" to mobile,
            "hobby" to hobby,
            "nickname" to nickname,
            "degree" to degree,
            "semester" to semester,
            "branch" to branch
        )

        firestore.collection("students").document(uid)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Profile updated", Toast.LENGTH_SHORT).show()
                enableEditing(false)
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Update failed", Toast.LENGTH_SHORT).show()
            }
    }

    // ------------------------------
    // 🔹 Pick and Upload Profile Image
    // ------------------------------
    private fun pickImageFromGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK) {
            imageUri = data?.data
            imageUri?.let {
                binding.profileImageView.setImageURI(it)
                uploadProfileImage(it)
            }
        }
    }

    private fun uploadProfileImage(uri: Uri) {
        val uid = auth.currentUser?.uid ?: return
        val ref = storage.reference.child("profileImages/$uid.jpg")

        ref.putFile(uri)
            .addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { url ->
                    firestore.collection("students").document(uid)
                        .update("photoUrl", url.toString())
                        .addOnSuccessListener {
                            Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Upload failed", Toast.LENGTH_SHORT).show()
            }
    }

    // ------------------------------
    // 🔹 Feedback Submission
    // ------------------------------
    private fun setupFeedbackSubmission() {
        binding.submitFeedbackButton.setOnClickListener {
            val feedback = binding.feedbackEditText.text.toString().trim()
            if (feedback.isEmpty()) {
                binding.feedbackEditTextlayout.error = "Please enter feedback"
                return@setOnClickListener
            }

            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            val feedbackMap = hashMapOf(
                "userId" to uid,
                "feedback" to feedback,
                "timestamp" to System.currentTimeMillis()
            )

            firestore.collection("feedback")
                .add(feedbackMap)
                .addOnSuccessListener {
                    Toast.makeText(requireContext(), "Feedback submitted", Toast.LENGTH_SHORT).show()
                    binding.feedbackEditText.setText("")
                }
                .addOnFailureListener {
                    Toast.makeText(requireContext(), "Failed to submit feedback", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // ------------------------------
    // 🔹 Logout Functionality
    // ------------------------------
    private fun logoutUser() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { d, _ ->
                auth.signOut()
                Toast.makeText(requireContext(), "Logged out", Toast.LENGTH_SHORT).show()
                // Navigate to login activity
                startActivity(Intent(requireContext(), Get_In::class.java))
                requireActivity().finish()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ------------------------------
    // 🔹 Expandable Cards (Feedback, Help, Logout)
    // ------------------------------
    private fun setupExpandableCards() {
        fun toggleVisibility(header: View, content: View) {
            header.setOnClickListener {
                content.visibility = if (content.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }

        toggleVisibility(binding.feedbackHeader, binding.feedbackContent)
        toggleVisibility(binding.logoutHeader, binding.logoutContent)
        toggleVisibility(binding.helpHeader, binding.helpContent)
    }

    // ------------------------------
    // 🔹 Dropdown Setup
    // ------------------------------
    private fun setupDropdowns() {
        val degrees = listOf("B.Tech", "M.Tech")
        val semesters = (1..8).map { it.toString() }
        val branches = listOf("CSE", "ECE", "ME", "Civil", "AIML/AIDS", "ISE", "EEE")

        fun setAdapter(target: android.widget.AutoCompleteTextView, items: List<String>) {
            target.setAdapter(
                ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, items)
            )
        }

        setAdapter(binding.Degree, degrees)
        setAdapter(binding.semister, semesters)
        setAdapter(binding.Branch, branches)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
