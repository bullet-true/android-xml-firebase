package com.example.mapwithmarkers.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Landmark(
    @Json(name = "name") val name: String,
    @Json(name = "xid") val xid: String,
    @Json(name = "point") val point: Point
)
