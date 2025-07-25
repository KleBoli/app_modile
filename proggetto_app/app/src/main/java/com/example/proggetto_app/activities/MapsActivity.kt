package com.example.proggetto_app.activities

import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.proggetto_app.R
import com.example.proggetto_app.databinding.ActivityMapsBinding
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.widget.ImageButton

/**
 * MapsActivity mostra una mappa con la posizione corrente dell'utente utilizzando le API di Google Maps.
 *
 * Funzionalità principali:
 * - Richiede i permessi per accedere alla posizione dell'utente (ACCESS_FINE_LOCATION).
 * - Recupera la posizione corrente tramite FusedLocationProviderClient.
 * - Mostra la mappa con un marker centrato sulla posizione dell’utente.
 * - Se la posizione corrente non è disponibile, avvia aggiornamenti di posizione in tempo reale.
 * - Fornisce un pulsante per tornare alla MainActivity.
 * - Rimuove gli aggiornamenti della posizione quando l'attività è in pausa o distrutta per evitare consumo di batteria inutile.
 *
 * Componenti principali:
 * - `GoogleMap`: per gestire e visualizzare la mappa.
 * - `FusedLocationProviderClient`: per ottenere la posizione dell’utente in modo efficiente.
 * - `LocationRequest` e `LocationCallback`: per gestire aggiornamenti in tempo reale della posizione.
 * - `ActivityMapsBinding`: per accedere ai componenti UI tramite ViewBinding.
 *
 * Note:
 * - Gestisce correttamente la richiesta di permessi runtime.
 * - Utilizza `SupportMapFragment` per integrare la mappa in un Fragment.
 * - Utilizza `LatLng` per indicare la posizione su mappa e aggiorna la camera per centrare la vista.
 */


class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var binding: ActivityMapsBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var backBtn: ImageButton
    private lateinit var locationRequest: LocationRequest
    private lateinit var locationCallback: LocationCallback

    private val LOCATION_PERMISSION_REQUEST_CODE = 1
    private var locationPermissionGranted = false
    private var isRequestingLocationUpdates = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Configura la richiesta di localizzazione
        createLocationRequest()
        createLocationCallback()

        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Controlla permessi, e se non sono concessi, li richiede
        checkLocationPermission()

        backBtn = findViewById<ImageButton>(R.id.back_btn_maps)
        backBtn.setOnClickListener{
            // Ferma gli aggiornamenti di localizzazione prima di uscire
            stopLocationUpdates()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun createLocationRequest() {
        locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
            .setWaitForAccurateLocation(false)
            .setMinUpdateIntervalMillis(5000)
            .setMaxUpdateDelayMillis(15000)
            .build()
    }

    private fun createLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)
                locationResult.lastLocation?.let { location ->
                    updateMapWithLocation(location)
                    // Ferma gli aggiornamenti dopo aver ottenuto la prima posizione
                    stopLocationUpdates()
                }
            }
        }
    }

    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        } else {
            locationPermissionGranted = true
            // Se la mappa è pronta, aggiorna la posizione subito
            if (::mMap.isInitialized) {
                mostraPosizioneUtente()
            }
        }
    }

    // Quando la mappa è pronta
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        if (locationPermissionGranted) {
            mostraPosizioneUtente()
        }
    }

    // Funzione che mostra la posizione dell'utente
    @SuppressLint("MissingPermission")
    private fun mostraPosizioneUtente() {
        // Prima prova a ottenere l'ultima posizione conosciuta
        fusedLocationClient.lastLocation.addOnSuccessListener(this) { location ->
            if (location != null) {
                updateMapWithLocation(location)
            } else {
                // Se lastLocation è null, richiedi una nuova posizione
                Toast.makeText(this, "Ottenimento posizione in corso...", Toast.LENGTH_SHORT).show()
                startLocationUpdates()
            }
        }.addOnFailureListener {
            // Se fallisce, richiedi una nuova posizione
            Toast.makeText(this, "Ottenimento posizione in corso...", Toast.LENGTH_SHORT).show()
            startLocationUpdates()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (locationPermissionGranted && !isRequestingLocationUpdates) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, mainLooper)
            isRequestingLocationUpdates = true
        }
    }

    private fun stopLocationUpdates() {
        if (isRequestingLocationUpdates) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
            isRequestingLocationUpdates = false
        }
    }

    private fun updateMapWithLocation(location: Location) {
        val userLocation = LatLng(location.latitude, location.longitude)

        mMap.clear() // Pulisce marker precedenti
        mMap.addMarker(MarkerOptions().position(userLocation).title("La tua posizione"))
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f))

        Toast.makeText(this, "Posizione trovata: ${location.latitude}, ${location.longitude}", Toast.LENGTH_LONG).show()
    }

    // Gestisci risposta permessi
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                locationPermissionGranted = true
                if (::mMap.isInitialized) {
                    mostraPosizioneUtente()
                }
            } else {
                Toast.makeText(this, "Permessi posizione negati", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        stopLocationUpdates()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
    }
}