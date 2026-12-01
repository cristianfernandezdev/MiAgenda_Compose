package com.example.miagenda.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.miagenda.R
import com.example.miagenda.modelo.Contacto

// Adapter del RecyclerView que muestra la lista de contactos.
class ContactoAdapter(
    private val listener: OnContactoListener
) : RecyclerView.Adapter<ContactoAdapter.ContactoViewHolder>() {

    // Interfaz para comunicar los clicks al Activity
    interface OnContactoListener {
        fun onContactoClick(contacto: Contacto)            // click normal
        fun onContactoLongClick(contacto: Contacto, vista: View) // click largo
    }

    // Lista actual de contactos que se muestran
    private var contactos: List<Contacto> = emptyList()

    // Actualiza la lista completa y refresca la vista
    fun mostrar(nuevos: List<Contacto>) {
        contactos = nuevos
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ContactoViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_contacto, parent, false)
        return ContactoViewHolder(vista)
    }

    override fun getItemCount(): Int {
        return contactos.size
    }

    override fun onBindViewHolder(holder: ContactoViewHolder, position: Int) {
        holder.bind(contactos[position])
    }

    // ViewHolder: representa una fila de la lista
    inner class ContactoViewHolder(view: View) : RecyclerView.ViewHolder(view) {

        private val nombreText: TextView = view.findViewById(R.id.contact_name)
        private val telefonoText: TextView = view.findViewById(R.id.contact_phone)
        private val emailText: TextView = view.findViewById(R.id.contact_email)
        private val favoritoText: TextView = view.findViewById(R.id.contact_favorite)

        fun bind(contacto: Contacto) {
            // Nombre
            nombreText.text = contacto.nombre

            // Telefono y categoria juntos
            telefonoText.text = itemView.context.getString(
                R.string.row_phone_category,
                contacto.telefono,
                contacto.categoria
            )

            // Email: se muestra solo si existe
            if (contacto.email != null) {
                emailText.text = contacto.email
                emailText.visibility = View.VISIBLE
            } else {
                emailText.visibility = View.GONE
            }

            // Estrella de favorito
            if (contacto.favorito) {
                favoritoText.visibility = View.VISIBLE
            } else {
                favoritoText.visibility = View.GONE
            }

            // Click normal: abrir detalle
            itemView.setOnClickListener(object : View.OnClickListener {
                override fun onClick(v: View) {
                    listener.onContactoClick(contacto)
                }
            })

            // Click largo: menu popup (editar/eliminar)
            itemView.setOnLongClickListener(object : View.OnLongClickListener {
                override fun onLongClick(v: View): Boolean {
                    listener.onContactoLongClick(contacto, itemView)
                    return true
                }
            })
        }
    }
}
