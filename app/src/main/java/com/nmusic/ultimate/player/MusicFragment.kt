package com.nmusic.ultimate.player

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment

class MusicFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return TextView(requireContext()).apply {
            text = "Music Player\n\n• Local library scan\n• Playlists / Queue / Favorites\n• Shuffle / Repeat\n• Mini player + notification controls\n• Equalizer (system)\n\n(Integrates Media3 / ExoPlayer)"
            textSize = 15f
            setPadding(48, 48, 48, 48)
            setTextColor(0xFFE6E1E5.toInt())
        }
    }
}
