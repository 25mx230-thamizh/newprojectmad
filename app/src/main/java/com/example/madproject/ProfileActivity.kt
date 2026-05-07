package com.example.madproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ProfileActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var wishesListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val user = UserManager.currentUser
        val nameTv = findViewById<TextView>(R.id.user_name)
        val orgTv = findViewById<TextView>(R.id.user_role_org)
        val addressTv = findViewById<TextView>(R.id.address_tv)
        val statusBadge = findViewById<LinearLayout>(R.id.status_badge)
        val logoutBtn = findViewById<Button>(R.id.logout_btn)
        val backBtn = findViewById<TextView>(R.id.back_btn)

        user?.let {
            nameTv.text = it.name
            orgTv.text = if (it.role == "Staff") it.orphanageName ?: "Orphanage Staff" else "Volunteer"
            addressTv.text = it.address ?: "Not provided"
            
            if (it.role == "Staff") {
                statusBadge.visibility = if (it.isVerified) View.VISIBLE else View.GONE
            } else {
                statusBadge.visibility = View.GONE
            }
        }

        backBtn.setOnClickListener {
            finish()
        }

        logoutBtn.setOnClickListener {
            // Sign out from Firebase
            auth.signOut()
            
            // Clear local user data
            UserManager.logout()
            
            // Navigate to MainActivity and clear the activity stack
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    override fun onStart() {
        super.onStart()
        startWishesListener()
    }

    override fun onStop() {
        super.onStop()
        wishesListener?.remove()
    }

    private fun startWishesListener() {
        val user = UserManager.currentUser ?: return
        val currentUserId = auth.currentUser?.uid ?: return
        val impactTv = findViewById<TextView>(R.id.impact_tv)

        if (user.role == "Staff") {
            wishesListener = db.collection("wishes")
                .whereEqualTo("createdBy", currentUserId)
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.e("PROFILE", "Error fetching wishes", error)
                        return@addSnapshotListener
                    }

                    var count = 0
                    if (snapshots != null) {
                        for (doc in snapshots) {
                            val status = doc.getString("status")
                            if (status == "available" || status == "assigned") {
                                count++
                            }
                        }
                    }
                    impactTv.text = "Active Wishes: $count"
                }
        } else {
            // For volunteers, we can also use a real-time listener for fulfilled wishes if needed
            wishesListener = db.collection("wishes")
                .whereEqualTo("assignedVolunteerId", currentUserId)
                .whereEqualTo("status", "delivered")
                .addSnapshotListener { snapshots, error ->
                    if (error != null) {
                        Log.e("PROFILE", "Error fetching fulfilled wishes", error)
                        return@addSnapshotListener
                    }
                    val count = snapshots?.size() ?: 0
                    impactTv.text = "$count Wishes Fulfilled"
                }
        }
    }
}