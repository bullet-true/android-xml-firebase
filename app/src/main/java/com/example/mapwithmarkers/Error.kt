package com.example.mapwithmarkers

sealed class Error {
    data class LoadLandmarksError(val message: String?) : Error()
    data class LoadLandmarkDetailsError(val message: String?) : Error()
}