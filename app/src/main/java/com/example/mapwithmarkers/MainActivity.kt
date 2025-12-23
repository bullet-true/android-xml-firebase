package com.example.mapwithmarkers

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues.TAG
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.mapwithmarkers.api.RetrofitInstance
import com.example.mapwithmarkers.database.AppDatabase
import com.example.mapwithmarkers.databinding.ActivityMainBinding
import com.example.mapwithmarkers.repository.Repository
import com.example.mapwithmarkers.viewmodel.LandmarkViewModel
import com.example.mapwithmarkers.viewmodel.LandmarkViewModelFactory
import com.google.android.gms.tasks.OnCompleteListener
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: LandmarkViewModel

    private val launcher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.all { it.value }) {
            openMapsActivity()
        } else {
            Toast.makeText(this, "Необходимо разрешение для работы с картой", Toast.LENGTH_SHORT)
                .show()
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val repository = Repository(
            RetrofitInstance.landmarks, AppDatabase.getDatabase(this).landmarkDao()
        )

        viewModel = ViewModelProvider(
            this,
            LandmarkViewModelFactory(repository)
        )[LandmarkViewModel::class.java]

        binding.buttonOpenMap.setOnClickListener {
            checkPermissionsAndOpenMap()
        }

        binding.buttonClearDatabase.setOnClickListener {
            viewModel.clearDatabase()
            Toast.makeText(this, "База данных очищена", Toast.LENGTH_SHORT).show()
            createNotification()

        }

        binding.buttonCrash.setOnClickListener {

            //throw Exception("Test exception for Crashlytics")
            //FirebaseCrashlytics.getInstance().log("This is the log message with additional info")

            try {
                throw Exception("Test exception for Crashlytics without crash")
            } catch (e: Exception) {
                FirebaseCrashlytics.getInstance().recordException(e)
            }
        }

        FirebaseMessaging.getInstance().token.addOnCompleteListener {
            Log.d("registration token", it.result)
        }
    }


    private fun checkPermissionsAndOpenMap() {
        if (REQUIRED_PERMISSIONS.all {
                ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
            }) {
            openMapsActivity()
        } else {
            launcher.launch(REQUIRED_PERMISSIONS)
        }
    }


    private fun openMapsActivity() {
        val intent = Intent(this, MapsActivity::class.java)
        startActivity(intent)
    }


    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this as Activity,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST_CODE
                )
                return
            }
        }

        val intent = Intent(this, MapsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE
            ) else
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
            )

        val notification = NotificationCompat.Builder(this, App.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_delete_db)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notifacation_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()


        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }


    companion object {
        private val REQUIRED_PERMISSIONS = arrayOf(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        )

        private const val NOTIFICATION_ID = 12
        private const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
    }
}