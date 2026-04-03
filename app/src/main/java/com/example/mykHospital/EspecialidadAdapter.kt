package com.example.mykHospital

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class EspecialidadAdapter(
    private val lista: MutableList<Especialidad>,
    private val onEditar: (Especialidad) -> Unit,
    private val onEliminar: (Especialidad) -> Unit
) : RecyclerView.Adapter<EspecialidadAdapter.ViewHolder>(){

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView){
        val nombre = itemView.findViewById<TextView>(R.id.txtNombreEspecialidad)
        val btnEditar = itemView.findViewById<ImageButton>(R.id.btnEditar)
        val btnEliminar = itemView.findViewById<ImageButton>(R.id.btnEliminar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view =
            LayoutInflater.from(parent.context).inflate(R.layout.item_especialidad, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = lista.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val especialidad = lista[position]
        holder.nombre.text = especialidad.nombre

        holder.btnEditar.setOnClickListener {
            onEditar(especialidad)
        }

        holder.btnEliminar.setOnClickListener {
            onEliminar(especialidad)
        }

    }
}
