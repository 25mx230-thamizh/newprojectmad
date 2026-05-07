package com.example.madproject

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.google.firebase.firestore.FirebaseFirestore

class VolunteerWishListingActivity : AppCompatActivity() {

    private lateinit var wishesContainer: LinearLayout
    private lateinit var db: FirebaseFirestore
    private lateinit var progressBar: ProgressBar
    private val repository = FirestoreRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_volunteer_wish_listing)

        db = FirebaseFirestore.getInstance()
        wishesContainer = findViewById(R.id.wish_listing_rv_container)
        
        progressBar = ProgressBar(this)
        val progressParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40))
        progressParams.gravity = Gravity.CENTER
        progressBar.layoutParams = progressParams
        progressBar.visibility = View.VISIBLE
        wishesContainer.addView(progressBar)

        val category = intent.getStringExtra("CATEGORY") ?: "toys"
        findViewById<TextView>(R.id.header_title).text = "${category.replaceFirstChar { it.uppercase() }} Wishes"

        findViewById<TextView>(R.id.back_btn).setOnClickListener {
            finish()
        }

        fetchWishesFromCloud(category)
    }

    private fun fetchWishesFromCloud(category: String) {
        val selectedCategory = category.lowercase()
        Log.d("VOLUNTEER", "Category used: $selectedCategory")
        
        repository.getAvailableWishes(selectedCategory) { wishes ->
            progressBar.visibility = View.GONE
            wishesContainer.removeAllViews()

            if (wishes.isEmpty()) {
                val emptyTv = TextView(this)
                emptyTv.text = "No pending wishes in this category"
                emptyTv.textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                emptyTv.setPadding(60, 100, 60, 60)
                emptyTv.alpha = 0.6f
                wishesContainer.addView(emptyTv)
                return@getAvailableWishes
            }

            for (wish in wishes) {
                addWishCard(
                    wish.wishId ?: "",
                    wish.childName,
                    wish.orphanageName,
                    wish.description
                )
            }
        }
    }

    private fun addWishCard(wishId: String, childName: String, orphanageName: String, description: String) {
        val card = MaterialCardView(this)
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, dpToPx(16))
        card.layoutParams = params
        card.radius = dpToPx(24).toFloat()
        card.cardElevation = dpToPx(4).toFloat()
        card.setCardBackgroundColor(resources.getColor(R.color.white, null))

        val mainLayout = LinearLayout(this)
        mainLayout.orientation = LinearLayout.VERTICAL
        mainLayout.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20))

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL

        val img = ShapeableImageView(this)
        img.layoutParams = LinearLayout.LayoutParams(dpToPx(50), dpToPx(50))
        img.setImageResource(android.R.drawable.ic_menu_gallery)
        img.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
        img.shapeAppearanceModel = img.shapeAppearanceModel.toBuilder().setAllCornerSizes(50f).build()
        img.backgroundTintList = ColorStateList.valueOf(resources.getColor(R.color.soft_pink, null))

        val nameLayout = LinearLayout(this)
        nameLayout.orientation = LinearLayout.VERTICAL
        nameLayout.setPadding(dpToPx(16), 0, 0, 0)

        val nameTv = TextView(this)
        nameTv.text = childName
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
        nameTv.typeface = Typeface.DEFAULT_BOLD
        nameTv.setTextColor(resources.getColor(R.color.text_black, null))

        val orgTv = TextView(this)
        orgTv.text = "$orphanageName ✅"
        orgTv.setTextColor(resources.getColor(R.color.success_green, null))
        orgTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)

        nameLayout.addView(nameTv)
        nameLayout.addView(orgTv)
        header.addView(img)
        header.addView(nameLayout)

        val descTv = TextView(this)
        descTv.text = description
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        descTv.setPadding(0, dpToPx(16), 0, 0)
        descTv.setTextColor(resources.getColor(R.color.text_grey, null))

        val helpBtn = Button(this)
        val btnParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(56))
        btnParams.setMargins(0, dpToPx(20), 0, 0)
        helpBtn.layoutParams = btnParams
        helpBtn.text = "🤝 Help $childName"
        helpBtn.isAllCaps = false
        helpBtn.backgroundTintList = ColorStateList.valueOf(resources.getColor(R.color.primary_pink, null))
        helpBtn.setTextColor(resources.getColor(R.color.white, null))
        helpBtn.typeface = Typeface.DEFAULT_BOLD

        helpBtn.setOnClickListener {
            showDeliveryModeDialog(wishId, childName)
        }

        mainLayout.addView(header)
        mainLayout.addView(descTv)
        mainLayout.addView(helpBtn)
        card.addView(mainLayout)
        wishesContainer.addView(card)
    }

    private fun showDeliveryModeDialog(wishId: String, childName: String) {
        val options = arrayOf("Online", "Offline")
        AlertDialog.Builder(this)
            .setTitle("Select Delivery Mode")
            .setItems(options) { _, which ->
                val selectedMode = options[which].lowercase()
                handleAcceptWish(wishId, childName, selectedMode)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun handleAcceptWish(wishId: String, childName: String, deliveryMode: String) {
        repository.acceptWish(wishId, deliveryMode) { success, message ->
            if (success) {
                Toast.makeText(this, "Thank you! You are now helping $childName ($deliveryMode)", Toast.LENGTH_LONG).show()
                Log.d("VOLUNTEER", "Wish accepted successfully: $wishId")
            } else {
                Toast.makeText(this, "Error: $message", Toast.LENGTH_SHORT).show()
                Log.e("VOLUNTEER", "Failed to accept wish: $message")
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), resources.displayMetrics).toInt()
    }
}