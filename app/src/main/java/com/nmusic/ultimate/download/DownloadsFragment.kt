package com.nmusic.ultimate.download

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class DownloadsFragment : Fragment() {
    private var listContainer: LinearLayout? = null
    private val observer: (List<DownloadItem>) -> Unit = { items -> render(items) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        root.addView(TextView(requireContext()).apply {
            text = "Download Manager"
            textSize = 20f
            setTextColor(0xFFE6E1E5.toInt())
        })
        root.addView(MaterialButton(requireContext()).apply {
            text = "Clear finished"
            setOnClickListener { DownloadRepository.clearFinished() }
        })
        listContainer = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listContainer)
        return root
    }

    override fun onStart() {
        super.onStart()
        DownloadRepository.observe(observer)
    }

    override fun onStop() {
        DownloadRepository.removeObserver(observer)
        super.onStop()
    }

    private fun render(items: List<DownloadItem>) {
        val c = listContainer ?: return
        c.removeAllViews()
        if (items.isEmpty()) {
            c.addView(TextView(requireContext()).apply {
                text = "No downloads yet"
                setTextColor(0xFF938F99.toInt())
            })
            return
        }
        items.forEach { item ->
            c.addView(TextView(requireContext()).apply {
                text = "${item.title}\n${item.status}  ${item.progress}%  ${item.errorMessage ?: ""}"
                setTextColor(0xFFE6E1E5.toInt())
                setPadding(0, 16, 0, 16)
            })
        }
    }
}
