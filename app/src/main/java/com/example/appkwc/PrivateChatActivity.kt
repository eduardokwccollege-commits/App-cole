package com.example.appkwc

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class PrivateChatActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_CONTACT_ID = "EXTRA_CONTACT_ID"
        const val EXTRA_CONTACT_NAME = "EXTRA_CONTACT_NAME"
    }

    private lateinit var messagesRecyclerView: RecyclerView
    private lateinit var messageEditText: EditText
    private lateinit var sendButton: ImageButton
    private lateinit var toolbar: Toolbar

    private lateinit var messageAdapter: MessageAdapter
    private val messagesList = mutableListOf<Message>()

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var contactId: String? = null
    private var currentUserId: String? = null
    private var chatRoomId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_private_chat)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        // Habilitar el botón de "Atrás" en la barra de herramientas
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        currentUserId = auth.currentUser?.uid
        contactId = intent.getStringExtra(EXTRA_CONTACT_ID)
        val contactName = intent.getStringExtra(EXTRA_CONTACT_NAME)

        if (currentUserId == null || contactId == null) {
            Toast.makeText(this, "Error: Información de chat inválida.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        chatRoomId = if (currentUserId!! < contactId!!) {
            "${currentUserId}_${contactId}"
        } else {
            "${contactId}_${currentUserId}"
        }

        // Establecer el título de la ActionBar
        title = contactName ?: "Chat"

        messagesRecyclerView = findViewById(R.id.rv_messages)
        messageEditText = findViewById(R.id.et_message)
        sendButton = findViewById(R.id.btn_send)

        setupRecyclerView()
        listenForMessages()

        sendButton.setOnClickListener {
            val messageText = messageEditText.text.toString()
            if (messageText.isNotBlank()) {
                sendMessage(messageText)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        // Manejar el clic en el botón de "Atrás"
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    private fun setupRecyclerView() {
        messageAdapter = MessageAdapter(messagesList)
        messagesRecyclerView.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        messagesRecyclerView.adapter = messageAdapter
    }

    private fun listenForMessages() {
        chatRoomId?.let {
            db.collection("chats").document(it).collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Toast.makeText(this, "Error al cargar mensajes: ${error.message}", Toast.LENGTH_SHORT).show()
                        return@addSnapshotListener
                    }

                    snapshot?.let {
                        messagesList.clear()
                        messagesList.addAll(it.toObjects(Message::class.java))
                        messageAdapter.notifyDataSetChanged()
                        messagesRecyclerView.scrollToPosition(messagesList.size - 1)
                    }
                }
        }
    }

    private fun sendMessage(text: String) {
        if (chatRoomId == null || currentUserId == null) return

        val message = Message(
            senderId = currentUserId!!,
            text = text
        )

        db.collection("chats").document(chatRoomId!!).collection("messages")
            .add(message)
            .addOnSuccessListener {
                messageEditText.text.clear()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al enviar el mensaje: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
