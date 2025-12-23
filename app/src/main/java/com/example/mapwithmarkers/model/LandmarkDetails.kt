package com.example.mapwithmarkers.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LandmarkDetails(
    @Json(name = "xid") val xid: String,
    @Json(name = "name") val name: String,
    @Json(name = "point") val point: Point,
    @Json(name = "info") val info: Info?
)
