package com.example.mapwithmarkers.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mapwithmarkers.Error
import com.example.mapwithmarkers.model.LandmarkDetails
import com.example.mapwithmarkers.repository.Repository
import com.google.android.gms.maps.model.Marker
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class LandmarkViewModel(private val repository: Repository) : ViewModel() {

    private val _landmarks = MutableStateFlow<List<LandmarkDetails>>(emptyList())
    val landmarks: StateFlow<List<LandmarkDetails>> = _landmarks

    private val _errorSharedFlow = MutableSharedFlow<Error>()
    val errorSharedFlow: SharedFlow<Error> = _errorSharedFlow

    // хранит список добавленных на карту маркеров
    private val _addedMarkers = MutableStateFlow<List<Marker>>(emptyList())
    val addedMarkers: StateFlow<List<Marker>> = _addedMarkers

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading


    fun loadLandmarks(lonMin: Double, lonMax: Double, latMin: Double, latMax: Double) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getLandmarks(lonMin, lonMax, latMin, latMax)
                .catch { e ->
                    _errorSharedFlow.emit(Error.LoadLandmarksError(e.message))
                    _isLoading.value = false
                }
                .collect { landmarks ->
                    _landmarks.value = landmarks
                    _isLoading.value = false
                }
        }
    }


    fun addMarker(marker: Marker) {
        _addedMarkers.value += marker
    }


    fun clearDatabase() {
        viewModelScope.launch {
            repository.clearDatabase()
        }
    }
}