package com.example.mykHospital

import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class CentroMedicoActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var btnAgregar: Button
    private lateinit var adapter: CentroMedicoAdapter
    private val lista = mutableListOf<CentroMedico>()

    private val dbCentros = FirebaseDatabase.getInstance().getReference("centros_medicos")
    private val dbEspecialidades = FirebaseDatabase.getInstance().getReference("especialidades")
    private val storage = FirebaseStorage.getInstance().reference

    private val REQUEST_IMAGE = 1001
    private var imagenSeleccionadaUri: Uri? = null


    private val listaEspIds = mutableListOf<String>()
    private val listaEspNombres = mutableListOf<String>()
    private val seleccionados = mutableListOf<Boolean>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_centro_medico)

        rv = findViewById(R.id.rvCentros)
        btnAgregar = findViewById(R.id.btnAgregarCentro)

        adapter = CentroMedicoAdapter(lista,
            onEditar = { abrirDialogoEditar(it) },
            onEliminar = { eliminarCentro(it) })

        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        cargarEspecialidadesDisponibles()
        cargarCentros()

        btnAgregar.setOnClickListener { abrirDialogoAgregar() }
    }

    private fun cargarEspecialidadesDisponibles() {
        dbEspecialidades.addListenerForSingleValueEvent(object: ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listaEspIds.clear()
                listaEspNombres.clear()
                for (child in snapshot.children) {
                    val id = child.key ?: continue
                    val nombre = child.child("nombre").getValue(String::class.java) ?: continue
                    listaEspIds.add(id)
                    listaEspNombres.add(nombre)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun cargarCentros() {
        dbCentros.addValueEventListener(object: ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                lista.clear()
                for (child in snapshot.children) {
                    val c = child.getValue(CentroMedico::class.java)
                    if (c != null) {
                        c.id = child.key ?: ""
                        lista.add(c)
                    }
                }
                adapter.notifyDataSetChanged()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun abrirDialogoAgregar() {
        mostrarDialogoCentro(null)
    }

    private fun abrirDialogoEditar(centro: CentroMedico) {
        mostrarDialogoCentro(centro)
    }

    private fun mostrarDialogoCentro(centro: CentroMedico?) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_centro_medico)

        val editNombre = dialog.findViewById<EditText>(R.id.editNombreCentro)
        val editLat = dialog.findViewById<EditText>(R.id.editLat)
        val editLon = dialog.findViewById<EditText>(R.id.editLon)

        val editLunes = dialog.findViewById<EditText>(R.id.editLunes)
        val editMartes = dialog.findViewById<EditText>(R.id.editMartes)
        val editMiercoles = dialog.findViewById<EditText>(R.id.editMiercoles)
        val editJueves = dialog.findViewById<EditText>(R.id.editJueves)
        val editViernes = dialog.findViewById<EditText>(R.id.editViernes)
        val editSabado = dialog.findViewById<EditText>(R.id.editSabado)
        val editDomingo = dialog.findViewById<EditText>(R.id.editDomingo)

        val btnSeleccionarEspecialidades = dialog.findViewById<Button>(R.id.btnSeleccionarEspecialidades)
        val imgPreview = dialog.findViewById<ImageView>(R.id.imgPreview)
        val btnSeleccionarImagen = dialog.findViewById<Button>(R.id.btnSeleccionarImagen)
        val btnGuardar = dialog.findViewById<Button>(R.id.btnGuardarCentro)


        val mapaEspecialidadesInicial = mutableMapOf<String,Boolean>()
        if (centro != null) {
            editNombre.setText(centro.nombre)
            editLat.setText(centro.lat.toString())
            editLon.setText(centro.lon.toString())
            editLunes.setText(centro.horario["lunes"] ?: "")
            editMartes.setText(centro.horario["martes"] ?: "")
            editMiercoles.setText(centro.horario["miercoles"] ?: "")
            editJueves.setText(centro.horario["jueves"] ?: "")
            editViernes.setText(centro.horario["viernes"] ?: "")
            editSabado.setText(centro.horario["sabado"] ?: "")
            editDomingo.setText(centro.horario["domingo"] ?: "")
            mapaEspecialidadesInicial.putAll(centro.especialidades)

        }


        seleccionados.clear()
        for (i in listaEspIds.indices) {
            val id = listaEspIds[i]
            val sel = mapaEspecialidadesInicial[id] == true
            seleccionados.add(sel)
        }

        btnSeleccionarEspecialidades.setOnClickListener {
            mostrarDialogoEspecialidadesMulti(seleccionados)
        }

        btnSeleccionarImagen.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, REQUEST_IMAGE)

        }

        imagenSeleccionadaUri?.let { imgPreview.setImageURI(it) }

        btnGuardar.setOnClickListener {
            val nombre = editNombre.text.toString().trim()
            val lat = editLat.text.toString().toDoubleOrNull() ?: 0.0
            val lon = editLon.text.toString().toDoubleOrNull() ?: 0.0

            if (nombre.isEmpty()) {
                editNombre.error = "Ingrese nombre"
                return@setOnClickListener
            }


            val horarios = mapOf(
                "lunes" to editLunes.text.toString(),
                "martes" to editMartes.text.toString(),
                "miercoles" to editMiercoles.text.toString(),
                "jueves" to editJueves.text.toString(),
                "viernes" to editViernes.text.toString(),
                "sabado" to editSabado.text.toString(),
                "domingo" to editDomingo.text.toString()
            )


            val mapaEsp = mutableMapOf<String, Boolean>()
            for (i in listaEspIds.indices) {
                mapaEsp[listaEspIds[i]] = seleccionados.getOrNull(i) == true
            }


            val idCentro = centro?.id ?: dbCentros.push().key ?: UUID.randomUUID().toString()
            val centroNuevo = CentroMedico(
                id = idCentro,
                nombre = nombre,
                lat = lat,
                lon = lon,
                horario = horarios,
                imagenUrl = centro?.imagenUrl ?: ""
            )


            if (imagenSeleccionadaUri != null) {
                val fileRef = storage.child("centros/$idCentro.jpg")
                val uploadTask = fileRef.putFile(imagenSeleccionadaUri!!)
                uploadTask.continueWithTask { task ->
                    if (!task.isSuccessful) throw task.exception ?: Exception("Error upload")
                    fileRef.downloadUrl
                }.addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val downloadUri = task.result
                        centroNuevo.imagenUrl = downloadUri.toString()
                        centroNuevo.especialidades = mapaEsp
                        dbCentros.child(idCentro).setValue(centroNuevo)
                        Toast.makeText(this, "Centro guardado", Toast.LENGTH_SHORT).show()
                        imagenSeleccionadaUri = null
                        dialog.dismiss()
                    } else {
                        Toast.makeText(this, "Error subiendo imagen", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                // No hay imagen nueva
                centroNuevo.especialidades = mapaEsp
                dbCentros.child(idCentro).setValue(centroNuevo)
                Toast.makeText(this, "Centro guardado", Toast.LENGTH_SHORT).show()
                dialog.dismiss()
            }
        }

        dialog.show()
    }


    private fun mostrarDialogoEspecialidadesMulti(seleccionadosPrev: MutableList<Boolean>) {
        val items = listaEspNombres.toTypedArray()
        val checked = seleccionadosPrev.toBooleanArray()
        AlertDialog.Builder(this)
            .setTitle("Seleccionar especialidades")
            .setMultiChoiceItems(items, checked) { _, which, isChecked ->
                if (which in seleccionadosPrev.indices) seleccionadosPrev[which] = isChecked
            }
            .setPositiveButton("OK") { d, _ -> d.dismiss() }
            .show()
    }


    private fun eliminarCentro(centro: CentroMedico) {
        AlertDialog.Builder(this)
            .setTitle("Confirmar")
            .setMessage("Eliminar ${centro.nombre}?")
            .setPositiveButton("Si") { _, _ ->
                dbCentros.child(centro.id).removeValue()
            }.setNegativeButton("No", null).show()
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_IMAGE && resultCode == Activity.RESULT_OK) {
            imagenSeleccionadaUri = data?.data
        }
    }
}
