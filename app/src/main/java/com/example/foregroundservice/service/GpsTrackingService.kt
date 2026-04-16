package com.example.foregroundservice.service

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.foregroundservice.model.LocationModel
import com.example.foregroundservice.utils.NotificationHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class GpsTrackingService : Service() {

    companion object {
        private const val TAG = "GpsTrackingService"
        private const val LOCATION_INTERVAL = 5000L
        private const val LOCATION_FASTEST_INTERVAL = 2000L
    }

    inner class GpsBinder : Binder() {
        fun getService(): GpsTrackingService = this@GpsTrackingService
    }

    private val binder = GpsBinder()
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var isTracking = false

    var onLocationUpdate: ((LocationModel) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupLocationCallback()
        NotificationHelper.createAllChannels(this)
        Log.d(TAG, "GpsTrackingService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationHelper.buildGpsNotification(this)
        startForeground(NotificationHelper.GPS_NOTIFICATION_ID, notification)
        startLocationUpdates()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { location ->
                    val model = LocationModel(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracy = location.accuracy,
                        speed = location.speed
                    )
                    Log.d(TAG, "Location: ${model.getFormattedLatitude()}, ${model.getFormattedLongitude()}")
                    onLocationUpdate?.invoke(model)
                    updateGpsNotification(model)
                }
            }
        }
    }

    private fun startLocationUpdates() {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFineLocation && !hasCoarseLocation) {
            Log.e(TAG, "Location permission not granted!")
            stopSelf()
            return
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            LOCATION_INTERVAL
        ).apply {
            setMinUpdateIntervalMillis(LOCATION_FASTEST_INTERVAL)
            setWaitForAccurateLocation(false)
        }.build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )

        isTracking = true
        Log.d(TAG, "Location updates started")
    }

    fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
        isTracking = false
        Log.d(TAG, "Location updates stopped")
    }

    fun isCurrentlyTracking(): Boolean = isTracking

    private fun updateGpsNotification(location: LocationModel) {
        val locationText = "Lat: ${location.getFormattedLatitude()}, Lng: ${location.getFormattedLongitude()}"
        val notification = NotificationHelper.buildGpsNotification(this, locationText)
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(NotificationHelper.GPS_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
        Log.d(TAG, "GpsTrackingService destroyed")
    }
}
