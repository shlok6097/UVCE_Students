package com.example.uvce_students

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            saveFcmToken()
        }
        showDynamicPopup()


        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        // Setup BottomNav
        val bottomNav: BottomNavigationView = findViewById(R.id.bottomNav)
        bottomNav.setupWithNavController(navController)
        // Handle profile icon click
        findViewById<ImageView>(R.id.profileIcon).setOnClickListener {
            val intent = Intent(this, Fragment_Manager::class.java).apply {
                putExtra("destination", "profile")
            }
            startActivity(intent)
        }

        findViewById<ImageView>(R.id.notificationBell).setOnClickListener {
            val intent = Intent(this, Fragment_Manager::class.java).apply {
                putExtra("destination", "notification")
            }
            startActivity(intent)
        }

    }
    private fun saveFcmToken() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            println("FCM token: $token") // log in Logcat
            FirebaseFirestore.getInstance()
                .collection("students")
                .document(userId)
                .update("fcmToken", token)
                .addOnSuccessListener { println("Token saved successfully") }
                .addOnFailureListener { e -> println("Failed to save token: $e") }
        }
    }
    private fun showDynamicPopup() {
        val db = FirebaseFirestore.getInstance()
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)

        db.collection("appMessages").document("homePopup")
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val isActive = doc.getBoolean("isActive") ?: true
                    val title = doc.getString("title") ?: "Notice"
                    val message = doc.getString("message") ?: ""
                    val version = doc.getString("version") ?: "0.0.0"

                    // Read previous version safely
                    val lastSeenVersion: String = when (val v = prefs.all["homePopupVersion"]) {
                        is String -> v
                        is Long -> v.toString() // convert old Long to string
                        else -> "0.0.0"
                    }

                    fun isNewerVersion(current: String, lastSeen: String): Boolean {
                        val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
                        val lastParts = lastSeen.split(".").map { it.toIntOrNull() ?: 0 }
                        for (i in 0 until maxOf(currentParts.size, lastParts.size)) {
                            val c = currentParts.getOrElse(i) { 0 }
                            val l = lastParts.getOrElse(i) { 0 }
                            if (c > l) return true
                            if (c < l) return false
                        }
                        return false
                    }

                    if (isActive && isNewerVersion(version, lastSeenVersion)) {
                        val builder = AlertDialog.Builder(this)
                        builder.setTitle(title)
                        builder.setMessage(message)
                        builder.setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                        builder.setNeutralButton("Contact") { _, _ ->
                            val emailIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@example.com"))
                                putExtra(Intent.EXTRA_SUBJECT, "App Support")
                            }
                            startActivity(Intent.createChooser(emailIntent, "Send Email"))
                        }
                        builder.show()

                        prefs.edit().putString("homePopupVersion", version).apply()
                    }
                }
            }
            .addOnFailureListener { e -> e.printStackTrace() }
    }






}