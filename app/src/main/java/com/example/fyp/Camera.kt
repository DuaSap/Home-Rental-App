package com.example.fyp

import android.net.Uri
import android.os.Bundle
import android.view.SurfaceView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class Camera : AppCompatActivity() {

    private lateinit var libVLC: LibVLC
    private lateinit var mediaPlayer: MediaPlayer

    private lateinit var videoLayout: VLCVideoLayout
    private lateinit var btnBack: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        videoLayout = findViewById(R.id.videoLayout)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        initPlayer()
    }

    private fun initPlayer() {
        val options = arrayListOf(
            "--rtsp-tcp",
            "--network-caching=1000",
            "--no-drop-late-frames",
            "--no-skip-frames"
        )
        options.add("--network-caching=1000")

        libVLC = LibVLC(this, arrayListOf("--rtsp-tcp", "--network-caching=1500"))

        mediaPlayer = MediaPlayer(libVLC)

        mediaPlayer.attachViews(videoLayout, null, false, false)

        val media = Media(libVLC, Uri.parse("rtsp://192.168.17.1:8554/mystream"))

        media.setHWDecoderEnabled(true, false)
        media.addOption(":network-caching=1500")

        mediaPlayer.media = media
        media.release()

        mediaPlayer.play()

    }

    override fun onStop() {
        super.onStop()
        mediaPlayer.stop()
        mediaPlayer.detachViews()
        libVLC.release()
    }
}