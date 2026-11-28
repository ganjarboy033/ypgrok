package com.nmusic.ultimate.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.nmusic.ultimate.R

class HomeFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return TextView(requireContext()).apply {
            text = "NMusic Ultimate\n\nHome — Recently played, quick actions, tips"
            textSize = 16f
            setPadding(48, 48, 48, 48)
            setTextColor(0xFFE6E1E5.toInt())
        }
    }
}
