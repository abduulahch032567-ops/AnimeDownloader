package com.abdullah.animedownloader

import android.content.Intent
import android.media.MediaScannerConnection
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var etUrl: EditText
    private lateinit var tvTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }

        etUrl = findViewById(R.id.etUrl)
        tvTitle = findViewById(R.id.tvTitle)
        tvStatus = findViewById(R.id.tvStatus)
        progressBar = findViewById(R.id.progressBar)
        webView = findViewById(R.id.webView)

        webView.settings.javaScriptEnabled = true
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                if (url != null && (url.contains("watch?v=") || url.contains("/video/") || url.contains("/reel/"))) {
                    etUrl.setText(url)
                }
            }
        }
        webView.loadUrl("https://m.youtube.com")

        // Handle Share Intent from other apps
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let { sharedText ->
                etUrl.setText(sharedText)
                fetchTitle(sharedText)
            }
        }

        findViewById<Button>(R.id.btnGo).setOnClickListener {
            val input = etUrl.text.toString().trim()
            if (input.startsWith("http")) {
                fetchTitle(input)
            } else if (input.isNotEmpty()) {
                webView.loadUrl("https://m.youtube.com/results?search_query=$input")
            }
        }

        findViewById<Button>(R.id.btn1080).setOnClickListener { startDownload("hd") }
        findViewById<Button>(R.id.btn720).setOnClickListener { startDownload("720") }
        findViewById<Button>(R.id.btnMp3).setOnClickListener { startDownload("mp3") }
    }

    private fun fetchTitle(url: String) {
        progressBar.visibility = View.VISIBLE
        tvStatus.text = "Fetching video details..."
        thread {
            try {
                val py = Python.getInstance()
                val title = py.getModule("downloader").callAttr("get_info", url).toString()
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvTitle.text = title
                    tvStatus.text = "Select quality above to download!"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvStatus.text = "Ready to download link."
                }
            }
        }
    }

    private fun startDownload(mode: String) {
        val url = etUrl.text.toString().trim()
        if (!url.startsWith("http")) {
            Toast.makeText(this, "Please paste or open a valid video link first", Toast.LENGTH_SHORT).show()
            return
        }

        val outDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AnimeDownloader").absolutePath
        progressBar.visibility = View.VISIBLE
        tvStatus.text = "Downloading ($mode)... Please wait"

        thread {
            try {
                val py = Python.getInstance()
                py.getModule("downloader").callAttr("download_media", url, mode, outDir)
                
                // Scan folder immediately so video appears in Gallery
                val folder = File(outDir)
                val files = folder.listFiles()?.map { it.absolutePath }?.toTypedArray()
                if (files != null && files.isNotEmpty()) {
                    MediaScannerConnection.scanFile(this, files, null, null)
                }

                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvStatus.text = "Saved to Gallery! (/Download/AnimeDownloader)"
                    Toast.makeText(this, "Download Complete!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvStatus.text = "Error: ${e.message}"
                }
            }
        }
    }
}
