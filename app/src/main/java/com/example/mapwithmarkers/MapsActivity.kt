package com.example.mapwithmarkers

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.mapwithmarkers.api.RetrofitInstance
import com.example.mapwithmarkers.database.AppDatabase

import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.example.mapwithmarkers.databinding.ActivityMapsBinding
import com.example.mapwithmarkers.repository.Repository
import com.example.mapwithmarkers.viewmodel.LandmarkViewModel
import com.example.mapwithmarkers.viewmodel.LandmarkViewModelFactory
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLngBounds
import kotlinx.coroutines.launch

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var binding: ActivityMapsBinding
    private lateinit var viewModel: LandmarkViewModel

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { location ->
                val userLocation = LatLng(location.latitude, location.longitude)
                mMap.addMarker(
                    MarkerOptions()
                        .position(userLocation)
                        .title("Текущее местоположение")
                )
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val repository =
            Repository(RetrofitInstance.landmarks, AppDatabase.getDatabase(this).landmarkDao())

        viewModel = ViewModelProvider(
            this,
            LandmarkViewModelFactory(repository)
        )[LandmarkViewModel::class.java]


        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        observeLoadingState()
    }


    @SuppressLint("MissingPermission")
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        val handler = Handler(Looper.getMainLooper())
        var delayedTask: Runnable? = null

        setupMap()
        setupLocation()
        observeLandmarksAndErrors()

        mMap.setOnCameraIdleListener {
            delayedTask?.let { handler.removeCallbacks(it) }

            // ждем пока не пройдет 2 сек после движения карты
            delayedTask = Runnable {
                val bounds = mMap.projection.visibleRegion.latLngBounds
                // загрузка маркера в пределах видимой части экрана
                loadLandmarksForVisibleRegion(bounds)
            }
            handler.postDelayed(delayedTask!!, 2000)
        }


        mMap.setOnMarkerClickListener { marker ->
            marker.showInfoWindow()
            true
        }
    }


    @SuppressLint("MissingPermission")
    private fun setupMap() {
        mMap.setInfoWindowAdapter(LandmarkInfoWindowAdapter(this))

        with(mMap.uiSettings) {
            isZoomControlsEnabled = true
            isMyLocationButtonEnabled = true
        }

        if (isLocationPermissionGranted()) {
            mMap.isMyLocationEnabled = true
            startLocationUpdates()
        }
    }


    @SuppressLint("MissingPermission")
    private fun setupLocation() {
        mMap.setOnMapLoadedCallback {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    val userLocation = LatLng(location.latitude, location.longitude)
                    val cameraUpdate = CameraUpdateFactory.newLatLngZoom(userLocation, SETUP_ZOOM_LEVEL)
                    mMap.moveCamera(cameraUpdate)
                } else {
                    Toast.makeText(this, "Местоположение недоступно", Toast.LENGTH_SHORT).show()
                }
            }.addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    "Ошибка получения местоположения: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
            // восстановление маркеров после дестроя активити
            restoreMarkers()
        }
    }


    private fun observeLoadingState() {
        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            }
        }
    }


    private fun observeLandmarksAndErrors() {
        lifecycleScope.launch {
            viewModel.landmarks.collect { landmarks ->
                landmarks.forEach { landmark ->
                    val point = LatLng(landmark.point.lat, landmark.point.lon)
                    // проверка маркера на дублирование и добавление
                    val existingMarker = viewModel.addedMarkers.value.find { it.position == point }
                    if (existingMarker == null) {
                        val marker = mMap.addMarker(
                            MarkerOptions()
                                .position(point)
                                .title(landmark.name)
                                .snippet(landmark.info?.description)
                                .icon(BitmapDescriptorFactory.fromResource(R.drawable.custom_marker))
                        )
                        marker?.let { viewModel.addMarker(it) }
                    }
                }
            }
        }


        lifecycleScope.launch {
            viewModel.errorSharedFlow.collect { error ->
                val errorMessage = when (error) {
                    is Error.LoadLandmarksError -> getString(
                        R.string.landmarks_error,
                        error.message
                    )

                    is Error.LoadLandmarkDetailsError -> getString(
                        R.string.landmark_details_error,
                        error.message
                    )
                }
                Toast.makeText(this@MapsActivity, errorMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }


    private fun loadLandmarksForVisibleRegion(bounds: LatLngBounds) {
        val currentZoom = mMap.cameraPosition.zoom
        if (currentZoom < MIN_ZOOM_LEVEL_FOR_LOAD_MARKS) {
            return
        }

        lifecycleScope.launch {
            viewModel.loadLandmarks(
                lonMin = bounds.southwest.longitude,
                lonMax = bounds.northeast.longitude,
                latMin = bounds.southwest.latitude,
                latMax = bounds.northeast.latitude
            )
        }
    }


    private fun isLocationPermissionGranted(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    this, android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }


    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            1000
        ).build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        )
    }


    // восстанавливаем маркеры после дестроя активити
    private fun restoreMarkers() {
        val addedMarkers = viewModel.addedMarkers.value
        for (marker in addedMarkers) {
            mMap.addMarker(
                MarkerOptions()
                    .position(marker.position)
                    .title(marker.title)
                    .snippet(marker.snippet)
                    .icon(BitmapDescriptorFactory.fromResource(R.drawable.custom_marker))
            )
        }
    }


    override fun onStop() {
        super.onStop()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }


    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }


    companion object {
        private const val SETUP_ZOOM_LEVEL = 17f
        private const val MIN_ZOOM_LEVEL_FOR_LOAD_MARKS = 16f
    }
}