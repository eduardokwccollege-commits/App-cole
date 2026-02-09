package com.example.appkwc

import android.annotation.SuppressLint
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.appkwc.databinding.StudentListItemBinding

class StudentListAdapter(
    private var userList: List<User>,
    private val userRole: String,
    private val onDeleteClickListener: (User) -> Unit
) : RecyclerView.Adapter<StudentListAdapter.StudentViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StudentViewHolder {
        val binding = StudentListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return StudentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StudentViewHolder, position: Int) {
        holder.bind(userList[position])
    }

    override fun getItemCount(): Int = userList.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateList(newList: List<User>) {
        userList = newList
        notifyDataSetChanged()
    }

    fun getCurrentList(): List<User> {
        return userList
    }

    inner class StudentViewHolder(private val binding: StudentListItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(user: User) {
            binding.studentNameTextView.text = user.username
            binding.studentGradeTextView.text = "Rol: ${user.role}"

            // Muestra el grado solo si es un alumno
            if (user.role == "Alumno" && !user.grade.isNullOrEmpty()) {
                binding.studentRealGradeTextView.visibility = View.VISIBLE
                binding.studentRealGradeTextView.text = "Grado: ${user.grade}"
            } else {
                binding.studentRealGradeTextView.visibility = View.GONE
            }

            // --- LÓGICA DE PERMISOS BASADA EN EL ROL ---
            if (userRole == "Área Administrativa") {
                // 1. Mostrar información sensible (contraseña)
                binding.studentPasswordTextView.visibility = View.VISIBLE
                binding.studentPasswordTextView.text = "Contraseña: ${user.password ?: "N/A"}"
                
                // 2. Mostrar y habilitar el botón de eliminar
                binding.deleteUserButton.visibility = View.VISIBLE
                binding.deleteUserButton.setOnClickListener { onDeleteClickListener(user) }

                // 3. Habilitar el clic en toda la tarjeta para EDITAR
                itemView.isClickable = true
                itemView.setOnClickListener {
                    val context = itemView.context
                    val intent = Intent(context, EditProfileActivity::class.java).apply {
                        putExtra("USER_ID", user.id)
                    }
                    context.startActivity(intent)
                }
            } else {
                // Si NO es admin:
                // 1. Ocultar información sensible
                binding.studentPasswordTextView.visibility = View.GONE
                
                // 2. Ocultar el botón de eliminar
                binding.deleteUserButton.visibility = View.GONE

                // 3. Deshabilitar completamente el clic para editar
                itemView.isClickable = false
                itemView.setOnClickListener(null)
            }
        }
    }
}
