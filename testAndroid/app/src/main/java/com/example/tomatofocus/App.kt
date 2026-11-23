package com.example.tomatofocus

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.example.tomatofocus.data.AuthManager
import com.example.tomatofocus.data.PomodoroEngine
import com.example.tomatofocus.data.Store
import com.example.tomatofocus.service.AlarmPlayer

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        App.appContext = this
        createChannels()
        // 恢复登录会话（若之前登录过则自动加载该用户数据）
        AuthManager.restoreSession()
        // 番茄结束时响铃 + 震动（由计时引擎回调触发）
        PomodoroEngine.addListener { finished, _ ->
            if (AuthManager.isLoggedIn && Store.ringOn) AlarmPlayer.play(this)
        }
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        val timer = NotificationChannel(
            CH_TIMER, getString(R.string.notif_channel_timer), NotificationManager.IMPORTANCE_LOW
        )
        val alarm = NotificationChannel(
            CH_ALARM, getString(R.string.notif_channel_alarm), NotificationManager.IMPORTANCE_HIGH
        )
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        alarm.setSound(
            alarmSound,
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        alarm.enableVibration(true)
        nm.createNotificationChannels(listOf(timer, alarm))
    }

    companion object {
        const val CH_TIMER = "timer"
        const val CH_ALARM = "alarm"
        lateinit var appContext: Application
        /** 本应用界面是否可见（由 MainActivity 生命周期维护），锁屏据此放行自己 */
        @Volatile
        var appVisible: Boolean = false
    }
}
