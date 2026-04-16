package com.example.foregroundservice.model

data class LocationModel(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,
    val speed: Float = 0f,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getFormattedLatitude(): String = String.format("%.6f°", latitude)
    fun getFormattedLongitude(): String = String.format("%.6f°", longitude)
    fun getFormattedAccuracy(): String = String.format("%.1f meters", accuracy)
    fun getFormattedSpeed(): String = String.format("%.1f km/h", speed * 3.6f)
}
