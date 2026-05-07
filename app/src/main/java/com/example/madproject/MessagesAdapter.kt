package com.example.madproject

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessagesAdapter(
    private var conversations: List<Message>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<MessagesAdapter.ConversationViewHolder>() {

    private val repository = FirestoreRepository()
    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConversationViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_conversation, parent, false)
        return ConversationViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConversationViewHolder, position: Int) {
        val message = conversations[position]
        
        // Find the other user's ID
        val otherUserId = if (message.senderId == currentUserId) message.receiverId else message.senderId
        
        // Fetch user details for the name
        repository.getUserDetails(otherUserId) { user ->
            holder.nameText.text = user?.name ?: "Unknown User"
        }

        holder.lastMsgText.text = message.text
        
        val sdf = SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
        holder.timestampText.text = sdf.format(Date(message.timestamp))

        holder.itemView.setOnClickListener {
            onItemClick(otherUserId)
        }
    }

    override fun getItemCount(): Int = conversations.size

    fun updateConversations(newConversations: List<Message>) {
        conversations = newConversations
        notifyDataSetChanged()
    }

    class ConversationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameText: TextView = view.findViewById(R.id.name_text)
        val lastMsgText: TextView = view.findViewById(R.id.last_msg_text)
        val timestampText: TextView = view.findViewById(R.id.timestamp_text)
    }
}