package com.nmusic.ultimate

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.nmusic.ultimate.browser.ExploreFragment
import com.nmusic.ultimate.databinding.ActivityMainBinding
import com.nmusic.ultimate.download.DownloadsFragment
import com.nmusic.ultimate.library.LibraryFragment
import com.nmusic.ultimate.player.MusicFragment
import com.nmusic.ultimate.ui.HomeFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            switchTo(HomeFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> switchTo(HomeFragment())
                R.id.nav_explore -> switchTo(ExploreFragment())
                R.id.nav_downloads -> switchTo(DownloadsFragment())
                R.id.nav_music -> switchTo(MusicFragment())
                R.id.nav_library -> switchTo(LibraryFragment())
            }
            true
        }

        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val url = intent.dataString ?: return
                // Open Explore with the YouTube URL
                binding.bottomNav.selectedItemId = R.id.nav_explore
                switchTo(ExploreFragment.newInstance(url))
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                    binding.bottomNav.selectedItemId = R.id.nav_explore
                    switchTo(ExploreFragment.newInstance(text))
                }
            }
        }
    }

    private fun switchTo(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    fun showMiniPlayer(title: String, artist: String) {
        binding.miniPlayer.visibility = android.view.View.VISIBLE
        binding.miniTitle.text = title
        binding.miniArtist.text = artist
    }

    fun hideMiniPlayer() {
        binding.miniPlayer.visibility = android.view.View.GONE
    }
}
