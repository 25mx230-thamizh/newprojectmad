package com.example.madproject

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration

class MessagesActivity : AppCompatActivity() {

    private lateinit var messagesRv: RecyclerView
    private lateinit var emptyTv: TextView
    private val repository = FirestoreRepository()
    private lateinit var adapter: MessagesAdapter
    private var conversationsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_messages)

        messagesRv = findViewById(R.id.messages_rv)
        emptyTv = findViewById(R.id.empty_tv)
        
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        setupRecyclerView()
        startListening()
    }

    private fun setupRecyclerView() {
        adapter = MessagesAdapter(emptyList()) { receiverId ->
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("RECEIVER_ID", receiverId)
            startActivity(intent)
        }
        messagesRv.layoutManager = LinearLayoutManager(this)
        messagesRv.adapter = adapter
    }

    private fun startListening() {
        conversationsListener = repository.getMyConversations { latestMessages ->
            if (latestMessages.isEmpty()) {
                emptyTv.visibility = View.VISIBLE
                messagesRv.visibility = View.GONE
            } else {
                emptyTv.visibility = View.GONE
                messagesRv.visibility = View.VISIBLE
                adapter.updateConversations(latestMessages)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        conversationsListener?.remove()
    }
}