package com.example.madproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.card.MaterialCardView

class VolunteerHomeActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_volunteer_home)

        val user = UserManager.currentUser
        val nameTv = findViewById<TextView>(R.id.volunteer_name_tv)
        
        user?.let {
            nameTv.text = "Hi, ${it.name}"
        }

        // Categories
        findViewById<MaterialCardView>(R.id.cat_toys).setOnClickListener {
            openCategory("Toys")
        }

        findViewById<MaterialCardView>(R.id.cat_stationery).setOnClickListener {
            openCategory("Stationery")
        }

        findViewById<MaterialCardView>(R.id.cat_books).setOnClickListener {
            openCategory("Books")
        }

        findViewById<MaterialCardView>(R.id.cat_sports).setOnClickListener {
            openCategory("Sports")
        }

        findViewById<MaterialCardView>(R.id.cat_clothes).setOnClickListener {
            openCategory("Clothes")
        }

        // My Contributions Card - Matched with Staff Active Wishes UI
        val cardContributions = findViewById<MaterialCardView>(R.id.cardMyContributions)
        cardContributions.setOnClickListener {
            Log.d("NAV_DEBUG", "Opening My Contributions")
            startActivity(Intent(this, VolunteerContributionsActivity::class.java))
        }

        findViewById<BottomNavigationView>(R.id.bottom_nav).setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                R.id.nav_messages -> {
                    // Changed to MessagesActivity for the conversation list
                    startActivity(Intent(this, MessagesActivity::class.java))
                    true
                }
                R.id.nav_home -> true
                else -> false
            }
        }
    }

    private fun openCategory(category: String) {
        val intent = Intent(this, VolunteerWishListingActivity::class.java)
        intent.putExtra("CATEGORY", category)
        startActivity(intent)
    }
}
