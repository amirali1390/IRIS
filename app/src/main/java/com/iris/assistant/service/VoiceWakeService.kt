package com.iris.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.Manifest
import com.iris.assistant.IrisApp
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import com.iris.assistant.MainActivity
import com.iris.assistant.R
import kotlinx.coroutines.*

class VoiceWakeService : Service() {

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var speechRecognizer: SpeechRecognizer? = null
    private var restartPending = false
    private var restartDelayMs = 700L
    private val wakeWords = listOf("iris", "آیریس")

    private val channelId = "iris_wake_channel"

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }
        createNotificationChannel()
        startForeground(1, buildNotification())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId, "IRIS Voice Wake",
                NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("بیدارباش صوتی IRIS فعال است")
            .setContentText("منتظر شنیدن واژه IRIS")
            .setSmallIcon(R.drawable.ic_iris)
            .setContentIntent(intent)
            .setOngoing(true)
            .build()
    }

    /**
     * Real wake-word detection: repeatedly runs Android's SpeechRecognizer
     * and checks the transcript for "IRIS"/"آیریس".
     *
     * HONEST LIMITATION: Android's SpeechRecognizer is built for short
     * request/response sessions, not always-on listening, so this
     * restart-loop approach uses more battery/data than a dedicated
     * offline wake-word engine (e.g. Porcupine) would — but unlike the
     * previous version, it now actually listens for the word "IRIS"
     * instead of triggering on any loud noise.
     */
    private fun startWakeWordDetection() {
        if (speechRecognizer != null) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            stopSelf()
            return
        }
        mainScope.launch {
            if (!SpeechRecognizer.isRecognitionAvailable(this@VoiceWakeService)) {
                stopSelf()
                return@launch
            }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this@VoiceWakeService).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) { restartDelayMs = (restartDelayMs * 2).coerceAtMost(8_000L); restartListening() }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (matches != null && matches.any { transcript ->
                                val words = transcript.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").split(Regex("\\s+"))
                                words.any { it in wakeWords }
                            }) {
                            pauseListeningForOverlay()
                            triggerOverlay()
                        } else {
                            restartDelayMs = 700L
                            restartListening()
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            restartListening()
        }
    }

    private fun restartListening() {
        if (restartPending || speechRecognizer == null) return
        restartPending = true
        mainScope.launch {
            delay(restartDelayMs)
            restartPending = false
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            }
            try {
                speechRecognizer?.startListening(intent)
            } catch (_: Exception) {
                restartDelayMs = (restartDelayMs * 2).coerceAtMost(8_000L)
                restartListening()
            }
        }
    }

    private fun pauseListeningForOverlay() {
        try { speechRecognizer?.cancel() } catch (_: Exception) { }
        speechRecognizer?.destroy()
        speechRecognizer = null
        restartPending = false
    }

    private fun triggerOverlay() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) {
            @Suppress("DEPRECATION")
            val wakeLock = pm.newWakeLock(
                PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.SCREEN_DIM_WAKE_LOCK,
                "iris:wake"
            )
            wakeLock.acquire(2_000L) // timed acquire; it releases automatically
        }
        FloatingOverlayService.showOverlay(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startWakeWordDetection()
        return START_NOT_STICKY
    }

    private fun resumeIfStillEnabled() {
        mainScope.launch {
            val enabled = withContext(Dispatchers.IO) {
                IrisApp.instance.database.preferenceDao().get("wake_word_enabled")?.value == "true"
            }
            if (enabled) startWakeWordDetection()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile private var activeInstance: VoiceWakeService? = null

        fun resumeAfterOverlay() {
            activeInstance?.resumeIfStillEnabled()
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) activeInstance = null
        speechRecognizer?.destroy()
        speechRecognizer = null
        mainScope.cancel()
        super.onDestroy()
    }
}
