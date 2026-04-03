package com.example.mykHospital
import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class CentroMedico (
    var id: String = "",
    var nombre: String = "",
    var lat: Double = 0.0,
    var lon: Double = 0.0,
    var horario: Map<String, String> = emptyMap(),
    var imagenUrl: String = "",
    var especialidades: Map<String, Boolean> = emptyMap()
)
