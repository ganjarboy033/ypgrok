package com.nmusic.ultimate.download

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.checkbox.MaterialCheckBox
import com.nmusic.ultimate.R
import com.nmusic.ultimate.converter.AudioBitrates
import com.nmusic.ultimate.converter.AudioFormat
import com.nmusic.ultimate.converter.ConvertOptions
import com.nmusic.ultimate.converter.DownloadMode
import com.nmusic.ultimate.storage.FolderManager

/**
 * Integrated Download + Convert bottom sheet.
 * Flow: choose mode → format → quality/bitrate → folder → Start.
 */
class DownloadBottomSheet : BottomSheetDialogFragment() {

    private var title: String = "Media"
    private var sourceUrl: String? = null
    private var localUri: String? = null

    companion object {
        fun newInstance(title: String, sourceUrl: String? = null, localUri: String? = null) =
            DownloadBottomSheet().apply {
                arguments = Bundle().apply {
                    putString("title", title)
                    putString("sourceUrl", sourceUrl)
                    putString("localUri", localUri)
                }
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = arguments?.getString("title") ?: "Media"
        sourceUrl = arguments?.getString("sourceUrl")
        localUri = arguments?.getString("localUri")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val pad = (16 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        // Title
        root.addView(TextView(ctx).apply {
            text = title
            textSize = 18f
            setTextColor(0xFFE6E1E5.toInt())
            setPadding(0, 0, 0, pad / 2)
        })

        // Mode toggle
        val modeGroup = MaterialButtonToggleGroup(ctx).apply {
            isSingleSelection = true
            isSelectionRequired = true
        }
        val modes = listOf(
            DownloadMode.ORIGINAL to "Original",
            DownloadMode.AUDIO to "Audio",
            DownloadMode.VIDEO to "Video",
            DownloadMode.DOWNLOAD_AND_CONVERT to "Convert"
        )
        modes.forEachIndexed { i, (mode, label) ->
            val btn = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = label
                id = View.generateViewId()
                tag = mode
            }
            modeGroup.addView(btn)
            if (i == 1) modeGroup.check(btn.id) // default Audio
        }
        root.addView(modeGroup)

        // Format spinner
        root.addView(label(ctx, "Format"))
        val formatSpinner = Spinner(ctx).apply {
            adapter = ArrayAdapter(
                ctx,
                android.R.layout.simple_spinner_dropdown_item,
                AudioFormat.entries.map { it.displayName }
            )
        }
        root.addView(formatSpinner)

        // Bitrate spinner
        root.addView(label(ctx, "Bitrate (kbps)"))
        val bitrateSpinner = Spinner(ctx).apply {
            adapter = ArrayAdapter(
                ctx,
                android.R.layout.simple_spinner_dropdown_item,
                AudioBitrates.MP3.map { "$it kbps" }
            )
            setSelection(AudioBitrates.MP3.indexOf(192).coerceAtLeast(0))
        }
        root.addView(bitrateSpinner)

        // Mono
        val monoCheck = MaterialCheckBox(ctx).apply {
            text = "Mono"
            isChecked = false
        }
        root.addView(monoCheck)

        // Folder hint
        root.addView(label(ctx, "Save location"))
        root.addView(TextView(ctx).apply {
            text = "NMusic/Downloads/Audio/… (customizable in settings)"
            textSize = 13f
            setTextColor(0xFF938F99.toInt())
        })

        // Start button
        val startBtn = MaterialButton(ctx).apply {
            text = getString(R.string.start_download)
            setOnClickListener {
                val selectedMode = modeGroup.findViewById<MaterialButton>(modeGroup.checkedButtonId)?.tag as? DownloadMode
                    ?: DownloadMode.AUDIO
                val fmt = AudioFormat.entries[formatSpinner.selectedItemPosition]
                val kbps = AudioBitrates.MP3[bitrateSpinner.selectedItemPosition]

                val options = ConvertOptions(
                    audioFormat = fmt,
                    bitrateKbps = kbps,
                    mono = monoCheck.isChecked
                )

                val item = DownloadItem(
                    title = title,
                    sourceUrl = sourceUrl,
                    localUri = localUri,
                    mode = selectedMode,
                    options = options
                )
                DownloadRepository.add(item)
                // Enqueue real work
                DownloadWorker.enqueue(requireContext(), item)

                Toast.makeText(ctx, "Added to queue", Toast.LENGTH_SHORT).show()
                dismiss()
            }
        }
        root.addView(startBtn.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = pad }
        })

        return root
    }

    private fun label(ctx: android.content.Context, text: String) = TextView(ctx).apply {
        this.text = text
        textSize = 13f
        setTextColor(0xFF938F99.toInt())
        setPadding(0, 24, 0, 8)
    }
}
