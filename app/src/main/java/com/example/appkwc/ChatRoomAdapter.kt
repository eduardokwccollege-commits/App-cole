package com.example.appkwc

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Adaptador para mostrar una lista de CONTACTOS (User).
// La lógica es para contactos, aunque el nombre del archivo sea ChatRoomAdapter.
class ChatRoomAdapter(
    private val contacts: List<User>,
    private val onItemClicked: (User) -> Unit
) : RecyclerView.Adapter<ChatRoomAdapter.ContactViewHolder>() {

    // El ViewHolder para un item de contacto
    class ContactViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val contactNameTextView: TextView = view.findViewById(R.id.tv_contact_name)
    }

    // Infla el layout item_contact.xml
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contact, parent, false)
        return ContactViewHolder(view)
    }

    // Asigna el nombre del usuario a la vista de texto
    override fun onBindViewHolder(holder: ContactViewHolder, position: Int) {
        val contact = contacts[position]
        holder.contactNameTextView.text = contact.username
        holder.itemView.setOnClickListener { onItemClicked(contact) }
    }

    override fun getItemCount() = contacts.size
}
