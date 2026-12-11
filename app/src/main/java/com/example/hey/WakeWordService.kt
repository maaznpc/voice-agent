package com.example.heykali

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.IBinder
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class WakeWordService : Service() {
    private var audioRecord: AudioRecord? = null
    private var captureThread: Thread? = null
    private var isCapturing = false
    private var detector: WakeWordDetector = PlaceholderWakeWordDetector()
    private var closeableDetector: AutoCloseable? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, notification(getString(R.string.listening_notification)))
        val loadedDetector = WakeWordDetectorFactory.create(this)
        if (loadedDetector == null) {
            updateNotification(getString(R.string.model_missing))
        } else {
            detector = loadedDetector
            closeableDetector = loadedDetector as? AutoCloseable
        }
        startLocalCapture()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        stopLocalCapture()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startLocalCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            updateNotification(getString(R.string.microphone_permission_missing))
            stopSelf()
            return
        }

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            updateNotification(getString(R.string.microphone_unavailable))
            stopSelf()
            return
        }

        val bufferSize = maxOf(minBuffer, FRAME_SAMPLES * BYTES_PER_SAMPLE * 2)
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize
        )
        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            updateNotification(getString(R.string.microphone_unavailable))
            audioRecord?.release()
            audioRecord = null
            stopSelf()
            return
        }

        isCapturing = true
        captureThread = Thread(::captureLoop, "hey-kali-audio").also { it.start() }
    }

    private fun captureLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val frame = ShortArray(FRAME_SAMPLES)
        val recorder = audioRecord ?: return
        try {
            recorder.startRecording()
            while (isCapturing) {
                val count = recorder.read(frame, 0, frame.size, AudioRecord.READ_BLOCKING)
                if (count > 0 && detector.acceptPcm16(frame.copyOf(count), SAMPLE_RATE)) {
                    detector.reset()
                    onWakeWordDetected()
                }
            }
        } catch (_: IllegalStateException) {
            updateNotification(getString(R.string.microphone_unavailable))
        } finally {
            try { recorder.stop() } catch (_: IllegalStateException) { }
        }
    }

    private fun onWakeWordDetected() {
        when (val action = WakeActionLauncher.launchWakeTarget(this)) {
            is WakeActionLauncher.WakeAction.OpenedChatGpt ->
                updateNotification(getString(R.string.opened_chatgpt))
            is WakeActionLauncher.WakeAction.OpenedAssistant ->
                updateNotification(getString(R.string.opened_assistant))
            is WakeActionLauncher.WakeAction.TapToOpen ->
                showTapToOpenNotification(action.launchIntent)
            WakeActionLauncher.WakeAction.Unavailable ->
                updateNotification(getString(R.string.wake_word_detected))
        }
    }

    private fun showTapToOpenNotification(launchIntent: Intent) {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.tap_to_open))
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        getSystemService(NotificationManager::class.java).notify(WAKE_NOTIFICATION_ID, builder.build())
    }

    private fun stopLocalCapture() {
        isCapturing = false
        captureThread?.interrupt()
        captureThread = null
        audioRecord?.release()
        audioRecord = null
        runCatching { detector.reset() }
        closeableDetector?.close()
        closeableDetector = null
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.listening_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun notification(message: String): Notification = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(message)
        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
        .setOngoing(true)
        .build()

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(message))
    }

    companion object {
        private const val CHANNEL_ID = "wake_word_detection"
        private const val NOTIFICATION_ID = 1001
        private const val WAKE_NOTIFICATION_ID = 1002
        private const val SAMPLE_RATE = 16_000
        private const val FRAME_SAMPLES = 1_280
        private const val BYTES_PER_SAMPLE = 2
    }
}
