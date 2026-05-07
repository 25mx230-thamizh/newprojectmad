package com.example.madproject

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VolunteerContributionsActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private val repository = FirestoreRepository()
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_volunteer_contributions)

        container = findViewById(R.id.contributions_container)
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        startListening()
    }

    private fun startListening() {
        listener = repository.getMyContributions { contributions ->
            container.removeAllViews()
            if (contributions.isEmpty()) {
                val tv = TextView(this)
                tv.text = "No active contributions yet"
                tv.textAlignment = View.TEXT_ALIGNMENT_CENTER
                tv.setTextColor(Color.BLACK)
                tv.setPadding(0, 100, 0, 0)
                tv.alpha = 0.6f
                container.addView(tv)
                return@getMyContributions
            }

            for (contribution in contributions) {
                Log.d("DEBUG", "Contribution: $contribution")
                
                // PART 2: Nested fetch - fetch Wish details using wishId
                repository.getWishDetails(contribution.wishId) { wish ->
                    if (wish == null) {
                        Log.d("DEBUG", "Wish fetched: NULL for ID ${contribution.wishId}")
                        return@getWishDetails
                    }
                    Log.d("DEBUG", "Wish fetched: $wish")

                    // Then fetch Staff user details using staffId
                    repository.getUserDetails(contribution.staffId) { staff ->
                        if (staff == null) {
                            Log.d("DEBUG", "Staff fetched: NULL for ID ${contribution.staffId}")
                        } else {
                            Log.d("DEBUG", "Staff fetched: $staff")
                        }
                        
                        val staffName = staff?.name ?: "Staff Member"
                        val staffPhone = staff?.phoneNumber ?: "N/A"
                        
                        addContributionCard(contribution, wish, staffName, staffPhone)
                    }
                }
            }
        }
    }

    private fun addContributionCard(contribution: Contribution, wish: Wish, staffName: String, staffPhone: String) {
        val card = MaterialCardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, dpToPx(16))
        card.layoutParams = params
        card.radius = dpToPx(20).toFloat() // PART 5: 20dp corner radius
        card.cardElevation = dpToPx(4).toFloat() // PART 5: 4dp elevation
        card.setCardBackgroundColor(Color.WHITE)
        card.strokeWidth = dpToPx(1)
        card.strokeColor = Color.parseColor("#EEEEEE")

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))

        // TITLE: For <childName>
        val titleText = TextView(this)
        titleText.text = "For ${wish.childName}"
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        titleText.typeface = Typeface.DEFAULT_BOLD
        titleText.setTextColor(Color.BLACK) // PART 1: Explicit Black

        // DESCRIPTION: <description>
        val descText = TextView(this)
        descText.text = wish.description
        descText.textSize = 14f
        descText.setTextColor(Color.parseColor("#666666")) // PART 1: Secondary text #666666
        descText.setPadding(0, dpToPx(4), 0, dpToPx(8))

        // INFO SECTION
        val infoLayout = LinearLayout(this)
        infoLayout.orientation = LinearLayout.VERTICAL

        infoLayout.addView(createInfoTextView("📦 Category: ${wish.category.replaceFirstChar { it.uppercase() }}"))
        infoLayout.addView(createInfoTextView("📍 ${wish.orphanageName}"))
        
        // PART 3: Delivery mode fallback logic
        val deliveryMode = if (contribution.deliveryMode.isNullOrEmpty()) {
            "Please contact volunteer to know about delivery mode"
        } else {
            contribution.deliveryMode.replaceFirstChar { it.uppercase() }
        }
        infoLayout.addView(createInfoTextView("🚚 Delivery: $deliveryMode"))
        
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val dateStr = if (contribution.expiryDate > 0) sdf.format(Date(contribution.expiryDate)) else "N/A"
        infoLayout.addView(createInfoTextView("📅 Expiry: $dateStr"))
        
        // CONTACT: Staff Name/Phone
        val staffContactText = createInfoTextView("📞 Staff: $staffName ($staffPhone)")
        staffContactText.typeface = Typeface.DEFAULT_BOLD
        infoLayout.addView(staffContactText)

        // BUTTONS: Message + Call
        val btnLayout = LinearLayout(this)
        btnLayout.orientation = LinearLayout.HORIZONTAL
        btnLayout.setPadding(0, dpToPx(16), 0, 0)
        btnLayout.gravity = Gravity.END

        val btnMessage = createActionButton("Message", "#2196F3") // PART 5: Blue #2196F3
        btnMessage.setOnClickListener { openChat(contribution.staffId) }

        val btnCall = createActionButton("Call", "#4CAF50") // PART 5: Green #4CAF50
        btnCall.setOnClickListener {
            if (staffPhone != "N/A") {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:$staffPhone")
                startActivity(intent)
            }
        }

        val btnParams = LinearLayout.LayoutParams(-2, -2)
        btnParams.setMargins(dpToPx(8), 0, 0, 0) // Button spacing 8dp
        
        btnLayout.addView(btnMessage)
        btnLayout.addView(btnCall, btnParams)

        layout.addView(titleText)
        layout.addView(descText)
        layout.addView(infoLayout)
        layout.addView(btnLayout)

        card.addView(layout)
        container.addView(card)
    }

    private fun createInfoTextView(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.textSize = 14f
        tv.setTextColor(Color.parseColor("#444444")) // PART 1: Explicit Dark Grey
        tv.setPadding(0, dpToPx(2), 0, dpToPx(2))
        return tv
    }

    private fun createActionButton(text: String, colorHex: String): MaterialButton {
        val btn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonStyle)
        btn.text = text
        btn.isAllCaps = false
        btn.cornerRadius = dpToPx(12)
        btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor(colorHex))
        btn.setTextColor(Color.WHITE)
        btn.textSize = 12f
        return btn
    }

    private fun openChat(userId: String) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("RECEIVER_ID", userId)
        startActivity(intent)
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), resources.displayMetrics).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        listener?.remove()
    }
}