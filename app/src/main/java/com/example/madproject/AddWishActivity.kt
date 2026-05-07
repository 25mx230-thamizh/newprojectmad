package com.example.madproject

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class AddWishActivity : AppCompatActivity() {
    
    private lateinit var wishesContainer: LinearLayout
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_wish)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        wishesContainer = findViewById(R.id.previous_wishes_container)

        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        // PART 1: Update Category System
        val categories = arrayOf("toys", "books", "stationery", "clothes", "sports")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        val categoryDropdown = findViewById<AutoCompleteTextView>(R.id.category_dropdown)
        categoryDropdown.setAdapter(adapter)
        categoryDropdown.setText("toys", false)

        listenForMyWishes()

        findViewById<Button>(R.id.submit_wish_btn).setOnClickListener {
            val childName = findViewById<TextInputEditText>(R.id.child_name_input).text.toString().trim()
            val description = findViewById<TextInputEditText>(R.id.wish_desc_input).text.toString().trim()
            val category = categoryDropdown.text.toString().lowercase().trim()
            val orphanageName = UserManager.currentUser?.orphanageName ?: ""
            val userId = auth.currentUser?.uid ?: ""

            if (childName.isEmpty() || description.isEmpty() || category.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Create Wish object with category instead of type
            val wish = Wish(
                description = description,
                childName = childName,
                orphanageName = orphanageName,
                category = category,
                createdBy = userId,
                status = "available",
                assignedVolunteerId = null,
                expiryDate = null,
                createdAt = System.currentTimeMillis()
            )

            db.collection("wishes").add(wish)
                .addOnSuccessListener { documentReference ->
                    val generatedId = documentReference.id
                    documentReference.update("wishId", generatedId)
                    
                    Toast.makeText(this, "Wish added successfully", Toast.LENGTH_SHORT).show()
                    Log.d("AddWishActivity", "Wish stored")

                    findViewById<TextInputEditText>(R.id.child_name_input).setText("")
                    findViewById<TextInputEditText>(R.id.wish_desc_input).setText("")
                    categoryDropdown.setText("toys", false)
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    Log.e("AddWishActivity", "Error adding wish", e)
                }
        }
    }

    private fun listenForMyWishes() {
        val currentUserId = auth.currentUser?.uid ?: return

        db.collection("wishes")
            .whereEqualTo("createdBy", currentUserId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("AddWishActivity", "Listen failed.", error)
                    return@addSnapshotListener
                }

                wishesContainer.removeAllViews()
                if (snapshots == null || snapshots.isEmpty) {
                    val tv = TextView(this)
                    tv.text = "No wishes uploaded yet."
                    tv.textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                    wishesContainer.addView(tv)
                    return@addSnapshotListener
                }

                for (doc in snapshots) {
                    val name = doc.getString("childName") ?: "Unknown"
                    val category = doc.getString("category") ?: "toys"
                    val desc = doc.getString("description") ?: ""
                    addWishCard(name, category, desc)
                }
            }
    }

    private fun addWishCard(name: String, category: String, desc: String) {
        val card = MaterialCardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, 32)
        card.layoutParams = params
        card.radius = 48f
        card.cardElevation = 8f
        
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)
        
        val nameTv = TextView(this)
        nameTv.text = name
        nameTv.textSize = 18f
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD)
        
        val categoryTv = TextView(this)
        categoryTv.text = "Category: $category"
        categoryTv.setTextColor(resources.getColor(R.color.primary_pink, null))
        
        val descTv = TextView(this)
        descTv.text = desc
        descTv.setPadding(0, 10, 0, 0)
        
        layout.addView(nameTv)
        layout.addView(categoryTv)
        layout.addView(descTv)
        card.addView(layout)
        wishesContainer.addView(card)
    }
}