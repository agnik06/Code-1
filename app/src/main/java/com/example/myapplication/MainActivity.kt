//package com.example.objecttracker
//
//import android.app.Activity
//import android.os.Bundle
//import android.content.Intent
//import android.provider.MediaStore
//import android.net.Uri
//import android.widget.Button
//import android.widget.LinearLayout
//import android.widget.ImageView
//import java.io.FileOutputStream
//import java.io.File
//
//class MainActivity : Activity() {
//
//    private val PICK_VIDEO = 1
//
//    private lateinit var nativeBridge: NativeBridge
//    private lateinit var imageView: ImageView
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        nativeBridge = NativeBridge()
//
//        // Copy ONNX model from assets to internal storage
//        val modelPath = copyModelToStorage("yolov5n.onnx")
//
//        // Initialize model in C++
//        nativeBridge.initModel(modelPath)
//
//        val button = Button(this)
//        button.text = "Select Video"
//
//        imageView = ImageView(this)
//
//        button.setOnClickListener {
//
//            val intent = Intent(
//                Intent.ACTION_PICK,
//                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
//            )
//
//            startActivityForResult(intent, PICK_VIDEO)
//        }
//
//        val layout = LinearLayout(this)
//        layout.orientation = LinearLayout.VERTICAL
//
//        layout.addView(button)
//        layout.addView(imageView)
//
//        setContentView(layout)
//    }
//
//    override fun onActivityResult(
//        requestCode: Int,
//        resultCode: Int,
//        data: Intent?
//    ) {
//
//        super.onActivityResult(requestCode, resultCode, data)
//
//        if (requestCode == PICK_VIDEO && resultCode == RESULT_OK) {
//
//            val videoUri: Uri? = data?.data
//
//            if (videoUri != null) {
//                processVideo(videoUri)
//            }
//        }
//    }
//
////    private fun processVideo(uri: Uri) {
////
////        val processor =
////            VideoProcessor(this, nativeBridge, imageView)
////
////        processor.process(uri)
////    }
//
//    private fun processVideo(uri: Uri) {
//
//        Thread {
//
//            val processor = VideoProcessor(this, nativeBridge, imageView)
//            processor.process(uri)
//
//        }.start()
//    }
//
//    private fun copyModelToStorage(modelName: String): String {
//
//        val file = File(filesDir, modelName)
//
//        if (!file.exists()) {
//
//            assets.open(modelName).use { input ->
//                FileOutputStream(file).use { output ->
//                    input.copyTo(output)
//                }
//            }
//
//        }
//
//        return file.absolutePath
//    }
//}


package com.example.objecttracker

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Color
import android.util.TypedValue
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.TrackerWriter


class MainActivity : AppCompatActivity() {

    private lateinit var nativeBridge: NativeBridge

    private lateinit var rootLayout: LinearLayout
    private lateinit var titleText: TextView
    private lateinit var subtitleText: TextView
    private lateinit var selectButton: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var imageView: ImageView
    private lateinit var trackerWriter: TrackerWriter

    private val videoPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val videoUri: Uri? = result.data?.data
                if (videoUri != null) {
                    processVideo(videoUri)
                } else {
                    updateStatus("No video selected.")
                }
            } else {
                updateStatus("Video selection cancelled.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        nativeBridge = NativeBridge()

//        trackerWriter= TrackerWriter(this)

        // Copy ONNX model from assets to internal storage
        val modelPath = copyModelToStorage("yolov5n.onnx")

        // Initialize model in C++
        nativeBridge.initModel(modelPath)

        buildUI()
        setContentView(rootLayout)

        selectButton.setOnClickListener {
            openVideoPicker()
        }

        updateStatus("Model loaded. Select a video to begin.")
    }

    private fun buildUI() {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F7FA"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        titleText = TextView(this).apply {
            text = "Object Tracker"
            setTextColor(Color.parseColor("#111827"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 26f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        subtitleText = TextView(this).apply {
            text = "Detect and track objects from a selected video"
            setTextColor(Color.parseColor("#6B7280"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(0, dp(6), 0, dp(18))
        }

        selectButton = Button(this).apply {
            text = "Select Video"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2563EB"))
            textSize = 16f
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        progressBar = ProgressBar(this).apply {
            visibility = ProgressBar.GONE
        }

        statusText = TextView(this).apply {
            text = "Ready"
            setTextColor(Color.parseColor("#374151"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(12), 0, dp(12))
        }

        imageView = ImageView(this).apply {
            setBackgroundColor(Color.WHITE)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            minimumHeight = dp(300)
            setImageResource(android.R.color.transparent)
        }

        val previewLabel = TextView(this).apply {
            text = "Processed Frame Preview"
            setTextColor(Color.parseColor("#111827"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(20), 0, dp(10))
        }

        val progressContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
            addView(progressBar)

            val spacer = Space(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(12), 1)
            }
            addView(spacer)

            addView(statusText)
        }

        rootLayout.addView(titleText)
        rootLayout.addView(subtitleText)
        rootLayout.addView(selectButton)
        rootLayout.addView(progressContainer)
        rootLayout.addView(previewLabel)
        rootLayout.addView(
            imageView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )
    }

    private fun openVideoPicker() {
        val intent = Intent(
            Intent.ACTION_PICK,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
        videoPicker.launch(intent)
    }

    private fun processVideo(uri: Uri) {
        setProcessingState(true)
        updateStatus("Processing video...")

        val trackerWriter = TrackerWriter(this)

        Thread {
            try {
                val processor = VideoProcessor(this, nativeBridge, imageView,trackerWriter)
                processor.process(uri)

                runOnUiThread {
//                    trackerWriter.close()
                    updateStatus("Processing complete.")
                    setProcessingState(false)
                }
            } catch (e: Exception) {
                runOnUiThread {
                    updateStatus("Error: ${e.message}")
                    setProcessingState(false)
                }
            }
        }.start()
    }

    private fun setProcessingState(isProcessing: Boolean) {
        runOnUiThread {
            selectButton.isEnabled = !isProcessing
            selectButton.alpha = if (isProcessing) 0.6f else 1.0f
            progressBar.visibility = if (isProcessing) ProgressBar.VISIBLE else ProgressBar.GONE
        }
    }

    private fun updateStatus(message: String) {
        runOnUiThread {
            statusText.text = message
        }
    }

    private fun copyModelToStorage(modelName: String): String {
        val file = File(filesDir, modelName)

        if (!file.exists()) {
            assets.open(modelName).use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
        }

        return file.absolutePath
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}