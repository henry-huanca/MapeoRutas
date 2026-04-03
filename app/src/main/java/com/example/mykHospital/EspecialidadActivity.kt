package com.example.mykHospital

import android.app.Dialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener

class EspecialidadActivity: AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var adapter: EspecialidadAdapter
    private lateinit var btnAgregar: Button
    private lateinit var lista: MutableList<Especialidad>
    private val db= FirebaseDatabase.getInstance().getReference("especialidades")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
            setContentView(R.layout.activity_especialidad)


        rv = findViewById(R.id.rvEspecialidades)
        btnAgregar = findViewById(R.id.btnAgregarEspecialidad)
        lista = mutableListOf()

        adapter = EspecialidadAdapter(
            lista,
            onEditar ={mostrarDialogoEditar(it)},
            onEliminar = {eliminarEspecialidad(it)}
        )

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        cargarEspecialidades()

        btnAgregar.setOnClickListener {
            mostrarDialogoAgregar()
        }
    }

    private fun cargarEspecialidades() {
        db.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                lista.clear()
                for (child in snapshot.children) {
                    val especialidad = child.getValue(Especialidad::class.java)
                    if (especialidad != null) {
                        lista.add(especialidad)
                    }
                }
                adapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {}

        })
    }

    private fun mostrarDialogoAgregar() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_especialidad)

        val editarNombre = dialog.findViewById<EditText>(R.id.editNombreEspecialidad)
        val btnGuardar = dialog.findViewById<Button>(R.id.btnGuardarEspecialidad)

        btnGuardar.setOnClickListener {
            val nombre = editarNombre.text.toString().trim()
            if (nombre.isEmpty()) {
                editarNombre.error = "ingresar un nombre"
                return@setOnClickListener
            }

            val id = db.push().key ?: return@setOnClickListener

            val nueva = Especialidad(id, nombre)
            db.child(id).setValue(nueva)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun mostrarDialogoEditar(especialidad: Especialidad) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_especialidad)

        val editarNombre = dialog.findViewById<EditText>(R.id.editNombreEspecialidad)
        val btnGuardar = dialog.findViewById<Button>(R.id.btnGuardarEspecialidad)

        editarNombre.setText(especialidad.nombre)

        btnGuardar.setOnClickListener {
            val nombre = editarNombre.text.toString().trim()
            if (nombre.isEmpty()) {
                editarNombre.error = "ingresar un nombre"
                return@setOnClickListener
            }

            val actualizarNombre = Especialidad(especialidad.id, nombre)
            db.child(especialidad.id).setValue(actualizarNombre)
            dialog.dismiss()
        }

        dialog.show()


    }

    private fun eliminarEspecialidad(especialidad: Especialidad) {
        db.child(especialidad.id).removeValue()
    }
}
