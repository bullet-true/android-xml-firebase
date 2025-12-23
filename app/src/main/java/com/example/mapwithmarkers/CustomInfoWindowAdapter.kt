package com.example.mapwithmarkers

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.example.mapwithmarkers.databinding.CustomInfoWindowBinding
import com.example.mapwithmarkers.model.LandmarkDetails
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.Marker

class LandmarkInfoWindowAdapter(private val context: Context) : GoogleMap.InfoWindowAdapter {

    override fun getInfoWindow(marker: Marker): View? {
        return null
    }

    override fun getInfoContents(marker: Marker): View {
        val view = LayoutInflater.from(context).inflate(R.layout.custom_info_window, null)

        val titleTextView = view.findViewById<TextView>(R.id.title)
        val descriptionTextView = view.findViewById<TextView>(R.id.description)

        titleTextView.text = marker.title
        descriptionTextView.text = marker.snippet

        return view
    }
}