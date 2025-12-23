package com.example.mapwithmarkers.api

import com.example.mapwithmarkers.model.Landmark
import com.example.mapwithmarkers.model.LandmarkDetails
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query


interface OpenTripMapService {
    @GET("{lang}/places/bbox")
    suspend fun getLandmarks(
        @Path("lang") lang: String,
        @Query("lon_min") lonMin: Double,
        @Query("lon_max") lonMax: Double,
        @Query("lat_min") latMin: Double,
        @Query("lat_max") latMax: Double,
        @Query("format") format: String,
        @Query("apikey") apiKey: String
    ): List<Landmark>


    @GET("{lang}/places/xid/{xid}")
    suspend fun getLandmarkDetails(
        @Path("lang") lang: String,
        @Path("xid") xid: String,
        @Query("apikey") apiKey: String
    ): LandmarkDetails
}