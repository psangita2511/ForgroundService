package com.example.foregroundservice.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.foregroundservice.R
import com.example.foregroundservice.databinding.ActivityMainBinding
import com.example.foregroundservice.utils.NotificationHelper
import com.google.android.material.tabs.TabLayoutMediator

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        NotificationHelper.createAllChannels(this)
        setupViewPager()
    }

    private fun setupViewPager() {
        val fragments = listOf(
            MusicPlayerFragment(),
            GpsTrackingFragment()
        )
        val titles = listOf(
            getString(R.string.tab_music),
            getString(R.string.tab_gps)
        )

        binding.viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = fragments.size
            override fun createFragment(position: Int): Fragment = fragments[position]
        }

        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = titles[position]
        }.attach()
    }
}
