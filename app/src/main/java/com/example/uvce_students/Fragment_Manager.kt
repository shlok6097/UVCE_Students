package com.example.uvce_students



import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment

import com.example.uvce_students.databinding.ActivityFragmentManagerBinding

class Fragment_Manager : AppCompatActivity() {

    private lateinit var binding: ActivityFragmentManagerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFragmentManagerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get NavHostFragment safely
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.fragment_nav_manager) as? NavHostFragment
                ?: return finish()

        val navController = navHostFragment.navController


        // Navigate after a short delay to ensure NavController is ready
        binding.root.post {
            when (intent.getStringExtra("destination")) {

                "profile" -> navController.navigate(R.id.profile)
                "notification" -> navController.navigate(R.id.notifications)
                else -> { /* Optional default */ }
            }
        }
    }
}
