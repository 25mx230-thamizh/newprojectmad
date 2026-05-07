package com.example.madproject

data class User(
    val uid: String? = null,
    val email: String = "",
    val role: String = "", // "Staff" or "Volunteer"
    val name: String = "",
    val phoneNumber: String = "", // Renamed from mobile for consistency
    var orphanageName: String? = null,
    var address: String? = null,
    var isVerified: Boolean = false
)

data class Wish(
    var wishId: String? = null,
    val description: String = "",
    val childName: String = "",
    val orphanageName: String = "",
    val category: String = "toys", // toys, books, stationery, clothes, sports
    val createdBy: String = "", // Staff userId
    val status: String = "available",
    val assignedVolunteerId: String? = null,
    val volunteerName: String? = null, // Added for display
    val volunteerPhone: String? = null, // Added for display
    val deliveryMode: String? = null,
    val expiryDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Contribution(
    var contributionId: String? = null,
    val wishId: String = "",
    val volunteerId: String = "",
    val staffId: String = "",
    val volunteerPhone: String = "",
    val staffPhone: String = "",
    val volunteerName: String = "",
    val staffName: String = "",
    val childName: String = "",
    val description: String = "",
    val category: String = "",
    val orphanageName: String = "",
    val status: String = "assigned",
    val deliveryMode: String? = null,
    val expiryDate: Long = 0,
    val acceptedAt: Long = System.currentTimeMillis()
)

data class Message(
    var messageId: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val conversationId: String = ""
)

object UserManager {
    var currentUser: User? = null
    
    fun logout() {
        currentUser = null
    }
}

object WishManager {
    fun getActiveWishesCount(orphanageName: String?, wishes: List<Wish>): Int {
        return wishes.count { 
            it.orphanageName == orphanageName && 
            (it.status == "assigned" || it.status == "in_progress") 
        }
    }

    fun getDeliveredCount(orphanageName: String?, wishes: List<Wish>): Int {
        return wishes.count { it.orphanageName == orphanageName && it.status == "delivered" }
    }
}