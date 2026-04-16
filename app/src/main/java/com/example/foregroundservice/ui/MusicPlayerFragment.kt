package com.example.foregroundservice.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.foregroundservice.R
import com.example.foregroundservice.databinding.FragmentMusicPlayerBinding
import com.example.foregroundservice.service.MusicPlayerService

class MusicPlayerFragment : Fragment() {

    private var _binding: FragmentMusicPlayerBinding? = null
    private val binding get() = _binding!!

    private var musicService: MusicPlayerService? = null
    private var isBound = false
    private val handler = Handler(Looper.getMainLooper())

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startMusicService()
        else Toast.makeText(requireContext(), getString(R.string.perm_denied), Toast.LENGTH_SHORT).show()
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicPlayerService.MusicBinder
            musicService = binder.getService()
            isBound = true

            musicService?.onPlaybackStateChanged = { isPlaying ->
                activity?.runOnUiThread { updatePlaybackUI(isPlaying) }
            }

            updatePlaybackUI(musicService?.isCurrentlyPlaying() ?: false)
            startSeekBarUpdate()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    private val seekBarRunnable = object : Runnable {
        override fun run() {
            musicService?.let { service ->
                val current = service.getCurrentPosition()
                val total = service.getDuration()
                if (total > 0) {
                    val progress = (current * 100) / total
                    binding.seekBar.progress = progress
                    binding.tvCurrentTime.text = formatTime(current / 1000)
                    binding.tvTotalTime.text = formatTime(total / 1000)
                }
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMusicPlayerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupClickListeners()
        setupSeekBar()
    }

    private fun setupClickListeners() {
        binding.btnPlay.setOnClickListener {
            checkNotifPermissionAndStart()
        }
        binding.btnPause.setOnClickListener {
            musicService?.pauseMusic()
        }
        binding.btnStop.setOnClickListener {
            musicService?.stopMusic()
            stopMusicService()
        }
    }

    private fun setupSeekBar() {
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val duration = musicService?.getDuration() ?: 0
                    val seekTo = (progress * duration) / 100
                    musicService?.seekTo(seekTo)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun checkNotifPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                requireContext(), Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startMusicService()
    }

    private fun startMusicService() {
        val intent = Intent(requireContext(), MusicPlayerService::class.java).apply {
            action = MusicPlayerService.ACTION_PLAY
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requireContext().startForegroundService(intent)
        } else {
            requireContext().startService(intent)
        }
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun stopMusicService() {
        if (isBound) {
            requireContext().unbindService(serviceConnection)
            isBound = false
        }
        handler.removeCallbacks(seekBarRunnable)
        val intent = Intent(requireContext(), MusicPlayerService::class.java)
        requireContext().stopService(intent)
        updatePlaybackUI(false)
        binding.tvMusicStatus.text = getString(R.string.music_service_stopped)
        binding.seekBar.progress = 0
        binding.tvCurrentTime.text = "0:00"
        binding.tvTotalTime.text = "0:00"
    }

    private fun updatePlaybackUI(isPlaying: Boolean) {
        binding.btnPlay.isEnabled = !isPlaying
        binding.btnPause.isEnabled = isPlaying
        binding.btnStop.isEnabled = isPlaying || isBound

        binding.tvMusicStatus.text = if (isPlaying)
            getString(R.string.music_service_running)
        else
            getString(R.string.music_service_stopped)

        if (isPlaying) startSeekBarUpdate()
        else handler.removeCallbacks(seekBarRunnable)
    }

    private fun startSeekBarUpdate() {
        handler.removeCallbacks(seekBarRunnable)
        handler.post(seekBarRunnable)
    }

    private fun formatTime(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return String.format("%d:%02d", mins, secs)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        handler.removeCallbacks(seekBarRunnable)
        if (isBound) {
            requireContext().unbindService(serviceConnection)
            isBound = false
        }
        _binding = null
    }
}
