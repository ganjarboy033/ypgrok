package com.nmusic.ultimate.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import androidx.fragment.app.Fragment
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.nmusic.ultimate.R
import com.nmusic.ultimate.download.DownloadBottomSheet

/**
 * YouTube / YouTube Music browser (WebView).
 * Ad-light experience via desktop UA + simple CSS/JS injection.
 * Download FAB opens the integrated Download+Convert bottom sheet.
 */
class ExploreFragment : Fragment() {

    private var webView: WebView? = null
    private var progress: ProgressBar? = null
    private var startUrl: String? = null

    companion object {
        private const val ARG_URL = "url"
        private const val YT_MUSIC = "https://music.youtube.com"
        private const val YT = "https://m.youtube.com"

        fun newInstance(url: String? = null) = ExploreFragment().apply {
            arguments = Bundle().apply { putString(ARG_URL, url) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startUrl = arguments?.getString(ARG_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = FrameLayout(ctx)

        progress = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                8
            )
            max = 100
            progress = 0
            isIndeterminate = false
        }

        webView = WebView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                userAgentString = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    return false
                }
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    progress?.visibility = View.VISIBLE
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    progress?.visibility = View.GONE
                    injectAdHideCss(view)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress?.progress = newProgress
                }
            }
        }

        val fab = FloatingActionButton(ctx).apply {
            setImageResource(android.R.drawable.stat_sys_download)
            contentDescription = getString(R.string.download)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = android.view.Gravity.BOTTOM or android.view.Gravity.END
                setMargins(0, 0, 48, 48)
            }
            setOnClickListener {
                val current = webView?.url ?: return@setOnClickListener
                DownloadBottomSheet.newInstance(
                    title = webView?.title ?: "YouTube",
                    sourceUrl = current
                ).show(parentFragmentManager, "download_sheet")
            }
        }

        root.addView(webView)
        root.addView(progress)
        root.addView(fab)

        val load = when {
            !startUrl.isNullOrBlank() && (startUrl!!.contains("youtu") || startUrl!!.startsWith("http")) -> startUrl!!
            else -> YT_MUSIC
        }
        webView?.loadUrl(load)

        return root
    }

    private fun injectAdHideCss(view: WebView?) {
        // Best-effort, non-destructive. Does not bypass DRM or paid content.
        val js = """
            (function(){
              var s = document.createElement('style');
              s.innerHTML = `
                ytd-ad-slot-renderer, ytd-promoted-sparkles-web-renderer,
                #player-ads, .ytp-ad-module, .video-ads,
                ytm-promoted-sparkles-text-search-renderer,
                .masthead-ad, .ad-showing .html5-main-video { display:none !important; opacity:0 !important; }
              `;
              document.head.appendChild(s);
            })();
        """.trimIndent()
        view?.evaluateJavascript(js, null)
    }

    override fun onDestroyView() {
        webView?.destroy()
        webView = null
        super.onDestroyView()
    }

    override fun onPause() {
        webView?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView?.onResume()
    }
}
