package com.example.mykHospital

import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.firebase.database.*
import com.squareup.picasso.Picasso
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var map: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val dbEspecialidades = FirebaseDatabase.getInstance().getReference("especialidades")
    private val dbCentros = FirebaseDatabase.getInstance().getReference("centros_medicos")
    private lateinit var myDeviceId: String
    private lateinit var spinner: Spinner
    private lateinit var btnCalculate: Button
    private lateinit var cardDetalles: CardView
    private lateinit var imgHospital: ImageView
    private lateinit var txtNombre: TextView
    private lateinit var txtHorario: TextView
    private lateinit var txtDistancia: TextView

    private val listaEspecialidades = mutableListOf<Especialidad>()
    private val listaCentros = mutableListOf<CentroMedico>()


    private var poly: Polyline? = null
    private val ORS_API_KEY = "5b3ce3597851110001cf624826138ef006c74296adca414c449bc21e"


    private var miLat = 0.0
    private var miLon = 0.0
    private var ubicacionEncontrada = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        myDeviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)

        spinner = findViewById(R.id.spinnerEspecialidades)
        btnCalculate = findViewById(R.id.btnCalculateRoute)

        cardDetalles = findViewById(R.id.cardDetalles)
        imgHospital = findViewById(R.id.imgHospitalDetalle)
        txtNombre = findViewById(R.id.txtNombreHospital)
        txtHorario = findViewById(R.id.txtHorarioHospital)
        txtDistancia = findViewById(R.id.txtDistancia)


        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        val mapFragment = supportFragmentManager.findFragmentById(R.id.map_fragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        cargarEspecialidadesEnSpinner()
        cargarCentrosMedicos()

        btnCalculate.setOnClickListener {
            calcularRutaAlHospitalMasCercano()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap

        map.uiSettings.isMapToolbarEnabled = false
        map.uiSettings.isZoomControlsEnabled = true
        map.isTrafficEnabled = true

        obtenerYSubirMiUbicacion()
        try {
            val mapFragment = supportFragmentManager.findFragmentById(R.id.map_fragment) as SupportMapFragment
            val mapView = mapFragment.view
            val googleLogo = mapView?.findViewWithTag<View>("GoogleWatermark")
            googleLogo?.visibility = View.GONE

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun obtenerYSubirMiUbicacion() {
        if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }

        map.isMyLocationEnabled = true
        map.uiSettings.isMyLocationButtonEnabled = true

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    miLat = location.latitude
                    miLon = location.longitude
                    ubicacionEncontrada = true
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(miLat, miLon), 14f))
                }
            }
    }

    private fun actualizarMarcadoresPorEspecialidad(especialidadId: String) {
        if (!::map.isInitialized) return

        map.clear()
        poly = null


        cardDetalles.visibility = View.GONE

        var encontrados = 0

        for (centro in listaCentros) {
            if (centro.especialidades.containsKey(especialidadId) && centro.especialidades[especialidadId] == true) {

                map.addMarker(MarkerOptions()
                    .position(LatLng(centro.lat, centro.lon))
                    .title(centro.nombre)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)))

                encontrados++
            }
        }

        if (encontrados == 0 && listaCentros.isNotEmpty()) {
            Toast.makeText(this, "No hay hospitales con esta especialidad", Toast.LENGTH_SHORT).show()
        }
    }

    private fun calcularRutaAlHospitalMasCercano() {
        if (!ubicacionEncontrada) {
            obtenerYSubirMiUbicacion()
            Toast.makeText(this, "Esperando ubicación...", Toast.LENGTH_SHORT).show()
            return
        }

        val pos = spinner.selectedItemPosition
        if (pos < 0) return
        val especialidadId = listaEspecialidades[pos].id

        val candidatos = listaCentros.filter {
            it.especialidades.containsKey(especialidadId) && it.especialidades[especialidadId] == true
        }

        if (candidatos.isEmpty()) {
            Toast.makeText(this, "No hay candidatos para ruta", Toast.LENGTH_SHORT).show()
            return
        }

        filtrarYDibujarRuta(candidatos)
    }

    private fun filtrarYDibujarRuta(hospitales: List<CentroMedico>) {

        poly?.remove()
        cardDetalles.visibility = View.GONE

        CoroutineScope(Dispatchers.IO).launch {
            var shortestDistance = Double.MAX_VALUE
            var bestRouteCoordinates: List<List<Double>>? = null
            var hospitalGanador: CentroMedico? = null

            val apiService = Retrofit.Builder()
                .baseUrl("https://api.openrouteservice.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)

            for (hosp in hospitales) {
                val start = "$miLon,$miLat"
                val end = "${hosp.lon},${hosp.lat}"

                try {
                    val call = apiService.getRoute(ORS_API_KEY, start, end)
                    if (call.isSuccessful) {
                        val route = call.body()
                        val distance = route?.features?.firstOrNull()?.properties?.summary?.distance ?: Double.MAX_VALUE

                        if (distance < shortestDistance) {
                            shortestDistance = distance
                            bestRouteCoordinates = route?.features?.firstOrNull()?.geometry?.coordinates
                            hospitalGanador = hosp
                        }
                    }
                } catch (e: Exception) {
                    Log.e("RUTA", "Error API", e)
                }
            }

            runOnUiThread {
                if (bestRouteCoordinates != null && hospitalGanador != null) {
                    drawRoute(bestRouteCoordinates!!)
                    mostrarDetallesHospital(hospitalGanador, shortestDistance)
                } else {
                    Toast.makeText(this@MainActivity, "Error calculando ruta", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun mostrarDetallesHospital(hospital: CentroMedico, distanciaMetros: Double) {
        cardDetalles.visibility = View.VISIBLE
        txtNombre.text = hospital.nombre
        txtHorario.text = "Horario: ${hospital.horario["lunes"] ?: "Consultar"}"
        val km = String.format("%.2f", distanciaMetros / 1000)
        txtDistancia.text = "Distancia: $km km"

        if (hospital.imagenUrl.isNotEmpty()) {
            Picasso.get().load(hospital.imagenUrl).into(imgHospital)
        } else {
            imgHospital.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    private fun drawRoute(coords: List<List<Double>>) {
        val options = PolylineOptions().width(15f).color(Color.BLUE)
        for (p in coords) {
            options.add(LatLng(p[1], p[0]))
        }
        poly = map.addPolyline(options)
    }

    private fun cargarEspecialidadesEnSpinner() {
        dbEspecialidades.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listaEspecialidades.clear()
                val nombres = mutableListOf<String>()
                for (child in snapshot.children) {
                    val esp = child.getValue(Especialidad::class.java)
                    if (esp != null) {
                        listaEspecialidades.add(esp)
                        nombres.add(esp.nombre)
                    }
                }
                val adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, nombres)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = adapter

                spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                        val espId = listaEspecialidades[position].id
                        actualizarMarcadoresPorEspecialidad(espId)
                    }

                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun cargarCentrosMedicos() {
        dbCentros.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listaCentros.clear()

                for (child in snapshot.children) {
                    val centro = child.getValue(CentroMedico::class.java)
                    if (centro != null) {
                        listaCentros.add(centro)
                    }
                }
                if (spinner.selectedItemPosition >= 0 && listaEspecialidades.isNotEmpty()) {
                    val espId = listaEspecialidades[spinner.selectedItemPosition].id
                    actualizarMarcadoresPorEspecialidad(espId)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menu?.add(0, 1, 0, "Gestionar Especialidades")
        menu?.add(0, 2, 0, "Gestionar Centros Médicos")
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            1 -> startActivity(android.content.Intent(this, EspecialidadActivity::class.java))
            2 -> startActivity(android.content.Intent(this, CentroMedicoActivity::class.java))
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            obtenerYSubirMiUbicacion()
        }
    }
}