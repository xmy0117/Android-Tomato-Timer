package com.example.tomatofocus.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator

/** 番茄结束时的响铃 + 震动（播放约 6 秒后自动停止） */
object AlarmPlayer {

    private val main = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val stopTask = Runnable { stop() }

    fun play(context: Context) {
        stop()
        val appCtx = context.applicationContext
        main.post {
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val p = MediaPlayer()
                p.setDataSource(appCtx, uri)
                p.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                p.prepare()
                p.isLooping = false
                p.start()
                player = p
            }
        }
        runCatching {
            val vib = appCtx.getSystemService(Vibrator::class.java)
            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 300, 500, 300, 500), -1))
            vibrator = vib
        }
        main.postDelayed(stopTask, 6000)
    }

    fun stop() {
        main.removeCallbacks(stopTask)
        main.post {
            runCatching {
                player?.stop()
                player?.release()
            }
            player = null
        }
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
