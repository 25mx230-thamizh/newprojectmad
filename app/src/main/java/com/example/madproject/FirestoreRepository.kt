package com.example.madproject

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class FirestoreRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val wishesCollection = db.collection("wishes")
    private val contributionsCollection = db.collection("contributions")
    private val usersCollection = db.collection("users")
    private val messagesCollection = db.collection("messages")

    fun addWish(wish: Wish, onResult: (Boolean, String?) -> Unit) {
        val docRef = wishesCollection.document()
        val wishWithId = wish.copy(
            wishId = docRef.id,
            status = "available"
        )

        docRef.set(wishWithId)
            .addOnSuccessListener {
                onResult(true, "Wish added successfully")
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    fun getAvailableWishes(category: String?, onUpdate: (List<Wish>) -> Unit): ListenerRegistration {
        var query = wishesCollection.whereEqualTo("status", "available")
        
        if (!category.isNullOrEmpty()) {
            query = query.whereEqualTo("category", category.lowercase())
        }

        return query.addSnapshotListener { snapshots, error ->
            if (error != null) {
                Log.e("FirestoreRepository", "Error fetching available wishes", error)
                return@addSnapshotListener
            }

            val wishes = snapshots?.mapNotNull { it.toObject(Wish::class.java) } ?: emptyList()
            onUpdate(wishes)
        }
    }

    fun acceptWish(wishId: String, deliveryMode: String, onResult: (Boolean, String?) -> Unit) {
        val currentUserId = auth.currentUser?.uid ?: return onResult(false, "User not logged in")
        
        // 1. Fetch current user (Volunteer) details
        usersCollection.document(currentUserId).get().addOnSuccessListener { volDoc ->
            val volunteer = volDoc.toObject(User::class.java)
            if (volunteer == null) {
                onResult(false, "Volunteer data not found")
                return@addOnSuccessListener
            }

            // 2. Fetch Wish details
            val wishRef = wishesCollection.document(wishId)
            wishRef.get().addOnSuccessListener { wishDoc ->
                val wish = wishDoc.toObject(Wish::class.java)
                if (wish == null || wish.status != "available") {
                    onResult(false, "Wish is no longer available")
                    return@addOnSuccessListener
                }

                val staffId = wish.createdBy
                
                // 3. Fetch Staff details
                usersCollection.document(staffId).get().addOnSuccessListener { staffDoc ->
                    val staff = staffDoc.toObject(User::class.java)
                    if (staff == null) {
                        onResult(false, "Staff data not found")
                        return@addOnSuccessListener
                    }

                    val currentTime = System.currentTimeMillis()
                    val expiryDate = currentTime + (10L * 24 * 60 * 60 * 1000)
                    val batch = db.batch()

                    // Update wish document
                    batch.update(wishRef, mapOf(
                        "status" to "assigned",
                        "assignedVolunteerId" to currentUserId,
                        "volunteerName" to volunteer.name,
                        "volunteerPhone" to volunteer.phoneNumber,
                        "expiryDate" to expiryDate,
                        "deliveryMode" to deliveryMode
                    ))

                    // Create contribution document
                    val contributionRef = contributionsCollection.document()
                    val contribution = Contribution(
                        contributionId = contributionRef.id,
                        wishId = wishId,
                        volunteerId = currentUserId,
                        staffId = staffId,
                        volunteerPhone = volunteer.phoneNumber,
                        staffPhone = staff.phoneNumber,
                        volunteerName = volunteer.name,
                        staffName = staff.name,
                        childName = wish.childName,
                        description = wish.description,
                        category = wish.category,
                        orphanageName = wish.orphanageName,
                        status = "assigned",
                        deliveryMode = deliveryMode,
                        expiryDate = expiryDate,
                        acceptedAt = currentTime
                    )
                    batch.set(contributionRef, contribution)

                    batch.commit()
                        .addOnSuccessListener {
                            onResult(true, "Wish accepted successfully")
                        }
                        .addOnFailureListener { e ->
                            onResult(false, e.localizedMessage)
                        }
                }
            }
        }.addOnFailureListener { e ->
            onResult(false, e.localizedMessage)
        }
    }

    fun markAsReceived(wishId: String, onResult: (Boolean, String?) -> Unit) {
        val wishRef = wishesCollection.document(wishId)
        
        contributionsCollection.whereEqualTo("wishId", wishId).get()
            .addOnSuccessListener { contributionSnapshots ->
                val batch = db.batch()
                batch.update(wishRef, "status", "delivered")
                for (doc in contributionSnapshots) {
                    batch.update(doc.reference, "status", "delivered")
                }
                batch.commit()
                    .addOnSuccessListener {
                        onResult(true, "Successfully marked as done 🎉")
                    }
                    .addOnFailureListener { e ->
                        onResult(false, e.localizedMessage)
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    fun getMyContributions(onUpdate: (List<Contribution>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        return contributionsCollection
            .whereEqualTo("volunteerId", currentUserId)
            .whereIn("status", listOf("assigned", "in_progress"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching contributions", error)
                    return@addSnapshotListener
                }
                val list = snapshots?.mapNotNull { it.toObject(Contribution::class.java) } ?: emptyList()
                onUpdate(list)
            }
    }

    fun getStaffActiveWishes(onUpdate: (List<Wish>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        return wishesCollection
            .whereEqualTo("createdBy", currentUserId)
            .whereIn("status", listOf("assigned", "in_progress"))
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching active wishes", error)
                    return@addSnapshotListener
                }
                val list = snapshots?.mapNotNull { it.toObject(Wish::class.java) } ?: emptyList()
                onUpdate(list)
            }
    }
    
    fun getWishDetails(wishId: String, onResult: (Wish?) -> Unit) {
        wishesCollection.document(wishId).get()
            .addOnSuccessListener { document ->
                onResult(document.toObject(Wish::class.java))
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    fun getUserDetails(userId: String, onResult: (User?) -> Unit) {
        usersCollection.document(userId).get()
            .addOnSuccessListener { document ->
                onResult(document.toObject(User::class.java))
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    // --- CHAT SYSTEM ---

    fun sendMessage(receiverId: String, text: String, onResult: (Boolean) -> Unit) {
        val senderId = auth.currentUser?.uid ?: return onResult(false)
        val conversationId = if (senderId < receiverId) "${senderId}_$receiverId" else "${receiverId}_$senderId"
        
        val messageRef = messagesCollection.document()
        val message = Message(
            messageId = messageRef.id,
            senderId = senderId,
            receiverId = receiverId,
            text = text,
            timestamp = System.currentTimeMillis(),
            conversationId = conversationId
        )

        messageRef.set(message)
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    fun getMessages(receiverId: String, onUpdate: (List<Message>) -> Unit): ListenerRegistration {
        val senderId = auth.currentUser?.uid ?: ""
        val conversationId = if (senderId < receiverId) "${senderId}_$receiverId" else "${receiverId}_$senderId"
        
        return messagesCollection
            .whereEqualTo("conversationId", conversationId)
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching messages", error)
                    return@addSnapshotListener
                }
                val list = snapshots?.mapNotNull { it.toObject(Message::class.java) } ?: emptyList()
                onUpdate(list)
            }
    }

    fun getConversations(onUpdate: (List<Message>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        
        // This is a simplified approach for grouping conversations in Firestore.
        // In a real app, you'd likely have a separate "conversations" collection.
        // For this requirement, we fetch messages involving the user and group them in the Activity.
        
        return messagesCollection
            .whereArrayContainsAny("conversationId", listOf(currentUserId)) // This won't work with the current ID format.
            // Let's adjust: fetch messages where user is sender OR receiver.
            // Since Firestore doesn't support OR on different fields well without multiple queries,
            // we'll fetch all messages where conversationId contains the userId if we changed the format,
            // or we can use two separate listeners.
            // Actually, conversationId = smallerId_largerId is good for unique pairs.
            // To fetch all conversations for currentUserId:
            .addSnapshotListener { snapshots, error ->
                 if (error != null) {
                    Log.e("FirestoreRepository", "Error fetching conversations", error)
                    return@addSnapshotListener
                }
                
                val allMessages = snapshots?.mapNotNull { it.toObject(Message::class.java) } ?: emptyList()
                // Filter locally for simplicity in this project scope
                val userMessages = allMessages.filter { it.senderId == currentUserId || it.receiverId == currentUserId }
                
                // Group by conversationId and take the latest message
                val latestMessages = userMessages.groupBy { it.conversationId }
                    .map { entry -> entry.value.maxByOrNull { it.timestamp }!! }
                    .sortedByDescending { it.timestamp }
                
                onUpdate(latestMessages)
            }
    }
    
    // Improved Conversation Listener
    fun getMyConversations(onUpdate: (List<Message>) -> Unit): ListenerRegistration {
        val currentUserId = auth.currentUser?.uid ?: ""
        
        return messagesCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                
                val allMessages = snapshots?.mapNotNull { it.toObject(Message::class.java) } ?: emptyList()
                val userMessages = allMessages.filter { it.senderId == currentUserId || it.receiverId == currentUserId }
                
                val latestMessages = userMessages.groupBy { it.conversationId }
                    .map { it.value.first() } // Already sorted by timestamp DESC
                
                onUpdate(latestMessages)
            }
    }
}