package com.nmusic.ultimate.library

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment

class LibraryFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return TextView(requireContext()).apply {
            text = "Smart Media Library\n\nAll Media · Music · Videos · Downloads · Converted\nPlaylists · Favorites · Recently Played · Folders\n\nSearch · Sort · Filter by format"
            textSize = 15f
            setPadding(48, 48, 48, 48)
            setTextColor(0xFFE6E1E5.toInt())
        }
    }
}
