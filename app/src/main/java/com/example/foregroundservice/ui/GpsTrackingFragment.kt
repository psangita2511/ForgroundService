package com.example.foregroundservice.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.foregroundservice.R
import com.example.foregroundservice.databinding.FragmentGpsTrackingBinding
import com.example.foregroundservice.model.LocationModel
import com.example.foregroundservice.service.GpsTrackingService

class GpsTrackingFragment : Fragment() {

    private var _binding: FragmentGpsTrackingBinding? = null
    private val binding get() = _binding!!

    private var gpsService: GpsTrackingService? = null
    private var isBound = false

    private val locationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false

        if (fineGranted || coarseGranted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                checkBackgroundLocationAndStart()
            } else {
                startGpsService()
            }
        } else {
            Toast.makeText(requireContext(), getString(R.string.perm_denied), Toast.LENGTH_LONG).show()
        }
    }

    private val backgroundLocationLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startGpsService()
        } else {
            Toast.makeText(
                requireContext(),
                getString(R.string.perm_background_info),
                Toast.LENGTH_LONG
            ).show()
            startGpsService()
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as GpsTrackingService.GpsBinder
            gpsService = binder.getService()
            isBound = true

            gpsService?.onLocationUpdate = { location ->
                activity?.runOnUiThread { updateLocationUI(location) }
            }

            updateTrackingUI(gpsService?.isCurrentlyTracking() ?: false)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            gpsService = null
            isBound = false
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentGpsTrackingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnStartTracking.setOnClickListener {
            checkPermissionsAndStart()
        }

        binding.btnStopTracking.setOnClickListener {
            stopGpsService()
        }
    }

    private fun checkPermissionsAndStart() {
        val hasFine = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            locationPermLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkBackgroundLocationAndStart()
        } else {
            startGpsService()
        }
    }

    private fun checkBackgroundLocationAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasBackground = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasBackground) {
                Toast.makeText(
                    requireContext(),
                    "For continuous background tracking, allow location 'All the time'",
                    Toast.LENGTH_LONG
                ).show()
                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                startGpsService()
            }
        } else {
            startGpsService()
        }
    }

    private fun startGpsService() {
        val intent = Intent(requireContext(), GpsTrackingService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }

        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        updateTrackingUI(true)
    }

    private fun stopGpsService() {
        gpsService?.stopLocationUpdates()

        if (isBound) {
            requireContext().unbindService(serviceConnection)
            isBound = false
        }

        val intent = Intent(requireContext(), GpsTrackingService::class.java)
        requireContext().stopService(intent)

        updateTrackingUI(false)
        resetLocationUI()
    }

    private fun updateLocationUI(location: LocationModel) {
        binding.tvLatitude.text = location.getFormattedLatitude()
        binding.tvLongitude.text = location.getFormattedLongitude()
        binding.tvAccuracy.text = location.getFormattedAccuracy()
        binding.tvSpeed.text = location.getFormattedSpeed()
    }

    private fun updateTrackingUI(isTracking: Boolean) {
        binding.btnStartTracking.isEnabled = !isTracking
        binding.btnStopTracking.isEnabled = isTracking
        binding.tvGpsStatus.text = if (isTracking)
            getString(R.string.gps_service_running)
        else
            getString(R.string.gps_service_stopped)
    }

    private fun resetLocationUI() {
        val waiting = getString(R.string.waiting_location)
        binding.tvLatitude.text = waiting
        binding.tvLongitude.text = waiting
        binding.tvAccuracy.text = waiting
        binding.tvSpeed.text = waiting
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (isBound) {
            requireContext().unbindService(serviceConnection)
            isBound = false
        }
        _binding = null
    }
}
