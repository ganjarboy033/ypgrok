package com.nmusic.ultimate.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.Gravity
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
 * Ad-light CSS injection + Download FAB opens integrated BottomSheet.
 */
class ExploreFragment : Fragment() {

    private var webView: WebView? = null
    private var pageProgressBar: ProgressBar? = null
    private var startUrl: String? = null

    companion object {
        private const val ARG_URL = "url"
        private const val YT_MUSIC = "https://music.youtube.com"

        fun newInstance(url: String? = null) = ExploreFragment().apply {
            arguments = Bundle().apply { putString(ARG_URL, url) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startUrl = arguments?.getString(ARG_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val root = FrameLayout(ctx)

        val bar = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                8
            )
            max = 100
            this.progress = 0
            isIndeterminate = false
            visibility = View.GONE
        }
        pageProgressBar = bar

        val wv = WebView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            settings.cacheMode = WebSettings.LOAD_DEFAULT

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean = false

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    pageProgressBar?.visibility = View.VISIBLE
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    pageProgressBar?.visibility = View.GONE
                    injectAdHideCss(view)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    pageProgressBar?.progress = newProgress
                }
            }
        }
        webView = wv

        val fab = FloatingActionButton(ctx).apply {
            setImageResource(android.R.drawable.stat_sys_download)
            contentDescription = getString(R.string.download)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.END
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

        root.addView(wv)
        root.addView(bar)
        root.addView(fab)

        val load = when {
            !startUrl.isNullOrBlank() &&
                (startUrl!!.contains("youtu") || startUrl!!.startsWith("http")) -> startUrl!!
            else -> YT_MUSIC
        }
        wv.loadUrl(load)

        return root
    }

    private fun injectAdHideCss(view: WebView?) {
        val js = """
            (function(){
              var s = document.createElement('style');
              s.innerHTML = `
                ytd-ad-slot-renderer, ytd-promoted-sparkles-web-renderer,
                #player-ads, .ytp-ad-module, .video-ads,
                ytm-promoted-sparkles-text-search-renderer,
                .masthead-ad, .ad-showing .html5-main-video {
                  display:none !important; opacity:0 !important;
                }
              `;
              document.head.appendChild(s);
            })();
        """.trimIndent()
        view?.evaluateJavascript(js, null)
    }

    override fun onDestroyView() {
        webView?.destroy()
        webView = null
        pageProgressBar = null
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
