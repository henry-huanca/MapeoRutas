package com.example.mykHospital

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.squareup.picasso.Picasso

class CentroMedicoAdapter(
    private val lista: MutableList<CentroMedico>,
    private val onEditar: (CentroMedico) -> Unit,
    private val onEliminar: (CentroMedico) -> Unit
) : RecyclerView.Adapter<CentroMedicoAdapter.ViewHolder>() {

    inner class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val img = v.findViewById<ImageView>(R.id.imgCentro)
        val nombre = v.findViewById<TextView>(R.id.txtNombreCentro)
        val horario = v.findViewById<TextView>(R.id.txtHorarioCentro)
        val btnEditar = v.findViewById<ImageButton>(R.id.btnEditarCentro)
        val btnEliminar = v.findViewById<ImageButton>(R.id.btnEliminarCentro)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_centro_medico, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = lista.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val c = lista[position]
        holder.nombre.text = c.nombre

        holder.horario.text = c.horario["lunes"] ?: ""

        if (c.imagenUrl.isNotEmpty()) {

            Picasso.get().load(c.imagenUrl).placeholder(android.R.drawable.ic_menu_gallery).into(holder.img)
        } else {
            holder.img.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        holder.btnEditar.setOnClickListener { onEditar(c) }
        holder.btnEliminar.setOnClickListener { onEliminar(c) }
    }
}
