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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StaffActiveWishesActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private val repository = FirestoreRepository()
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_staff_active_wishes)

        container = findViewById(R.id.active_wishes_container)
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        startListening()
    }

    private fun startListening() {
        listener = repository.getStaffActiveWishes { wishes ->
            container.removeAllViews() // PART 5: Real-time - clear list
            if (wishes.isEmpty()) {
                val tv = TextView(this)
                tv.text = "No active wishes at the moment"
                tv.textAlignment = View.TEXT_ALIGNMENT_CENTER
                tv.setTextColor(Color.BLACK) // PART 1: Explicit Black
                tv.setPadding(0, 100, 0, 0)
                tv.alpha = 0.6f
                container.addView(tv)
                return@getStaffActiveWishes
            }

            for (wish in wishes) {
                Log.d("DEBUG", "Wish fetched: $wish")
                
                // PART 4: Fetch actual volunteer name from users collection
                val volunteerId = wish.assignedVolunteerId
                if (volunteerId != null) {
                    repository.getUserDetails(volunteerId) { volunteer ->
                        if (volunteer == null) {
                            Log.d("DEBUG", "Volunteer fetched: NULL for ID $volunteerId")
                        } else {
                            Log.d("DEBUG", "Volunteer fetched: $volunteer")
                        }
                        
                        val volunteerName = volunteer?.name ?: "Volunteer"
                        val volunteerPhone = volunteer?.phoneNumber ?: "N/A"
                        
                        addActiveWishCard(wish, volunteerName, volunteerPhone)
                    }
                } else {
                    Log.d("DEBUG", "Wish has no assignedVolunteerId: ${wish.wishId}")
                    addActiveWishCard(wish, "Assigned", "N/A")
                }
            }
        }
    }

    private fun addActiveWishCard(wish: Wish, volunteerName: String, volunteerPhone: String) {
        val card = MaterialCardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, dpToPx(16))
        card.layoutParams = params
        card.radius = dpToPx(20).toFloat() // PART 5: 20dp
        card.cardElevation = dpToPx(4).toFloat() // PART 5: 4dp
        card.setCardBackgroundColor(Color.WHITE)
        card.strokeWidth = dpToPx(1)
        card.strokeColor = Color.parseColor("#EEEEEE")

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16)) // PART 5: 16dp

        // TITLE: For <childName>
        val titleText = TextView(this)
        titleText.text = "For ${wish.childName}"
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f) // 16sp
        titleText.typeface = Typeface.DEFAULT_BOLD
        titleText.setTextColor(Color.BLACK) // Explicit Black

        // DESCRIPTION
        val descText = TextView(this)
        descText.text = wish.description
        descText.textSize = 14f
        descText.setTextColor(Color.parseColor("#666666")) // Secondary text
        descText.setPadding(0, dpToPx(4), 0, dpToPx(8)) // Spacing 8dp

        // INFO SECTION
        val infoLayout = LinearLayout(this)
        infoLayout.orientation = LinearLayout.VERTICAL

        // PART 3 & 4: Delivery mode fallback logic
        val deliveryTextValue = if (wish.deliveryMode.isNullOrEmpty()) {
            "Please contact volunteer to know about delivery mode"
        } else {
            wish.deliveryMode.replaceFirstChar { it.uppercase() }
        }
        infoLayout.addView(createInfoTextView("🚚 Delivery: $deliveryTextValue"))
        
        infoLayout.addView(createInfoTextView("📦 Category: ${wish.category.replaceFirstChar { it.uppercase() }}"))
        infoLayout.addView(createInfoTextView("📍 ${wish.orphanageName}"))
        
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val dateStr = wish.expiryDate?.let { sdf.format(Date(it)) } ?: "N/A"
        infoLayout.addView(createInfoTextView("📅 Expiry: $dateStr"))
        
        // VOLUNTEER CONTACT
        val volunteerText = createInfoTextView("👤 Volunteer: $volunteerName")
        volunteerText.typeface = Typeface.DEFAULT_BOLD
        infoLayout.addView(volunteerText)
        
        infoLayout.addView(createInfoTextView("📞 Phone: $volunteerPhone"))

        // BUTTONS row
        val btnLayout = LinearLayout(this)
        btnLayout.orientation = LinearLayout.HORIZONTAL
        btnLayout.setPadding(0, dpToPx(16), 0, 0)
        btnLayout.gravity = Gravity.END

        val btnMessage = createActionButton("Message", "#2196F3") // Blue #2196F3
        btnMessage.setOnClickListener { openChat(wish.assignedVolunteerId ?: "") }

        val btnCall = createActionButton("Call", "#4CAF50") // Green #4CAF50
        btnCall.setOnClickListener {
            if (volunteerPhone != "N/A") {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = Uri.parse("tel:$volunteerPhone")
                startActivity(intent)
            }
        }

        val btnReceived = createActionButton("Received", "#FF4081") // Pink
        btnReceived.setOnClickListener {
            wish.wishId?.let { id ->
                repository.markAsReceived(id) { success, message ->
                    if (success) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnParams = LinearLayout.LayoutParams(-2, -2)
        btnParams.setMargins(dpToPx(8), 0, 0, 0) // Button spacing 8dp
        
        btnLayout.addView(btnMessage)
        btnLayout.addView(btnCall, btnParams)
        btnLayout.addView(btnReceived, btnParams)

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
        tv.setTextColor(Color.parseColor("#444444")) // Dark grey for info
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
        btn.textSize = 11f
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