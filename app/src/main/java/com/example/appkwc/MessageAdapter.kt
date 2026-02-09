package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Locale

// Modelo de datos para un único mensaje
data class Message(
    val senderId: String = "",
    val text: String = "",
    val timestamp: Timestamp = Timestamp.now()
)

class MessageAdapter(private val messages: List<Message>) : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    private val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
    }

    // ViewHolder genérico que solo contiene las vistas comunes
    class MessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageBody: TextView = view.findViewById(R.id.tv_message_body)
        val timestamp: TextView = view.findViewById(R.id.tv_timestamp)
    }

    // Decide qué tipo de vista usar (enviado o recibido)
    override fun getItemViewType(position: Int): Int {
        val message = messages[position]
        return if (message.senderId == currentUserId) {
            VIEW_TYPE_SENT
        } else {
            VIEW_TYPE_RECEIVED
        }
    }

    // Infla el layout correcto según el tipo de vista
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val view = if (viewType == VIEW_TYPE_SENT) {
            layoutInflater.inflate(R.layout.item_chat_message_sent, parent, false)
        } else {
            layoutInflater.inflate(R.layout.item_chat_message_received, parent, false)
        }
        return MessageViewHolder(view)
    }

    // Vincula los datos del mensaje a las vistas
    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        holder.messageBody.text = message.text
        // Formatear el timestamp a una hora legible
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        holder.timestamp.text = sdf.format(message.timestamp.toDate())
    }

    override fun getItemCount() = messages.size
}
