package com.csmci.tvcamera

import android.Manifest
import android.content.ContentValues
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.SurfaceHolder
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.gl.render.filters.ViewFilterRender
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.library.rtmp.RtmpCamera2
import com.pedro.library.view.OpenGlView
import java.io.File

class StudioActivity : AppCompatActivity(), SurfaceHolder.Callback, ConnectChecker {

    private lateinit var openGlView: OpenGlView
    private lateinit var rtmpCamera2: RtmpCamera2

    private lateinit var overlayRoot: View
    private lateinit var tvLiveBadge: TextView
    private lateinit var tvTicker: TextView
    private lateinit var layoutIntervenant: LinearLayout
    private lateinit var tvIntervenantName: TextView
    private lateinit var tvIntervenantRole: TextView
    private val viewFilterRender = ViewFilterRender()

    private val handler = Handler(Looper.getMainLooper())
    private var currentRecordFile: File? = null
    private var isPhotoPortraitAllowed = false
    private var isFrontCamera = false
    private var isPreviewStarted = false

    // Bande intervenant automatique toutes les 3 minutes (180 000 ms)
    private val intervenantRunnable = object : Runnable {
        override fun run() {
            showIntervenantTemporarily()
            handler.postDelayed(this, 3 * 60 * 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_studio)

        openGlView = findViewById(R.id.openGlView)
        rtmpCamera2 = RtmpCamera2(openGlView, this)
        openGlView.holder.addCallback(this)

        overlayRoot = LayoutInflater.from(this).inflate(R.layout.tv_overlay_layout, null)
        tvLiveBadge = overlayRoot.findViewById(R.id.tvLiveBadge)
        tvTicker = overlayRoot.findViewById(R.id.tvTicker)
        layoutIntervenant = overlayRoot.findViewById(R.id.layoutIntervenant)
        tvIntervenantName = overlayRoot.findViewById(R.id.tvIntervenantName)
        tvIntervenantRole = overlayRoot.findViewById(R.id.tvIntervenantRole)
        tvTicker.isSelected = true

        setupButtons()
        checkPermissions()

        handler.postDelayed(intervenantRunnable, 3 * 60 * 1000L)
    }

    private fun setupButtons() {
        val btnLive = findViewById<Button>(R.id.btnLive)
        val btnRecord = findViewById<Button>(R.id.btnRecord)
        val btnPhoto = findViewById<Button>(R.id.btnPhoto)
        val btnMode = findViewById<Button>(R.id.btnModeOrientation)
        val btnBandeaux = findViewById<Button>(R.id.btnEditBandeaux)
        val btnSwitchCam = findViewById<Button>(R.id.btnSwitchCam)

        btnLive.setOnClickListener {
            if (!rtmpCamera2.isStreaming) {
                showLiveDialog()
            } else {
                rtmpCamera2.stopStream()
                tvLiveBadge.visibility = View.GONE
                btnLive.text = "LIVE YT/FB"
            }
        }

        btnRecord.setOnClickListener {
            if (!rtmpCamera2.isRecording) {
                start4kRecording(btnRecord)
            } else {
                stopAndMergeRecording(btnRecord)
            }
        }

        btnPhoto.setOnClickListener {
            if (!isPreviewStarted) return@setOnClickListener
            rtmpCamera2.glInterface.takePhoto { bitmap ->
                savePhotoToGallery(bitmap)
            }
        }

        btnMode.setOnClickListener {
            if (rtmpCamera2.isRecording || rtmpCamera2.isStreaming) {
                Toast.makeText(
                    this,
                    "La vidéo et le direct restent verrouillés en format Paysage.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            isPhotoPortraitAllowed = !isPhotoPortraitAllowed
            if (isPhotoPortraitAllowed) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                btnMode.text = "PHOTO: AUTO (P/L)"
            } else {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                btnMode.text = "MODE: PAYSAGE"
            }
        }

        btnBandeaux.setOnClickListener { showBandeauxDialog() }

        btnSwitchCam.setOnClickListener {
            if (!isPreviewStarted) return@setOnClickListener
            rtmpCamera2.switchCamera()
            isFrontCamera = !isFrontCamera
        }
    }

    private fun getBestVideoSize(): Pair<Int, Int> {
        val sizes = if (isFrontCamera) rtmpCamera2.resolutionsFront else rtmpCamera2.resolutionsBack
        return when {
            sizes.any { it.width == 3840 && it.height == 2160 } -> 3840 to 2160
            sizes.any { it.width == 1920 && it.height == 1080 } -> 1920 to 1080
            else -> 1280 to 720
        }
    }

    private fun prepareCameraBestQuality(): Boolean {
        val (w, h) = getBestVideoSize()
        val bitrate = when {
            w >= 3840 -> 20_000_000
            w >= 1920 -> 6_000_000
            else -> 3_000_000
        }
        val rotation = CameraHelper.getCameraOrientation(this)
        val audioOk = rtmpCamera2.prepareAudio(128 * 1024, 44100, true)
        val videoOk = rtmpCamera2.prepareVideo(w, h, 30, bitrate, 2, rotation)
        return audioOk && videoOk
    }

    private fun start4kRecording(btnRecord: Button) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        if (rtmpCamera2.isStreaming || prepareCameraBestQuality()) {
            val file = File(
                getExternalFilesDir(Environment.DIRECTORY_MOVIES),
                "RAW_${System.currentTimeMillis()}.mp4"
            )
            currentRecordFile = file
            rtmpCamera2.startRecord(file.absolutePath)
            btnRecord.text = "STOP REC"
            Toast.makeText(this, "Enregistrement démarré", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Impossible de préparer la caméra", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopAndMergeRecording(btnRecord: Button) {
        rtmpCamera2.stopRecord()
        btnRecord.text = "REC 4K"
        val rawFile = currentRecordFile ?: return
        Toast.makeText(this, "Ajout des génériques début et fin...", Toast.LENGTH_LONG).show()
        VideoConcatHelper.mergeWithGenerics(this, rawFile) { _, message ->
            runOnUiThread {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showLiveDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val rg = RadioGroup(this)
        val rbYt = RadioButton(this).apply {
            text = "YouTube Live"
            id = View.generateViewId()
            isChecked = true
        }
        val rbFb = RadioButton(this).apply {
            text = "Facebook Live"
            id = View.generateViewId()
        }
        rg.addView(rbYt)
        rg.addView(rbFb)

        val etKey = EditText(this).apply {
            hint = "Collez votre clé de stream (Stream Key)"
        }
        layout.addView(rg)
        layout.addView(etKey)

        AlertDialog.Builder(this)
            .setTitle("Démarrer un Direct")
            .setView(layout)
            .setPositiveButton("LANCER LE DIRECT") { _, _ ->
                val key = etKey.text.toString().trim()
                if (key.isEmpty()) {
                    Toast.makeText(this, "Veuillez entrer une clé de stream", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val url = if (rbYt.isChecked) {
                    "rtmp://a.rtmp.youtube.com/live2/$key"
                } else {
                    "rtmps://live-api-s.facebook.com:443/rtmp/$key"
                }
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                if (rtmpCamera2.isRecording || prepareCameraBestQuality()) {
                    rtmpCamera2.startStream(url)
                    tvLiveBadge.visibility = View.VISIBLE
                    findViewById<Button>(R.id.btnLive).text = "STOP LIVE"
                }
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun showBandeauxDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 20, 40, 10)
        }
        val etTicker = EditText(this).apply {
            setText(tvTicker.text.toString().trim())
            hint = "Texte bande défilante"
        }
        val etName = EditText(this).apply {
            setText(tvIntervenantName.text.toString())
            hint = "Nom intervenant"
        }
        val etRole = EditText(this).apply {
            setText(tvIntervenantRole.text.toString())
            hint = "Titre / fonction intervenant"
        }
        layout.addView(etTicker)
        layout.addView(etName)
        layout.addView(etRole)

        AlertDialog.Builder(this)
            .setTitle("Gérer les bandeaux TV")
            .setView(layout)
            .setPositiveButton("Appliquer") { _, _ ->
                tvTicker.text = "   ${etTicker.text}   "
                tvIntervenantName.text = etName.text.toString()
                tvIntervenantRole.text = etRole.text.toString()
            }
            .setNeutralButton(
                if (tvTicker.visibility == View.VISIBLE) "Enlever bande défilante" else "Afficher bande défilante"
            ) { _, _ ->
                tvTicker.visibility = if (tvTicker.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
            .setNegativeButton("Afficher Intervenant") { _, _ ->
                showIntervenantTemporarily()
            }
            .show()
    }

    private fun showIntervenantTemporarily() {
        layoutIntervenant.visibility = View.VISIBLE
        handler.postDelayed({ layoutIntervenant.visibility = View.GONE }, 12_000L)
    }

    private fun savePhotoToGallery(bitmap: Bitmap) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "CSMCI_PHOTO_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CSMCI_TV")
            }
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        uri?.let {
            contentResolver.openOutputStream(it)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            runOnUiThread {
                Toast.makeText(this, "Photo avec logo sauvegardée dans la Galerie !", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hasRequiredPermissions(): Boolean {
        val camOk = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val micOk = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        return camOk && micOk
    }

    private fun checkPermissions() {
        val perms = mutableListOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 100)
        }
    }

    private fun startPreviewIfReady() {
        if (!isPreviewStarted && hasRequiredPermissions() && openGlView.holder.surface.isValid) {
            val facing = if (isFrontCamera) CameraHelper.Facing.FRONT else CameraHelper.Facing.BACK
            rtmpCamera2.startPreview(facing)
            viewFilterRender.view = overlayRoot
            rtmpCamera2.glInterface.setFilter(viewFilterRender)
            isPreviewStarted = true
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && hasRequiredPermissions()) {
            startPreviewIfReady()
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {}

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        startPreviewIfReady()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (rtmpCamera2.isRecording) rtmpCamera2.stopRecord()
        if (rtmpCamera2.isStreaming) rtmpCamera2.stopStream()
        if (isPreviewStarted) {
            rtmpCamera2.stopPreview()
            isPreviewStarted = false
        }
    }

    override fun onConnectionStarted(url: String) {}

    override fun onConnectionSuccess() = runOnUiThread {
        Toast.makeText(this, "Direct en ligne !", Toast.LENGTH_SHORT).show()
    }

    override fun onConnectionFailed(reason: String) = runOnUiThread {
        rtmpCamera2.stopStream()
        tvLiveBadge.visibility = View.GONE
        findViewById<Button>(R.id.btnLive).text = "LIVE YT/FB"
        Toast.makeText(this, "Échec du direct : $reason", Toast.LENGTH_LONG).show()
    }

    override fun onNewBitrate(bitrate: Long) {}

    override fun onDisconnect() = runOnUiThread {
        tvLiveBadge.visibility = View.GONE
        findViewById<Button>(R.id.btnLive).text = "LIVE YT/FB"
    }

    override fun onAuthError() {}
    override fun onAuthSuccess() {}

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(intervenantRunnable)
    }
}
