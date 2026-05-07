package com.example.madproject

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.firestore.ListenerRegistration

class ChatActivity : AppCompatActivity() {

    private lateinit var chatRv: RecyclerView
    private lateinit var messageInput: EditText
    private lateinit var sendBtn: FloatingActionButton
    private lateinit var nameTv: TextView
    private lateinit var roleTv: TextView
    
    private val repository = FirestoreRepository()
    private lateinit var adapter: ChatAdapter
    private var messagesListener: ListenerRegistration? = null
    
    private var receiverId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        receiverId = intent.getStringExtra("RECEIVER_ID")
        if (receiverId == null) {
            Toast.makeText(this, "Error: User not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupRecyclerView()
        fetchUserDetails()
        listenForMessages()

        sendBtn.setOnClickListener {
            val text = messageInput.text.toString().trim()
            if (text.isNotEmpty()) {
                repository.sendMessage(receiverId!!, text) { success ->
                    if (success) {
                        messageInput.setText("")
                    } else {
                        Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        findViewById<ImageView>(R.id.back_btn).setOnClickListener {
            finish()
        }
    }

    private fun initViews() {
        chatRv = findViewById(R.id.chat_rv)
        messageInput = findViewById(R.id.message_input)
        sendBtn = findViewById(R.id.send_btn)
        
        // Finding TextViews inside toolbar_content
        val toolbarContent = findViewById<android.widget.LinearLayout>(R.id.toolbar_content)
        val textContainer = toolbarContent.getChildAt(2) as android.widget.LinearLayout
        nameTv = textContainer.getChildAt(0) as TextView
        roleTv = textContainer.getChildAt(1) as TextView
    }

    private fun setupRecyclerView() {
        adapter = ChatAdapter(emptyList())
        chatRv.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        chatRv.adapter = adapter
    }

    private fun fetchUserDetails() {
        repository.getUserDetails(receiverId!!) { user ->
            user?.let {
                nameTv.text = it.name
                roleTv.text = it.role
            }
        }
    }

    private fun listenForMessages() {
        messagesListener = repository.getMessages(receiverId!!) { messages ->
            adapter.updateMessages(messages)
            if (messages.isNotEmpty()) {
                chatRv.smoothScrollToPosition(messages.size - 1)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        messagesListener?.remove()
    }
}